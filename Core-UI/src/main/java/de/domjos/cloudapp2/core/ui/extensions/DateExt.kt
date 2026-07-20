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
import java.util.Date
import java.util.Locale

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