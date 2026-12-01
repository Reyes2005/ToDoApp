package net.delraf.recuerdame.data.remote

import net.delraf.recuerdame.BuildConfig

/**
 * Coordina la verificación de actualizaciones contra delraf.net y la conversión
 * del changelog Markdown a HTML listo para mostrarse en WebView.
 */
class UpdateRepository(
    private val apiClient: DelrafApiClient,
    private val currentVersionCode: Int = BuildConfig.VERSION_CODE
) {

    suspend fun checkForUpdates(darkTheme: Boolean = false): ServerResult<UpdateCheckPayload> {
        return when (val infoResult = apiClient.fetchUpdateInfo()) {
            is ServerResult.Success -> {
                val info = infoResult.data
                val markdown = resolveChangelogMarkdown(info)
                val html = MarkdownHtmlConverter.convertToDocument(markdown, darkTheme)
                ServerResult.Success(
                    UpdateCheckPayload(
                        updateInfo = info,
                        isUpdateAvailable = info.hasNewerVersion(currentVersionCode),
                        changelogHtml = html
                    )
                )
            }
            is ServerResult.NoInternet -> infoResult
            is ServerResult.ResourceDisabled -> infoResult
            is ServerResult.Forbidden -> infoResult
            is ServerResult.NotFound -> infoResult
            is ServerResult.ServerError -> infoResult
            is ServerResult.Timeout -> infoResult
            is ServerResult.InvalidResponse -> infoResult
            is ServerResult.UnexpectedError -> infoResult
        }
    }

    private suspend fun resolveChangelogMarkdown(info: UpdateInfo): String {
        if (!info.changelogUrl.isNullOrBlank()) {
            val remoteChangelog = apiClient.fetchChangelogMarkdown(info.changelogUrl)
            if (remoteChangelog is ServerResult.Success && remoteChangelog.data.isNotBlank()) {
                return remoteChangelog.data
            }
        }
        return info.changelogMarkdown
            ?: "## RecuerdaME v${info.latestVersionName}\n\nNo se adjuntaron notas de cambios detalladas para esta versión."
    }
}
