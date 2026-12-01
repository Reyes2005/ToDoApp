package net.delraf.recuerdame

import kotlinx.coroutines.test.runTest
import net.delraf.recuerdame.data.remote.DelrafApiClient
import net.delraf.recuerdame.data.remote.MotdType
import net.delraf.recuerdame.data.remote.NetworkChecker
import net.delraf.recuerdame.data.remote.ServerResult
import net.delraf.recuerdame.data.remote.UpdateRepository
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class DelrafApiClientTest {

    private lateinit var server: MockWebServer

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    @Test
    fun sinInternet_retornaNoInternetSinEjecutarPeticion() = runTest {
        val client = DelrafApiClient(
            baseUrl = server.url("/apps/recuerdame/").toString(),
            networkChecker = NetworkChecker { false }
        )
        val result = client.fetchUpdateInfo()
        assertTrue(result is ServerResult.NoInternet)
        assertEquals(0, server.requestCount)
    }

    @Test
    fun respuesta200_actualizacionYChangelogMarkdown_convierteAWebHtml() = runTest {
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody(
                    """
                    {
                      "enabled": true,
                      "latestVersionCode": 3,
                      "latestVersionName": "2.1.0",
                      "minSupportedVersionCode": 1,
                      "apkUrl": "releases/RecuerdaME-v2.1.0.apk",
                      "changelogUrl": "changelog.md",
                      "releaseDate": "2026-12-01",
                      "isMandatory": false
                    }
                    """.trimIndent()
                )
        )
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody("# Novedades v2.1.0\n\n- Recordatorios mejorados\n- Correcciones de rendimiento")
        )

        val client = DelrafApiClient(
            baseUrl = server.url("/apps/recuerdame/").toString(),
            networkChecker = NetworkChecker { true }
        )
        val updateRepo = UpdateRepository(apiClient = client, currentVersionCode = 2)
        val result = updateRepo.checkForUpdates(darkTheme = false)

        assertTrue(result is ServerResult.Success)
        val payload = (result as ServerResult.Success).data
        assertTrue(payload.isUpdateAvailable)
        assertEquals("2.1.0", payload.updateInfo.latestVersionName)
        assertTrue(payload.changelogHtml.contains("<h1>Novedades v2.1.0</h1>"))
        assertTrue(payload.changelogHtml.contains("<li>Recordatorios mejorados</li>"))
    }

    @Test
    fun recursoDeshabilitadoEnJson_retornaResourceDisabled() = runTest {
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody("""{"enabled": false, "disabledMessage": "Mantenimiento en delraf.net"}""")
        )
        val client = DelrafApiClient(
            baseUrl = server.url("/apps/recuerdame/").toString(),
            networkChecker = NetworkChecker { true }
        )
        val result = client.fetchMotd()
        assertTrue(result is ServerResult.ResourceDisabled)
        assertEquals("Mantenimiento en delraf.net", result.toUserMessage())
    }

    @Test
    fun erroresHttp403_404_500_yJsonInvalido_seMapeanCorrectamente() = runTest {
        val client = DelrafApiClient(
            baseUrl = server.url("/apps/recuerdame/").toString(),
            networkChecker = NetworkChecker { true }
        )

        server.enqueue(MockResponse().setResponseCode(403))
        assertTrue(client.fetchUpdateInfo() is ServerResult.Forbidden)

        server.enqueue(MockResponse().setResponseCode(404))
        assertTrue(client.fetchUpdateInfo() is ServerResult.NotFound)

        server.enqueue(MockResponse().setResponseCode(500))
        val err500 = client.fetchUpdateInfo()
        assertTrue(err500 is ServerResult.ServerError && err500.code == 500)

        server.enqueue(MockResponse().setResponseCode(200).setBody("{json roto"))
        assertTrue(client.fetchMotd() is ServerResult.InvalidResponse)

        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody("""{"enabled":true,"id":"motd-1","title":"Hola","message":"Bienvenido","type":"tip","updatedAt":"2026-12-01"}""")
        )
        val motd = client.fetchMotd()
        assertTrue(motd is ServerResult.Success)
        assertEquals(MotdType.TIP, (motd as ServerResult.Success).data.type)
    }
}
