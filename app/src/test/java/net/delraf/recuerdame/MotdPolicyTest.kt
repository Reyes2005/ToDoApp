package net.delraf.recuerdame

import net.delraf.recuerdame.data.remote.MotdDisplayMode
import net.delraf.recuerdame.data.remote.MotdInfo
import net.delraf.recuerdame.data.remote.MotdPolicy
import net.delraf.recuerdame.data.remote.MotdType
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MotdPolicyTest {

    private val motd = MotdInfo(
        enabled = true,
        id = "motd-2026-12-01",
        title = "Consejo del día",
        message = "Usa respaldos ZIP antes de cambiar de dispositivo.",
        type = MotdType.TIP,
        updatedAt = "2026-12-01T10:00:00Z",
        expiresAt = null
    )

    @Test
    fun modoSiempre_muestraAunqueYaSeHayaVisto() {
        assertTrue(
            MotdPolicy.shouldShowAutomatically(
                mode = MotdDisplayMode.ALWAYS,
                motd = motd,
                lastSeenMotdId = motd.id,
                lastSeenMotdUpdatedAt = motd.updatedAt
            )
        )
    }

    @Test
    fun modoAlActualizarse_ocultaSiYaSeVioYMuestraSiCambia() {
        assertFalse(
            MotdPolicy.shouldShowAutomatically(
                mode = MotdDisplayMode.ON_UPDATE,
                motd = motd,
                lastSeenMotdId = motd.id,
                lastSeenMotdUpdatedAt = motd.updatedAt
            )
        )
        assertTrue(
            MotdPolicy.shouldShowAutomatically(
                mode = MotdDisplayMode.ON_UPDATE,
                motd = motd,
                lastSeenMotdId = "motd-anterior",
                lastSeenMotdUpdatedAt = "2026-11-20T09:00:00Z"
            )
        )
    }

    @Test
    fun modoNunca_oMotdDeshabilitado_noMuestraAutomaticamente() {
        assertFalse(
            MotdPolicy.shouldShowAutomatically(
                mode = MotdDisplayMode.NEVER,
                motd = motd,
                lastSeenMotdId = null,
                lastSeenMotdUpdatedAt = null
            )
        )
        assertFalse(
            MotdPolicy.shouldShowAutomatically(
                mode = MotdDisplayMode.ALWAYS,
                motd = motd.copy(enabled = false),
                lastSeenMotdId = null,
                lastSeenMotdUpdatedAt = null
            )
        )
    }
}
