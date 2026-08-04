/*
 * Copyright (c) 2025 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.ResultReceiver
import de.domjos.cloudapp2.background.AbstractService
import de.domjos.cloudapp2.background.CalDavCalendarService
import de.domjos.cloudapp2.background.CalDavToDoService
import de.domjos.cloudapp2.background.CarDavService
import de.domjos.cloudapp2.background.RESTNoteService
import de.domjos.cloudapp2.core.data.Settings
import kotlinx.coroutines.runBlocking

class ServerSyncReceiver : BroadcastReceiver() {

    override fun onReceive(p0: Context?, p1: Intent?) {
        if(p1?.action != null && p1.action != "android.intent.action.BOOT_COMPLETED") {
            return
        }

        val bundle = Bundle()
        bundle.putBoolean(AbstractService.START_TASK, true)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            bundle.putParcelable("receiver", p1?.getParcelableExtra("receiver", ResultReceiver::class.java))
        } else {
            @Suppress("DEPRECATION")
            bundle.putParcelable("receiver", p1?.getParcelableExtra("receiver"))
        }

        if(p0 != null) {
            if(this.getAutomatically(p0, CalDavCalendarService::class.java)) {
                startServiceSafely(p0, CalDavCalendarService::class.java, bundle)
            }

            if(this.getAutomatically(p0, CalDavToDoService::class.java)) {
                startServiceSafely(p0, CalDavToDoService::class.java, bundle)
            }

            if(this.getAutomatically(p0, CarDavService::class.java)) {
                startServiceSafely(p0, CarDavService::class.java, bundle)
            }

            if(this.getAutomatically(p0, RESTNoteService::class.java)) {
                startServiceSafely(p0, RESTNoteService::class.java, bundle)
            }
        }
    }

    private fun startServiceSafely(context: Context, serviceClass: Class<*>, bundle: Bundle? = null) {
        val intent = Intent(context, serviceClass).apply {
            if(bundle != null) {
                putExtras(bundle)
            }
        }
        context.startForegroundService(intent)
    }

    private fun getAutomatically(context: Context?, kClass: Class<*>): Boolean {
        if(context != null) {
            val settings = Settings(context)
            var automatically = true
            runBlocking {
                automatically = when(kClass) {
                    CalDavCalendarService::class.java -> settings.getSetting(Settings.calDavAutomatically, true)
                    CalDavToDoService::class.java -> settings.getSetting(Settings.todoDavAutomatically, true)
                    CarDavService::class.java -> settings.getSetting(Settings.carDavAutomatically, true)
                    RESTNoteService::class.java -> settings.getSetting(Settings.noteAutomatically, true)
                    else -> true
                }
            }
            return automatically
        }
        return true
    }
}