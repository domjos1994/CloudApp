/*
 * Copyright (c) 2025 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.background

import android.Manifest
import android.os.Build
import de.domjos.cloudapp2.core.ui.R
import de.domjos.cloudapp2.core.rest.requests.chat.RoomRequest
import de.domjos.cloudapp2.screens.hasPermission
import kotlinx.coroutines.runBlocking

class ChatService : AbstractService() {
    private var isNotificationAllowed = false

    override fun getTitle(): String {
        return applicationContext.getString(R.string.services_chat_title)
    }

    override fun getId(): Int {
        return 5001
    }

    override fun before() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            this.isNotificationAllowed = hasPermission(
                Manifest.permission.POST_NOTIFICATIONS,
                context = applicationContext
            )
        } else {
            this.isNotificationAllowed = true
        }
    }

    override fun after() {
        this.before()
    }

    override fun doWork() {
        if(this.isNotificationAllowed) {
            super.notificationRepository.updateOrCreateChannel(channelId, this.getTitle())
            val authDao = this.db?.authenticationDao()

            runBlocking {
                val authentication = authDao?.getSelectedItem()
                val roomRequest = RoomRequest(authentication)
                roomRequest.getRooms().collect { rooms ->
                    rooms.forEach { room ->
                        super.notificationRepository.stopNotification(room.id.toInt())
                        if(room.unreadMessages != 0) {
                            val notify = R.string.services_chat_notification_header
                            val key = applicationContext.getString(notify)
                            val descr = String.format(key, room.name)

                            super.notificationRepository.createNotification(
                                channelId,
                                room.name ?: "",
                                room.description,
                                descr
                            )
                            super.notificationRepository.addDeepLinkAction(
                                getId(),
                                super.getString(R.string.services_chat_notification_open),
                                "cloudapp://dojodev.de/chat/1/${room.token}"
                            )
                            super.notificationRepository.showNotification(room.id.toInt())
                        }
                    }
                }
            }
        }
    }
}