package com.mewori.app.core.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.util.Locale

class MeworiDateFormatterWeekdayTest {

    @Test
    fun formatWeekdayCompact_isNonBlankForSupportedLocales() {
        val locales = listOf(
            Locale.ENGLISH,
            Locale.forLanguageTag("tr"),
            Locale.GERMAN,
            Locale.forLanguageTag("ar"),
            Locale.forLanguageTag("ru"),
            Locale.JAPANESE,
            Locale.KOREAN,
            Locale.SIMPLIFIED_CHINESE,
        )
        for (locale in locales) {
            val labels = DayOfWeek.entries.map { MeworiDateFormatter.formatWeekdayCompact(it, locale) }
            assertEquals("Expected 7 labels for $locale", 7, labels.size)
            labels.forEach { label ->
                assertTrue("Blank weekday label for $locale", label.isNotBlank())
            }
        }
    }

    @Test
    fun formatWeekdayCompact_arabicDoesNotCollapseToDefiniteArticle() {
        val arabic = Locale.forLanguageTag("ar")
        val labels = DayOfWeek.entries.map { MeworiDateFormatter.formatWeekdayCompact(it, arabic) }
        assertTrue(
            "Arabic labels must not collapse to 'ال': $labels",
            labels.none { it == "ال" },
        )
        assertTrue(
            "Arabic labels must have multiple distinct values: $labels",
            labels.toSet().size >= 5,
        )
    }
}
