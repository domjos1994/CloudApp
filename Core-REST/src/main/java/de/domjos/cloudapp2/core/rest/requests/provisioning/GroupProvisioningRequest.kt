/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.rest.requests.provisioning

import de.domjos.cloudapp2.core.db.model.Authentication
import de.domjos.cloudapp2.core.rest.base.BasicRequest
import de.domjos.cloudapp2.core.rest.model.provisioning.GroupsResponse
import de.domjos.cloudapp2.core.rest.model.provisioning.OcsDataSerializer
import de.domjos.cloudapp2.core.rest.model.provisioning.ProvisioningException
import de.domjos.cloudapp2.core.rest.model.provisioning.ProvisioningIDOCS
import de.domjos.cloudapp2.core.rest.model.provisioning.ProvisioningMeta
import de.domjos.cloudapp2.core.rest.model.provisioning.ProvisioningOCS
import de.domjos.cloudapp2.core.rest.model.provisioning.ProvisioningStringListOCS
import de.domjos.cloudapp2.core.rest.model.provisioning.UsersResponse
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

class GroupProvisioningRequest(authentication: Authentication?) : BasicRequest(authentication, "/ocs/v1.php/cloud/") {

    /**
     * Get a List of groups by search or get all groups
     *
     * if no admin, function will throw exception with status 403
     *
     * @param search user-keyword
     *
     * @throws ProvisioningException
     * Status 403 - User has no permission
     *
     * @return flow with list of group-names
     */
    @Throws(ProvisioningException::class)
    fun getGroups(search: String? = null): Flow<List<String>> {
        val queryParameters = if(search==null) "?format=json" else  "?format=json&search=$search"

        // build request
        val request = buildRequest("groups$queryParameters", "GET", null)

        return flow {
            if(request != null) {
                client.newCall(request).execute().use { response ->
                    if(response.code == 200) {
                        val groupsResponse = json.decodeFromString(
                            ProvisioningOCS.serializer(OcsDataSerializer(GroupsResponse.serializer())),
                            response.body.string()
                        )
                        if(groupsResponse.ocs.meta.statusCode == 100) {
                            emit(groupsResponse.ocs.data?.groups?.toList() ?: listOf())
                        } else {
                            throw ProvisioningException(groupsResponse.ocs.meta)
                        }
                    }  else {
                        throw ProvisioningException(
                            ProvisioningMeta(
                                response.message, response.code, response.message
                            )
                        )
                    }
                }
            }
        }
    }

    /**
     * Get Members of a Group
     *
     * @param groupId ID of the group
     *
     * @throws ProvisioningException
     * Status 403 - User has no permission
     *
     * @return flow with list of members
     */
    @Throws(ProvisioningException::class)
    fun getMembers(groupId: String): Flow<List<String>> {

        // build request
        val request = buildRequest("groups/$groupId?format=json", "GET", null)

        return flow {
            if(request != null) {
                client.newCall(request).execute().use { response ->
                    if(response.code == 200) {
                        val usersResponse = json.decodeFromString(
                            ProvisioningOCS.serializer(OcsDataSerializer(UsersResponse.serializer())),
                            response.body.string()
                        )
                        if(usersResponse.ocs.meta.statusCode == 100) {
                            emit(usersResponse.ocs.data?.users?.toList() ?: listOf())
                        } else {
                            throw ProvisioningException(usersResponse.ocs.meta)
                        }
                    }  else {
                        throw ProvisioningException(
                            ProvisioningMeta(
                                response.message, response.code, response.message
                            )
                        )
                    }
                }
            }
        }
    }

    /**
     * Get Subadmins of a Group
     *
     * @param groupId ID of the group
     *
     * @throws ProvisioningException
     * Status 403 - User has no permission
     *
     * @return flow with list of members
     */
    @Throws(ProvisioningException::class)
    fun getSubadmins(groupId: String): Flow<List<String>> {

        // build request
        val request = buildRequest("groups/$groupId/subadmins?format=json", "GET", null)

        return flow {
            if(request != null) {
                client.newCall(request).execute().use { response ->
                    if(response.code == 200) {
                        val usersResponse = json.decodeFromString(
                            ProvisioningOCS.serializer(OcsDataSerializer(UsersResponse.serializer())),
                            response.body.string()
                        )
                        if(usersResponse.ocs.meta.statusCode == 100) {
                            emit(usersResponse.ocs.data?.users?.toList() ?: listOf())
                        } else {
                            throw ProvisioningException(usersResponse.ocs.meta)
                        }
                    }  else {
                        throw ProvisioningException(
                            ProvisioningMeta(
                                response.message, response.code, response.message
                            )
                        )
                    }
                }
            }
        }
    }

    /**
     * Add a new Group to the cloud
     *
     * @param groupId Name of Group
     *
     * @throws ProvisioningException
     * Status 403 - User has no permissions
     * Status 101 - invalid input data
     * Status 102 - group already exists
     * Status 103 - failed to add the group
     */
    @Throws(ProvisioningException::class)
    fun createGroup(groupId: String) {
        val payload = "{ \"groupid\": \"$groupId\" }"

        // build request
        val request = buildRequest("groups?format=json", "POST", payload)

        if(request != null) {
            client.newCall(request).execute().use { response ->
                val content = response.body.string()
                try {
                    if(response.code == 200) {
                        json.decodeFromString(
                            ProvisioningIDOCS.serializer(),
                            content
                        )
                    }
                } catch (_: Exception) {
                    val response = json.decodeFromString(
                        ProvisioningStringListOCS.serializer(),
                        content
                    )

                    if(response.ocs.meta.statusCode != 100) {
                        throw ProvisioningException(response.ocs.meta)
                    }
                }
            }
        }
    }

    /**
     * Update an existing Group in Cloud
     *
     * @param groupId Name of group to update
     * @param name Display-Name of the group
     *
     * @throws ProvisioningException
     * Status 403 - User has no Permission
     * Status 101 - not supported by backend
     */
    @Throws(ProvisioningException::class)
    fun updateGroup(groupId: String, name: String) {

        val payload = "key=displayname&value=${java.net.URLEncoder.encode(name, "UTF-8")}"

        val headers = mutableMapOf("Content-Type" to "application/x-www-form-urlencoded")
        val request = buildRequest("groups/$groupId?format=json", "PUT", payload, headers, isUrlFormEncoded = true)

        if (request != null) {
            client.newCall(request).execute().use { response ->
                if (response.code == 200) {
                    val respBody = response.body.string()
                    if (respBody.isNotEmpty()) {
                        val res = json.decodeFromString(
                            ProvisioningStringListOCS.serializer(),
                            respBody
                        )
                        if (res.ocs.meta.statusCode != 100) {
                            throw ProvisioningException(res.ocs.meta)
                        }
                    }
                } else {
                    throw ProvisioningException(
                        ProvisioningMeta(
                            response.message, response.code, response.message
                        )
                    )
                }
            }
        }
    }

    /**
     * Delete an existing Group
     *
     * @param groupId ID of the Group
     *
     * @throws ProvisioningException
     * Status 403 - User has no Permission
     * Status 101 - group does not exist
     * Status 102 - failed to delete group
     */
    @Throws(ProvisioningException::class)
    fun deleteGroup(groupId: String) {
        val request = buildRequest("groups/$groupId?format=json", "DELETE", null)

        if(request != null) {
            client.newCall(request).execute().use { response ->
                if(response.code == 200) {
                    val response = json.decodeFromString(
                        ProvisioningStringListOCS.serializer(),
                        response.body.string()
                    )

                    if(response.ocs.meta.statusCode != 100) {
                        throw ProvisioningException(response.ocs.meta)
                    }
                } else {
                    throw ProvisioningException(
                        ProvisioningMeta(
                            response.message, response.code, response.message
                        )
                    )
                }
            }
        }
    }
}