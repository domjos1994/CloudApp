package de.domjos.cloudapp2.core.data.repository

import de.domjos.cloudapp2.core.db.dao.AuthenticationDAO
import de.domjos.cloudapp2.core.db.dao.NotificationDao
import de.domjos.cloudapp2.core.db.model.notifications.Notification
import javax.inject.Inject

interface NotificationsRepository {
    fun reload(hasInternet: Boolean): List<Notification>
    fun getFullLink(notification: Notification): String
    fun hasAuthentications(): Boolean
}

class DefaultNotificationsRepository @Inject constructor(
    private val authenticationDAO: AuthenticationDAO,
    private val notificationDao: NotificationDao
) : NotificationsRepository {

    override fun reload(hasInternet: Boolean): List<Notification> {
        val id = authenticationDAO.getSelectedItem()?.id ?: 0L

        if(id != 0L) {
            var notifications = notificationDao.getAll(id)
            notifications = notifications.map { notification ->
                notification.actions.addAll(notificationDao.getActions(notification.id))
                notification
            }
            return notifications
        }
        return listOf()
    }

    override fun hasAuthentications(): Boolean {
        return authenticationDAO.selected()!=0L
    }


    override fun getFullLink(notification: Notification): String {
        return if(notification.icon == "") {
            ""
        } else {
            val icon = notification.icon.replace("\"", "")

            if(icon.lowercase().startsWith("http")) {
                icon
            } else {
                "${authenticationDAO.getSelectedItem()?.url}/${icon}"
            }
        }
    }
}