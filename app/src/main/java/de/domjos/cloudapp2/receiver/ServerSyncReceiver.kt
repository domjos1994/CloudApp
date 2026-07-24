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
import de.domjos.cloudapp2.background.ChatService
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

        if(this.getAutomatically(p0, CalDavCalendarService::class.java)) {
            val calendars = Intent(p0, CalDavCalendarService::class.java)
            calendars.putExtras(bundle)
            p0?.startService(calendars)
        }

        if(this.getAutomatically(p0, CalDavToDoService::class.java)) {
            val todos = Intent(p0, CalDavToDoService::class.java)
            todos.putExtras(bundle)
            p0?.startService(todos)
        }

        if(this.getAutomatically(p0, CarDavService::class.java)) {
            val contacts = Intent(p0, CarDavService::class.java)
            contacts.putExtras(bundle)
            p0?.startService(contacts)
        }

        if(this.getAutomatically(p0, ChatService::class.java)) {
            val notes = Intent(p0, RESTNoteService::class.java)
            notes.putExtras(bundle)
            p0?.startService(notes)
        }

        if(this.getAutomatically(p0, ChatService::class.java)) {
            val chats = Intent(p0, ChatService::class.java)
            chats.putExtras(bundle)
            p0?.startService(chats)
        }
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
                    ChatService::class.java -> settings.getSetting(Settings.chatAutomatically, true)
                    else -> true
                }
            }
            return automatically
        }
        return true
    }
}