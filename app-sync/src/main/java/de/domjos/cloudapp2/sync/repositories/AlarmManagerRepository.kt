/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.sync.repositories

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import de.domjos.cloudapp2.core.db.dao.AuthenticationDAO
import de.domjos.cloudapp2.core.db.dao.CalendarEventDAO
import de.domjos.cloudapp2.core.db.dao.ToDoItemDAO
import de.domjos.cloudapp2.sync.model.Alarm
import de.domjos.cloudapp2.sync.receiver.AlarmNotificationReceiver
import kotlinx.serialization.json.Json
import java.util.UUID
import javax.inject.Inject

class AlarmManagerRepository @Inject constructor(
    private val context: Context,
    private val authenticationDAO: AuthenticationDAO,
    private val calendarEventDAO: CalendarEventDAO,
    private val toDoItemDAO: ToDoItemDAO
) {
    private val alarms = mutableListOf<AlarmItem>()
    private val json = Json { ignoreUnknownKeys = true }
    private val alarmManager = this.context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    fun init() {
        val account = this.authenticationDAO.getSelectedItem()
        if(account != null) {
            try {
                val items = this.calendarEventDAO.getAll(account.id)
                this.alarms.addAll(
                    items.mapNotNull {
                        if(it.alarms.isNotEmpty()) {
                            AlarmItem(it.id, "events", it.from.time, this.json.decodeFromString<List<Alarm>>(it.alarms))
                        } else { null }
                    }
                )
            } catch (_: Exception) {}
            try {
                val items = this.toDoItemDAO.getAll(account.id)
                this.alarms.addAll(
                    items.mapNotNull {
                        if(it.alarms.isNotEmpty()) {
                            AlarmItem(it.id, "tasks", it.start?.time ?: 0L, this.json.decodeFromString<List<Alarm>>(it.alarms))
                        } else { null }
                    }
                )
            } catch (_: Exception) {}

        }
    }

    fun reload() {
        this.alarms.forEach { alarmItem ->
            alarmItem.alarms.forEach { alarm ->

                val ts = alarmItem.ts
                val triggerAtMillis = if(ts == 0L) {
                    alarm.timestamp ?: 0L
                } else {
                    if(alarm.timestamp != 0L) {
                        alarm.timestamp ?: 0L
                    } else {
                        ts + (alarm.duration?.inWholeMilliseconds ?: 0L)
                    }
                }

                val uuid = UUID.randomUUID().mostSignificantBits
                val intent = Intent(this.context, AlarmNotificationReceiver::class.java).apply {
                    putExtra("EXTRA_ID", uuid.toInt())
                    putExtra("EXTRA_UID", alarmItem.id)
                    putExtra("EXTRA_TYPE", alarmItem.type)
                    putExtra("EXTRA_TEXT", json.encodeToString(alarm))
                }
                val pendingIntent = PendingIntent.getBroadcast(
                    this.context,
                    uuid.toInt(),
                    intent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )

                this.alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            }
        }
    }
}



data class AlarmItem(val id: Long, val type: String, val ts: Long, val alarms: List<Alarm>)