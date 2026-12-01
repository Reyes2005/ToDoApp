package net.delraf.recuerdame

import net.delraf.recuerdame.data.remote.MarkdownHtmlConverter
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MarkdownHtmlConverterTest {

    @Test
    fun convierteEncabezadosListasYTablas_yEscapaHtmlPeligroso() {
        val md = """
            ## Versión 2.0.0
            - **Nuevo**: Ícono cempasúchil
            - ~~Prototipo anterior~~

            | Módulo | Estado |
            | :--- | :--- |
            | Recordatorios | Activo |

            <script>alert('xss')</script>
        """.trimIndent()

        val html = MarkdownHtmlConverter.convertToDocument(md, darkTheme = true)
        assertTrue(html.contains("<h2>Versión 2.0.0</h2>"))
        assertTrue(html.contains("<strong>Nuevo</strong>"))
        assertTrue(html.contains("<del>Prototipo anterior</del>"))
        assertTrue(html.contains("<table>"))
        assertTrue(html.contains("#1D1924"))
        assertFalse(html.contains("<script>alert('xss')</script>"))
    }
}
