/*
 * Copyright (c) 2025 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.rest.requests.chats

import de.domjos.cloudapp2.core.db.model.Authentication
import de.domjos.cloudapp2.core.rest.model.msg.InputMessage
import de.domjos.cloudapp2.core.rest.model.msg.Message
import de.domjos.cloudapp2.core.rest.model.msg.OCSObject
import de.domjos.cloudapp2.core.rest.base.BasicRequest
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.jsonObject
import okhttp3.Credentials

/**
 * Request to Chat with a User by Room-Token
 * @param authentication the Authentication
 * @author Dominic Joas
 */
class ChatRequest(private var authentication: Authentication?) : BasicRequest(authentication, "/ocs/v2.php/apps/spreed/api/v1/") {

    /**
     * Gets a list of chats
     * @return List of chats
     */
    @Throws(Exception::class)
    fun getChats(token: String, limit: Int = 100, lastKnownMessageId: Int? = null): List<Message> {
        val msgId = if(lastKnownMessageId != null) "&lastKnownMessageId=$lastKnownMessageId" else ""

        val request = buildRequest("chat/$token?lookIntoFuture=1&limit=$limit&format=json$msgId", "get", null)

        client.newCall(request!!).execute().use { response ->

            // string to object
            val content = response.body.string()
            val ocs =  super.json.decodeFromString<OCSObject>(content)

            // check status
            if(ocs.ocs.meta.statuscode==200) {
                val chats = ocs.ocs.data.toList().map { msg ->
                    try {
                        val data = msg.messageParameters
                        if(data != null) {
                            msg.messageParameters?.jsonObject?.forEach { item ->
                                if(item.key == "file") {
                                    val id = item.value.jsonObject["id"].toString()
                                    val link =
                                        "${authentication?.url}/index.php/core/preview?fileId=$id"
                                    val auth = Credentials.basic(
                                        authentication?.userName ?: "",
                                        authentication?.password ?: ""
                                    )
                                    msg.message = msg.message.replace("{file}", "$link|$auth")
                                } else {
                                    try {
                                        msg.message = msg.message.replace("{${item.key}}", item.value.jsonObject["name"]?.toString() ?: "")
                                    } catch (_: Exception) {}
                                }
                            }
                        }
                    } catch (_: Exception) {}
                    msg
                }


                if(chats.isNotEmpty()) {
                    val id = chats.last().id

                    // build request
                    this.readChats(token, id)
                }
                return chats
            } else {
                throw Exception(ocs.ocs.meta.message)
            }
        }
    }

    @Throws(Exception::class)
    private fun readChats(token: String, id: Int) {

        val data = Tmp(id)
        val mp = mapOf(Pair("X-Chat-Last-Common-Read", "$id"))
        val request = buildRequest("chat/$token/read", "post", super.json.encodeToString(data), mp)

        super.client.newCall(request!!).execute().use { response ->

            if(response.code == 200) {
                return
            }
        }
    }

    @Serializable
    private data class Tmp(val lastReadMessage: Int?)

    /**
     * Write a new chat message
     * @param token Token of the Room
     * @param message message
     * @return List of Messages
     */
    @Throws(Exception::class)
    fun insertChats(token: String, message: String, limit: Int = 100, lastKnownMessageId: Int? = null): List<Message> {

        // build request
        val inputMessage = InputMessage(message)
        val request = buildRequest("chat/$token?format=json", "post", super.json.encodeToString(inputMessage))

        client.newCall(request!!).execute().use { response ->

            // check status
            if(response.code == 201) {
                val chats = getChats(token, limit, lastKnownMessageId)

                // build request
                this.readChats(token, chats.last().id)
                return chats
            }
            return listOf()
        }
    }

    /**
     *
     */
    @Throws(Exception::class)
    fun updateChats(token: String, id: String, message: String, limit: Int = 100, lastKnownMessageId: Int? = null): List<Message> {

        // build request
        val inputMessage = InputMessage(message)
        val request = buildRequest("chat/$token/$id?format=json", "put", super.json.encodeToString(inputMessage))

        client.newCall(request!!).execute().use { response ->

            // check status
            if(response.code == 200) {
                val chats = getChats(token, limit, lastKnownMessageId)

                // build request
                this.readChats(token, chats.last().id)
                return chats
            }
            return listOf()
        }
    }
}