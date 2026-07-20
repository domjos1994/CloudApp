/*
 * Copyright (c) 2025 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.data.repository

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.Intent.FLAG_ACTIVITY_CLEAR_TASK
import android.content.Intent.FLAG_ACTIVITY_NEW_TASK
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.os.Build
import android.util.Log
import android.widget.Toast
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import dagger.hilt.android.qualifiers.ApplicationContext
import de.domjos.cloudapp2.core.data.R
import javax.inject.Inject

interface NotificationRepository {
    fun updateOrCreateChannel(id: String, name: String, description: String? = null, importance: Int = NotificationManager.IMPORTANCE_HIGH)
    fun deleteChannel(id: String)
    fun createNotification(channelId: String, title: String, header: String?, content: String, max: Int = -1)
    fun addDeepLinkAction(callbackId: Int, title: String, url: String)
    fun updateNotification(id: Int, progress: Int, max: Int, message: String?)
    fun showNotification(id: Int)
    fun stopNotification(id: Int)

    fun hasPerm(): Boolean
}

class DefaultNotificationRepository @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val notificationManager: NotificationManager
) : NotificationRepository {
    private lateinit var builder: NotificationCompat.Builder

    override fun updateOrCreateChannel(
        id: String,
        name: String,
        description: String?,
        importance: Int
    ) {
        try {
            val channel = this.notificationManager.getNotificationChannel(id)
            if(channel != null) {
                this.updateNotificationChannel(id, name, description, importance)
            } else {
                this.createNotificationChannel(id, name, description, importance)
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

    override fun createNotification(channelId: String, title: String, header: String?, content: String, max: Int) {
        try {
            this.builder =
                NotificationCompat.Builder(this.context, channelId)

            this.builder = this.builder
                .setContentTitle(title)
                .setContentText(content)
                .setSmallIcon(R.drawable.ic_notifications)
                .setLargeIcon(
                    BitmapFactory.decodeResource(
                        this.context.resources,
                        R.drawable.ic_notifications
                    )
                )
                .setPriority(NotificationManager.IMPORTANCE_DEFAULT)
                .setAutoCancel(false)
                .setOngoing(true)
            if(header != null) {
                this.builder = this.builder.setContentInfo(header)
            }
            if(max != -1) {
                this.builder = this.builder.setProgress(max, 0, false)
            }
        } catch (ex: Exception) {
            this.createMessage(ex)
        }
    }



    override fun addDeepLinkAction(callbackId: Int, title: String, url: String) {
        try {
            val intent = Intent(Intent.ACTION_VIEW, url.toUri()).apply {
                addFlags(FLAG_ACTIVITY_NEW_TASK or FLAG_ACTIVITY_CLEAR_TASK)
            }

            val pendingIntent = PendingIntent.getActivity(
                this.context,
                callbackId,
                intent,
                PendingIntent.FLAG_IMMUTABLE
            )

            this.builder.addAction(R.drawable.ic_notifications, title, pendingIntent)
        } catch (ex: Exception) {
            this.createMessage(ex)
        }
    }

    override fun updateNotification(id: Int, progress: Int, max: Int, message: String?) {
        try {
            if(this.hasPerm()) {
                if(progress != -1) {
                    this.builder.setProgress(max, progress, false)
                }
                if(message != null) {
                    this.builder.setContentText(message)
                }
                this.notificationManager.notify(id, this.builder.build())
            }
        } catch (ex: Exception) {
            this.createMessage(ex)
        }
    }

    override fun showNotification(id: Int) {
        try {
            if(this.hasPerm()) {
                this.notificationManager.notify(id, this.builder.build())
            }
        } catch (ex: Exception) {
            this.createMessage(ex)
        }
    }

    override fun stopNotification(id: Int) {
        this.notificationManager.cancel(id)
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
        importance: Int = NotificationManager.IMPORTANCE_HIGH) {

        try {
            val channel = NotificationChannel(channelId, name, importance)
            if(description != null) {
                channel.description = description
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
        importance: Int = NotificationManager.IMPORTANCE_HIGH) {

        try {
            val channel = this.notificationManager.getNotificationChannel(channelId)
            channel.name = name
            channel.description = description
            channel.importance = importance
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