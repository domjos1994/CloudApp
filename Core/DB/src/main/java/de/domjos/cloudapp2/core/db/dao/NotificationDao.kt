/*
 * Copyright (c) 2025 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.db.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import de.domjos.cloudapp2.core.db.model.notifications.Action
import de.domjos.cloudapp2.core.db.model.notifications.Notification

/**
 * Dao for working with notifications
 * @property getAll
 * @property getActions
 * @property insertNotification
 * @property insertAction
 * @property deleteNotifications
 */
@Dao
interface NotificationDao {

    /**
     * Get all notifications
     * @param authId id of authentication
     * @return list of notifications
     */
    @Query("SELECT * FROM notifications WHERE authId=:authId")
    fun getAll(authId: Long): List<Notification>

    /**
     * Get all actions
     * @param id id of notification
     * @return list of actions
     */
    @Query("SELECT * FROM actions WHERE notificationId=:id")
    fun getActions(id: Long): List<Action>

    /**
     * Insert a new notification
     * @param notification the notification-object
     * @return the id
     */
    @Insert
    fun insertNotification(notification: Notification): Long

    /**
     * Insert a new action
     * @param action the action-object
     * @return the id
     */
    @Insert
    fun insertAction(action: Action): Long

    /**
     * Delete all notifications
     * @param authId id of authentication
     */
    @Query("DELETE FROM notifications WHERE authId=:authId")
    fun deleteNotifications(authId: Long)

    @Delete
    fun deleteActions(action: Action)

    /**
     * Delete all activities
     * @param authId id of authentication
     */
    @Query("DELETE FROM notifications WHERE authId=:authId and activity=1")
    fun deleteActivities(authId: Long)
}