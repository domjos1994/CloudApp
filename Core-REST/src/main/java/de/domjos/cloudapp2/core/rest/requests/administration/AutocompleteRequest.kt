/*
 * Copyright (c) 2024 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.rest.requests.administration

import de.domjos.cloudapp2.core.rest.model.shares.Types
import de.domjos.cloudapp2.core.db.model.Authentication
import de.domjos.cloudapp2.core.rest.base.BasicRequest
import de.domjos.cloudapp2.core.rest.model.autocomplete.Item
import de.domjos.cloudapp2.core.rest.model.autocomplete.OCSObject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

/**
 * Takes Types and a text and autocompletes it by REST-Server-Data
 * @author Dominic Joas
 */
class AutocompleteRequest(authentication: Authentication?, private var force: Boolean = false) : BasicRequest(authentication, "/ocs/v2.php/core/autocomplete/") {



    /**
     * This function takes an type and a text and autocompletes the data
     * by returning a list of possible items
     * @param type The Type-Enum
     * @param text The text
     * @return a flow with a list of items
     */
    @Throws(Exception::class)
    fun getItem(type: Types, text: String): Flow<List<String>> {
        if(force || text != lastText) {
            groups = listOf()
            users = listOf()
            force = false
        }
        lastText = text

        if(type == Types.User) {
            if(users.isNotEmpty()) {
                return flow {
                    emit(
                        users
                            .filter { it.label.lowercase().contains(text.lowercase()) }
                            .map { it.label }
                    )
                }
            } else {
                // create request
                val request = buildRequest("get?search=$text&shareTypes[]=${type.value}&format=json", "get", null)

                // create flow with the returning data
                return flow {
                    if(request!=null) {
                        client.newCall(request).execute().use { response ->
                            val content = response.body.string()
                            val ocsObject =  super.json.decodeFromString<OCSObject>(content)
                            if(ocsObject.ocs.meta.statuscode == 200) {
                                emit(ocsObject.ocs.data.toList().map { it.label })
                            }
                        }
                    }
                }
            }
        } else if(type == Types.Group) {
            if(groups.isNotEmpty()) {
                return flow {
                    emit(
                        groups
                            .filter { it.label.lowercase().contains(text.lowercase()) }
                            .map { it.label }
                    )
                }
            } else {
                // create request
                val request = buildRequest("get?search=$text&shareTypes[]=${type.value}&format=json", "get", null)

                // create flow with the returning data
                return flow {
                    if(request!=null) {
                        client.newCall(request).execute().use { response ->
                            val content = response.body.string()
                            val ocsObject =  super.json.decodeFromString<OCSObject>(content)
                            if(ocsObject.ocs.meta.statuscode == 200) {
                                emit(ocsObject.ocs.data.toList().map { it.label })
                            }
                        }
                    }
                }
            }
        } else {
            if(users.isNotEmpty()) {
                return flow {
                    emit(
                        users
                            .filter { it.label.lowercase().contains(text.lowercase()) }
                            .map { it.label }
                    )
                }
            } else {
                // create request
                val request = buildRequest("get?search=$text&shareTypes[]=${type.value}&format=json", "get", null)

                // create flow with the returning data
                return flow {
                    if(request!=null) {
                        client.newCall(request).execute().use { response ->
                            val content = response.body.string()
                            val ocsObject =  super.json.decodeFromString<OCSObject>(content)
                            if(ocsObject.ocs.meta.statuscode == 200) {
                                emit(ocsObject.ocs.data.toList().map { it.label })
                            }
                        }
                    }
                }
            }
        }
    }

    @Throws(Exception::class)
    fun getUsers(): Flow<List<Item>> {
        if(force) {
            groups = listOf()
            users = listOf()
            force = false
        }

        if(users.isNotEmpty()) {
            return flow { emit(users) }
        } else {
            // create request
            val request = buildRequest("get?search=&shareTypes[]=0&format=json", "get", null)

            // create flow with the returning data
            return flow {
                if(request!=null) {
                    client.newCall(request).execute().use { response ->
                        val content = response.body.string()
                        val ocsObject =  super.json.decodeFromString<OCSObject>(content)
                        if(ocsObject.ocs.meta.statuscode == 200) {
                            users = ocsObject.ocs.data.toList()
                            emit(users)
                        }
                    }
                }
            }
        }
    }

    @Throws(Exception::class)
    fun getGroups(): Flow<List<Item>> {
        if(force) {
            groups = listOf()
            users = listOf()
            force = false
        }

        if(groups.isNotEmpty()) {
            return flow { emit(groups) }
        } else {
            // create request
            val request = buildRequest("get?search=&shareTypes[]=1&format=json", "get", null)

            // create flow with the returning data
            return flow {
                if(request!=null) {
                    client.newCall(request).execute().use { response ->
                        val content = response.body.string()
                        val ocsObject =  super.json.decodeFromString<OCSObject>(content)

                        if(ocsObject.ocs.meta.statuscode == 200) {
                            groups = ocsObject.ocs.data.toList()
                            emit(groups)
                        }
                    }
                }
            }
        }
    }

    companion object {
        private var users: List<Item> = listOf()
        private var groups: List<Item> = listOf()
        private var lastText = ""
    }
}