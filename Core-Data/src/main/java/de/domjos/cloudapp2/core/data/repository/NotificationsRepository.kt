package de.domjos.cloudapp2.core.data.repository

import de.domjos.cloudapp2.core.db.dao.AuthenticationDAO
import de.domjos.cloudapp2.core.db.dao.NotificationDao
import de.domjos.cloudapp2.core.db.model.notifications.Action
import de.domjos.cloudapp2.core.db.model.notifications.Notification
import de.domjos.cloudapp2.core.rest.requests.notifications.NotificationRequest
import kotlinx.coroutines.flow.count
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import javax.inject.Inject
import kotlin.collections.forEach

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
            if(hasInternet) {
                runBlocking {
                    val notificationRequest = NotificationRequest(authenticationDAO.getSelectedItem())
                    val restNotifications = notificationRequest.getNotifications()
                    if(restNotifications.count() != 0) {
                        val first = restNotifications.first()
                        notificationDao.deleteNotifications(id)

                        first.forEach { restNotification ->
                            val n = Notification(
                                id = 0,
                                notificationId = restNotification.notification_id,
                                app = restNotification.app,
                                user = restNotification.user,
                                datetime = restNotification.datetime,
                                objectType = restNotification.object_type,
                                objectId = restNotification.object_id,
                                subject = restNotification.subject,
                                message = restNotification.message,
                                link = restNotification.link,
                                icon = restNotification.icon,
                                shouldNotify = restNotification.shouldNotify,
                                authId = id
                            )
                            n.id = notificationDao.insertNotification(n)

                            restNotification.actions.forEach { a ->
                                notificationDao.insertAction(
                                    Action(
                                        id = 0,
                                        label = a.label,
                                        link = a.link,
                                        type = a.type,
                                        primary = a.primary,
                                        notificationId = n.id
                                    )
                                )
                            }

                        }
                    }
                }
            }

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
            return if(notification.icon.lowercase().startsWith("http")) {
                notification.icon
            } else {
                "${authenticationDAO.getSelectedItem()?.url}/${notification.icon}"
            }
        }
    }
}