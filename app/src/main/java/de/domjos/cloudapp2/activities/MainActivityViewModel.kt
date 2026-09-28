package de.domjos.cloudapp2.activities

import android.app.AlarmManager
import android.app.PendingIntent
import android.app.PendingIntent.FLAG_MUTABLE
import android.content.Context
import android.content.Intent
import android.os.ResultReceiver
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import de.domjos.cloudapp2.components.Screen
import de.domjos.cloudapp2.core.data.Settings
import de.domjos.cloudapp2.core.data.repository.AuthenticationRepository
import de.domjos.cloudapp2.core.data.repository.BookmarkRepository
import de.domjos.cloudapp2.core.data.repository.CalendarRepository
import de.domjos.cloudapp2.core.data.repository.ContactRepository
import de.domjos.cloudapp2.core.data.repository.RoomRepository
import de.domjos.cloudapp2.core.data.repository.ToDoRepository
import de.domjos.cloudapp2.core.db.model.Authentication
import de.domjos.cloudapp2.core.ui.helper.ConnectivityViewModel
import de.domjos.cloudapp2.receiver.LocalSyncReceiver
import de.domjos.cloudapp2.receiver.ServerSyncReceiver
import de.domjos.cloudapp2.sync.repositories.LocalAccountRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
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
    private val settings: Settings,
    private val localAccountRepository: LocalAccountRepository
) : ConnectivityViewModel() {
    val visibilities: StateFlow<Map<String, Boolean>>
        field = MutableStateFlow<Map<String, Boolean>>(mapOf())

    val theme: StateFlow<Boolean>
        field = MutableStateFlow(false)
    val themeMobile: StateFlow<Boolean>
        field = MutableStateFlow(false)
    val firstStart: StateFlow<Boolean>
        field = MutableStateFlow(false)
    val authentication: StateFlow<Authentication?>
        field = MutableStateFlow<Authentication?>(null)

    fun insertIfExists() {
        viewModelScope.launch(Dispatchers.IO) {
            try {

                authenticationRepository.createDebugAccountsIfInEmulatorAndNotExists()

            } catch (ex: Exception) {
                super.printException(ex, authentication)
            }
        }
    }

    override fun init() {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val isConnected = super.isConnected()
                authentication.value = authenticationRepository.getLoggedInUser()
                val appString = authentication.value?.apps ?: ""
                if(authentication.value != null && appString.isBlank() && isConnected) {
                    authenticationRepository.updateServer(authentication.value!!, true)
                }
                val apps = appString.split(";").toList()
                val hasApp: (String, Boolean) -> Boolean = { key, isConnected ->
                    if(isConnected || apps.isNotEmpty()) {
                        apps.contains(key)
                    } else {
                        false
                    }
                }

                val screenVisibilities = mutableMapOf<String, Boolean>()
                screenVisibilities[Screen.NotificationScreen.id] =
                    settings.getSetting(Settings.featureNotifications, true) && hasApp(Screen.NotificationScreen.id, isConnected)
                screenVisibilities[Screen.DataScreen.id] =
                    settings.getSetting(Settings.featureData, true)
                screenVisibilities[Screen.NoteScreen.id] =
                    settings.getSetting(Settings.featureNotes, true) && hasApp(Screen.NoteScreen.id, isConnected)
                screenVisibilities[Screen.CalendarScreen.id] =
                    settings.getSetting(Settings.featureCalendars, true) && hasApp(Screen.CalendarScreen.id, isConnected)
                screenVisibilities[Screen.ContactScreen.id] =
                    settings.getSetting(Settings.featureContacts, true) && hasApp(Screen.ContactScreen.id, isConnected)
                screenVisibilities[Screen.ToDoScreen.id] =
                    settings.getSetting(Settings.featureToDos, true) && hasApp(Screen.ToDoScreen.id, isConnected)
                screenVisibilities[Screen.BookmarkScreen.id] =
                    settings.getSetting(Settings.featureBookmarks, true) && hasApp(Screen.BookmarkScreen.id, isConnected)
                screenVisibilities[Screen.RoomScreen.id] =
                    settings.getSetting(Settings.featureChats, true) && hasApp("spreed", isConnected)
                visibilities.value = screenVisibilities
            } catch (ex: Exception) {
                super.printException(ex, authentication)
            }
        }
    }

    fun changeConnection() {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                settings.setSetting(Settings.refresh, true)
                val auth = authenticationRepository.getLoggedInUser()
                authentication.value = auth
                if (auth != null) {
                    calendarRepository.changeAccount(auth)
                    contactRepository.changeAccount(auth)
                    bookmarkRepository.changeAccount(auth)
                    toDoRepository.changeAccount(auth)
                    roomRepository.changeAccount(auth)
                }
            } catch (ex: Exception) {
                super.printException(ex, authentication)
            }
        }
    }

    fun createAccountsIfNotExists() {
        viewModelScope.launch(Dispatchers.IO) {
            authenticationRepository.authentications.first().forEach { authentication ->
                localAccountRepository.insertLocalAccount(authentication)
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
                super.printException(ex, authentication)
            }
        }
    }

    fun getSettings() {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                firstStart.value = settings.getSetting(Settings.firstStartKey, true)
                if(firstStart.value) {
                    settings.setSetting(Settings.firstStartKey, false)
                }
                theme.value = settings.getSetting(Settings.themeFromCloudKey, true)
                themeMobile.value = settings.getSetting(Settings.themeFromCloudMobileKey, true)
            } catch (ex: Exception) {
                super.printException(ex, authentication)
            }
        }
    }

    fun hasAuthentications(): Boolean {
        return authenticationRepository.hasAuthentications()
    }

    fun initAlarmManager(context: Context, receiver: ResultReceiver) {
        viewModelScope.launch {
            try {
                val millis = (settings.getSetting(Settings.serverSyncTime, 5.0f) * 60 * 1000).toLong()
                val alarmManager = getAlarmManager(context)
                val pendingIntent = getBroadcastIntent(context, receiver)

                if(millis == 0L) {
                    alarmManager.cancel(pendingIntent)
                } else {
                    alarmManager.cancel(pendingIntent)
                    alarmManager.setRepeating(AlarmManager.RTC_WAKEUP, System.currentTimeMillis(), millis, pendingIntent)
                }
            } catch(ex: Exception) {
                super.printException(ex, authentication)
            }
        }
    }

    fun cancelAlarmManager(context: Context, receiver: ResultReceiver) {
        viewModelScope.launch {
            try {
                val alarmManager = getAlarmManager(context)
                val pendingIntent = getBroadcastIntent(context, receiver)
                alarmManager.cancel(pendingIntent)
            } catch(ex: Exception) {
                super.printException(ex, authentication)
            }
        }
    }

    fun initLocalCalendarAlarmManager(context: Context) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val millis = (settings.getSetting(Settings.serverSyncTime, 5.0f) * 60 * 1000).toLong()
                val alarmManager = getAlarmManager(context)
                val intent = Intent(context, LocalSyncReceiver::class.java)
                val pIntent = PendingIntent.getBroadcast(context, 0, intent, PendingIntent.FLAG_UPDATE_CURRENT or FLAG_MUTABLE)

                if(millis == 0L) {
                    alarmManager.cancel(pIntent)
                } else {
                    alarmManager.cancel(pIntent)
                    alarmManager.setRepeating(AlarmManager.RTC_WAKEUP, System.currentTimeMillis(), millis, pIntent)
                }
            } catch(ex: Exception) {
                super.printException(ex, authentication)
            }
        }
    }

    fun cancelLocalCalendarAlarmManager(context: Context) {
        viewModelScope.launch {
            try {
                val alarmManager = getAlarmManager(context)
                val intent = Intent(context, LocalSyncReceiver::class.java)
                val pIntent = PendingIntent.getBroadcast(context, 0, intent, PendingIntent.FLAG_UPDATE_CURRENT or FLAG_MUTABLE)
                alarmManager.cancel(pIntent)
            } catch(ex: Exception) {
                super.printException(ex, authentication)
            }
        }
    }

    private fun getAlarmManager(context: Context): AlarmManager {
        return context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    }

    private fun getBroadcastIntent(context: Context, receiver: ResultReceiver? = null): PendingIntent {
        val intent = Intent(context, ServerSyncReceiver::class.java)
        if(receiver != null) {
            intent.putExtra("receiver", receiver)
        }
        return PendingIntent.getBroadcast(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or FLAG_MUTABLE
        )
    }
}