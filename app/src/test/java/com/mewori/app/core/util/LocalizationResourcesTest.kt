package com.mewori.app.core.util

import com.mewori.app.data.local.datastore.AppLanguage
import com.mewori.app.data.local.datastore.CalendarSystem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element
import org.w3c.dom.Node
import java.io.File
import java.time.DayOfWeek
import java.time.LocalDate
import java.util.Locale
import javax.xml.parsers.DocumentBuilderFactory

class LocalizationResourcesTest {

    private fun resolveResDir(): File {
        val candidates = listOf(
            File("src/main/res"),
            File("app/src/main/res"),
        )
        return candidates.firstOrNull { it.isDirectory }
            ?: error("Could not locate app/src/main/res from working dir ${File("").absolutePath}")
    }

    private fun parseXml(file: File): Element {
        val factory = DocumentBuilderFactory.newInstance().apply {
            isNamespaceAware = true
        }
        return factory.newDocumentBuilder().parse(file).documentElement
    }

    private data class StringResourceEntry(
        val name: String,
        val value: String,
        val translatable: Boolean,
        val formatted: Boolean,
    )

    private data class PluralResourceEntry(
        val name: String,
        val items: Map<String, String>,
        val translatable: Boolean,
    )

    private data class StringArrayEntry(
        val name: String,
        val items: List<String>,
        val translatable: Boolean,
    )

    private data class ParsedResources(
        val strings: Map<String, StringResourceEntry>,
        val plurals: Map<String, PluralResourceEntry>,
        val arrays: Map<String, StringArrayEntry>,
        val duplicateKeys: List<String>,
    )

    private fun parseStringsFile(file: File): ParsedResources {
        val root = parseXml(file)
        val strings = linkedMapOf<String, StringResourceEntry>()
        val plurals = linkedMapOf<String, PluralResourceEntry>()
        val arrays = linkedMapOf<String, StringArrayEntry>()
        val duplicates = mutableListOf<String>()

        val children = root.childNodes
        for (i in 0 until children.length) {
            val node = children.item(i)
            if (node.nodeType != Node.ELEMENT_NODE) continue
            val el = node as Element
            val name = el.getAttribute("name")
            if (name.isBlank()) continue
            val translatable = el.getAttribute("translatable") != "false"
            val formatted = el.getAttribute("formatted") != "false"

            when (el.tagName) {
                "string" -> {
                    if (strings.containsKey(name)) duplicates += "string:$name"
                    strings[name] = StringResourceEntry(
                        name = name,
                        value = el.textContent.orEmpty(),
                        translatable = translatable,
                        formatted = formatted,
                    )
                }
                "plurals" -> {
                    if (plurals.containsKey(name)) duplicates += "plurals:$name"
                    val items = linkedMapOf<String, String>()
                    val itemNodes = el.getElementsByTagName("item")
                    for (j in 0 until itemNodes.length) {
                        val item = itemNodes.item(j) as Element
                        val qty = item.getAttribute("quantity")
                        if (qty.isNotBlank()) {
                            items[qty] = item.textContent.orEmpty()
                        }
                    }
                    plurals[name] = PluralResourceEntry(
                        name = name,
                        items = items,
                        translatable = translatable,
                    )
                }
                "string-array" -> {
                    if (arrays.containsKey(name)) duplicates += "string-array:$name"
                    val items = mutableListOf<String>()
                    val itemNodes = el.getElementsByTagName("item")
                    for (j in 0 until itemNodes.length) {
                        items += itemNodes.item(j).textContent.orEmpty()
                    }
                    arrays[name] = StringArrayEntry(
                        name = name,
                        items = items,
                        translatable = translatable,
                    )
                }
            }
        }
        return ParsedResources(strings, plurals, arrays, duplicates)
    }

    private data class FormatScanResult(
        val argTypesByIndex: Map<Int, Char>,
        val hasInvalidBarePercent: Boolean,
    )

    private fun scanFormatSpecifiers(text: String): FormatScanResult {
        val regex = Regex("""%(?:(\d+)\$)?([-#+ 0,(<]*)(\d*)(?:\.(\d+))?([bBhHsScCdoxXeEfgGaAtTn%])""")
        val argTypes = linkedMapOf<Int, Char>()
        var nextSequentialIndex = 1
        val stripped = StringBuilder()
        var lastEnd = 0

        for (match in regex.findAll(text)) {
            stripped.append(text, lastEnd, match.range.first)
            lastEnd = match.range.last + 1

            val conv = match.groupValues[5].first()
            if (conv == '%' || conv == 'n') continue

            val explicitIndex = match.groupValues[1].toIntOrNull()
            val index = explicitIndex ?: nextSequentialIndex++
            val canonicalType = when (conv.lowercaseChar()) {
                's' -> 's'
                'd', 'o', 'x' -> 'd'
                'f', 'e', 'g', 'a' -> 'f'
                'c' -> 'c'
                'b' -> 'b'
                'h' -> 'h'
                't' -> 't'
                else -> conv.lowercaseChar()
            }
            argTypes[index] = canonicalType
        }
        stripped.append(text, lastEnd, text.length)
        return FormatScanResult(
            argTypesByIndex = argTypes,
            hasInvalidBarePercent = '%' in stripped,
        )
    }

    @Test
    fun localesConfig_matchesAppLanguageAndResourceFolders() {
        val resDir = resolveResDir()
        val localesConfigFile = File(resDir, "xml/locales_config.xml")
        assertTrue("Missing res/xml/locales_config.xml", localesConfigFile.isFile)

        val root = parseXml(localesConfigFile)
        val localeNodes = root.getElementsByTagName("locale")
        val configuredTags = mutableListOf<String>()
        for (i in 0 until localeNodes.length) {
            val el = localeNodes.item(i) as Element
            val nameAttr = el.getAttributeNS("http://schemas.android.com/apk/res/android", "name")
                .ifBlank { el.getAttribute("android:name") }
            assertTrue("Blank locale tag in locales_config.xml", nameAttr.isNotBlank())
            configuredTags += nameAttr
        }

        assertEquals(
            "Duplicate entries in locales_config.xml",
            configuredTags.size,
            configuredTags.toSet().size,
        )

        val enumTags = AppLanguage.explicitLanguages.map { lang ->
            assertNotNull("Explicit language ${lang.name} must define tag", lang.tag)
            assertFalse("Explicit language ${lang.name} must define nativeLabel", lang.nativeLabel.isNullOrBlank())
            assertFalse("Explicit language ${lang.name} must define androidResDirName", lang.androidResDirName.isNullOrBlank())
            lang.tag!!
        }

        assertEquals(
            "locales_config.xml tags must match AppLanguage.explicitLanguages",
            enumTags.toSet(),
            configuredTags.toSet(),
        )

        val expectedResDirs = AppLanguage.explicitLanguages.map { it.androidResDirName!! }.toSet()
        for (dirName in expectedResDirs) {
            val stringsFile = File(resDir, "$dirName/strings.xml")
            assertTrue("Expected localized resource file: ${stringsFile.path}", stringsFile.isFile)
        }

        val actualLocalizedDirs = resDir.listFiles()
            ?.filter { it.isDirectory && it.name.startsWith("values") && File(it, "strings.xml").isFile }
            ?.map { it.name }
            ?.toSet()
            .orEmpty()

        assertEquals(
            "Every values*/strings.xml folder must be registered in AppLanguage & locales_config.xml",
            expectedResDirs,
            actualLocalizedDirs,
        )
    }

    @Test
    fun allLocalizedStrings_haveExactKeyParityAndNoDuplicates() {
        val resDir = resolveResDir()
        val baseFile = File(resDir, "values/strings.xml")
        val base = parseStringsFile(baseFile)
        assertTrue("Duplicate keys in base strings.xml: ${base.duplicateKeys}", base.duplicateKeys.isEmpty())

        val baseTranslatableStrings = base.strings.values.filter { it.translatable }.associateBy { it.name }
        val baseTranslatablePlurals = base.plurals.values.filter { it.translatable }.associateBy { it.name }
        val baseTranslatableArrays = base.arrays.values.filter { it.translatable }.associateBy { it.name }

        val localizedDirs = AppLanguage.explicitLanguages
            .mapNotNull { it.androidResDirName }
            .filter { it != "values" }

        for (dirName in localizedDirs) {
            val file = File(resDir, "$dirName/strings.xml")
            val parsed = parseStringsFile(file)
            assertTrue("Duplicate keys in $dirName/strings.xml: ${parsed.duplicateKeys}", parsed.duplicateKeys.isEmpty())

            val missingStrings = baseTranslatableStrings.keys - parsed.strings.keys
            val extraStrings = parsed.strings.keys - base.strings.keys
            assertTrue("Missing <string> keys in $dirName: $missingStrings", missingStrings.isEmpty())
            assertTrue("Extra/stale <string> keys in $dirName: $extraStrings", extraStrings.isEmpty())

            for ((key, baseEntry) in baseTranslatableStrings) {
                val locEntry = parsed.strings.getValue(key)
                if (baseEntry.value.isNotBlank()) {
                    assertTrue(
                        "Blank translation for '$key' in $dirName/strings.xml",
                        locEntry.value.isNotBlank(),
                    )
                }
            }

            val missingPlurals = baseTranslatablePlurals.keys - parsed.plurals.keys
            val extraPlurals = parsed.plurals.keys - base.plurals.keys
            assertTrue("Missing <plurals> keys in $dirName: $missingPlurals", missingPlurals.isEmpty())
            assertTrue("Extra/stale <plurals> keys in $dirName: $extraPlurals", extraPlurals.isEmpty())

            for ((key, _) in baseTranslatablePlurals) {
                val locPlural = parsed.plurals.getValue(key)
                assertTrue(
                    "<plurals name=\"$key\"> in $dirName must define quantity=\"other\"",
                    locPlural.items.containsKey("other") && locPlural.items.getValue("other").isNotBlank(),
                )
            }

            val missingArrays = baseTranslatableArrays.keys - parsed.arrays.keys
            val extraArrays = parsed.arrays.keys - base.arrays.keys
            assertTrue("Missing <string-array> keys in $dirName: $missingArrays", missingArrays.isEmpty())
            assertTrue("Extra/stale <string-array> keys in $dirName: $extraArrays", extraArrays.isEmpty())

            for ((key, baseArray) in baseTranslatableArrays) {
                val locArray = parsed.arrays.getValue(key)
                assertEquals(
                    "<string-array name=\"$key\"> item count mismatch in $dirName",
                    baseArray.items.size,
                    locArray.items.size,
                )
            }
        }
    }

    @Test
    fun allLocalizedStrings_matchBaseFormatPlaceholders() {
        val resDir = resolveResDir()
        val base = parseStringsFile(File(resDir, "values/strings.xml"))
        val localizedDirs = AppLanguage.explicitLanguages
            .mapNotNull { it.androidResDirName }
            .filter { it != "values" }

        for (dirName in localizedDirs) {
            val parsed = parseStringsFile(File(resDir, "$dirName/strings.xml"))

            for ((key, baseEntry) in base.strings) {
                if (!baseEntry.translatable || !baseEntry.formatted) continue
                val locEntry = parsed.strings[key] ?: continue
                val baseScan = scanFormatSpecifiers(baseEntry.value)
                val locScan = scanFormatSpecifiers(locEntry.value)

                assertEquals(
                    "Format placeholder mismatch for '$key' in $dirName/strings.xml " +
                        "(base='${baseEntry.value}', localized='${locEntry.value}')",
                    baseScan.argTypesByIndex,
                    locScan.argTypesByIndex,
                )
                if (baseScan.argTypesByIndex.isNotEmpty()) {
                    assertFalse(
                        "Unescaped bare '%' in formatted string '$key' in $dirName/strings.xml: '${locEntry.value}'",
                        locScan.hasInvalidBarePercent,
                    )
                }
            }

            for ((key, basePlural) in base.plurals) {
                if (!basePlural.translatable) continue
                val locPlural = parsed.plurals[key] ?: continue
                val baseOtherText = basePlural.items["other"].orEmpty()
                val baseOtherScan = scanFormatSpecifiers(baseOtherText)

                for ((qty, locText) in locPlural.items) {
                    val locScan = scanFormatSpecifiers(locText)
                    for ((argIdx, argType) in locScan.argTypesByIndex) {
                        assertEquals(
                            "Plural format mismatch for '$key'[$qty] in $dirName/strings.xml " +
                                "(baseOther='$baseOtherText', localized='$locText')",
                            baseOtherScan.argTypesByIndex[argIdx],
                            argType,
                        )
                    }
                    if (baseOtherScan.argTypesByIndex.isNotEmpty()) {
                        assertFalse(
                            "Unescaped bare '%' in formatted plural '$key'[$qty] in $dirName/strings.xml: '$locText'",
                            locScan.hasInvalidBarePercent,
                        )
                    }
                }
            }
        }
    }

    @Test
    fun appLanguage_bcp47NormalizationAndRegionalResolution() {
        assertEquals("tr", AppLanguage.normalizeTag("tr"))
        assertEquals("tr-TR", AppLanguage.normalizeTag("tr_TR"))
        assertEquals("pt-BR", AppLanguage.normalizeTag("pt-br"))
        assertEquals("zh-CN", AppLanguage.normalizeTag("zh-Hans-CN"))
        assertEquals("id", AppLanguage.normalizeTag("in"))
        assertEquals("id-ID", AppLanguage.normalizeTag("in_ID"))
        assertEquals("he-IL", AppLanguage.normalizeTag("iw-IL"))
        assertEquals("es-419", AppLanguage.normalizeTag("es-419"))
        assertEquals(null, AppLanguage.normalizeTag("   "))

        val simulatedCandidates = listOf(
            "en" to AppLanguage.ENGLISH,
            "pt-BR" to AppLanguage.TURKISH, // sentinel to verify regional matching
            "zh-CN" to AppLanguage.GERMAN, // sentinel to verify script-stripped regional matching
            "id" to AppLanguage.ENGLISH,
        )
        assertEquals(AppLanguage.TURKISH, AppLanguage.resolveTag("pt-BR", simulatedCandidates))
        assertEquals(AppLanguage.TURKISH, AppLanguage.resolveTag("pt_br", simulatedCandidates))
        assertEquals(AppLanguage.TURKISH, AppLanguage.resolveTag("pt-PT", simulatedCandidates))
        assertEquals(AppLanguage.GERMAN, AppLanguage.resolveTag("zh-Hans-CN", simulatedCandidates))
        assertEquals(AppLanguage.ENGLISH, AppLanguage.resolveTag("in-ID", simulatedCandidates))
        assertEquals(AppLanguage.SYSTEM, AppLanguage.resolveTag("fr-FR", simulatedCandidates))

        assertEquals(AppLanguage.SYSTEM, AppLanguage.selectableLanguages.first())
        assertEquals("values", AppLanguage.ENGLISH.androidResDirName)
        assertEquals("values-tr", AppLanguage.TURKISH.androidResDirName)
        assertEquals("values-de", AppLanguage.GERMAN.androidResDirName)
        assertEquals("values-es", AppLanguage.SPANISH.androidResDirName)
        assertEquals("values-fr", AppLanguage.FRENCH.androidResDirName)
        assertEquals("values-it", AppLanguage.ITALIAN.androidResDirName)
        assertEquals("values-pt-rBR", AppLanguage.PORTUGUESE_BR.androidResDirName)
        assertEquals("values-in", AppLanguage.INDONESIAN.androidResDirName)
        assertEquals("values-ru", AppLanguage.RUSSIAN.androidResDirName)
        assertEquals("values-ar", AppLanguage.ARABIC.androidResDirName)
        assertEquals("values-ja", AppLanguage.JAPANESE.androidResDirName)
        assertEquals("values-ko", AppLanguage.KOREAN.androidResDirName)
        assertEquals("values-zh-rCN", AppLanguage.CHINESE_SIMPLIFIED.androidResDirName)
        assertEquals(AppLanguage.SPANISH, AppLanguage.fromTag("es-419"))
        assertEquals(AppLanguage.FRENCH, AppLanguage.fromTag("fr-CA"))
        assertEquals(AppLanguage.ITALIAN, AppLanguage.fromTag("it-CH"))
        assertEquals(AppLanguage.PORTUGUESE_BR, AppLanguage.fromTag("pt-BR"))
        assertEquals(AppLanguage.PORTUGUESE_BR, AppLanguage.fromTag("pt_br"))
        assertEquals(AppLanguage.PORTUGUESE_BR, AppLanguage.fromTag("pt-PT"))
        assertEquals(AppLanguage.INDONESIAN, AppLanguage.fromTag("id"))
        assertEquals(AppLanguage.INDONESIAN, AppLanguage.fromTag("in-ID"))
        assertEquals(AppLanguage.RUSSIAN, AppLanguage.fromTag("ru-RU"))
        assertEquals(AppLanguage.ARABIC, AppLanguage.fromTag("ar-EG"))
        assertEquals(AppLanguage.JAPANESE, AppLanguage.fromTag("ja-JP"))
        assertEquals(AppLanguage.KOREAN, AppLanguage.fromTag("ko-KR"))
        assertEquals(AppLanguage.CHINESE_SIMPLIFIED, AppLanguage.fromTag("zh-Hans-CN"))
        assertEquals(AppLanguage.CHINESE_SIMPLIFIED, AppLanguage.fromTag("zh_CN"))
    }

    @Test
    fun dateFormatter_formatsCleanlyAcrossSupportedAndTargetLocales() {
        val sampleDate = LocalDate.of(2026, 12, 26)
        val locales = listOf(
            "en",
            "tr",
            "de",
            "es",
            "fr",
            "pt-BR",
            "ja",
            "ru",
            "it",
            "ar",
            "id",
            "ko",
            "zh-CN",
        ).map { Locale.forLanguageTag(it) }

        for (locale in locales) {
            for (calendar in CalendarSystem.entries) {
                assertTrue(MeworiDateFormatter.formatMonthYear(sampleDate, calendar, locale).isNotBlank())
                assertTrue(MeworiDateFormatter.formatFullDate(sampleDate, calendar, locale).isNotBlank())
                assertTrue(MeworiDateFormatter.formatFullDateWithWeekday(sampleDate, calendar, locale).isNotBlank())
                assertTrue(MeworiDateFormatter.formatShortDayMonth(sampleDate, calendar, locale).isNotBlank())
                assertTrue(MeworiDateFormatter.formatShortDayMonthWeekday(sampleDate, calendar, locale).isNotBlank())
                val dayNum = MeworiDateFormatter.formatDayNumber(sampleDate, calendar)
                assertTrue("Expected 2 ASCII digits, got '$dayNum'", dayNum.matches(Regex("\\d{2}")))
            }
            assertTrue(MeworiDateFormatter.formatWeekdayFull(sampleDate, locale).isNotBlank())
            for (dow in DayOfWeek.entries) {
                assertTrue(MeworiDateFormatter.formatWeekdayShort(dow, locale).isNotBlank())
            }
        }

        // Verify native CJK Gregorian date ordering (YYYY年M月D日 / YYYY년 M월 D일)
        assertEquals(
            "2026年12月",
            MeworiDateFormatter.formatMonthYear(sampleDate, CalendarSystem.GREGORIAN, Locale.JAPANESE),
        )
        assertEquals(
            "2026年12月26日",
            MeworiDateFormatter.formatFullDate(sampleDate, CalendarSystem.GREGORIAN, Locale.SIMPLIFIED_CHINESE),
        )
        assertEquals(
            "2026년 12월 26일",
            MeworiDateFormatter.formatFullDate(sampleDate, CalendarSystem.GREGORIAN, Locale.KOREAN),
        )
        assertEquals(
            "12月26日",
            MeworiDateFormatter.formatShortDayMonth(sampleDate, CalendarSystem.GREGORIAN, Locale.JAPANESE),
        )
        assertEquals(
            "12월 26일",
            MeworiDateFormatter.formatShortDayMonth(sampleDate, CalendarSystem.GREGORIAN, Locale.KOREAN),
        )

        // Verify localized Solar/Lunar Hijri month names for non-Latin scripts
        assertEquals("فروردين", SolarHijriDate.monthName(1, Locale.forLanguageTag("ar")))
        assertEquals("Фарвардин", SolarHijriDate.monthName(1, Locale.forLanguageTag("ru")))
        assertEquals("Рамадан", LunarHijriDate.monthName(9, Locale.forLanguageTag("ru")))
        assertEquals("ラマダーン", LunarHijriDate.monthName(9, Locale.JAPANESE))
        assertEquals("라마단", LunarHijriDate.monthName(9, Locale.KOREAN))
        assertEquals("赖买丹月", LunarHijriDate.monthName(9, Locale.SIMPLIFIED_CHINESE))

        // Verify localized 12-hour time formatting
        assertEquals("9:05 ص", MeworiDateFormatter.formatTime(9, 5, use24Hour = false, locale = Locale.forLanguageTag("ar")))
        assertEquals("午後2:30", MeworiDateFormatter.formatTime(14, 30, use24Hour = false, locale = Locale.JAPANESE))
        assertEquals("오후 2:30", MeworiDateFormatter.formatTime(14, 30, use24Hour = false, locale = Locale.KOREAN))
        assertEquals("下午2:30", MeworiDateFormatter.formatTime(14, 30, use24Hour = false, locale = Locale.SIMPLIFIED_CHINESE))
        assertEquals("ÖS 2:30", MeworiDateFormatter.formatTime(14, 30, use24Hour = false, locale = Locale.forLanguageTag("tr")))
    }

    @Test
    fun systemCursiveSupport_guardsScriptsMissingGlyphs() {
        assertTrue(AssetFontLoader.supportsSystemCursive(Locale.ENGLISH))
        assertTrue(AssetFontLoader.supportsSystemCursive(Locale.GERMAN))
        assertTrue(AssetFontLoader.supportsSystemCursive(Locale.FRENCH))
        assertFalse(AssetFontLoader.supportsSystemCursive(Locale.forLanguageTag("tr")))
        assertFalse(AssetFontLoader.supportsSystemCursive(Locale.forLanguageTag("ru")))
        assertFalse(AssetFontLoader.supportsSystemCursive(Locale.forLanguageTag("ar")))
        assertFalse(AssetFontLoader.supportsSystemCursive(Locale.JAPANESE))
        assertFalse(AssetFontLoader.supportsSystemCursive(Locale.KOREAN))
        assertFalse(AssetFontLoader.supportsSystemCursive(Locale.SIMPLIFIED_CHINESE))
    }

    @Test
    fun arabicStrings_isolateBidiMirroredOperatorsAndExtensions() {
        val resDir = resolveResDir()
        val ar = parseStringsFile(File(resDir, "values-ar/strings.xml"))
        val atLeast = ar.strings.getValue("habit_target_at_least").value
        val atMost = ar.strings.getValue("habit_target_at_most").value
        val backupDesc = ar.strings.getValue("settings_backup_desc").value
        val autoBackupDesc = ar.strings.getValue("settings_auto_backup_desc").value

        assertTrue("Expected LTR isolate around ≥ in Arabic", atLeast.contains("\u2066≥\u2069"))
        assertTrue("Expected LTR isolate around ≤ in Arabic", atMost.contains("\u2066≤\u2069"))
        assertTrue("Expected LTR isolate around .mewori in Arabic", backupDesc.contains("\u2066.mewori\u2069"))
        assertTrue("Expected LTR isolate around .mewori in Arabic auto-backup", autoBackupDesc.contains("\u2066.mewori\u2069"))
    }
}
