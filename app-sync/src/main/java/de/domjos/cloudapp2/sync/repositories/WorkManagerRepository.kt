/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.sync.repositories

import android.content.Context
import android.util.Log
import androidx.lifecycle.LifecycleOwner
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.ListenableWorker
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequest
import androidx.work.PeriodicWorkRequest
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.WorkRequest
import kotlinx.coroutines.DelicateCoroutinesApi
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit
import javax.inject.Inject

class WorkManagerRepository @Inject constructor(private val context: Context) {

    private lateinit var workManager: WorkManager
    private val requests = mutableMapOf<String, WorkRequest>()
    private val lastRestartTimes = mutableMapOf<String, Long>()

    fun init() {
        this.workManager = WorkManager.getInstance(context)
    }

    fun addPeriodicalRequest(worker: Class<out ListenableWorker>, interval: Long, name: String, needsInternet: Boolean = false) {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(if(!needsInternet) NetworkType.NOT_REQUIRED else NetworkType.CONNECTED)
            .build()

        val checkedInterval = if(PeriodicWorkRequest.MIN_PERIODIC_INTERVAL_MILLIS > interval)
            PeriodicWorkRequest.MIN_PERIODIC_INTERVAL_MILLIS else interval

        val request = PeriodicWorkRequest.Builder(worker, checkedInterval, TimeUnit.MILLISECONDS)
            .setConstraints(constraints)
            .setInitialDelay(0, TimeUnit.MILLISECONDS)
            .build()

        this.requests[name] = request

        this.workManager.enqueueUniquePeriodicWork(
            name,
            ExistingPeriodicWorkPolicy.KEEP,
            request
        )
    }

    fun cancelRequest(name: String) {
        this.workManager.cancelUniqueWork(name)
    }

    fun restartRequest(name: String) {
        val currentTime = System.currentTimeMillis()
        val lastTime = lastRestartTimes[name] ?: 0L
        if (currentTime - lastTime < 2000L) {
            return
        }
        lastRestartTimes[name] = currentTime

        if (this.requests.containsKey(name)) {
            val request = this.requests[name] ?: return
            this.workManager.cancelUniqueWork(name)

            if (request is PeriodicWorkRequest) {
                this.workManager.enqueueUniquePeriodicWork(
                    name,
                    ExistingPeriodicWorkPolicy.KEEP,
                    request
                )
            } else if (request is OneTimeWorkRequest) {
                this.workManager.enqueueUniqueWork(
                    name,
                    ExistingWorkPolicy.KEEP,
                    request
                )
            }
        }
    }

    @OptIn(DelicateCoroutinesApi::class)
    fun onProgressChanged(name: String, owner: LifecycleOwner, onProgress: suspend (String, Int) -> Unit, onStateChanged: (Boolean) -> Unit) {
        try {
            val liveData = this.workManager.getWorkInfosForUniqueWorkLiveData(name)
            if(!liveData.hasActiveObservers()) {
                liveData.observe(owner) { infos ->
                    if(infos.isNotEmpty()) {
                        val info = infos.firstOrNull()
                        if(info != null) {
                            onStateChanged(info.state != WorkInfo.State.RUNNING)

                            val data = info.progress.keyValueMap
                            if(data.isNotEmpty()) {
                                GlobalScope.launch {
                                    val progress = data.values.firstOrNull() ?: 0
                                    onProgress(data.keys.firstOrNull() ?: "", progress as Int)
                                }
                            }
                        }
                    }
                }
            }
        } catch (ex: Exception) {
            Log.e("WorkManagerRepository", ex.message!!, ex)
        }
    }
}