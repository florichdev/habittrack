package ru.florichdev.habits.ui.util

import android.content.Context
import android.text.format.DateFormat
import ru.florichdev.habits.domain.model.AppLanguage
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Date
import java.util.Locale

/**
 * Respects both Android system date format settings (e.g. dd.MM.yyyy vs MM/dd/yyyy)
 * and the selected app/system locale, with CIS Monday-first conventions.
 */
object DateFormatting {

    fun activeLocale(language: AppLanguage): Locale = when (language) {
        AppLanguage.RU -> Locale.forLanguageTag("ru-RU")
        AppLanguage.EN -> Locale.ENGLISH
        AppLanguage.SYSTEM -> Locale.getDefault()
    }

    /** Formats date strictly according to the user's Android system date format settings. */
    fun formatSystemShortDate(context: Context, date: LocalDate): String {
        val millis = date.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
        return DateFormat.getDateFormat(context).format(Date(millis))
    }

    /** Expressive hero date headline, e.g. "Понедельник, 1 декабря" or "Monday, December 1". */
    fun formatHeroDate(date: LocalDate, language: AppLanguage): String {
        val locale = activeLocale(language)
        val dow = date.dayOfWeek.getDisplayName(TextStyle.FULL, locale)
            .replaceFirstChar { it.titlecase(locale) }
        val pattern = if (locale.language == "en") "MMMM d" else "d MMMM"
        val dayMonth = date.format(DateTimeFormatter.ofPattern(pattern, locale))
        return "$dow, $dayMonth"
    }

    /** Compact Monday–Sunday week range label, e.g. "1 дек – 7 дек". */
    fun formatWeekRange(monday: LocalDate, language: AppLanguage): String {
        val locale = activeLocale(language)
        val sunday = monday.plusDays(6)
        val fmt = DateTimeFormatter.ofPattern("d MMM", locale)
        return "${monday.format(fmt)} – ${sunday.format(fmt)}"
    }
}

