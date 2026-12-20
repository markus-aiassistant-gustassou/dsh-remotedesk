package io.github.markusai.dshremotedesk

import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element

class LocaleParityTest {
    private val locales = listOf(
        "values" to "en",
        "values-pt-rBR" to "pt-BR",
        "values-es" to "es",
        "values-zh-rCN" to "zh-CN",
    )

    @Test
    fun allLocalesShareKeysAndPlaceholders() {
        val byLocale = locales.associate { (folder, _) -> folder to readStrings(folder) }
        val reference = byLocale.getValue("values")

        assertTrue(reference.isNotEmpty())
        byLocale.forEach { (folder, strings) ->
            assertEquals("Keys divergem em $folder", reference.keys, strings.keys)
            reference.forEach { (key, value) ->
                assertEquals(
                    "Placeholders divergem em $folder para $key",
                    placeholders(value),
                    placeholders(strings.getValue(key)),
                )
            }
        }
    }

    private fun readStrings(folder: String): Map<String, String> {
        val file = File(findResRoot(), "$folder/strings.xml")
        assertTrue("Arquivo não encontrado: ${file.path}", file.isFile)
        val document = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file)
        val nodes = document.getElementsByTagName("string")
        return buildMap {
            for (index in 0 until nodes.length) {
                val element = nodes.item(index) as Element
                put(element.getAttribute("name"), element.textContent.orEmpty())
            }
        }
    }

    private fun findResRoot(): File {
        val candidates = listOf(
            File("src/main/res"),
            File("app/src/main/res"),
        )
        return candidates.firstOrNull { it.isDirectory }
            ?: error("Pasta de recursos não encontrada a partir de ${File("").absolutePath}")
    }

    private fun placeholders(value: String): Set<String> =
        Regex("%\\d+\\$[a-zA-Z]|%[a-zA-Z]").findAll(value).map { it.value }.toSet()
}
