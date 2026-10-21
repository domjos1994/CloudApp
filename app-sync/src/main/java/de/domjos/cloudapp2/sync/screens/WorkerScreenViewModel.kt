/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.sync.screens

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.ListenableWorker
import dagger.hilt.android.lifecycle.HiltViewModel
import de.domjos.cloudapp2.core.data.Settings
import de.domjos.cloudapp2.core.data.repository.AuthenticationRepository
import de.domjos.cloudapp2.sync.R
import de.domjos.cloudapp2.sync.model.WorkerService
import de.domjos.cloudapp2.sync.repositories.WorkManagerRepository
import de.domjos.cloudapp2.sync.work.CalDavCalendarWorker
import de.domjos.cloudapp2.sync.work.CalDavToDoWorker
import de.domjos.cloudapp2.sync.work.CarDavWorker
import de.domjos.cloudapp2.sync.work.ChatWorker
import de.domjos.cloudapp2.sync.work.LocalCalendarWorker
import de.domjos.cloudapp2.sync.work.LocalContactWorker
import de.domjos.cloudapp2.sync.work.NoteWorker
import de.domjos.cloudapp2.sync.work.NotificationWorker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class WorkerScreenViewModel @Inject constructor(
    private val settings: Settings,
    private val authenticationRepository: AuthenticationRepository,
    private val workManagerRepository: WorkManagerRepository
) : ViewModel() {
    val contactWorker: StateFlow<WorkerService?>
        field = MutableStateFlow<WorkerService?>(null)
    val calendarWorker: StateFlow<WorkerService?>
        field = MutableStateFlow<WorkerService?>(null)
    val caldavCalendarWorker: StateFlow<WorkerService?>
        field = MutableStateFlow<WorkerService?>(null)
    val caldavToDoWorker: StateFlow<WorkerService?>
        field = MutableStateFlow<WorkerService?>(null)
    val carDavWorker: StateFlow<WorkerService?>
        field = MutableStateFlow<WorkerService?>(null)
    val noteWorker: StateFlow<WorkerService?>
        field = MutableStateFlow<WorkerService?>(null)
    val notificationsWorker: StateFlow<WorkerService?>
        field = MutableStateFlow<WorkerService?>(null)
    val chatWorker: StateFlow<WorkerService?>
        field = MutableStateFlow<WorkerService?>(null)
    val localSync: StateFlow<Int>
        field = MutableStateFlow(1)

    private var initialized = false

    fun init(owner: LifecycleOwner, context: Context) {
        if (initialized) return
        initialized = true

        viewModelScope.launch {
            localSync.value = authenticationRepository.getLoggedInUser()?.localSync ?: 1

            val millis = (settings.getSetting(Settings.serverSyncTime, 5.0f) * 60 * 1000).toLong()
            workManagerRepository.init()

            initWorker(
                worker = contactWorker,
                workerClass = LocalContactWorker::class.java,
                name = LocalContactWorker.NAME,
                title = context.getString(R.string.local_contact_name),
                millis = millis, owner = owner,
                hasPermission = ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_CONTACTS) == PackageManager.PERMISSION_GRANTED && (localSync.value == 1 || localSync.value == 2)
            )
            initWorker(
                worker = calendarWorker,
                workerClass = LocalCalendarWorker::class.java,
                name = LocalCalendarWorker.NAME,
                title = context.getString(R.string.local_calendar_name),
                millis = millis, owner = owner,
                hasPermission = ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_CALENDAR) == PackageManager.PERMISSION_GRANTED && (localSync.value == 1 || localSync.value == 3)
            )
            initWorker(
                worker = caldavCalendarWorker,
                workerClass = CalDavCalendarWorker::class.java,
                name = CalDavCalendarWorker.NAME,
                title = context.getString(de.domjos.cloudapp2.core.ui.R.string.services_caldav_calendars_title),
                millis = millis, owner = owner, needsInternet = true
            )
            initWorker(
                worker = caldavToDoWorker,
                workerClass = CalDavToDoWorker::class.java,
                name = CalDavToDoWorker.NAME,
                title = context.getString(de.domjos.cloudapp2.core.ui.R.string.services_caldav_todos_title),
                millis = millis, owner = owner, needsInternet = true
            )
            initWorker(
                worker = carDavWorker,
                workerClass = CarDavWorker::class.java,
                name = CarDavWorker.NAME,
                title = context.getString(de.domjos.cloudapp2.core.ui.R.string.services_cardav_title),
                millis = millis, owner = owner, needsInternet = true
            )
            initWorker(
                worker = noteWorker,
                workerClass = NoteWorker::class.java,
                name = NoteWorker.NAME,
                title = context.getString(de.domjos.cloudapp2.core.ui.R.string.services_rest_notes_title),
                millis = millis, owner = owner, needsInternet = true
            )
            initWorker(
                worker = notificationsWorker,
                workerClass = NotificationWorker::class.java,
                name = NotificationWorker.NAME,
                title = context.getString(R.string.notifications_name),
                millis = millis, owner = owner, needsInternet = true
            )
            initWorker(
                worker = chatWorker,
                workerClass = ChatWorker::class.java,
                name = ChatWorker.NAME,
                title = context.getString(de.domjos.cloudapp2.core.ui.R.string.chats),
                millis = millis,
                owner = owner,
                needsInternet = true,
                hasPermission = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
            )
        }
    }

    private suspend fun initWorker(
        worker: MutableStateFlow<WorkerService?>,
        workerClass: Class<out ListenableWorker>,
        name: String,
        title: String,
        millis: Long,
        owner: LifecycleOwner,
        needsInternet: Boolean = false,
        hasPermission: Boolean = true
    ) {
        val lastSynced = settings.getSetting(
            longPreferencesKey(
                "ts" + name.replace("de.domjos.cloudapp2.sync.", "")
            ),
            -1L
        )

        worker.value = if(hasPermission) {
            WorkerService(
                name, title, "", 0, false, lastSynced
            )
        } else { null }

        workManagerRepository.addPeriodicalRequest(
            worker = workerClass,
            interval = millis,
            name = name,
            needsInternet = needsInternet
        )

        workManagerRepository.onProgressChanged(
            name = name,
            owner = owner,
            onProgress = { message, progress ->
                worker.update { item ->
                    val lastRun = settings.getSetting(
                        longPreferencesKey(
                            "ts" + name.replace("de.domjos.cloudapp2.sync.", "")
                        ),
                        -1L
                    )
                    item?.copy(
                        message = message,
                        progress = progress,
                        lastRun = lastRun
                    )
                }
            },
            onStateChanged = {
                worker.update { item ->
                    item?.copy(isFinished = it)
                }
            }
        )
    }

    fun cancel(workerService: WorkerService) {
        viewModelScope.launch(Dispatchers.IO) {
            workManagerRepository.cancelRequest(workerService.name)
        }
    }

    fun restart(workerService: WorkerService) {
        viewModelScope.launch(Dispatchers.IO) {
            workManagerRepository.restartRequest(workerService.name)
        }
    }
}

