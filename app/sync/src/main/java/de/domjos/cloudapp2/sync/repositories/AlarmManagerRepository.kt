/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.sync.repositories

import android.app.AlarmManager
import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import java.util.Calendar
import androidx.datastore.preferences.core.stringPreferencesKey
import de.domjos.cloudapp2.core.data.Settings
import de.domjos.cloudapp2.core.data.repository.CalendarRepository
import de.domjos.cloudapp2.core.data.repository.NotificationRepository
import de.domjos.cloudapp2.core.db.dao.AuthenticationDAO
import de.domjos.cloudapp2.core.db.dao.ToDoItemDAO
import de.domjos.cloudapp2.sync.R
import de.domjos.cloudapp2.sync.model.Alarm
import de.domjos.cloudapp2.sync.model.AlarmType
import kotlinx.coroutines.DelicateCoroutinesApi
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import javax.inject.Inject
import kotlin.time.Duration.Companion.milliseconds

class AlarmManagerRepository @Inject constructor(
    private val context: Context,
    private val authenticationDAO: AuthenticationDAO,
    private val calendarRepository: CalendarRepository,
    private val toDoItemDAO: ToDoItemDAO,
    private val settings: Settings,
    private val notificationRepository: NotificationRepository
) {
    private val alarms = mutableListOf<AlarmItem>()
    private val json = Json { ignoreUnknownKeys = true }
    private val alarmManager = this.context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    suspend fun init() {
        val account = this.authenticationDAO.getSelectedItem()
        if(account != null) {
            try {
                val startOfTheLastYear = Calendar.getInstance()
                startOfTheLastYear.set(Calendar.YEAR, startOfTheLastYear.get(Calendar.YEAR) - 1)
                startOfTheLastYear.set(Calendar.MONTH, 0)
                startOfTheLastYear.set(Calendar.DAY_OF_MONTH, 1)
                startOfTheLastYear.set(Calendar.HOUR, 0)
                startOfTheLastYear.set(Calendar.MINUTE, 0)
                startOfTheLastYear.set(Calendar.SECOND, 0)

                val endOfTheNextYear = Calendar.getInstance()
                endOfTheNextYear.set(Calendar.YEAR, endOfTheNextYear.get(Calendar.YEAR) + 1)
                endOfTheNextYear.set(Calendar.MONTH, 11)
                endOfTheNextYear.set(Calendar.DAY_OF_MONTH, 31)
                endOfTheNextYear.set(Calendar.HOUR, 23)
                endOfTheNextYear.set(Calendar.MINUTE, 59)
                endOfTheNextYear.set(Calendar.SECOND, 59)

                this.calendarRepository.changeAccount(account)
                val items = this.calendarRepository.getGroups()
                    .flatMap { g ->
                        this.calendarRepository.getRepeatedItems(
                            g.id.toInt(),
                            startOfTheLastYear.timeInMillis,
                            endOfTheNextYear.timeInMillis
                        )
                    }
                this.alarms.addAll(
                    items.mapNotNull {
                        if(it.alarms.isNotEmpty()) {
                            AlarmItem(it.id, "events", it.title, it.from.time, this.json.decodeFromString<List<Alarm>>(it.alarms))
                        } else { null }
                    }
                )
            } catch (_: Exception) {}
            try {
                val items = this.toDoItemDAO.getAll(account.id)
                this.alarms.addAll(
                    items.mapNotNull {
                        if(it.alarms.isNotEmpty()) {
                            AlarmItem(it.id, "tasks", it.summary, it.start?.time ?: 0L, this.json.decodeFromString<List<Alarm>>(it.alarms))
                        } else { null }
                    }
                )
            } catch (_: Exception) {}

        }
    }

    suspend fun reload() {
        this.cancelAllAlarms()
        this.settings.setSetting(stringPreferencesKey("alarms"), json.encodeToString(this.alarms))

        val mp = mutableMapOf<Long, MutableMap<Alarm, AlarmItem>>()
        this.alarms.forEach { alarmItem ->
            alarmItem.alarms.forEach { alarm ->
                val triggerAtMillis = calculateTs(alarmItem, alarm)
                if(mp.containsKey(triggerAtMillis)) {
                    mp[triggerAtMillis]?.set(alarm, alarmItem)
                } else {
                    mp[triggerAtMillis] = mutableMapOf(alarm to alarmItem)
                }
            }
        }

        var index = 1
        mp.toSortedMap().forEach { (millis, alarms) ->
            alarms.forEach { (alarm, item) ->
                val now = System.currentTimeMillis()
                if(now < millis)  {

                    if (index <= 500) {
                        this.addAlarm(millis, item, alarm)
                    }
                    index++
                }
            }
        }

    }

    private fun addAlarm(triggerAtMillis: Long, alarmItem: AlarmItem, alarm: Alarm) {
        this.alarmManager.set(
            AlarmManager.RTC_WAKEUP,
            triggerAtMillis,
            "caldav_alarms",
            Listener(this.notificationRepository, this.context, alarmItem, alarm),
            null
        )
    }

    private suspend fun cancelAllAlarms() {
        try {
            val data = this.settings.getSetting(stringPreferencesKey("alarms"), "")
            val alarms = if(data.isNotBlank()) {
                try {
                    json.decodeFromString<List<AlarmItem>>(data)
                } catch (_: Exception) {listOf()}
            } else { listOf() }

            alarms.forEach { alarmItem ->
                alarmItem.alarms.forEach { alarm ->
                    this.alarmManager.cancel(Listener(this.notificationRepository, this.context, alarmItem, alarm))
                }
            }
        } catch (_: Exception) {}
    }

    private class Listener(
        private val notificationRepository: NotificationRepository,
        private val context: Context,
        private val alarmItem: AlarmItem,
        private val alarm: Alarm
    ) : AlarmManager.OnAlarmListener {
        private val alarmId = "alarm-channel"

        @OptIn(DelicateCoroutinesApi::class)
        override fun onAlarm() {
            try {
                if(this.alarm.type == AlarmType.DISPLAY) {

                    val triggerAtMillis = calculateTs(alarmItem, alarm)

                    val path = if (alarmItem.type == "events")
                        "cloudapp://dojodev.de/calendar/${alarmItem.id}"
                    else
                        "cloudapp://dojodev.de/tasks/${alarmItem.id}"

                    this.notificationRepository.updateOrCreateChannel(
                        id = this.alarmId,
                        name = this.context.getString(R.string.alarm_channel),
                        description = this.context.getString(R.string.alarm_channel_descriptiption)
                    )

                    val notificationId = (alarmItem.id + triggerAtMillis).toInt()

                    this.notificationRepository.createNotification(
                        id = notificationId,
                        channelId = this.alarmId,
                        title = this.alarmItem.name,
                        header = null,
                        content = this.alarm.description,
                    )

                    this.notificationRepository.addDeepLinkAction(
                        id = notificationId,
                        callbackId = notificationId,
                        title = this.context.getString(R.string.alarm_to_item),
                        url = path
                    )
                    this.notificationRepository.showNotification(notificationId)
                } else if(alarm.type == AlarmType.AUDIO) {
                    val alarmUri: Uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                        ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                        ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
                        ?: return

                    val player = MediaPlayer().apply {
                        setAudioAttributes(
                            AudioAttributes.Builder()
                                .setUsage(AudioAttributes.USAGE_ALARM)
                                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                                .build()
                        )
                        try {
                            setDataSource(context, alarmUri)
                            isLooping = true
                            prepare()
                            start()
                        } catch (_: Exception) {
                            release()
                            return
                        }
                    }

                    GlobalScope.launch {
                        delay(5_000L.milliseconds)
                        try {
                            if (player.isPlaying) player.stop()
                        } catch (_: IllegalStateException) {
                        } finally {
                            player.release()
                        }
                    }
                }
            } catch (_: Exception) {}
        }
    }
}

@Serializable
data class AlarmItem(
    val id: Long, val type: String, val name: String,
    val ts: Long, val alarms: List<Alarm>
)

private fun calculateTs(alarmItem: AlarmItem, alarm: Alarm): Long {
    val ts = alarmItem.ts
    return if(ts == 0L) {
        alarm.timestamp ?: 0L
    } else {
        if(alarm.timestamp != 0L) {
            alarm.timestamp ?: 0L
        } else {
            ts + (alarm.duration?.inWholeMilliseconds ?: 0L)
        }
    }
}