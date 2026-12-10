/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.sync.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import dagger.hilt.android.AndroidEntryPoint
import de.domjos.cloudapp2.core.data.repository.NotificationRepository
import de.domjos.cloudapp2.sync.model.Alarm
import kotlinx.serialization.json.Json
import javax.inject.Inject

@AndroidEntryPoint
class AlarmNotificationReceiver : BroadcastReceiver() {

    @Inject
    lateinit var notificationRepository: NotificationRepository

    private val json = Json {ignoreUnknownKeys = true}

    override fun onReceive(p0: Context?, p1: Intent?) {
        if(p0 == null || p1 == null) return

        val id = p1.getLongExtra("EXTRA_UID", 0L)
        val type = p1.getStringExtra("EXTRA_TYPE") ?: ""
        val alarm = p1.getStringExtra("EXTRA_TEXT") ?: ""
        val uid = p1.getIntExtra("EXTRA_ID", 0)

        if(alarm.isEmpty()) {
            return
        }

        val obj = this.json.decodeFromString<Alarm>(alarm)

        val path = if(type == "events") "cloudapp://dojodev.de/calendar/$id" else "cloudapp://dojodev.de/todos/$id"

        if(this.notificationRepository.hasPerm()) {
            this.notificationRepository.updateOrCreateChannel("alarm", "alarm", "Alarms of CalDav!")
            this.notificationRepository.createNotification(
                id = uid,
                channelId = "alarm",
                title = obj.description,
                header = null,
                content = obj.description
            )
            this.notificationRepository.addDeepLinkAction(uid, id.toInt(), obj.description, path)
            this.notificationRepository.showNotification(uid)
        }
    }
}