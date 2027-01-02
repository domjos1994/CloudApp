/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.sync.repositories

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.lifecycleScope
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.ListenableWorker
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequest
import androidx.work.PeriodicWorkRequest
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.WorkQuery
import de.domjos.cloudapp2.sync.work.AlarmWorker
import de.domjos.cloudapp2.sync.work.CalDavCalendarWorker
import de.domjos.cloudapp2.sync.work.CalDavToDoWorker
import de.domjos.cloudapp2.sync.work.CarDavWorker
import de.domjos.cloudapp2.sync.work.ChatWorker
import de.domjos.cloudapp2.sync.work.LocalCalendarWorker
import de.domjos.cloudapp2.sync.work.LocalContactWorker
import de.domjos.cloudapp2.sync.work.NoteWorker
import de.domjos.cloudapp2.sync.work.NotificationWorker
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit
import javax.inject.Inject

class WorkManagerRepository @Inject constructor(private val context: Context) {

    private val workManager: WorkManager by lazy {
        WorkManager.getInstance(context.applicationContext)
    }
    private data class Worker(val worker: Class<out ListenableWorker>, val needsInternet: Boolean)
    private val workerMap = mutableMapOf<String, Worker>()

    fun init() {
        workerMap[CalDavCalendarWorker.NAME] = Worker(CalDavCalendarWorker::class.java, true)
        workerMap[CalDavToDoWorker.NAME] = Worker(CalDavToDoWorker::class.java, true)
        workerMap[CarDavWorker.NAME] = Worker(CarDavWorker::class.java, true)

        workerMap[NoteWorker.NAME] = Worker(NoteWorker::class.java, true)
        workerMap[NotificationWorker.NAME] = Worker(NotificationWorker::class.java, true)

        workerMap[ChatWorker.NAME] = Worker(ChatWorker::class.java, true)
        workerMap[AlarmWorker.NAME] = Worker(AlarmWorker::class.java, true)

        workerMap[LocalContactWorker.NAME] = Worker(LocalContactWorker::class.java, false)
        workerMap[LocalCalendarWorker.NAME] = Worker(LocalCalendarWorker::class.java, false)
    }

    fun addPeriodicalRequest(name: String, interval: Long) {
        val worker = workerMap.getOrDefault(name, null)

        if(worker != null) {
            val constraints = buildConstraints(worker.needsInternet)
            val checkedInterval = interval.coerceAtLeast(PeriodicWorkRequest.MIN_PERIODIC_INTERVAL_MILLIS)

            val request = PeriodicWorkRequest.Builder(worker.worker, checkedInterval, TimeUnit.MILLISECONDS)
                .setConstraints(constraints)
                .setInitialDelay(0, TimeUnit.MILLISECONDS)
                .build()

            workManager.enqueueUniquePeriodicWork(
                name,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }
    }

    fun cancelRequest(name: String) {
        this.workManager.cancelUniqueWork(name)
        this.workManager.cancelUniqueWork(immediateName(name))
    }

    fun triggerImmediateRequest(name: String) {
        val worker = workerMap[name] ?: return

        val request = OneTimeWorkRequest.Builder(worker.worker)
            .setConstraints(buildConstraints(worker.needsInternet))
            .build()

        workManager.enqueueUniqueWork(
            immediateName(name),
            ExistingWorkPolicy.APPEND_OR_REPLACE,
            request
        )
    }

    fun onProgressChanged(
        name: String,
        owner: LifecycleOwner,
        onProgress: suspend (String, Int) -> Unit,
        onStateChanged: (Boolean) -> Unit
    ) {
        val attachObserver = Runnable {
            try {
                val liveData = workManager.getWorkInfosLiveData(
                    WorkQuery.fromUniqueWorkNames(listOf(name, immediateName(name)))
                )
                liveData.removeObservers(owner)
                liveData.observe(owner) { infos ->
                    if (infos.isNullOrEmpty()) return@observe

                    val info = infos.lastOrNull { it.state == WorkInfo.State.RUNNING }
                        ?: infos.lastOrNull { it.state == WorkInfo.State.ENQUEUED }
                        ?: infos.lastOrNull()
                        ?: return@observe

                    onStateChanged(info.state != WorkInfo.State.RUNNING)

                    val data = info.progress.keyValueMap
                    if (data.isNotEmpty()) {
                        val key = data.keys.firstOrNull() ?: ""
                        val progress = (data.values.firstOrNull() as? Int) ?: 0
                        owner.lifecycleScope.launch {
                            onProgress(key, progress)
                        }
                    }
                }
            } catch (ex: Exception) {
                Log.e("WorkManagerRepository", ex.message ?: "Error observing work progress", ex)
            }
        }
        if (Looper.myLooper() == Looper.getMainLooper()) {
            attachObserver.run()
        } else {
            Handler(Looper.getMainLooper()).post(attachObserver)
        }
    }

    private fun buildConstraints(needsInternet: Boolean): Constraints =
        Constraints.Builder()
            .setRequiredNetworkType(
                if (!needsInternet) NetworkType.NOT_REQUIRED else NetworkType.CONNECTED
            )
            .build()

    private fun immediateName(name: String) = "$name-immediate"
}