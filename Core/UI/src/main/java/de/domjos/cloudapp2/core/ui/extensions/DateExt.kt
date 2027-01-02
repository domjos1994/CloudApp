/*
 * Copyright (c) 2025 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.ui.extensions

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import de.domjos.cloudapp2.core.ui.R
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.GregorianCalendar
import java.util.Locale
import java.util.TimeZone

@Composable
fun Date.frontend(date: Boolean = true): String {
    val context = LocalContext.current
    return frontend(context, date)
}

fun Date.frontend(context: Context, date: Boolean = true): String {
    val format = if(date) {
        context.getString(R.string.sys_format_date)
    } else {
        context.getString(R.string.sys_format)
    }
    val sdf = SimpleDateFormat(format, Locale.getDefault())
    return sdf.format(this)
}

fun Date.isWholeDay(end: Date): Boolean {
    val cStart = Calendar.getInstance().apply { time = this@isWholeDay }
    val cEnd = Calendar.getInstance().apply { time = end }

    if(cStart.get(Calendar.MILLISECOND) == 0 && cEnd.get(Calendar.MILLISECOND) == 0) {
        if(cStart.get(Calendar.MINUTE) == 0 && cEnd.get(Calendar.MINUTE) == 0) {
            if(cStart.get(Calendar.HOUR_OF_DAY) == 0 && cEnd.get(Calendar.HOUR_OF_DAY) == 0) {
                if(cStart.get(Calendar.YEAR) == cEnd.get(Calendar.YEAR) && cStart.get(Calendar.MONTH) == cEnd.get(Calendar.MONTH)) {
                    return cStart.get(Calendar.DAY_OF_MONTH) == cEnd.get(Calendar.DAY_OF_MONTH) - 1
                }
            }
        }
    }

    return false
}

fun Date.isWholeDaySame(end: Date): Boolean {
    val cStart = Calendar.getInstance().apply { time = this@isWholeDaySame }
    val cEnd = Calendar.getInstance().apply { time = end }

    if(cStart.get(Calendar.MILLISECOND) == 0 && cEnd.get(Calendar.MILLISECOND) == 0) {
        if(cStart.get(Calendar.MINUTE) == 0 && cEnd.get(Calendar.MINUTE) == 0) {
            if(cStart.get(Calendar.HOUR_OF_DAY) == 0 && cEnd.get(Calendar.HOUR_OF_DAY) == 0) {
                if(cStart.get(Calendar.YEAR) == cEnd.get(Calendar.YEAR) && cStart.get(Calendar.MONTH) == cEnd.get(Calendar.MONTH)) {
                    return cStart.get(Calendar.DAY_OF_MONTH) == cEnd.get(Calendar.DAY_OF_MONTH)
                }
            }
        }
    }

    return false
}

fun Date.frontendTimespan(context: Context, dt: Date): String {
    val df = SimpleDateFormat(context.getString(R.string.sys_format_date), Locale.getDefault())
    val sdf = SimpleDateFormat(context.getString(R.string.sys_format), Locale.getDefault())
    val tf = SimpleDateFormat("HH:mm", Locale.getDefault())
    val start = Calendar.getInstance().apply { time = this@frontendTimespan }
    val end = Calendar.getInstance().apply { time = dt }

    // xx.yy.zzzz to (xx+1).yy.zzzz or xx.yy.zzzz to xx.yy.zzzz
    if(this@frontendTimespan.isWholeDay(dt) || this@frontendTimespan.isWholeDaySame(dt)) {
        return df.format(this@frontendTimespan)
    }

    if(
        start.get(Calendar.YEAR) == end.get(Calendar.YEAR) &&
        start.get(Calendar.MONTH) == end.get(Calendar.MONTH) &&
        start.get(Calendar.DAY_OF_MONTH) == end.get(Calendar.DAY_OF_MONTH)
    ) {
        return "${df.format(this@frontendTimespan)} ${tf.format(this@frontendTimespan)} - ${tf.format(dt)}"
    }

    return "${sdf.format(this@frontendTimespan)} - ${sdf.format(dt)}"
}

fun Date.toCalendar(): Calendar {
    val c = GregorianCalendar.getInstance(TimeZone.getDefault(), Locale.getDefault())
    c.timeInMillis = this.time
    return c
}

fun Date.stringToTimeSpan(end: Date): String {
    try {
        val format = if(Locale.getDefault() == Locale.GERMANY) {
            "dd.MM.yyyy"
        } else {
            "yyyy-MM-dd"
        }
        val time = " HH:mm:ss"

        val calStart = this.toCalendar()
        val calEnd = end.toCalendar()
        val tsWholeDay = 24L * 60L * 60L * 1000L
        val isWholeDay = (calStart.time.time == calEnd.time.time) || (calEnd.time.time - calStart.time.time == tsWholeDay)

        val startFormat = if(
            calStart.get(Calendar.HOUR_OF_DAY) == 0 &&
            calStart.get(Calendar.MINUTE) == 0 &&
            calStart.get(Calendar.SECOND) == 0) {
            val sdf = SimpleDateFormat(format, Locale.getDefault())
            sdf.format(calStart.time)
        } else {
            val sdf = SimpleDateFormat(format + time, Locale.getDefault())
            sdf.format(calStart.time)
        }
        val endFormat = if(
            calEnd.get(Calendar.HOUR_OF_DAY) == 0 &&
            calEnd.get(Calendar.MINUTE) == 0 &&
            calEnd.get(Calendar.SECOND) == 0) {
            val sdf = SimpleDateFormat(format, Locale.getDefault())
            sdf.format(calEnd.time)
        } else {
            val sdf = SimpleDateFormat(format + time, Locale.getDefault())
            sdf.format(calEnd.time)
        }

        return if(isWholeDay) {
            startFormat
        } else {
            "$startFormat - $endFormat"
        }
    } catch (_: Exception) {return ""}
}