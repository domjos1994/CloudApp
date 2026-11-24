/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.sync.work

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.content.ContextCompat
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import de.domjos.cloudapp2.sync.R
import de.domjos.cloudapp2.core.data.Settings
import de.domjos.cloudapp2.core.data.repository.NotificationRepository
import de.domjos.cloudapp2.core.data.repository.RoomRepository
import de.domjos.cloudapp2.sync.activities.ConversationActivity
import de.domjos.cloudapp2.sync.annotations.ChatSemaphore
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlin.reflect.KClass

@HiltWorker
class ChatWorker @AssistedInject constructor(
    @Assisted
    private val context: Context,
    @Assisted
    workerParameters: WorkerParameters,
    private val roomRepository: RoomRepository,
    private val notificationRepository: NotificationRepository,
    private val settings: Settings,
    @ChatSemaphore
    private val semaphore: Semaphore
) : CoroutineWorker(context, workerParameters) {
    private val lastIds = mutableListOf<Int>()

    override suspend fun doWork(): Result {
        var result = Result.success()
        this.settings.setSetting(longPreferencesKey("ts4400"), System.currentTimeMillis())

        val notifications =
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

        if(!notifications) {
            return result
        }

        semaphore.withPermit {
            try {
                lastIds.forEach { this.notificationRepository.stopNotification(it) }
                lastIds.clear()

                val messages = (roomRepository.reload().firstOrNull() ?: listOf())
                    .filter { it.unreadMessages != 0 }.associateWith { it.lastMessage }

                if(messages.isNotEmpty()) {
                    this.notificationRepository.updateOrCreateChannel(
                        "4400",
                        context.getString(R.string.chat_channel)
                    )

                    var messagesIndex = 1f
                    messages.forEach { pair ->
                        val room = pair.key
                        val message = pair.value
                        lastIds.add(message.id)
                        progress(messagesIndex, messages.size.toFloat(), room.name ?: room.displayName ?: "")

                        @Suppress("UNCHECKED_CAST")
                        this.notificationRepository.createBubbleNotification(
                            id = room.id.toInt(),
                            channelId = "4400",
                            chatId = room.token,
                            senderName = room.name ?: room.displayName ?: "",
                            senderIcon = room.icon,
                            messageText = message.message,
                            resultActivity = ConversationActivity::class as KClass<Activity>
                        )
                        if(room.readOnly != 1) {
                            this.notificationRepository.addReplyAction(
                                id = room.id.toInt(),
                                callbackId = 4400,
                                title = room.name ?: room.displayName ?: "",
                                remoteKey = room.token
                            )
                        }
                        this.notificationRepository.addDeepLinkAction(
                            id = room.id.toInt(),
                            callbackId = 4400,
                            title = context.getString(R.string.chat_to_chat),
                            url = "cloudapp://dojodev.de/chat/${room.token}"
                        )
                        this.notificationRepository.showNotification(room.id.toInt())

                        messagesIndex++
                    }
                }
            } catch (ex: Exception) {
                progress(message = ex.message)
                result = Result.failure()
            }
        }

        return result
    }

    suspend fun progress(current: Float = -1.0f, max: Float = -1.0f, message: String? = null) {
        val msg = message ?: ""
        var progress = 0.0f
        try {
            if(current != -1.0f && max != -1.0f) {
                progress = (if(max==0.0f) 1.0f else max)
            }
            this.setProgress(workDataOf(msg to progress.toInt()))
            Log.d(NAME, msg)
        } catch (_: Exception) {}
    }

    companion object {
        const val NAME = "de.domjos.cloudapp2.sync.4400"
    }

}