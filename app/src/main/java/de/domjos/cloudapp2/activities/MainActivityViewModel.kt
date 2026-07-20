package de.domjos.cloudapp2.activities

import android.app.AlarmManager
import android.app.PendingIntent
import android.app.PendingIntent.FLAG_MUTABLE
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.mutableStateOf
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import de.domjos.cloudapp2.core.data.Settings
import de.domjos.cloudapp2.core.data.repository.APP
import de.domjos.cloudapp2.core.data.repository.AuthenticationRepository
import de.domjos.cloudapp2.core.data.repository.BookmarkRepository
import de.domjos.cloudapp2.core.data.repository.CalendarRepository
import de.domjos.cloudapp2.core.data.repository.ContactRepository
import de.domjos.cloudapp2.core.data.repository.RoomRepository
import de.domjos.cloudapp2.core.data.repository.ToDoRepository
import de.domjos.cloudapp2.core.db.model.Authentication
import de.domjos.cloudapp2.core.ui.SnackBarItem
import de.domjos.cloudapp2.receiver.ServerSyncReceiver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class MainActivityViewModel @Inject constructor(
    private val authenticationRepository: AuthenticationRepository,
    private val calendarRepository: CalendarRepository,
    private val contactRepository: ContactRepository,
    private val bookmarkRepository: BookmarkRepository,
    private val toDoRepository: ToDoRepository,
    private val roomRepository: RoomRepository,
    private val settings: Settings
) : ViewModel() {
    var message = MutableLiveData<String?>()
    private val _appNotifications = MutableStateFlow(true)
    val appNotifications: StateFlow<Boolean> get() = _appNotifications
    private val _appData = MutableStateFlow(true)
    val appData: StateFlow<Boolean> get() = _appData
    private val _appNotes = MutableStateFlow(true)
    val appNotes: StateFlow<Boolean> get() = _appNotes
    private val _appCalendars = MutableStateFlow(true)
    val appCalendars: StateFlow<Boolean> get() = _appCalendars
    private val _appContacts = MutableStateFlow(true)
    val appContacts: StateFlow<Boolean> get() = _appContacts
    private val _appTodos = MutableStateFlow(true)
    val appTodos: StateFlow<Boolean> get() = _appTodos
    private val _appBookmarks = MutableStateFlow(true)
    val appBookmarks: StateFlow<Boolean> get() = _appBookmarks
    private val _appChats = MutableStateFlow(true)
    val appChats: StateFlow<Boolean> get() = _appChats

    companion object {
        const val NOTIFICATIONS = "notifications"
        const val DATA = "data"
        const val NOTES = "notes"
        const val CALENDARS = "calendars"
        const val CONTACTS = "contacts"
        const val TODOS = "todos"
        const val BOOKMARKS = "bookmarks"
        const val ROOMS = "rooms"
        const val CHATS = "chats"
        const val LOGS = "logs"
        const val TASKS = "tasks"
    }

    fun setVisibility(isConnected: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                _appNotifications.value = settings.getSetting(Settings.featureNotifications, true) && authenticationRepository.hasApp(APP.NOTIFICATION, isConnected)
                _appData.value = settings.getSetting(Settings.featureData, true)
                _appNotes.value = settings.getSetting(Settings.featureNotes, true) && authenticationRepository.hasApp(APP.NOTES, isConnected)
                _appCalendars.value = settings.getSetting(Settings.featureCalendars, true) && authenticationRepository.hasApp(APP.CALENDAR, isConnected)
                _appContacts.value = settings.getSetting(Settings.featureContacts, true) && authenticationRepository.hasApp(APP.CONTACTS, isConnected)
                _appTodos.value = settings.getSetting(Settings.featureToDos, true) && authenticationRepository.hasApp(APP.TODOS, isConnected)
                _appBookmarks.value = settings.getSetting(Settings.featureBookmarks, true) && authenticationRepository.hasApp(APP.BOOKMARKS, isConnected)
                _appChats.value = settings.getSetting(Settings.featureChats, true) && authenticationRepository.hasApp(APP.CHATS, isConnected)
            } catch (ex: Exception) {
                message.postValue(ex.message)
                Log.e(this.javaClass.name, ex.message, ex)
            }
        }
    }

    fun printMessage(state: SnackbarHostState, item: SnackBarItem) {
        viewModelScope.launch(Dispatchers.IO) {
            state.showSnackbar(
                message = item.message,
                withDismissAction = false,
                duration = SnackbarDuration.Long
            )
        }
    }

    fun changeConnection() {
        viewModelScope.launch(Dispatchers.IO) {
            settings.setSetting(Settings.refresh, true)
            val auth = authenticationRepository.getLoggedInUser()
            if(auth != null) {
                calendarRepository.changeAccount(auth)
                contactRepository.changeAccount(auth)
                bookmarkRepository.changeAccount(auth)
                toDoRepository.changeAccount(auth)
                roomRepository.changeAccount(auth)
            }
        }
    }

    fun getCapabilities(onResult: (Authentication?) -> Unit, authentication: Authentication?) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                var tmp = authentication ?: authenticationRepository.getLoggedInUser()
                if(tmp != null) {
                    tmp = authenticationRepository.updateTheme(tmp, false)
                    authenticationRepository.update(tmp, "")
                    onResult(tmp)
                }
            } catch (ex: Exception) {
                message.postValue(ex.message)
                Log.e(this.javaClass.name, ex.message, ex)
            }
        }
    }

    fun updateWidget(widget: GlanceAppWidget, context: Context) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val manager = GlanceAppWidgetManager(context)
                val glanceIds = manager.getGlanceIds(widget.javaClass)
                glanceIds.forEach { glanceId ->
                    widget.update(context, glanceId)
                }
            } catch (ex: Exception) {
                message.postValue(ex.message)
                Log.e(this.javaClass.name, ex.message, ex)
            }
        }
    }

    fun hasAuthentications(): Boolean {
        return authenticationRepository.hasAuthentications()
    }

    fun getFirstStart(): Boolean {
        val state = mutableStateOf(false)
        viewModelScope.launch {
            state.value = settings.getSetting(Settings.firstStartKey, true)
        }
        return state.value
    }

    fun getCloudTheme(onGet: (Boolean) -> Unit) {
        viewModelScope.launch {
            onGet(settings.getSetting(Settings.themeFromCloudKey, true))
        }
    }

    fun getCloudThemeMobile(onGet: (Boolean) -> Unit) {
        viewModelScope.launch {
            onGet(settings.getSetting(Settings.themeFromCloudMobileKey, true))
        }
    }

    fun initAlarmManager(context: Context) {
        viewModelScope.launch {
            try {
                val millis = (settings.getSetting(Settings.serverSyncTime, 5.0f) * 60 * 1000).toLong()
                val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
                val intent = Intent(context, ServerSyncReceiver::class.java)
                val pendingIntent =
                    PendingIntent.getBroadcast(
                        context,
                        0,
                        intent,
                        PendingIntent.FLAG_UPDATE_CURRENT or FLAG_MUTABLE
                    )

                if(millis == 0L) {
                    alarmManager.cancel(pendingIntent)
                } else {
                    alarmManager.cancel(pendingIntent)
                    alarmManager.setRepeating(AlarmManager.RTC_WAKEUP, System.currentTimeMillis(), millis, pendingIntent)
                }
            } catch(ex: Exception) {
                Log.e("Alarm-Manager", ex.message, ex)
            }
        }
    }
}