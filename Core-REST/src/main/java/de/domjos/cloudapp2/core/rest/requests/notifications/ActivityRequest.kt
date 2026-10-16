/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.rest.requests.notifications

import de.domjos.cloudapp2.core.db.model.Authentication
import de.domjos.cloudapp2.core.rest.base.BasicRequest
import de.domjos.cloudapp2.core.rest.model.notifications.Notification
import de.domjos.cloudapp2.core.rest.model.provisioning.ProvisioningException
import de.domjos.cloudapp2.core.rest.model.provisioning.ProvisioningMeta
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long

class ActivityRequest(authentication: Authentication) : BasicRequest(authentication, "/ocs/v2.php/apps/activity/api/v2")  {

    /**
     * Get All activities
     *
     * @throws ProvisioningException
     *
     * @return Flow of List of Notifications
     */
    @Throws(ProvisioningException::class)
    fun getActivities(): Flow<List<Notification>> {

        val request = buildRequest("/activity/all?format=json", "GET", null)

        return flow {
            if(request != null) {
                client.newCall(request).execute().use { response ->
                    if(response.code == 200) {
                        val element = json.parseToJsonElement(response.body.string())
                        if(element is JsonObject) {
                            if(element.contains("ocs")) {
                                val ocs = element.getValue("ocs")

                                if(ocs.jsonObject.contains("data")) {
                                    val data = ocs.jsonObject.getValue("data").jsonArray

                                    val notifications = mutableListOf<Notification>()
                                    data.forEach { element ->
                                        var notification: Notification? = null
                                        if(element is JsonObject) {
                                            try {
                                                notification = Notification(
                                                    notification_id = element.getValue("activity_id").jsonPrimitive.long,
                                                    app = element.getValue("app").jsonPrimitive.toString(),
                                                    user = element.getValue("user").jsonPrimitive.toString(),
                                                    datetime = element.getValue("datetime").jsonPrimitive.toString(),
                                                    object_type = element.getValue("type").jsonPrimitive.toString(),
                                                    subject = element.getValue("subject").jsonPrimitive.toString(),
                                                    actions = arrayOf(),
                                                    message = element.getValue("message").jsonPrimitive.toString(),
                                                    link = element.getValue("link").jsonPrimitive.toString(),
                                                    icon = element.getValue("icon").jsonPrimitive.toString(),
                                                    object_id = element.getValue("object_id").jsonPrimitive.toString(),
                                                    shouldNotify = false
                                                ).apply { isFromActivity = true  }
                                            } catch (_: Exception) {}
                                        }
                                        if(notification != null) {
                                            notifications.add(notification)
                                        }
                                    }
                                    emit(notifications)
                                }
                            }
                        }
                    } else {
                        throw ProvisioningException(ProvisioningMeta(response.message, response.code, response.message))
                    }
                }
            }
        }
    }

    /**
     * Get Own activities
     *
     * @throws ProvisioningException
     *
     * @return Flow of List of Notifications
     */
    @Throws(ProvisioningException::class)
    fun getOwnActivities(): Flow<List<Notification>> {

        val request = buildRequest("/activity/self?format=json", "GET", null)

        return flow {
            if(request != null) {
                client.newCall(request).execute().use { response ->
                    if(response.code == 200) {
                        val element = json.parseToJsonElement(response.body.string())
                        if(element is JsonObject) {
                            if(element.contains("ocs")) {
                                val ocs = element.getValue("ocs")

                                if(ocs.jsonObject.contains("data")) {
                                    val data = ocs.jsonObject.getValue("data").jsonArray

                                    val notifications = mutableListOf<Notification>()
                                    data.forEach { element ->
                                        var notification: Notification? = null
                                        if(element is JsonObject) {
                                            try {
                                                notification = Notification(
                                                    notification_id = element.getValue("activity_id").jsonPrimitive.long,
                                                    app = element.getValue("app").jsonPrimitive.toString(),
                                                    user = element.getValue("user").jsonPrimitive.toString(),
                                                    datetime = element.getValue("datetime").jsonPrimitive.toString(),
                                                    object_type = element.getValue("type").jsonPrimitive.toString(),
                                                    subject = element.getValue("subject").jsonPrimitive.toString(),
                                                    actions = arrayOf(),
                                                    message = element.getValue("message").jsonPrimitive.toString(),
                                                    link = element.getValue("link").jsonPrimitive.toString(),
                                                    icon = element.getValue("icon").jsonPrimitive.toString(),
                                                    object_id = element.getValue("object_id").jsonPrimitive.toString(),
                                                    shouldNotify = false
                                                ).apply { isFromActivity = true  }
                                            } catch (_: Exception) {}
                                        }
                                        if(notification != null) {
                                            notifications.add(notification)
                                        }
                                    }
                                    emit(notifications)
                                }
                            }
                        }
                    } else {
                        throw ProvisioningException(ProvisioningMeta(response.message, response.code, response.message))
                    }
                }
            }
        }
    }
}