/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.ui.extensions

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import de.domjos.cloudapp2.core.ui.R
import kotlin.time.Duration


@Composable
fun Duration.toHumanAlarmText(): String {
    if (this == Duration.ZERO) return stringResource(R.string.alarm_at_beginning)

    val isBefore = isNegative()
    val absDuration = absoluteValue

    val resDay = stringResource(R.string.alarm_day)
    val resDays = stringResource(R.string.alarm_days)
    val resHour = stringResource(R.string.alarm_hour)
    val resHours = stringResource(R.string.alarm_hours)
    val resMinute = stringResource(R.string.alarm_minute)
    val resMinutes = stringResource(R.string.alarm_minutes)
    val resSecond = stringResource(R.string.alarm_second)
    val resSeconds = stringResource(R.string.alarm_seconds)
    val resAnd = stringResource(R.string.alarm_and)
    val resBefore = stringResource(R.string.alarm_before)
    val resAfter = stringResource(R.string.alarm_after)

    return absDuration.toComponents { days, hours, minutes, seconds, _ ->
        val parts = buildList {
            if (days > 0) add("$days ${if (days == 1L) resDay else resDays}")
            if (hours > 0) add("$hours ${if (hours == 1) resHour else resHours}")
            if (minutes > 0) add("$minutes ${if (minutes == 1) resMinute else resMinutes}")
            if (days == 0L && hours == 0 && minutes == 0 && seconds > 0) {
                add("$seconds ${if (seconds == 1) resSecond else resSeconds}")
            }
        }

        val text = if (parts.isEmpty()) "0 $resSeconds" else parts.joinToString(" $resAnd ")
        if (isBefore) "$text $resBefore" else "$text $resAfter"
    }
}