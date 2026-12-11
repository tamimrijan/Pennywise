package com.tamimrijan.pennywise.domain

import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs

object MoneyFormat {
    private val dateShortFormatter = DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.US)
    private val dateMonthDayFormatter = DateTimeFormatter.ofPattern("MMM d", Locale.US)
    private val timeFormatter = DateTimeFormatter.ofPattern("h:mm a", Locale.US)
    private val monthYearFormatter = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.US)

    fun format(amountMinor: Long, currencySymbol: String, showSign: Boolean = false): String {
        val negative = amountMinor < 0L
        val absMinor = abs(amountMinor)
        val whole = absMinor / 100L
        val fraction = absMinor % 100L
        val grouped = groupDigits(whole)
        val body = if (fraction == 0L) {
            grouped
        } else {
            "$grouped.${fraction.toString().padStart(2, '0')}"
        }
        val prefix = when {
            negative -> "-"
            showSign && amountMinor > 0L -> "+"
            else -> ""
        }
        return "$prefix$currencySymbol$body"
    }

    fun formatCompact(amountMinor: Long, currencySymbol: String): String {
        val negative = amountMinor < 0L
        val absMajor = abs(amountMinor) / 100.0
        val sign = if (negative) "-" else ""
        return when {
            absMajor >= 1_000_000.0 -> "$sign$currencySymbol${trimDecimal(absMajor / 1_000_000.0)}M"
            absMajor >= 10_000.0 -> "$sign$currencySymbol${trimDecimal(absMajor / 1_000.0)}k"
            else -> format(amountMinor, currencySymbol)
        }
    }

    fun parseToMinor(input: String): Long? {
        val cleaned = input.trim().replace(",", "")
        if (cleaned.isEmpty()) return null
        val value = cleaned.toDoubleOrNull() ?: return null
        if (value < 0.0 || value > 999_999_999.99) return null
        return kotlin.math.round(value * 100.0).toLong()
    }

    fun formatDate(epochDay: Long): String =
        LocalDate.ofEpochDay(epochDay).format(dateShortFormatter)

    fun formatMonthDay(epochDay: Long): String =
        LocalDate.ofEpochDay(epochDay).format(dateMonthDayFormatter)

    fun formatTimestampDate(millis: Long, zoneId: ZoneId = ZoneId.systemDefault()): String =
        Instant.ofEpochMilli(millis).atZone(zoneId).toLocalDate().format(dateShortFormatter)

    fun formatTimestampTime(millis: Long, zoneId: ZoneId = ZoneId.systemDefault()): String =
        Instant.ofEpochMilli(millis).atZone(zoneId).toLocalTime().format(timeFormatter)

    fun formatMonthYear(yearMonth: YearMonth): String =
        yearMonth.format(monthYearFormatter)

    fun formatRelativeDayHeader(
        epochDay: Long,
        todayEpochDay: Long
    ): String = when (epochDay) {
        todayEpochDay -> "Today"
        todayEpochDay - 1L -> "Yesterday"
        todayEpochDay + 1L -> "Tomorrow"
        else -> formatDate(epochDay)
    }

    fun toLocalDate(millis: Long, zoneId: ZoneId = ZoneId.systemDefault()): LocalDate =
        Instant.ofEpochMilli(millis).atZone(zoneId).toLocalDate()

    fun toEpochMillis(date: LocalDate, hour: Int = 12, minute: Int = 0, zoneId: ZoneId = ZoneId.systemDefault()): Long =
        LocalDateTime.of(date.year, date.monthValue, date.dayOfMonth, hour, minute)
            .atZone(zoneId)
            .toInstant()
            .toEpochMilli()

    /**
     * Converts an epochDay to UTC midnight millis for Material 3 DatePickerState.
     */
    fun epochDayToUtcPickerMillis(epochDay: Long): Long =
        LocalDate.ofEpochDay(epochDay)
            .atStartOfDay(java.time.ZoneOffset.UTC)
            .toInstant()
            .toEpochMilli()

    /**
     * Converts UTC midnight millis from Material 3 DatePickerState back to epochDay.
     */
    fun utcPickerMillisToEpochDay(utcMillis: Long): Long =
        Instant.ofEpochMilli(utcMillis)
            .atZone(java.time.ZoneOffset.UTC)
            .toLocalDate()
            .toEpochDay()

    private fun groupDigits(value: Long): String {
        val s = value.toString()
        if (s.length <= 3) return s
        val sb = StringBuilder()
        var count = 0
        for (i in s.length - 1 downTo 0) {
            if (count > 0 && count % 3 == 0) sb.append(',')
            sb.append(s[i])
            count++
        }
        return sb.reverse().toString()
    }

    private fun trimDecimal(v: Double): String {
        val rounded = kotlin.math.round(v * 10.0) / 10.0
        return if (rounded == rounded.toLong().toDouble()) {
            rounded.toLong().toString()
        } else {
            String.format(Locale.US, "%.1f", rounded)
        }
    }
}
