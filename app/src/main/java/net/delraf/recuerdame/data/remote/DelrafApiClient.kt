package net.delraf.recuerdame.data.remote

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import net.delraf.recuerdame.BuildConfig
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONException
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

fun interface NetworkChecker {
    fun isInternetAvailable(): Boolean
}

class AndroidNetworkChecker(private val context: Context) : NetworkChecker {
    override fun isInternetAvailable(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return false
        val network = cm.activeNetwork ?: return false
        val capabilities = cm.getNetworkCapabilities(network) ?: return false
        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }
}

/**
 * Cliente HTTP hacia delraf.net con manejo explícito de conectividad,
 * recursos deshabilitados, errores 403/404/500, timeouts y validación de JSON.
 */
class DelrafApiClient(
    private val baseUrl: String = BuildConfig.BASE_SERVER_URL,
    private val networkChecker: NetworkChecker = NetworkChecker { true },
    private val httpClient: OkHttpClient = defaultHttpClient()
) {

    private val normalizedBaseUrl: String =
        if (baseUrl.endsWith("/")) baseUrl else "$baseUrl/"

    suspend fun fetchUpdateInfo(): ServerResult<UpdateInfo> {
        return fetchJson("${normalizedBaseUrl}update.json") { json ->
            val enabled = json.optBoolean("enabled", true)
            if (!enabled) {
                val disabledMsg = json.optString("disabledMessage").takeIf { it.isNotBlank() }
                return@fetchJson ServerResult.ResourceDisabled(disabledMsg)
            }

            if (!json.has("latestVersionCode") || !json.has("latestVersionName")) {
                return@fetchJson ServerResult.InvalidResponse("Faltan campos de versión en update.json")
            }

            val latestCode = json.getInt("latestVersionCode")
            val latestName = json.getString("latestVersionName").trim()
            if (latestName.isEmpty()) {
                return@fetchJson ServerResult.InvalidResponse("latestVersionName está vacío")
            }

            val apkUrl = json.optString("apkUrl", "").trim()
            if (apkUrl.isEmpty()) {
                return@fetchJson ServerResult.InvalidResponse("apkUrl es obligatorio en update.json")
            }

            val info = UpdateInfo(
                enabled = true,
                latestVersionCode = latestCode,
                latestVersionName = latestName,
                minSupportedVersionCode = json.optInt("minSupportedVersionCode", 1),
                apkUrl = resolveUrl(apkUrl),
                sha256 = json.optString("sha256").takeIf { it.isNotBlank() },
                changelogUrl = json.optString("changelogUrl")
                    .takeIf { it.isNotBlank() }
                    ?.let { resolveUrl(it) },
                changelogMarkdown = json.optString("changelogMarkdown").takeIf { it.isNotBlank() },
                releaseDate = json.optString("releaseDate").takeIf { it.isNotBlank() },
                isMandatory = json.optBoolean("isMandatory", false)
            )
            ServerResult.Success(info)
        }
    }

    suspend fun fetchChangelogMarkdown(changelogUrl: String): ServerResult<String> {
        return fetchRawText(resolveUrl(changelogUrl))
    }

    suspend fun fetchMotd(): ServerResult<MotdInfo> {
        return fetchJson("${normalizedBaseUrl}motd.json") { json ->
            val enabled = json.optBoolean("enabled", true)
            if (!enabled) {
                val disabledMsg = json.optString("disabledMessage").takeIf { it.isNotBlank() }
                return@fetchJson ServerResult.ResourceDisabled(disabledMsg)
            }

            val id = json.optString("id", "").trim()
            val title = json.optString("title", "").trim()
            val message = json.optString("message", "").trim()
            if (id.isEmpty() || title.isEmpty() || message.isEmpty()) {
                return@fetchJson ServerResult.InvalidResponse("Campos incompletos en motd.json")
            }

            val info = MotdInfo(
                enabled = true,
                id = id,
                title = title,
                message = message,
                type = MotdType.fromString(json.optString("type", "info")),
                updatedAt = json.optString("updatedAt", id),
                expiresAt = json.optString("expiresAt").takeIf { it.isNotBlank() }
            )
            ServerResult.Success(info)
        }
    }

    suspend fun downloadApk(
        apkUrl: String,
        destinationFile: File,
        expectedSha256: String?,
        onProgress: (Int) -> Unit
    ): ServerResult<File> = withContext(Dispatchers.IO) {
        if (!networkChecker.isInternetAvailable()) {
            return@withContext ServerResult.NoInternet
        }

        val resolvedUrl = resolveUrl(apkUrl)
        val request = Request.Builder()
            .url(resolvedUrl)
            .header("Accept", "application/vnd.android.package-archive, application/octet-stream")
            .build()

        try {
            httpClient.newCall(request).execute().use { response ->
                val mappedError = mapHttpError<File>(response.code)
                if (mappedError != null) return@withContext mappedError

                val body = response.body
                    ?: return@withContext ServerResult.InvalidResponse("Archivo APK vacío en la respuesta")

                destinationFile.parentFile?.mkdirs()
                val totalBytes = body.contentLength()
                var downloadedBytes = 0L
                val digest = MessageDigest.getInstance("SHA-256")

                body.byteStream().use { input ->
                    FileOutputStream(destinationFile).use { output ->
                        val buffer = ByteArray(8 * 1024)
                        var read: Int
                        while (input.read(buffer).also { read = it } != -1) {
                            output.write(buffer, 0, read)
                            digest.update(buffer, 0, read)
                            downloadedBytes += read
                            if (totalBytes > 0) {
                                val pct = ((downloadedBytes * 100L) / totalBytes).toInt().coerceIn(0, 100)
                                onProgress(pct)
                            }
                        }
                    }
                }

                if (!expectedSha256.isNullOrBlank()) {
                    val actualHash = digest.digest().joinToString("") { "%02x".format(it) }
                    if (!actualHash.equals(expectedSha256.trim(), ignoreCase = true)) {
                        destinationFile.delete()
                        return@withContext ServerResult.InvalidResponse(
                            "La verificación de integridad SHA-256 del APK falló"
                        )
                    }
                }
                onProgress(100)
                ServerResult.Success(destinationFile)
            }
        } catch (e: Exception) {
            destinationFile.delete()
            mapException(e)
        }
    }

    private suspend fun <T> fetchJson(
        url: String,
        parser: (JSONObject) -> ServerResult<T>
    ): ServerResult<T> {
        return when (val rawResult = fetchRawText(url)) {
            is ServerResult.Success -> {
                try {
                    val json = JSONObject(rawResult.data)
                    parser(json)
                } catch (e: JSONException) {
                    ServerResult.InvalidResponse("JSON malformado: ${e.message ?: "error de sintaxis"}")
                }
            }
            is ServerResult.NoInternet -> rawResult
            is ServerResult.ResourceDisabled -> rawResult
            is ServerResult.Forbidden -> rawResult
            is ServerResult.NotFound -> rawResult
            is ServerResult.ServerError -> rawResult
            is ServerResult.Timeout -> rawResult
            is ServerResult.InvalidResponse -> rawResult
            is ServerResult.UnexpectedError -> rawResult
        }
    }

    private suspend fun fetchRawText(url: String): ServerResult<String> = withContext(Dispatchers.IO) {
        if (!networkChecker.isInternetAvailable()) {
            return@withContext ServerResult.NoInternet
        }

        val request = Request.Builder()
            .url(url)
            .header("Accept", "application/json, text/markdown, text/plain")
            .header("Cache-Control", "no-cache")
            .build()

        try {
            httpClient.newCall(request).execute().use { response ->
                val mappedError = mapHttpError<String>(response.code)
                if (mappedError != null) return@withContext mappedError

                val text = response.body?.string()
                    ?: return@withContext ServerResult.InvalidResponse("Respuesta vacía del servidor")
                ServerResult.Success(text)
            }
        } catch (e: Exception) {
            mapException(e)
        }
    }

    private fun <T> mapHttpError(code: Int): ServerResult<T>? {
        return when {
            code in 200..299 -> null
            code == 403 -> ServerResult.Forbidden
            code == 404 -> ServerResult.NotFound
            code in 500..599 -> ServerResult.ServerError(code)
            else -> ServerResult.UnexpectedError("Código HTTP $code")
        }
    }

    private fun <T> mapException(e: Exception): ServerResult<T> {
        return when (e) {
            is UnknownHostException -> ServerResult.NoInternet
            is SocketTimeoutException -> ServerResult.Timeout
            is IOException -> {
                if (!networkChecker.isInternetAvailable()) {
                    ServerResult.NoInternet
                } else {
                    ServerResult.UnexpectedError(e.message ?: "Error de E/S de red")
                }
            }
            else -> ServerResult.UnexpectedError(e.message ?: e::class.java.simpleName)
        }
    }

    private fun resolveUrl(candidate: String): String {
        if (candidate.startsWith("http://", ignoreCase = true) ||
            candidate.startsWith("https://", ignoreCase = true)
        ) {
            return candidate
        }
        val cleanRelative = candidate.trimStart('/')
        return "$normalizedBaseUrl$cleanRelative"
    }

    companion object {
        fun defaultHttpClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .writeTimeout(15, TimeUnit.SECONDS)
            .build()
    }
}
