/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.rest.requests.provisioning

import de.domjos.cloudapp2.core.db.model.Authentication
import de.domjos.cloudapp2.core.rest.base.BasicRequest
import de.domjos.cloudapp2.core.rest.model.provisioning.OcsDataSerializer
import de.domjos.cloudapp2.core.rest.model.provisioning.PostUser
import de.domjos.cloudapp2.core.rest.model.provisioning.ProvisioningException
import de.domjos.cloudapp2.core.rest.model.provisioning.ProvisioningGroupsOCS
import de.domjos.cloudapp2.core.rest.model.provisioning.ProvisioningIDOCS
import de.domjos.cloudapp2.core.rest.model.provisioning.ProvisioningMeta
import de.domjos.cloudapp2.core.rest.model.provisioning.ProvisioningOCS
import de.domjos.cloudapp2.core.rest.model.provisioning.ProvisioningStringListOCS
import de.domjos.cloudapp2.core.rest.model.provisioning.PutUser
import de.domjos.cloudapp2.core.rest.model.provisioning.UserResponse
import de.domjos.cloudapp2.core.rest.model.provisioning.UsersResponse
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.serialization.SerializationException

/**
 * Class to call user-provisioning enpoints
 */
class UserProvisioningRequest(authentication: Authentication?) : BasicRequest(authentication, "/ocs/v1.php/cloud/") {


    /**
     * Get a List of users by search or get all users
     * User must be at least a sub-admin to get a list of users.
     *
     * if no sub-admin, function will throw exception with status 403
     *
     * @param search user-keyword
     *
     * @throws ProvisioningException
     * Status 403 - User has no permission
     *
     * @return flow with list of user-names
     */
    @Throws(ProvisioningException::class)
    fun getUsers(search: String? = null): Flow<List<String>> {
        val queryParameters = if(search==null) "?format=json" else  "?format=json&search=$search"

        // build request
        val request = buildRequest("users$queryParameters", "GET", null)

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
     * Get User-Information by user-id
     * you need to be at least a subadmin to get the information of every user.
     *
     * if no subadmin you can only load your own userdetails
     * foreign user-ids will lead to exception with status 998
     *
     * @param id Id of user
     *
     * @throws ProvisioningException
     * Status 998 - User has no permission
     *
     * @return Flow with the User-Details
     */
    @Throws(ProvisioningException::class)
    fun getUser(id: String): Flow<UserResponse?> {

        // build request
        val request = buildRequest("users/$id?format=json", "GET", null)

        return flow {
            if(request != null) {
                client.newCall(request).execute().use { response ->
                    if(response.code == 200) {
                        val userResponse = json.decodeFromString(
                            ProvisioningOCS.serializer(OcsDataSerializer(UserResponse.serializer())),
                            response.body.string()
                        )
                        if(userResponse.ocs.meta.statusCode == 100) {
                            emit(userResponse.ocs.data)
                        } else {
                            throw ProvisioningException(userResponse.ocs.meta)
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
     * Get the List of Editable Fields.
     *
     * @return flow of list of fields
     */
    @Throws(ProvisioningException::class)
    fun getEditableFields(): Flow<List<String>> {

        // build request
        val request = buildRequest("user/fields?format=json", "GET", null)

        return flow {
            if(request != null) {
                client.newCall(request).execute().use { response ->
                    if(response.code == 200) {
                        val fieldResponse = json.decodeFromString(
                            ProvisioningStringListOCS.serializer(),
                            response.body.string()
                        )

                        if(fieldResponse.ocs.meta.statusCode == 100) {
                            emit(fieldResponse.ocs.data ?: emptyList())
                        } else {
                            throw ProvisioningException(fieldResponse.ocs.meta)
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

    /**
     * Add a new User to the cloud
     *
     * @param user the user-data
     *
     * @throws ProvisioningException
     * Status 403 - User has no permissions
     * Status 101 - invalid argument
     * Status 102 - user already exists
     * Status 103 - cannot create sub-admins for admin group
     * Status 104 - group does not exist
     * Status 105 - insufficient privileges for group
     * Status 106 - no group specified (required for sub-admins)
     * Status 107 - hint exceptions
     * Status 108 - an email address is required, to send a password link to the user.
     * Status 109 - sub-admin group does not exist
     * Status 110 - required email address was not provided
     * Status 111 - could not create non-existing user ID
     */
    @Throws(ProvisioningException::class)
    fun addUser(user: PostUser) {
        val payload = json.encodeToString(user)

        // builf request
        val request = buildRequest("users?format=json", "POST", payload)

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
     * Update an existing User in Cloud
     *
     * @param userId Username of user to update
     * @param user Userdata
     *
     * @throws ProvisioningException
     * Status 998 - User has no Permission
     * Status 101 - invalid argument
     * Status 107 - password policy (hint exception)
     * Status 112 - Setting the password is not supported by the users backend
     * Status 113 - editing field not allowed / field doesn’t exist
     */
    @Throws(ProvisioningException::class)
    fun updateUser(userId: String, user: PutUser) {

        val updates = mutableMapOf<String, String>()
        if (user.email.isNotEmpty()) updates["email"] = user.email
        if (user.password.isNotEmpty()) updates["password"] = user.password
        if (!user.displayName.isNullOrEmpty()) updates["displayname"] = user.displayName
        if (user.phone.isNotEmpty()) updates["phone"] = user.phone
        if (user.address.isNotEmpty()) updates["address"] = user.address
        if (user.website.isNotEmpty()) updates["website"] = user.website
        if (user.twitter.isNotEmpty()) updates["twitter"] = user.twitter
        if (user.fediverse.isNotBlank()) updates["fediverse"] = user.fediverse
        if (user.organisation.isNotBlank()) updates["organisation"] = user.organisation
        if (user.role.isNotBlank()) updates["role"] = user.role
        if (user.headline.isNotBlank()) updates["headline"] = user.headline
        if (user.biography.isNotBlank()) updates["biography"] = user.biography
        if(user.quota > 0) updates["quota"] = "${user.quota}"

        for ((key, value) in updates) {
            val payload = "key=$key&value=${java.net.URLEncoder.encode(value, "UTF-8")}"

            val headers = mutableMapOf("Content-Type" to "application/x-www-form-urlencoded")
            val request = buildRequest("users/$userId?format=json", "PUT", payload, headers, isUrlFormEncoded = true)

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
    }

    /**
     * Enable an User by the User-ID
     *
     * @param userId ID of the user
     *
     * @throws ProvisioningException
     * Status 101 - failure
     * Status 403 - User has no Permission
     */
    @Throws(ProvisioningException::class)
    fun enableUser(userId: String) {
        val payload = "key=enable&value=true"
        val request = buildRequest("users/$userId/enable?format=json", "PUT", payload, isUrlFormEncoded = true)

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

    /**
     * Disable an User by the User-ID
     *
     * @param userId ID of the User
     *
     * @throws ProvisioningException
     * Status 101 - failure
     * Status 403 - User has no Permission
     */
    @Throws(ProvisioningException::class)
    fun disableUser(userId: String) {
        val payload = "key=disable&value=true"
        val request = buildRequest("users/$userId/disable?format=json", "PUT", payload, isUrlFormEncoded = true)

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

    /**
     * Delete an existing User
     *
     * @param userId ID of the User
     *
     * @throws ProvisioningException
     * Status 998 - User has no Permission
     * Status 101 - failure
     */
    @Throws(ProvisioningException::class)
    fun deleteUser(userId: String) {
        val request = buildRequest("users/$userId?format=json", "DELETE", null)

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

    /**
     * Resend a welcome mail
     *
     * @param userId ID of the user
     *
     * @throws ProvisioningException
     * Status 101 - email address not available
     * Status 102 - sending email failed
     */
    @Throws(ProvisioningException::class)
    fun sendWelcome(userId: String) {
        val request = buildRequest("users/$userId/welcome?format=json", "POST", null)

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

    /**
     * Get the groups of an user
     *
     * @param userId ID of the user
     *
     * @return Flow with the List of the groups
     *
     * @throws ProvisioningException
     * Status 998 - User has no Permissions
     */
    @Throws(ProvisioningException::class)
    fun getUsersGroups(userId: String): Flow<List<String>> {
        val request = buildRequest("users/$userId/groups?format=json", "GET", null)

        return flow {
            if(request != null) {
                client.newCall(request).execute().use { response ->
                    if(response.code == 200) {
                        val data = response.body.string()
                        try {
                            val response = json.decodeFromString(
                                ProvisioningGroupsOCS.serializer(),
                                data
                            )

                            if (response.ocs.meta.statusCode == 100) {
                                emit(response.ocs.data?.groups ?: emptyList())
                            }
                        } catch (_: SerializationException) {
                            val response = json.decodeFromString(
                                ProvisioningStringListOCS.serializer(),
                                data
                            )
                            if(response.ocs.meta.statusCode != 100) {
                                throw ProvisioningException(response.ocs.meta)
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
    }

    /**
     * Add user to a group
     *
     * @param userId ID of the User
     * @param groupId ID of the group to add
     *
     * @throws ProvisioningException
     * Status 101 - no group specified
     * Status 102 - group does not exist
     * Status 103 - user does not exist
     * Status 104 - insufficient privileges
     * Status 105 - failed to add user to group
     */
    @Throws(ProvisioningException::class)
    fun addUserToGroup(userId: String, groupId: String) {
        val stringBody = "{ \"groupid\": \"$groupId\" }"

        val request = buildRequest("users/${userId}/groups?format=json", "POST", stringBody)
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

    /**
     * Remove a user from a group
     *
     * @param userId ID of the User
     * @param groupId ID of the Group to remove from
     *
     * @throws ProvisioningException
     * Status 101 - no group specified
     * Status 102 - group does not exist
     * Status 103 - user does not exist
     * Status 104 - insufficient privileges
     * Status 105 - failed to remove user from group
     */
    @Throws(ProvisioningException::class)
    fun removeUserFromGroup(userId: String, groupId: String) {
        val stringBody = "{ \"groupid\": \"$groupId\" }"

        val request = buildRequest("users/${userId}/groups?format=json", "DELETE", stringBody)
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

    /**
     * Get a list of groups in which
     * the user is a subadmin
     *
     * @param userId Id of the user
     *
     * @return flow with the list of groups
     * @throws ProvisioningException
     * Status 101 - user does not exist
     * Status 102 - unknown failure
     * Status 404 - User does not exist
     */
    @Throws(ProvisioningException::class)
    fun getUsersSubadminGroups(userId: String): Flow<List<String>> {
        val request = buildRequest("users/$userId/subadmins?format=json", "GET", null)

        return flow {
            if(request != null) {
                client.newCall(request).execute().use { response ->
                    if(response.code == 200) {
                        val response = json.decodeFromString(
                            ProvisioningStringListOCS.serializer(),
                            response.body.string()
                        )

                        if(response.ocs.meta.statusCode != 100) {
                            throw ProvisioningException(response.ocs.meta)
                        } else {
                            emit(response.ocs.data!!)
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

    /**
     * Add User as Subadmin in a group
     *
     * If Group is admin 103 will thrown.
     * Admins can't have subadmins.
     *
     * @param userId Id of the user
     * @param groupId ID of the group
     * to be subadmin
     *
     * @throws ProvisioningException
     * Status 101 - user does not exist
     * Status 102 - group does not exist
     * Status 103 - unknown failure
     */
    @Throws(ProvisioningException::class)
    fun promoteUserToSubadmin(userId: String, groupId: String) {
        val stringBody = "{ \"groupid\": \"$groupId\" }"

        val request = buildRequest("users/${userId}/subadmins?format=json", "POST", stringBody)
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

    /**
     * Remove User from subadmin of group.
     *
     * @param userId Id of the user
     * @param groupId ID of the group
     * to remove from subadmin
     *
     * @throws ProvisioningException
     * Status 101 - user does not exist
     * Status 102 - guser is not a subadmin of the group / group does not exist
     * Status 103 - unknown failure
     */
    @Throws(ProvisioningException::class)
    fun demoteUserToSubadmin(userId: String, groupId: String) {
        val stringBody = "{ \"groupid\": \"$groupId\" }"

        val request = buildRequest("users/${userId}/subadmins?format=json", "DELETE", stringBody)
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