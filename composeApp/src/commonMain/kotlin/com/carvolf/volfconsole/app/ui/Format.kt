package com.carvolf.volfconsole.app.ui

import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

/* Dates and numbers as the web shows them (src/lib/format.ts): "2 Jan 2027, 3:30 pm", "45,210 km". India time. */

private val IST = TimeZone.of("Asia/Kolkata")
private val MONTHS = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")

fun formatDateTime(iso: String?): String? {
    val instant = iso?.let { runCatching { Instant.parse(it) }.getOrNull() } ?: return null
    val t = instant.toLocalDateTime(IST)
    val hour = t.hour % 12
    val minute = t.minute.toString().padStart(2, '0')
    return "${t.day} ${MONTHS[t.month.ordinal]} ${t.year}, ${if (hour == 0) 12 else hour}:$minute ${if (t.hour < 12) "am" else "pm"}"
}

/** Indian grouping: 1,23,456. */
fun formatNumber(value: Int): String {
    val digits = value.toString()
    if (digits.length <= 3) return digits
    val head = digits.dropLast(3)
    val grouped = head.reversed().chunked(2).joinToString(",").reversed()
    return "$grouped,${digits.takeLast(3)}"
}

/** "1.000" → "1", "2.500" → "2.5": quantities arrive as numeric strings. */
fun formatQuantity(value: String): String = if ('.' in value) value.trimEnd('0').trimEnd('.') else value

/** "2 Jan 2027", India time. */
fun formatDate(iso: String?): String? {
    val instant = iso?.let { runCatching { Instant.parse(it) }.getOrNull() } ?: return null
    val t = instant.toLocalDateTime(IST)
    return "${t.day} ${MONTHS[t.month.ordinal]} ${t.year}"
}

/** "₹2,490" or "₹2,490.50" from paise, Indian grouping. */
fun formatRupees(paise: Long): String {
    val rupees = paise / 100
    val rest = (paise % 100).toInt()
    val whole = formatNumber(rupees.toInt())
    return if (rest == 0) "₹$whole" else "₹$whole.${rest.toString().padStart(2, '0')}"
}
