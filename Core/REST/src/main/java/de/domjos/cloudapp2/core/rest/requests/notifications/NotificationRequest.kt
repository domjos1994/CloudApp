/*
 * Copyright (c) 2024 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.rest.requests.notifications

import de.domjos.cloudapp2.core.rest.model.notifications.Notification
import de.domjos.cloudapp2.core.rest.model.notifications.OCSObject
import de.domjos.cloudapp2.core.db.model.Authentication
import de.domjos.cloudapp2.core.rest.base.BasicRequest

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

/**
 * Getting a list of notifications
 * @see Notification
 * @author Dominic Joas
 * @param authentication The authentication object
 */
class NotificationRequest(authentication: Authentication?) : BasicRequest(authentication, "/ocs/v2.php/apps/notifications/api/v2/")  {

    /**
     * Get a list of notifications
     * @return flow with a list of notifications
     */
    @Throws(Exception::class)
    fun getNotifications(): Flow<List<Notification>> {

        // build request
        val request = buildRequest("notifications?format=json", "get", null)

        return flow {
            if(request!=null) {
                client.newCall(request).execute().use { response ->
                    // string to object
                    val content = response.body.string()
                    val ocs =  super.json.decodeFromString<OCSObject>(content)

                    // check status and return list or throw exception
                    if(ocs.ocs.meta.statuscode==200) {
                        emit(ocs.ocs.data.toList())
                    }
                }
            }
        }
    }
}