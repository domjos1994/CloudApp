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
import de.domjos.cloudapp2.sync.model.SyncLocks
import de.domjos.cloudapp2.sync.repositories.LocalCalendarRepository
import kotlinx.coroutines.sync.withLock

@HiltWorker
class LocalCalendarWorker @AssistedInject constructor(
    @Assisted
    private val context: Context,
    @Assisted
    workerParameters: WorkerParameters,
    private val localCalendarRepository: LocalCalendarRepository,
    private val settings: Settings
) : CoroutineWorker(context, workerParameters) {

    override suspend fun doWork(): Result = SyncLocks.local.withLock {
        settings.setSetting(longPreferencesKey("ts${getNumber()}"), System.currentTimeMillis())
        settings.setSetting(longPreferencesKey("ts${getNumber()}_end"), -1)

        val result = this.localCalendarRepository.sync { data ->
            setProgress(data)
        }
        settings.setSetting(longPreferencesKey("ts${getNumber()}_end"), System.currentTimeMillis())
        result
    }

    companion object : WorkerExt() {
        override val NAME = "de.domjos.cloudapp2.sync.4302"
    }
}