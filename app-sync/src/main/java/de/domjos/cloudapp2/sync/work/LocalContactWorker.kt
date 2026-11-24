/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.sync.work

import android.content.Context
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import de.domjos.cloudapp2.core.data.Settings
import de.domjos.cloudapp2.sync.annotations.LocalSemaphore
import de.domjos.cloudapp2.sync.repositories.LocalContactsRepository
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit

@HiltWorker
class LocalContactWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted workerParameters: WorkerParameters,
    private val localContactsRepository: LocalContactsRepository,
    private val settings: Settings,
    @LocalSemaphore
    private val semaphore: Semaphore
) : CoroutineWorker(context, workerParameters) {

    override suspend fun doWork(): Result {
        settings.setSetting(longPreferencesKey("ts4301"), System.currentTimeMillis())

        return this.semaphore.withPermit {
            this.localContactsRepository.sync { data ->
                setProgress(data)
            }
        }
    }

    companion object {
        const val NAME = "de.domjos.cloudapp2.sync.4301"
    }
}