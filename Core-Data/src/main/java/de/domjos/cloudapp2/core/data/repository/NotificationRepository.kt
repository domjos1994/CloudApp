/*
 * Copyright (c) 2025 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.data.repository

import android.Manifest
import android.app.Activity
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.Intent.FLAG_ACTIVITY_CLEAR_TASK
import android.content.Intent.FLAG_ACTIVITY_NEW_TASK
import android.content.Intent.FLAG_ACTIVITY_SINGLE_TOP
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Build
import android.util.Log
import android.widget.Toast
import androidx.core.app.NotificationCompat
import androidx.core.app.Person
import androidx.core.app.RemoteInput
import androidx.core.content.ContextCompat
import androidx.core.content.LocusIdCompat
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import androidx.core.net.toUri
import dagger.hilt.android.AndroidEntryPoint
import dagger.hilt.android.qualifiers.ApplicationContext
import de.domjos.cloudapp2.core.data.R
import kotlinx.coroutines.DelicateCoroutinesApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import kotlin.reflect.KClass

interface NotificationRepository {
    fun updateOrCreateChannel(id: String, name: String, description: String? = null, bubbles: Boolean = false, importance: Int = NotificationManager.IMPORTANCE_HIGH)
    fun deleteChannel(id: String)
    fun createNotification(id: Int, channelId: String, title: String, header: String?, content: String, max: Int = -1)
    fun createBubbleNotification(id: Int, channelId: String, chatId: String, senderName: String, senderIcon: Bitmap? = null, messageText: String, resultActivity: KClass<Activity>)
    fun addDeepLinkAction(id: Int, callbackId: Int, title: String, url: String)
    fun addReplyAction(id: Int, callbackId: Int, title: String, remoteKey: String)
    fun updateNotification(id: Int, progress: Int, max: Int, message: String?)
    fun showNotification(id: Int)
    fun stopNotification(id: Int)
    fun getNotification(id: Int): Notification?

    fun createConversationShortcut(personId: String, personName: String, icon: Bitmap? = null, resultActivity: KClass<Activity>): ShortcutInfoCompat

    fun hasPerm(): Boolean
}

class DefaultNotificationRepository @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val notificationManager: NotificationManager
) : NotificationRepository {

    // Verhindert das Überschreiben des Builders, wenn mehrere Services gleichzeitig laufen
    private val builders = ConcurrentHashMap<Int, NotificationCompat.Builder>()

    override fun updateOrCreateChannel(
        id: String,
        name: String,
        description: String?,
        bubbles: Boolean,
        importance: Int
    ) {
        try {
            val channel = this.notificationManager.getNotificationChannel(id)
            if (channel != null) {
                this.updateNotificationChannel(id, name, description, bubbles = bubbles, importance = importance)
            } else {
                this.createNotificationChannel(id, name, description, bubbles = bubbles, importance = importance)
            }
        } catch (ex: Exception) {
            this.createMessage(ex)
        }
    }

    override fun deleteChannel(id: String) {
        try {
            this.notificationManager.deleteNotificationChannel(id)
        } catch (ex: Exception) {
            this.createMessage(ex)
        }
    }

    override fun createNotification(id: Int, channelId: String, title: String, header: String?, content: String, max: Int) {
        try {
            val builder = NotificationCompat.Builder(this.context, channelId)
                .setContentTitle(title)
                .setContentText(content)
                .setSmallIcon(R.drawable.ic_notifications)
                .setLargeIcon(
                    BitmapFactory.decodeResource(
                        this.context.resources,
                        R.drawable.ic_notifications
                    )
                )
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setAutoCancel(false)
                .setOngoing(true)

            if (header != null) {
                builder.setContentInfo(header)
            }
            if (max != -1) {
                builder.setProgress(max, 0, false)
            }

            this.builders[id] = builder
        } catch (ex: Exception) {
            this.createMessage(ex)
        }
    }

    override fun createBubbleNotification(
        id: Int,
        channelId: String,
        chatId: String,
        senderName: String,
        senderIcon: Bitmap?,
        messageText: String,
        resultActivity: KClass<Activity>
    ) {
        val shortcut = createConversationShortcut(chatId, senderName, senderIcon, resultActivity)

        val targetIntent = Intent(context, resultActivity.java)
        targetIntent.putExtra("id", chatId)
        val bubbleIntent = PendingIntent.getActivity(
            context, 0, targetIntent,
            PendingIntent.FLAG_MUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        // 3. BubbleMetadata konfigurieren
        val bubbleData = NotificationCompat.BubbleMetadata.Builder(
            bubbleIntent,
            IconCompat.createWithResource(context, de.domjos.cloudapp2.core.ui.R.drawable.baseline_person_24)
        ).setDesiredHeight(600).setAutoExpandBubble(true).setSuppressNotification(true)
            .build()

        val user = Person.Builder().setName(senderName).setKey(chatId).build()
        val messagingStyle = NotificationCompat.MessagingStyle(user)
            .addMessage(messageText, System.currentTimeMillis(), user)

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_notifications)
            .setStyle(messagingStyle)
            .setBubbleMetadata(bubbleData)
            .setShortcutInfo(shortcut)
            .setShortcutId(chatId)
            .setLocusId(LocusIdCompat(chatId))
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setPriority(NotificationCompat.PRIORITY_HIGH)

        this.builders[id] = builder
    }

    override fun addDeepLinkAction(id: Int, callbackId: Int, title: String, url: String) {
        try {
            val builder = this.builders[id] ?: return
            val intent = Intent(Intent.ACTION_VIEW, url.toUri()).apply {
                addFlags(FLAG_ACTIVITY_NEW_TASK or FLAG_ACTIVITY_CLEAR_TASK)
            }

            val pendingIntent = PendingIntent.getActivity(
                this.context,
                callbackId,
                intent,
                PendingIntent.FLAG_IMMUTABLE
            )

            builder.addAction(R.drawable.ic_notifications, title, pendingIntent)
        } catch (ex: Exception) {
            this.createMessage(ex)
        }
    }

    override fun addReplyAction(
        id: Int,
        callbackId: Int,
        title: String,
        remoteKey: String
    ) {
        try {
            val builder = this.builders[id] ?: return

            val remoteInput = RemoteInput.Builder(ReplyReceiver.KEY_TEXT_REPLY)
                .setLabel(title)
                .build()
            val intent = Intent(this.context, ReplyReceiver::class.java)
            intent.putExtra("token", remoteKey)
            intent.putExtra("id", id)
            val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                PendingIntent.FLAG_MUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            } else {
                PendingIntent.FLAG_UPDATE_CURRENT
            }
            val replyPendingIntent = PendingIntent.getBroadcast(
                context, 0, intent, flags
            )
            val replyAction = NotificationCompat.Action.Builder(
                R.drawable.ic_notifications,
                context.getString(de.domjos.cloudapp2.core.ui.R.string.chats_send),
                replyPendingIntent
            ).addRemoteInput(remoteInput).build()

            builder.addAction(replyAction)
        } catch (ex: Exception) {
            this.createMessage(ex)
        }
    }

    override fun updateNotification(id: Int, progress: Int, max: Int, message: String?) {
        try {
            if (this.hasPerm()) {
                val builder = this.builders[id] ?: return
                if (progress != -1) {
                    builder.setProgress(max, progress, false)
                }
                if (message != null) {
                    builder.setContentText(message)
                }
                this.notificationManager.notify(id, builder.build())
            }
        } catch (ex: Exception) {
            this.createMessage(ex)
        }
    }

    override fun showNotification(id: Int) {
        try {
            if (this.hasPerm()) {
                val notification = getNotification(id)
                if (notification != null) {
                    this.notificationManager.notify(id, notification)
                }
            }
        } catch (ex: Exception) {
            this.createMessage(ex)
        }
    }

    override fun stopNotification(id: Int) {
        this.builders.remove(id)
        this.notificationManager.cancel(id)
    }

    override fun getNotification(id: Int): Notification? {
        return this.builders[id]?.build()
    }

    override fun createConversationShortcut(personId: String, personName: String, icon: Bitmap?, resultActivity: KClass<Activity>): ShortcutInfoCompat {
        val person = Person.Builder()
            .setName(personName)
            .setKey(personId)
            .build()

        val shortcut = ShortcutInfoCompat.Builder(context, personId)
            .setLocusId(LocusIdCompat(personId))
            .setShortLabel(personName)
            .setLongLived(true)
            .setPerson(person)
            .setIntent(Intent(context, resultActivity.java).apply {
                action = Intent.ACTION_VIEW
                putExtra("id", personId)
                addFlags(FLAG_ACTIVITY_NEW_TASK or FLAG_ACTIVITY_SINGLE_TOP)
            })
        if(icon != null) {
            shortcut.setIcon(IconCompat.createWithAdaptiveBitmap(icon))
        } else {
            shortcut.setIcon(
                IconCompat.createWithResource(
                    context,
                    de.domjos.cloudapp2.core.ui.R.drawable.baseline_person_24
                )
            )
        }

        ShortcutManagerCompat.pushDynamicShortcut(context, shortcut.build())
        return shortcut.build()
    }

    override fun hasPerm(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val text = Manifest.permission.POST_NOTIFICATIONS
            ContextCompat.checkSelfPermission(context, text) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    private fun createNotificationChannel(
        channelId: String,
        name: String,
        description: String? = null,
        importance: Int = NotificationManager.IMPORTANCE_HIGH,
        bubbles: Boolean = false
    ) {
        try {
            val channel = NotificationChannel(channelId, name, importance)
            if (description != null) {
                channel.description = description
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                channel.setAllowBubbles(bubbles)
            }
            this.notificationManager.createNotificationChannel(channel)
        } catch (ex: Exception) {
            this.createMessage(ex)
        }
    }

    private fun updateNotificationChannel(
        channelId: String,
        name: String,
        description: String? = null,
        importance: Int = NotificationManager.IMPORTANCE_HIGH,
        bubbles: Boolean = false
    ) {
        try {
            val channel = this.notificationManager.getNotificationChannel(channelId)
            channel.name = name
            channel.description = description
            channel.importance = importance
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                channel.setAllowBubbles(bubbles)
            }
            this.notificationManager.createNotificationChannel(channel)
        } catch (ex: Exception) {
            this.createMessage(ex)
        }
    }

    private fun createMessage(ex: Exception) {
        Toast.makeText(this.context, ex.message, Toast.LENGTH_LONG).show()
        Log.e("NotificationRepository", ex.message, ex)
    }
}

@AndroidEntryPoint
class ReplyReceiver : BroadcastReceiver() {

    @Inject
    lateinit var chatRepository: ChatRepository
    @Inject
    lateinit var notificationRepository: NotificationRepository

    @OptIn(DelicateCoroutinesApi::class)
    override fun onReceive(context: Context, intent: Intent) {
        val remoteInput = RemoteInput.getResultsFromIntent(intent)
        val replyText = remoteInput?.getCharSequence(KEY_TEXT_REPLY)?.toString()
        val token = intent.getStringExtra("token")
        val id = intent.getIntExtra("id", -1)



        if (!replyText.isNullOrEmpty() && token?.isNotBlank() == true) {
            GlobalScope.launch(Dispatchers.IO) {
                chatRepository.token = token
                chatRepository.postChat(replyText)
            }
        }
        notificationRepository.stopNotification(id)
    }

    companion object {
        const val KEY_TEXT_REPLY = "message"
    }
}