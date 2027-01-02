package com.mewori.desktop

import com.mewori.app.stringNames
import java.util.Locale
import javax.xml.parsers.DocumentBuilderFactory

/** Reads the Android string resources that the build copies into the jar, and the few desktop-only ones in desktop.xml. */
class Strings(val locale: Locale) {
    private val fallback = load("values")
    private val localized = load(
        when {
            locale.language == "pt" -> "values-pt-rBR"
            locale.language == "zh" -> "values-zh-rCN"
            locale.language == "id" || locale.language == "in" -> "values-in"
            else -> "values-${locale.language}"
        },
    )

    operator fun get(name: String, vararg args: Any): String {
        val raw = localized[name] ?: fallback[name] ?: return name
        return if (args.isEmpty()) raw else runCatching { String.format(locale, raw, *args) }.getOrDefault(raw)
    }

    fun get(resId: Int): String = stringNames[resId]?.let { get(it) } ?: ""

    private fun load(dir: String) = loadFile("$dir/strings.xml") + loadFile("$dir/desktop.xml")

    private fun loadFile(path: String): Map<String, String> {
        val stream = Strings::class.java.getResourceAsStream("/i18n/$path") ?: return emptyMap()
        val nodes = stream.use { DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(it) }
            .getElementsByTagName("string")
        return (0 until nodes.length).associate { i ->
            val node = nodes.item(i)
            node.attributes.getNamedItem("name").nodeValue to unescape(node.textContent)
        }
    }

    private fun unescape(value: String): String = value.trim().removeSurrounding("\"")
        .replace(Regex("""\\(.)""")) { if (it.groupValues[1] == "n") "\n" else it.groupValues[1] }
}
