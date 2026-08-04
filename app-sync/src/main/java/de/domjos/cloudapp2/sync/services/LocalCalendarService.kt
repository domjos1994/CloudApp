/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.sync.services

import android.app.Service
import android.content.Intent
import android.os.Binder
import android.os.IBinder
import dagger.hilt.android.AndroidEntryPoint
import de.domjos.cloudapp2.sync.repositories.LocalCalendarRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class LocalCalendarService : Service() {

    @Inject
    lateinit var localCalendarRepository: LocalCalendarRepository

    private val binder = LocalBinder()
    override fun onBind(p0: Intent?): IBinder {
        return binder
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        CoroutineScope(Dispatchers.IO).launch {
            localCalendarRepository.sync()
        }
        return super.onStartCommand(intent, flags, startId)
    }

    class LocalBinder : Binder()
}