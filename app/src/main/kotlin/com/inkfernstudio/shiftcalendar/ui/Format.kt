package com.inkfernstudio.shiftcalendar.ui

import com.inkfernstudio.shiftcalendar.R
import android.content.Context
import android.text.format.DateFormat
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import com.inkfernstudio.shiftcalendar.data.Store
import com.inkfernstudio.shiftcalendar.domain.DAY_MINUTES
import com.inkfernstudio.shiftcalendar.domain.Occurrence
import java.math.BigDecimal
import java.text.NumberFormat
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Currency
import java.util.Locale
import kotlinx.coroutines.delay

fun localeOf(context: Context): Locale = context.resources.configuration.locales[0]

fun is24(context: Context): Boolean = Store.now.settings.clock24 ?: DateFormat.is24HourFormat(context)

fun clock(context: Context, minute: Int): String {
    val time = LocalTime.ofSecondOfDay(Math.floorMod(minute, DAY_MINUTES) * 60L)
    return time.format(DateTimeFormatter.ofPattern(if (is24(context)) "HH:mm" else "h:mm a", localeOf(context)))
}

fun clock(context: Context, millis: Long): String =
    Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).let { clock(context, it.hour * 60 + it.minute) }

fun span(context: Context, start: Int, end: Int) = "${clock(context, start)} – ${clock(context, end)}"

fun span(context: Context, o: Occurrence) = span(context, o.startMinute, o.endMinute)

private fun pattern(context: Context, skeleton: String): DateTimeFormatter {
    val locale = localeOf(context)
    return DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, skeleton), locale)
}

fun dayLong(context: Context, date: LocalDate): String = date.format(pattern(context, "EEEEdMMMM"))
fun dayShort(context: Context, date: LocalDate): String = date.format(pattern(context, "EEEdMMM"))
fun dayPlain(context: Context, date: LocalDate): String = date.format(pattern(context, "dMMM"))
fun dayYear(context: Context, date: LocalDate): String = date.format(pattern(context, "dMMMyyyy"))
fun monthYear(context: Context, date: LocalDate): String = date.format(pattern(context, "MMMMyyyy"))
fun monthName(context: Context, date: LocalDate): String = date.format(pattern(context, "LLLL"))
fun weekdayLetter(context: Context, day: DayOfWeek): String = day.getDisplayName(TextStyle.SHORT_STANDALONE, localeOf(context))

fun hours(context: Context, minutes: Int): String {
    val h = minutes / 60
    val m = Math.floorMod(minutes, 60)
    return when {
        m == 0 -> context.getString(R.string.h, h.toString())
        h == 0 -> context.getString(R.string.min, m.toString())
        else -> context.getString(R.string.h_min, h.toString(), m.toString())
    }
}

/** An amount in the smallest unit, such as cents. */
fun money(context: Context, amount: Long, code: String): String {
    val currency = runCatching { Currency.getInstance(code) }.getOrDefault(Currency.getInstance("USD"))
    val digits = currency.defaultFractionDigits.coerceAtLeast(0)
    return NumberFormat.getCurrencyInstance(localeOf(context)).apply {
        this.currency = currency
        minimumFractionDigits = digits
        maximumFractionDigits = digits
    }.format(BigDecimal.valueOf(amount, digits))
}

fun moneyPlain(amount: Long, code: String): String =
    BigDecimal.valueOf(amount, runCatching { Currency.getInstance(code).defaultFractionDigits.coerceAtLeast(0) }.getOrDefault(2)).toPlainString()

/** Reads "12.5" and "12,5" the same way. Null when it isn't an amount. */
fun parseMoney(text: String, code: String): Long? {
    val digits = runCatching { Currency.getInstance(code).defaultFractionDigits.coerceAtLeast(0) }.getOrDefault(2)
    val clean = text.trim().replace(',', '.')
    if (clean.isEmpty() || !Regex("\\d{1,9}(\\.\\d*)?").matches(clean)) return null
    return clean.toBigDecimalOrNull()?.movePointRight(digits)?.setScale(0, java.math.RoundingMode.HALF_UP)?.toLong()
}

@Composable
fun rememberNow(): ZonedDateTime {
    val value by produceState(ZonedDateTime.now()) {
        while (true) {
            value = ZonedDateTime.now()
            delay(5_000)
        }
    }
    return value
}

/** The context, read so that a new language or text size redraws. */
@Composable
fun ctx(): Context {
    LocalConfiguration.current
    return LocalContext.current
}

@Composable
fun today(): LocalDate = rememberNow().toLocalDate()

@Composable
fun <T> hold(vararg keys: Any?, value: () -> T) = remember(*keys) { mutableStateOf(value()) }

fun phoneZone(): ZoneId = ZoneId.systemDefault()

/** Days of the week in the user's order. */
fun weekdays(start: Int): List<DayOfWeek> = List(7) { DayOfWeek.of((start - 1 + it) % 7 + 1) }
