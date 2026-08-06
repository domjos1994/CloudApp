/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import de.domjos.cloudapp2.sync.services.LocalCalendarService
import de.domjos.cloudapp2.sync.services.LocalContactService

class LocalSyncReceiver : BroadcastReceiver() {
    override fun onReceive(p0: Context?, p1: Intent?) {
        if(p1?.action != null && p1.action != "android.intent.action.BOOT_COMPLETED") {
            return
        }

        if(p0 != null) {

            val calendarIntent = Intent(p0, LocalCalendarService::class.java)
            ContextCompat.startForegroundService(p0, calendarIntent)

            val contactsIntent = Intent(p0, LocalContactService::class.java)
            ContextCompat.startForegroundService(p0, contactsIntent)
        }
    }
}