/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.ui.extensions

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Calendar
import java.util.Date
import java.util.GregorianCalendar
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit

fun Long.bytesToHumanReadableSize(): String {
    val bytes = this.toDouble()
    return when {
        bytes >= 1 shl 30 -> "%.1f GB".format(bytes / (1 shl 30))
        bytes >= 1 shl 20 -> "%.1f MB".format(bytes / (1 shl 20))
        bytes >= 1 shl 10 -> "%.0f kB".format(bytes / (1 shl 10))
        else -> "$bytes bytes"
    }
}

fun Long.formatTimeByNano(): String {
    val totalSeconds = this / 1_000_000_000.0
    val seconds = totalSeconds % 60.0
    val minutes = TimeUnit.NANOSECONDS.toMinutes(this)

    val formatter = DecimalFormat("00.0", DecimalFormatSymbols.getInstance(Locale.getDefault()))
    val formattedSeconds = formatter.format(seconds)

    return String.format(Locale.getDefault(), "%02d:%s", minutes, formattedSeconds)
}

fun Long.toCalendar(): Calendar {
    val c = GregorianCalendar.getInstance(TimeZone.getDefault(), Locale.getDefault())
    c.timeInMillis = this
    return c
}