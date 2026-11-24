/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.sync.work

import android.content.Context
import android.util.Log
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import de.domjos.cloudapp2.core.data.Settings
import de.domjos.cloudapp2.core.data.sync.ASyncRepository.SyncState
import de.domjos.cloudapp2.core.data.sync.NotificationSyncRepository
import de.domjos.cloudapp2.core.ui.R
import de.domjos.cloudapp2.sync.annotations.NotificationsSemaphore
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit

@HiltWorker
class NotificationWorker @AssistedInject constructor(
    @Assisted
    private val context: Context,
    @Assisted
    workerParameters: WorkerParameters,
    private val notificationSyncRepository: NotificationSyncRepository,
    private val settings: Settings,
    @NotificationsSemaphore
    private val semaphore: Semaphore
) : CoroutineWorker(context, workerParameters) {

    override suspend fun doWork(): Result {
        var result = Result.success()
        val cloud = context.getString(R.string.services_entity_cloud)
        val app = context.getString(R.string.services_entity_app)
        val load = context.getString(R.string.services_load)
        val insert = context.getString(R.string.services_insert)
        val update = context.getString(R.string.services_update)
        val delete = context.getString(R.string.services_delete)
        val finish = context.getString(R.string.services_finish)


        settings.setSetting(longPreferencesKey("ts4205"), System.currentTimeMillis())

        this.notificationSyncRepository.loadDatabase(
            onStart = { progress(message = String.format(load, app)) },
            onEnd = {},
            onError = { ex -> progress(message = ex.message) }
        )
        this.notificationSyncRepository.loadServer(
            onStart = { progress(message = String.format(load, cloud)) },
            onEnd = {},
            onUpdate = { a, b, c -> progress(b.toFloat(), a.toFloat(), c) },
            onError = { ex -> progress(message = ex.message) }
        )

        var current = 0L
        this.semaphore.withPermit {
            this.notificationSyncRepository.sync(
                onStart = {},
                onState = { state, item, max ->
                    val database = item.database
                    val server = item.server

                    when (state) {
                        SyncState.UpdateOnServer -> {
                            progress(
                                current = current.toFloat(),
                                max = max.toFloat(),
                                message = String.format(update, database, cloud)
                            )
                        }

                        SyncState.UpdateOnPhone -> {
                            this.progress(
                                current = current.toFloat(),
                                max = max.toFloat(),
                                message = String.format(update, server, app)
                            )
                        }

                        SyncState.InsertOnPhone -> {
                            this.progress(
                                current = current.toFloat(),
                                max = max.toFloat(),
                                message = String.format(insert, server, app)
                            )
                        }

                        SyncState.InsertOnServer -> {
                            this.progress(
                                current = current.toFloat(),
                                max = max.toFloat(),
                                message = String.format(insert, database, cloud)
                            )
                        }

                        SyncState.DeleteOnPhone -> {
                            this.progress(
                                current = current.toFloat(),
                                max = max.toFloat(),
                                message = String.format(delete, database, app)
                            )
                        }

                        SyncState.DeleteOnServer -> {
                            this.progress(
                                current = current.toFloat(),
                                max = max.toFloat(),
                                message = String.format(delete, server, cloud)
                            )
                        }

                        else -> {}
                    }
                    current += 1
                },
                onError = { ex ->
                    progress(message = ex.message)
                    result = Result.failure()
                },
                onEnd = {
                    progress(message = finish)
                }
            )
        }
        return result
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

    companion object {
        const val NAME = "de.domjos.cloudapp2.sync.4205"
    }

}