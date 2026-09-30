/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.sync.work

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import de.domjos.cloudapp2.sync.repositories.LocalCalendarRepository

@HiltWorker
class LocalCalendarWorker @AssistedInject constructor(
    @Assisted
    private val context: Context,
    @Assisted
    workerParameters: WorkerParameters,
    private val localCalendarRepository: LocalCalendarRepository
) : CoroutineWorker(context, workerParameters) {

    override suspend fun doWork(): Result {
        setProgress(workDataOf("ts" to System.currentTimeMillis()))

        return this.localCalendarRepository.sync { data ->
            setProgress(data)
        }
    }

    companion object {
        const val NAME = "de.domjos.cloudapp2.sync.4302"
    }
}