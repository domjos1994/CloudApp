/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.sync.work

import android.content.Context
import android.util.Log
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import de.domjos.cloudapp2.core.ui.R
import de.domjos.cloudapp2.sync.model.SyncLocks
import de.domjos.cloudapp2.sync.repositories.AlarmManagerRepository
import kotlinx.coroutines.sync.withLock

@HiltWorker
class AlarmWorker @AssistedInject constructor(
    @Assisted private val context: Context,
    @Assisted workerParameters: WorkerParameters,
    private val alarmManagerRepository: AlarmManagerRepository
) : CoroutineWorker(context, workerParameters) {

    override suspend fun doWork(): Result = SyncLocks.alarm.withLock {
        try {
            val app = context.getString(R.string.services_entity_app)
            val load = context.getString(R.string.services_load)
            val finish = context.getString(R.string.services_finish)

            this.progress(0.0f, 2.0f, String.format(load, app))
            this.alarmManagerRepository.init()
            this.progress(1.0f, 3.0f, String.format(load, "Alarm"))
            this.alarmManagerRepository.reload()
            this.progress(2.0f, 2.0f, finish)

            return Result.success()
        } catch (ex: Exception) {
            this.progress(0.0f, 2.0f, ex.message)
            return Result.failure()
        }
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

    companion object : WorkerExt() {
        override val NAME = "de.domjos.cloudapp2.sync.4401"
    }
}