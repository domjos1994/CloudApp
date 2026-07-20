/*
 * Copyright (c) 2025 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.rest.requests.chat

import de.domjos.cloudapp2.core.rest.RESTException
import de.domjos.cloudapp2.core.rest.model.room.OCSObject
import de.domjos.cloudapp2.core.rest.model.room.Room
import de.domjos.cloudapp2.core.rest.model.room.RoomInput
import de.domjos.cloudapp2.core.rest.base.BasicRequest
import de.domjos.cloudapp2.core.db.model.Authentication
import de.domjos.cloudapp2.core.rest.model.room.JSONTokenResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

/**
 * Class to getting, adding, updating and deleting rooms
 * @param authentication The Authentication-Item
 * @author Dominic Joas
 */
class RoomRequest(private val authentication: Authentication?) : BasicRequest(authentication, "/ocs/v2.php/apps/spreed/api/v4/") {
    private val unauthorized = "Unauthorized"
    private val requestProblem = "RequestProblem"

    /**
     * Returns a Flow with a list of Rooms
     * @return Flow with list of Rooms
     */
    @Throws(RESTException::class)
    fun getRooms(): Flow<List<Room>> {

        // send request
        val request = buildRequest("room?format=json", "get", null)

        return flow {
            if (request != null) {
                client.newCall(request).execute().use { response ->
                    try {

                        // body to object
                        val content = response.body.string()
                        val ocs = super.json.decodeFromString<OCSObject>(content)

                        // check status
                        if (ocs.ocs.meta.statuscode == 200) {

                            // get avatar
                            val req = AvatarRequest(authentication)
                            val lst = ocs.ocs.data.toList()
                            for (i in 0..<lst.count()) {
                                lst[i].icon = req.getAvatar(lst[i].token)
                            }
                            emit(ocs.ocs.data.toList())

                        } else {
                            throw RESTException(ocs.ocs.meta.message, 401, unauthorized)
                        }
                    } catch (ex: Exception) {
                        throw RESTException(ex.message ?: "", 600, requestProblem)
                    }
                }
            }
        }
    }

    /**
     * Adds a new Room
     * @param input Room-Item
     */
    @Throws(RESTException::class)
    fun addRoom(input: RoomInput): String {
        // send request
        val request = buildRequest("room?format=json", "post", super.json.encodeToString(input))

        if(request != null) {
            client.newCall(request).execute().use { response ->

                if (response.code < 400) {

                    // body to object
                    val result =
                        super.json.decodeFromString<JSONTokenResult>(response.body.string())

                    // check status
                    val meta = result.ocs.meta
                    return if (meta.statuscode > 201) {
                        ""
                    } else {
                        result.ocs.data.token
                    }
                } else {
                    throw RESTException(response.message, response.code, response.message)
                }
            }
        }
        return ""
    }



    /**
     * Rename a Room
     * @param token Token of Room
     * @param name new Name
     */
    @Throws(RESTException::class)
    fun renameRoom(token: String, name: String) {
        // send body
        val body = "{\"roomName\": \"$name\"}"
        val request = buildRequest("room/$token?format=json", "put", body)

        if(request != null) {
            client.newCall(request).execute().use { response ->

                if (response.code < 400) {

                    // body to object
                    val result = super.json.decodeFromString<JSONResult>(response.body.string())

                    // check status
                    val meta = result.ocs.meta
                    if (meta.statuscode >= 400) {
                        throw RESTException(meta.message, meta.statuscode, meta.status)
                    }
                } else {
                    throw RESTException(response.message, response.code, response.message)
                }
            }
        }
    }

    /**
     * Update description of a Room
     * @param token Token of Room
     * @param description new Description
     */
    @Throws(RESTException::class)
    fun updateDescription(token: String, description: String) {
        // send body
        val body = "{\"description\": \"$description\"}"
        val request = buildRequest("room/$token/description?format=json", "put", body)

        if(request != null) {
            client.newCall(request).execute().use { response ->

                if (response.code < 400) {

                    // body to object
                    val result = super.json.decodeFromString<JSONResult>(response.body.string())

                    // check status
                    val meta = result.ocs.meta
                    if (meta.statuscode >= 400) {
                        throw RESTException(meta.message, meta.statuscode, meta.status)
                    }
                } else {
                    throw RESTException(response.message, response.code, response.message)
                }
            }
        }
    }

    /**
     * Update password of a Room
     * @param token Token of Room
     * @param password new Description
     */
    @Throws(RESTException::class)
    fun updatePassword(token: String, password: String) {
        // send body
        val body = "{\"password\": \"$password\"}"
        val request = buildRequest("room/$token/password?format=json", "put", body)

        if(request != null) {
            client.newCall(request).execute().use { response ->

                if (response.code < 400) {

                    // body to object
                    val result = super.json.decodeFromString<JSONResult>(response.body.string())

                    // check status
                    val meta = result.ocs.meta
                    if (meta.statuscode >= 400) {
                        throw RESTException(meta.message, meta.statuscode, meta.status)
                    }
                } else {
                    throw RESTException(response.message, response.code, response.message)
                }
            }
        }
    }

    /**
     * Delete Room
     * @param token Token of Room
     */
    @Throws(RESTException::class)
    fun deleteRoom(token: String) {
        val request = buildRequest("room/$token?format=json", "delete", null)

        if(request != null) {
            client.newCall(request).execute().use { response ->

                if (response.code < 400) {

                    // body to object
                    val result = super.json.decodeFromString<JSONResult>(response.body.string())

                    // check status
                    val meta = result.ocs.meta
                    if (meta.statuscode >= 400) {
                        throw RESTException(meta.message, meta.statuscode, meta.status)
                    }
                } else {
                    throw RESTException(response.message, response.code, response.message)
                }
            }
        }
    }

    /**
     * Remove from Conversation
     * @param token Token of Room
     */
    @Throws(RESTException::class)
    fun removeFromConversation(token: String) {
        val request = buildRequest("room/$token/participants/self?format=json", "delete", null)

        if(request != null) {
            client.newCall(request).execute().use { response ->

                if (response.code < 400) {

                    // body to object
                    val result = super.json.decodeFromString<JSONResult>(response.body.string())

                    // check status
                    val meta = result.ocs.meta
                    if (meta.statuscode >= 400) {
                        throw RESTException(meta.message, meta.statuscode, meta.status)
                    }
                } else {
                    throw RESTException(response.message, response.code, response.message)
                }
            }
        }
    }
}