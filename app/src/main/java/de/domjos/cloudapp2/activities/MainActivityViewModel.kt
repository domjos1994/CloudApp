package de.domjos.cloudapp2.activities

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import de.domjos.cloudapp2.components.Screen
import de.domjos.cloudapp2.core.data.Settings
import de.domjos.cloudapp2.core.data.repository.AuthenticationRepository
import de.domjos.cloudapp2.core.data.repository.BookmarkRepository
import de.domjos.cloudapp2.core.data.repository.CalendarRepository
import de.domjos.cloudapp2.core.data.repository.ContactRepository
import de.domjos.cloudapp2.core.data.repository.GroupRepository
import de.domjos.cloudapp2.core.data.repository.RoomRepository
import de.domjos.cloudapp2.core.data.repository.ToDoRepository
import de.domjos.cloudapp2.core.data.repository.UserRepository
import de.domjos.cloudapp2.core.db.model.Authentication
import de.domjos.cloudapp2.core.ui.helper.ConnectivityViewModel
import de.domjos.cloudapp2.sync.repositories.LocalAccountRepository
import de.domjos.cloudapp2.sync.repositories.WorkManagerRepository
import de.domjos.cloudapp2.sync.work.CalDavCalendarWorker
import de.domjos.cloudapp2.sync.work.CalDavToDoWorker
import de.domjos.cloudapp2.sync.work.CarDavWorker
import de.domjos.cloudapp2.sync.work.ChatWorker
import de.domjos.cloudapp2.sync.work.LocalCalendarWorker
import de.domjos.cloudapp2.sync.work.LocalContactWorker
import de.domjos.cloudapp2.sync.work.NoteWorker
import de.domjos.cloudapp2.sync.work.NotificationWorker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.firstOrNull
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
    private val userRepository: UserRepository,
    private val groupRepository: GroupRepository,
    private val settings: Settings,
    private val workManagerRepository: WorkManagerRepository,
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
    val isEmulator: StateFlow<Boolean>
        field = MutableStateFlow(authenticationRepository.isEmulator())

    val canShowAdministration: StateFlow<Boolean>
        field = MutableStateFlow(false)

    fun insertIfExists(onSelectedChange: (Authentication) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                authenticationRepository
                    .createDebugAccountsIfInEmulatorAndNotExists(onSelectedChange)
            } catch (ex: Exception) {
                super.printException(ex, this.javaClass)
            }
        }
    }

    private var initialized = false

    fun initWorkers(context: Context) {
        if (initialized) return
        initialized = true

        viewModelScope.launch {
            try {
                val millis = (settings.getSetting(Settings.serverSyncTime, 5.0f) * 60 * 1000).toLong()
                workManagerRepository.init()

                workManagerRepository.addPeriodicalRequest(
                    worker = CalDavCalendarWorker::class.java,
                    interval = millis, name = CalDavCalendarWorker.NAME, needsInternet = true
                )
                workManagerRepository.addPeriodicalRequest(
                    worker = CalDavToDoWorker::class.java,
                    interval = millis, name = CalDavToDoWorker.NAME, needsInternet = true
                )
                workManagerRepository.addPeriodicalRequest(
                    worker = CarDavWorker::class.java,
                    interval = millis, name = CarDavWorker.NAME, needsInternet = true
                )
                workManagerRepository.addPeriodicalRequest(
                    worker = NoteWorker::class.java,
                    interval = millis, name = NoteWorker.NAME, needsInternet = true
                )
                workManagerRepository.addPeriodicalRequest(
                    worker = NotificationWorker::class.java,
                    interval = millis, name = NotificationWorker.NAME, needsInternet = true
                )

                val sync = authentication.value?.localSync
                if(ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_CONTACTS) == PackageManager.PERMISSION_GRANTED && (sync == 1 || sync == 2)) {
                    workManagerRepository.addPeriodicalRequest(
                        worker = LocalContactWorker::class.java,
                        interval = millis, name = LocalContactWorker.NAME, needsInternet = true
                    )
                }
                if(ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_CALENDAR) == PackageManager.PERMISSION_GRANTED && (sync == 1 || sync == 3)) {
                    workManagerRepository.addPeriodicalRequest(
                        worker = LocalCalendarWorker::class.java,
                        interval = millis, name = LocalCalendarWorker.NAME, needsInternet = true
                    )
                }

                if(ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) {
                    workManagerRepository.addPeriodicalRequest(
                        worker = ChatWorker::class.java,
                        interval = millis,
                        name = ChatWorker.NAME,
                        needsInternet = true
                    )
                }
            } catch (ex: Exception) {
                super.printException(ex, this.javaClass)
            }
        }
    }

    fun checkWorking(name: String?, owner: LifecycleOwner, onWorking: () -> Unit, onFinish: () -> Unit) {
        viewModelScope.launch {
            try {
                if(name != null) {
                    workManagerRepository.onProgressChanged(
                        name,
                        owner,
                        onProgress = {_,_->},
                        onStateChanged = {
                            if(it) {
                                onFinish()
                            } else {
                                onWorking()
                            }
                        }
                    )
                }
            } catch (ex: Exception) {
                super.printException(ex, this.javaClass)
            }
        }
    }

    fun startWorker(name: String?) {
        viewModelScope.launch {
            try {
                if(name != null) {
                    workManagerRepository.restartRequest(name)
                }
            } catch (ex: Exception) {
                super.printException(ex, this.javaClass)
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
                    (isConnected || apps.isNotEmpty()) && apps.contains(key)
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

                canShowAdministration.value = isConnected
            } catch (ex: Exception) {
                super.printException(ex, this.javaClass)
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
                    userRepository.changeAccount(auth)
                    groupRepository.changeAccount(auth)
                }
            } catch (ex: Exception) {
                super.printException(ex, this.javaClass)
            }
        }
    }

    fun createAccountsIfNotExists() {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                authenticationRepository.authentications.firstOrNull()?.forEach { authentication ->
                    localAccountRepository.insertLocalAccount(authentication)
                }
            } catch (ex: Exception) {
                super.printException(ex, this.javaClass)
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
                super.printException(ex, this.javaClass)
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
                super.printException(ex, this.javaClass)
            }
        }
    }

    fun hasAuthentications(): Boolean {
        return authenticationRepository.hasAuthentications()
    }
}