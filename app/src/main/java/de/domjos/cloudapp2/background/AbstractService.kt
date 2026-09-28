/*
 * Copyright (c) 2025 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.background

import android.Manifest
import android.app.Activity
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Binder
import android.os.Build
import android.os.Bundle
import android.os.IBinder
import android.os.ResultReceiver
import androidx.core.content.ContextCompat
import androidx.room.Room
import dagger.hilt.android.AndroidEntryPoint
import de.domjos.cloudapp2.components.AppForegroundState
import de.domjos.cloudapp2.core.ui.R
import de.domjos.cloudapp2.core.data.repository.NotificationRepository
import de.domjos.cloudapp2.core.db.DB
import de.domjos.cloudapp2.core.db.dao.LogDAO
import de.domjos.cloudapp2.core.db.model.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.Date
import javax.inject.Inject

@AndroidEntryPoint
abstract class AbstractService : Service() {
    private var intent: Intent? = null
    private val binder = LocalBinder()
    protected var db: DB? = null
    private var logDao: LogDAO? = null

    protected var load = ""
    protected var insert = ""
    protected var update = ""
    protected var delete = ""
    protected var finish = ""

    @Inject
    lateinit var notificationRepository: NotificationRepository

    companion object {
        const val START_TASK = "start_task"
        const val INTERNAL_SERVICE = "internal_service"
    }

    protected val channelId = "cloud_app_bg_service_channel"

    private val _cancelRequest = MutableStateFlow(false)
    val cancelRequest = _cancelRequest.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy = _isBusy.asStateFlow()

    private val _progress = MutableStateFlow(0.0f)
    val progress = _progress.asStateFlow()

    private val _message = MutableStateFlow("")
    val message = _message.asStateFlow()

    private val _started = MutableStateFlow<Date?>(null)
    val started = _started.asStateFlow()

    private val _ended = MutableStateFlow<Date?>(null)
    val ended = _ended.asStateFlow()

    inner class LocalBinder : Binder() {
        fun getService(): AbstractService = this@AbstractService
    }

    override fun onBind(p0: Intent?): IBinder? {
        return this.binder
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        this.intent = intent
        if(intent?.getBooleanExtra(START_TASK, false) == true) {
            this.startTask()
        }
        return super.onStartCommand(intent, flags, startId)
    }

    override fun onDestroy() {
        super.onDestroy()
        this.stopTask()
    }

    fun startTask() {
        if(_isBusy.value) return

        _cancelRequest.value = false
        _isBusy.value = true
        _started.value = Date()
        _ended.value = null

        // init global data
        load = this.getString(R.string.services_load)
        insert = this.getString(R.string.services_insert)
        update = this.getString(R.string.services_update)
        delete = this.getString(R.string.services_delete)
        finish = this.getString(R.string.services_finish)
        this.db =
            Room
                .databaseBuilder(this, DB::class.java, "CloudApp")
                .allowMainThreadQueries()
                .build()
        this.logDao = this.db?.logDao()

        this.notificationRepository.updateOrCreateChannel(
            channelId,
            this.getString(R.string.services_channel_title),
            this.getString(R.string.services_channel_description),
            NotificationManager.IMPORTANCE_LOW
        )
        this.notificationRepository.createNotification(
            this.getId(),
            channelId,
            this.getTitle(),
            null,
            ""
        )
        this.notificationRepository.showNotification(this.getId())
        this.progress(0.0f, 100.0f, "")

        val notification = this.notificationRepository.getNotification(this.getId())
        if (notification != null) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                if(ContextCompat.checkSelfPermission(this, Manifest.permission.FOREGROUND_SERVICE_DATA_SYNC) == PackageManager.PERMISSION_GRANTED) {
                    startForeground(
                        getId(),
                        notification,
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
                    )
                }
            } else {
                startForeground(getId(), notification)
            }
        }

        CoroutineScope(Dispatchers.IO).launch {
            try {
                if(cancelRequest.value) {
                    throw Exception("Stopped!")
                }
                before()
                if(cancelRequest.value) {
                    throw Exception("Stopped!")
                }
                doWork()
                if(cancelRequest.value) {
                    throw Exception("Stopped!")
                }
                progress(100.0f, 100.0f, "")
            } catch (ex: Exception) {
                progress(100.0f, 100.0f, ex.message)
            } finally {
                try {
                    _ended.value = Date()
                    _isBusy.value = false
                    notificationRepository.stopNotification(getId())

                    if(AppForegroundState.isForeground.value) {
                        val receiver = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            intent!!.getParcelableExtra("receiver", ResultReceiver::class.java)
                        } else {
                            @Suppress("DEPRECATION")
                            intent!!.getParcelableExtra("receiver")
                        }
                        val bundle = Bundle().apply {
                            putString("message", "Finished successfully")
                        }
                        receiver?.send(Activity.RESULT_OK, bundle)
                    } else {
                        progress(100.0f, 100.0f, "Sync Finished")
                    }

                    after()
                } catch (ex: Exception) {
                    progress(100.0f, 100.0f, ex.message)
                }
            }
        }
    }

    fun stopTask() {
        _cancelRequest.value = true
    }

    protected abstract fun getTitle(): String
    protected abstract fun getId(): Int
    protected abstract fun before()
    protected abstract fun after()
    protected abstract fun doWork()

    protected fun progress(current: Float = -1.0f, max: Float = -1.0f, message: String? = null) {
        try {
            if(current != -1.0f && max != -1.0f) {
                val factor = 100.0f / (if(max==0.0f) 1.0f else max)
                _progress.value = factor * current
                this.notificationRepository.updateNotification(
                    this.getId(),
                    (factor * current).toInt(),
                    100,
                    null
                )
            }
        } catch (_: Exception) {}
        try {
            if(message?.isNotEmpty() == true) {
                _message.value = message

                this.notificationRepository.updateNotification(
                    this.getId(),
                    -1,
                    100,
                    message
                )

                android.util.Log.d("de.domjos.cloudapp2.sync.${this.getId()}", message)
                this.logDao?.insertItem(
                    Log(
                        date = Date(),
                        itemType = this.getTitle(),
                        messageType = "sync-message",
                        message = message
                    )
                )
            }
        } catch (_: Exception) {}
    }
}