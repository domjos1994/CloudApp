/*
 * Copyright (c) 2025 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.features.notification.screens

import android.graphics.BitmapFactory
import java.util.Date
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.Icon
import androidx.compose.ui.graphics.asImageBitmap
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import de.domjos.cloudapp2.core.data.Settings
import de.domjos.cloudapp2.core.data.repository.NotificationsRepository
import de.domjos.cloudapp2.core.db.dao.AuthenticationDAO
import de.domjos.cloudapp2.core.db.dao.CalendarEventDAO
import de.domjos.cloudapp2.core.db.dao.ContactDAO
import de.domjos.cloudapp2.features.notification.model.NotificationItem
import de.domjos.cloudapp2.core.db.model.notifications.Notification
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.Locale
import javax.inject.Inject
import de.domjos.cloudapp2.core.ui.helper.ConnectivityViewModel
import de.domjos.cloudapp2.core.data.repository.stringToTimeSpan
import de.domjos.cloudapp2.features.notification.model.NotificationFilter
import java.io.File
import java.text.SimpleDateFormat

@HiltViewModel
class NotificationViewModel @Inject constructor(
    private val notificationsRepository: NotificationsRepository,
    private val authenticationDAO: AuthenticationDAO,
    private val calendarEventDAO: CalendarEventDAO,
    private val contactDAO: ContactDAO,
    private val settings: Settings
): ConnectivityViewModel() {
    private val _serverNotifications = MutableStateFlow(listOf<NotificationItem>())
    val serverNotifications: StateFlow<List<NotificationItem>> get() = _serverNotifications
    private val _appNotifications = MutableStateFlow(listOf<NotificationItem>())
    val appNotifications: StateFlow<List<NotificationItem>> get() = _appNotifications
    private val _filter = MutableStateFlow(NotificationFilter.ALL)
    val filter: StateFlow<NotificationFilter> get() = _filter

    private val _loading = MutableStateFlow(false)
    val loading: StateFlow<Boolean> get() = _loading


    override fun init() {
        loadSettings()
        reload()
    }

    fun loadSettings() {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                _filter.value = NotificationFilter
                    .valueOf(
                        settings.getSetting(Settings.notificationSettingsKey, NotificationFilter.ALL.name)
                    )
            } catch (_: Exception) { _filter.value = NotificationFilter.NONE }
        }
    }

    fun updateSettings(filter: NotificationFilter) {
        viewModelScope.launch(Dispatchers.IO) {
            settings.setSetting(Settings.notificationSettingsKey, filter.name)
            loadSettings()
        }
    }

    fun reload() {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                _loading.value = true

                if(_filter.value == NotificationFilter.ALL || _filter.value == NotificationFilter.SERVER) {
                    val lst = mutableListOf<NotificationItem>()
                    notificationsRepository.reload(super.isConnected()).forEach { item ->
                        lst.add(
                            NotificationItem(
                                type = NotificationItem.Type.Server,
                                notification = item,
                                icon = null,
                                imageBitmap = null,
                                img = {}
                            )
                        )
                    }
                    _serverNotifications.value = lst
                } else {
                    _serverNotifications.value = listOf()
                }
                if(_filter.value == NotificationFilter.ALL || _filter.value == NotificationFilter.APP) {
                    val lst = mutableListOf<NotificationItem>()
                    val days = settings.getSetting(Settings.notificationTimeKey, 7.0f)
                    val calendar = Calendar.getInstance()
                    calendar.set(Calendar.HOUR, 0)
                    calendar.set(Calendar.MINUTE, 0)
                    calendar.set(Calendar.SECOND, 0)
                    calendar.set(Calendar.MILLISECOND, 0)
                    val startTime = calendar.time.time
                    calendar.add(Calendar.DAY_OF_MONTH, days.toInt())
                    val endTime = calendar.time.time

                    var contacts = contactDAO.getAll(authenticationDAO.getSelectedItem()?.id ?: 0)
                    contacts = contacts.filter { if(it.birthDay != null) it.birthDay?.time!! in startTime..endTime else false}
                    var events = calendarEventDAO.getAll(authenticationDAO.getSelectedItem()?.id ?: 0)
                    try {
                        events = events.filter {
                            (it.from.after(Date(startTime)) || it.from == Date(startTime)) &&
                            (it.from.before(Date(endTime)) || it.from == Date(endTime))
                        }
                    } catch(_: Exception) {}

                    var format = "yyyy-MM-dd"
                    if(Locale.getDefault() == Locale.GERMANY) {
                        format = "dd.MM.yyyy"
                    }
                    val sdf = SimpleDateFormat(format, Locale.getDefault())

                    contacts.forEach {
                        val description = sdf.format(it.birthDay!!)
                        lst.add(NotificationItem(
                            type = NotificationItem.Type.App,
                            date = it.birthDay!!,
                            title = "${it.givenName} ${it.familyName?:""}".trim(),
                            description = description,
                            imageBitmap = null,
                            icon = null,
                            img = {Icon(imageVector = Icons.Filled.AccountCircle, contentDescription = description)}
                        ))
                    }


                    events.forEach {
                        val ts = stringToTimeSpan(it.from, it.to)
                        val description = "${it.title}: $ts".trim()

                        val localPath = it.attachmentPathLocal
                        val imageFile = if (!localPath.isNullOrEmpty()) File(localPath) else null

                        val imageBitmap = if (imageFile != null && imageFile.exists()) {
                            try {
                                val data = imageFile.readBytes()
                                BitmapFactory.decodeByteArray(data, 0, data.size)?.asImageBitmap()
                            } catch (_: Exception) {
                                null
                            }
                        } else {
                            null
                        }

                        lst.add(NotificationItem(
                            type = NotificationItem.Type.App,
                            date = try {it.from} catch (_: Exception) {Date()},
                            title = it.title,
                            description = description,
                            icon = if(it.attachmentPathLocal?.isNotEmpty() == true) { Icons.Filled.DateRange } else {null},
                            imageBitmap = imageBitmap,
                            img = {color -> Icon(imageVector = Icons.Filled.DateRange, contentDescription = description, tint = color)}
                        ))
                    }
                    _appNotifications.value = lst
                } else {
                    _appNotifications.value = listOf()
                }
            } catch (ex: Exception) {
                printException(ex, this)
            } finally {
                _loading.value = false
            }
        }
    }

    fun getFullIconLink(notification: Notification): String {
        return notificationsRepository.getFullLink(notification)
    }

    fun hasAuthentications(): Boolean {
        return notificationsRepository.hasAuthentications()
    }
}