/*
 * Copyright (c) 2025 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.ui.extensions

import java.util.Calendar

fun Calendar.printTime(): String {
    val hour = this.get(Calendar.HOUR_OF_DAY)
    val minutes = this.get(Calendar.MINUTE)

    val strHour = if("$hour".count() == 1) "0$hour" else "$hour"
    val strMinutes = if("$minutes".count() == 1) "0$minutes" else "$minutes"

    return "$strHour:$strMinutes"
}