/*
 * Copyright (c) 2025 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.background

import dagger.hilt.android.AndroidEntryPoint
import de.domjos.cloudapp2.core.ui.R
import de.domjos.cloudapp2.core.data.sync.CalendarSyncRepository
import de.domjos.cloudapp2.core.data.sync.SyncRepository.SyncState
import javax.inject.Inject

@AndroidEntryPoint
class CalDavCalendarService : AbstractService() {

    @Inject
    lateinit var calendarSyncRepository: CalendarSyncRepository

    // load string messages
    private var cloud = ""
    private var app = ""

    override fun getTitle(): String {
        return this.getString(R.string.services_caldav_calendars_title)
    }

    override fun getId(): Int {
        return calendarSyncRepository.getId()
    }

    override fun before() {
        cloud = this.getString(R.string.services_entity_cloud)
        app = this.getString(R.string.services_entity_app)
    }

    override fun after() {
        if(this.db != null) {
            this.db?.close()
        }
    }

    override fun doWork() {
        this.calendarSyncRepository.loadDatabase(
            onStart = { progress(message = String.format(load, app)) },
            onEnd = {},
            onError = {ex -> progress(message = ex.message)}
        )
        this.calendarSyncRepository.loadServer(
            onStart = { progress(message = String.format(load, cloud)) },
            onEnd = {},
            onUpdate = {a,b,c -> progress(b.toFloat(), a.toFloat(), c)},
            onError = {ex -> progress(message = ex.message)}
        )

        var current = 0L
        this.calendarSyncRepository.sync(
            onStart = {},
            onState = {state, item, max ->
                val database = item.database
                val server = item.server

                when(state) {
                    SyncState.UpdateOnServer -> {
                        this.progress(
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
            onError = {ex -> progress(message = ex.message)},
            onEnd = {progress(message = finish)},
            onCancel = {super.cancelRequest.value}
        )
    }
}