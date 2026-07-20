/*
 * Copyright (c) 2025 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.screens

import android.content.Context
import android.widget.Toast
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import de.domjos.cloudapp2.background.CalDavCalendarService
import de.domjos.cloudapp2.background.CalDavToDoService
import de.domjos.cloudapp2.background.CarDavService
import de.domjos.cloudapp2.background.ChatService
import de.domjos.cloudapp2.background.RESTNoteService
import de.domjos.cloudapp2.core.data.Settings
import de.domjos.cloudapp2.core.db.dao.CalendarEventDAO
import de.domjos.cloudapp2.core.db.dao.ContactDAO
import de.domjos.cloudapp2.core.db.dao.GroupDAO
import de.domjos.cloudapp2.core.db.dao.ToDoItemDAO
import de.domjos.cloudapp2.core.ui.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import javax.inject.Inject
import kotlin.reflect.KClass

@HiltViewModel
class ServiceScreenViewModel @Inject constructor(
    private val calendarEventDAO: CalendarEventDAO,
    private val toDoItemDAO: ToDoItemDAO,
    private val contactDAO: ContactDAO,
    private val groupDAO: GroupDAO
) : ViewModel() {
    val calDavCalendarService = ServiceScreenModel(viewModelScope)
    val calDavToDoService = ServiceScreenModel(viewModelScope)
    val carDavService = ServiceScreenModel(viewModelScope)
    val restNoteService = ServiceScreenModel(viewModelScope)
    val chatService = ServiceScreenModel(viewModelScope)

    fun resetDb(context: Context) {
        viewModelScope.launch(Dispatchers.IO) {
            calendarEventDAO.deleteAll()
            contactDAO.deleteAllAddresses()
            contactDAO.deleteAllEmails()
            contactDAO.deleteAllPhones()
            contactDAO.deleteAll()
            toDoItemDAO.deleteAll()
            groupDAO.deleteAll()
            viewModelScope.launch(Dispatchers.Main) {
                Toast.makeText(context, R.string.services_reset_successfully, Toast.LENGTH_LONG).show()
            }
        }
    }

    fun bindServices(context: Context) {
        this.calDavCalendarService.bindService(context, CalDavCalendarService::class)
        this.calDavToDoService.bindService(context, CalDavToDoService::class)
        this.carDavService.bindService(context, CarDavService::class)
        this.restNoteService.bindService(context, RESTNoteService::class)
        if(hasPermission(android.Manifest.permission.POST_NOTIFICATIONS, context)) {
            this.chatService.bindService(context, ChatService::class)
        }
    }

    fun unbindServices(context: Context) {
        this.calDavCalendarService.unbindService(context)
        this.calDavToDoService.unbindService(context)
        this.carDavService.unbindService(context)
        this.restNoteService.unbindService(context)
        if(hasPermission(android.Manifest.permission.POST_NOTIFICATIONS, context)) {
            this.chatService.unbindService(context)
        }
    }

    fun startTask(cls: KClass<*>) {
        when(cls) {
            CalDavCalendarService::class -> this.calDavCalendarService.startTask()
            CalDavToDoService::class -> this.calDavToDoService.startTask()
            CarDavService::class -> this.carDavService.startTask()
            RESTNoteService::class -> this.restNoteService.startTask()
            ChatService::class -> this.chatService.startTask()
        }
    }

    fun stopTask(cls: KClass<*>) {
        when(cls) {
            CalDavCalendarService::class -> this.calDavCalendarService.stopTask()
            CalDavToDoService::class -> this.calDavToDoService.stopTask()
            CarDavService::class -> this.carDavService.stopTask()
            RESTNoteService::class -> this.restNoteService.stopTask()
            ChatService::class -> this.chatService.stopTask()
        }
    }

    fun isAutomatically(cls: KClass<*>, context: Context): Boolean {
        var state = true
        runBlocking {
            val settings = Settings(context)
            when(cls) {
                CalDavCalendarService::class -> state = settings.getSetting(Settings.calDavAutomatically, true)
                CalDavToDoService::class -> state = settings.getSetting(Settings.todoDavAutomatically, true)
                CarDavService::class -> state = settings.getSetting(Settings.carDavAutomatically, true)
                RESTNoteService::class -> state = settings.getSetting(Settings.noteAutomatically, true)
                ChatService::class -> state = settings.getSetting(Settings.chatAutomatically, true)
            }
        }
        return state
    }

    fun setAutomatically(cls: KClass<*>, state: Boolean, context: Context) {
        runBlocking {
            val settings = Settings(context)
            when(cls) {
                CalDavCalendarService::class -> settings.setSetting(Settings.calDavAutomatically, state)
                CalDavToDoService::class -> settings.setSetting(Settings.todoDavAutomatically, state)
                CarDavService::class -> settings.setSetting(Settings.carDavAutomatically, state)
                RESTNoteService::class -> settings.setSetting(Settings.noteAutomatically, state)
                ChatService::class -> settings.setSetting(Settings.chatAutomatically, state)
            }
        }
    }

    fun getServerSyncTime(context: Context): Float {
        var time = 5.0f
        runBlocking {
            val settings = Settings(context)
            time = settings.getSetting(Settings.serverSyncTime, 5.0f)
        }
        return time
    }

    fun setServerSyncTime(time: Float, context: Context) {
        runBlocking {
            val settings = Settings(context)
            settings.setSetting(Settings.serverSyncTime, time)
        }
    }
}

