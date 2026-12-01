package net.delraf.recuerdame.data.remote

import org.commonmark.ext.gfm.strikethrough.StrikethroughExtension
import org.commonmark.ext.gfm.tables.TablesExtension
import org.commonmark.parser.Parser
import org.commonmark.renderer.html.HtmlRenderer

/**
 * Convierte contenido Markdown (CommonMark + tablas y tachado GFM) en un documento HTML5
 * estilizado para mostrarse en un WebView seguro dentro de la app.
 */
object MarkdownHtmlConverter {

    private val extensions = listOf(
        TablesExtension.create(),
        StrikethroughExtension.create()
    )

    private val parser: Parser = Parser.builder()
        .extensions(extensions)
        .build()

    private val renderer: HtmlRenderer = HtmlRenderer.builder()
        .extensions(extensions)
        .escapeHtml(true)
        .sanitizeUrls(true)
        .build()

    fun convertToDocument(markdown: String, darkTheme: Boolean = false): String {
        val safeMarkdown = markdown.ifBlank { "_No hay notas de versión disponibles._" }
        val document = parser.parse(safeMarkdown)
        val bodyHtml = renderer.render(document)

        val bg = if (darkTheme) "#1D1924" else "#FFFBF5"
        val fg = if (darkTheme) "#F3ECE6" else "#1F1A17"
        val muted = if (darkTheme) "#CBC1B8" else "#534941"
        val accent = if (darkTheme) "#FFB74D" else "#D96B00"
        val cardBg = if (darkTheme) "#2A2433" else "#FFFFFF"
        val border = if (darkTheme) "#473E54" else "#E0D3C5"

        return """
            <!DOCTYPE html>
            <html lang="es">
            <head>
              <meta charset="utf-8" />
              <meta name="viewport" content="width=device-width, initial-scale=1.0" />
              <style>
                body {
                  margin: 0;
                  padding: 12px 14px;
                  background-color: $bg;
                  color: $fg;
                  font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, sans-serif;
                  font-size: 14px;
                  line-height: 1.55;
                  word-wrap: break-word;
                }
                h1, h2, h3 {
                  color: $accent;
                  margin-top: 14px;
                  margin-bottom: 6px;
                  line-height: 1.3;
                }
                h1 { font-size: 18px; }
                h2 { font-size: 16px; border-bottom: 1px solid $border; padding-bottom: 4px; }
                h3 { font-size: 14.5px; }
                p { margin: 6px 0 10px 0; }
                ul, ol { padding-left: 20px; margin: 6px 0 10px 0; }
                li { margin-bottom: 4px; }
                code {
                  background-color: $cardBg;
                  border: 1px solid $border;
                  border-radius: 4px;
                  padding: 1px 5px;
                  font-size: 12.5px;
                }
                pre {
                  background-color: $cardBg;
                  border: 1px solid $border;
                  border-radius: 8px;
                  padding: 10px;
                  overflow-x: auto;
                }
                blockquote {
                  margin: 8px 0;
                  padding: 6px 12px;
                  border-left: 3px solid $accent;
                  color: $muted;
                  background-color: $cardBg;
                  border-radius: 0 8px 8px 0;
                }
                table {
                  width: 100%;
                  border-collapse: collapse;
                  margin: 10px 0;
                  font-size: 13px;
                }
                th, td {
                  border: 1px solid $border;
                  padding: 6px 8px;
                  text-align: left;
                }
                th {
                  background-color: $cardBg;
                  color: $accent;
                }
                a { color: $accent; }
              </style>
            </head>
            <body>
              $bodyHtml
            </body>
            </html>
        """.trimIndent()
    }
}
