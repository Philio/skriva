package dev.skriva.editor

import dev.skriva.html.HtmlBlockRule
import dev.skriva.html.HtmlElement
import dev.skriva.html.SkrivaHtml
import kotlin.test.Test
import kotlin.test.assertEquals

class SkrivaConfigHtmlTest {

    private val config = SkrivaConfig(
        extensions = listOf(
            object : SkrivaExtension {
                override val blocks = listOf(SkrivaBlockType("image", ImageRule) {})
            },
        ),
    )

    @Test
    fun GIVEN_a_document_using_the_configs_fonts_and_blocks_WHEN_written_and_read_with_the_config_THEN_nothing_is_lost() {
        val html = """<p><span style="font-family: typewriter">a</span></p><img src="a.png">"""

        assertEquals(html, SkrivaHtml.write(SkrivaHtml.read(html, config), config))
    }

    private object ImageRule : HtmlBlockRule {
        override val type = "image"
        override val tags = setOf("img")
        override fun write(attrs: Map<String, String>) = HtmlElement("img", attrs)
        override fun read(element: HtmlElement) = element.attributes.takeIf { "src" in it }
    }
}
