/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.data.sync

import de.domjos.cloudapp2.core.db.dao.AuthenticationDAO
import de.domjos.cloudapp2.core.db.dao.NotificationDao
import de.domjos.cloudapp2.core.db.model.Authentication
import de.domjos.cloudapp2.core.db.model.notifications.Action
import de.domjos.cloudapp2.core.db.model.notifications.Notification as DBNotification
import de.domjos.cloudapp2.core.rest.model.notifications.Notification as RestNotification
import de.domjos.cloudapp2.core.rest.requests.notifications.ActivityRequest
import de.domjos.cloudapp2.core.rest.requests.notifications.NotificationRequest
import kotlinx.coroutines.flow.firstOrNull
import javax.inject.Inject

class NotificationSyncRepository @Inject constructor(
    private val authenticationDAO: AuthenticationDAO,
    private val notificationDao: NotificationDao
): ASyncRepository {
    private var authentication: Authentication? = null

    private val notifications =  mutableListOf<RestNotification>()
    private val activities =  mutableListOf<RestNotification>()

    override suspend fun loadDatabase(
        onStart: suspend () -> Unit,
        onEnd: suspend () -> Unit,
        onError: suspend (Exception) -> Unit
    ) {
        onStart()

        try {
            this.authentication = authenticationDAO.getSelectedItem()

            if(this.authentication != null) {
                this.notificationDao.deleteNotifications(this.authentication?.id ?: 0)
            }
        } catch (ex: Exception) {
            onError(ex)
        } finally {
            onEnd()
        }
    }

    override suspend fun loadServer(
        onStart: suspend () -> Unit,
        onEnd: suspend () -> Unit,
        onUpdate: suspend (Int, Int, String) -> Unit,
        onError: suspend (Exception) -> Unit
    ) {
        onStart()

        try {
            onUpdate(0, 2, "Notifications")
            if(this.authentication != null) {
                this.notifications.clear()
                val notificationRequest = NotificationRequest(this.authentication)
                val tmp = notificationRequest.getNotifications().firstOrNull()
                if(tmp != null) {
                    this.notifications.addAll(tmp)
                }
            }
        } catch (ex: Exception) {
            onError(ex)
        } finally {
            onUpdate(1, 2, "Notifications")
        }

        try {
            onUpdate(1, 2, "activities")
            if(this.authentication != null) {
                this.activities.clear()
                val activityRequest = ActivityRequest(this.authentication!!)
                val tmp = activityRequest.getActivities().firstOrNull()
                if(tmp != null) {
                    this.activities.addAll(tmp)
                }
            }
        } catch (ex: Exception) {
            onError(ex)
        } finally {
            onUpdate(1, 2, "activities")
        }
    }

    override suspend fun sync(
        onStart: suspend () -> Unit,
        onEnd: suspend () -> Unit,
        onState: suspend (ASyncRepository.SyncState, ASyncRepository.StateSyncItem, Long) -> Unit,
        onError: suspend (Exception) -> Unit
    ) {
        onStart()

        try {
            if(this.authentication != null) {
                this.notifications
                    .forEach { restNotification ->
                        val item = DBNotification(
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
                            authId = this.authentication?.id ?: 0L
                        )
                        val id = this.notificationDao.insertNotification(item)
                        restNotification.actions.forEach { a ->
                            notificationDao.insertAction(
                                Action(
                                    id = 0,
                                    label = a.label,
                                    link = a.link,
                                    type = a.type,
                                    primary = a.primary,
                                    notificationId = id
                                )
                            )
                        }

                    }
            }
        } catch (ex: Exception) {
            onError(ex)
        }

        try {
            if(this.authentication != null) {
                val items = this.activities
                    .map { restNotification ->
                        DBNotification(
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
                            authId = this.authentication?.id ?: 0L,
                            isActivity = true
                        )
                    }

                items.forEach { item -> this.notificationDao.insertNotification(item) }
            }
        } catch (ex: Exception) {
            onError(ex)
        } finally {
            onEnd()
        }

        onEnd()
    }
}