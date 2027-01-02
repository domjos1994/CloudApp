/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.data.repository

import de.domjos.cloudapp2.core.data.model.provisioning.UserDetails
import de.domjos.cloudapp2.core.db.dao.AuthenticationDAO
import de.domjos.cloudapp2.core.db.model.Authentication
import de.domjos.cloudapp2.core.rest.model.provisioning.PostUser
import de.domjos.cloudapp2.core.rest.model.provisioning.PutUser
import de.domjos.cloudapp2.core.rest.requests.provisioning.UserProvisioningRequest
import kotlinx.coroutines.flow.firstOrNull
import javax.inject.Inject

/**
 * Repository to administrate the users
 * and execute user-provisioning
 */
interface UserRepository {

    /**
     * Change the current Account
     * @param authentication the Account
     */
    suspend fun changeAccount(authentication: Authentication)

    /**
     * Get a List of Users or search for users
     *
     * @param search optional search
     *
     * @return List of usernames
     */
    suspend fun getUsers(search: String = ""): List<String>

    /**
     * Get User-Detailf from username
     *
     * @param id username
     *
     * @return Details of User or null
     */
    suspend fun getUser(id: String): UserDetails?

    /**
     * Get a list of editable fields
     *
     * @return list of editable fields
     */
    suspend fun getFields(): List<String>

    /**
     * Send welcome message again.
     * Email-address should be setted.
     *
     * @param id ID of user
     * @return true if sent, false if no email or other problem
     */
    suspend fun sendWelcome(id: String): Boolean

    /**
     * Insert Or Update a User
     *
     * @param userDetails the user-details
     *
     * @return state
     */
    suspend fun insertOrUpdateUser(userDetails: UserDetails): Boolean

    /**
     * Delete a User
     *
     * @param userDetails the user-details
     *
     * @return state
     */
    suspend fun delete(userDetails: UserDetails): Boolean

    /**
     * Checks if the current user is admin
     *
     * @return is admin
     */
    suspend fun isAdmin(): Boolean

    /**
     * Get the current user-name
     *
     * @return user-name
     */
    suspend fun getCurrentUser(): String

    /**
     * Checks the groups in which the user
     * is subadmin
     *
     * @return list of subadmingroups
     */
    suspend fun getSubAdminGroups(): List<String>
}

class DefaultUserRepository @Inject constructor(
    authenticationDAO: AuthenticationDAO
) : UserRepository {
    private var userProvisioningRequest: UserProvisioningRequest
    private var authentication: Authentication?

    init {
        val account = authenticationDAO.getSelectedItem()
        this.authentication = account
        this.userProvisioningRequest = UserProvisioningRequest(account)
    }

    override suspend fun changeAccount(authentication: Authentication) {
        this.authentication = authentication
        userProvisioningRequest = UserProvisioningRequest(authentication)
    }

    override suspend fun getUsers(search: String): List<String> {
        return this.userProvisioningRequest.getUsers(search).firstOrNull() ?: listOf()
    }

    override suspend fun getUser(id: String): UserDetails? {
        val restUser = this.userProvisioningRequest.getUser(id).firstOrNull() ?: return null

        return UserDetails(
            id = restUser.id,
            enabled = restUser.enabled,
            email = restUser.email,
            displayname = restUser.displayname,
            manager = restUser.manager,
            subadmin = restUser.subadmin,
            backend = restUser.backend,
            lastLogin = restUser.lastLogin,
            storageLocation = restUser.storageLocation,
            phone = restUser.phone,
            address = restUser.address,
            website = restUser.website,
            twitter = restUser.twitter,
            fediverse = restUser.fediverse,
            organisation = restUser.organisation,
            role = restUser.role,
            headline = restUser.headline,
            biography = restUser.biography,
            profileEnabled = restUser.profileEnabled,
            groups = restUser.groups,
            language = restUser.language,
            locale = restUser.locale
        )
    }
    override suspend fun getFields(): List<String> {
        return this.userProvisioningRequest.getEditableFields().firstOrNull()
            ?: listOf()
    }

    override suspend fun sendWelcome(id: String): Boolean {
        val details = this.getUser(id)
        if(details == null) {
            return false
        } else {
            if(details.email.isBlank()) {
                return false
            } else {
                this.userProvisioningRequest.sendWelcome(id)
                return true
            }
        }
    }

    override suspend fun insertOrUpdateUser(userDetails: UserDetails): Boolean {
        val auth = this.authentication ?: return false
        val ownDetails = this.getUser(auth.userName) ?: return false

        // get informations for permissions
        val isAdmin = this.isAdmin()
        val subAdminGroups = this.getSubAdminGroups()
        val fields = this.getFields()

        // is just a user
        if(!isAdmin && subAdminGroups.isEmpty() && userDetails.id != ownDetails.id) {
            return false
        }

        val isNew = !(!isAdmin && subAdminGroups.isEmpty()) && this.getUsers(userDetails.id).isEmpty()

        val groups = if(isAdmin) userDetails.groups else this.filterGroups(userDetails, ownDetails).toTypedArray()

        if(isNew && (isAdmin || groups.isNotEmpty())) {
            val user = PostUser(
                userid = userDetails.id,
                password = userDetails.password,
                email = userDetails.email,
                displayName = if(isAdmin || fields.contains("displayname")) userDetails.displayname else "",
                quota = if(isAdmin || fields.contains("quota")) userDetails.quota else 0,
                language = if(isAdmin || fields.contains("language")) userDetails.language else "",
                groups = groups,
                subadmin = if(isAdmin) userDetails.subadmin else arrayOf()
            )
            this.userProvisioningRequest.addUser(user)
        }

        if(isAdmin || groups.isNotEmpty() || userDetails.id == ownDetails.id) {
            val oldData = this.getUser(userDetails.id)

            val user = PutUser(
                password = userDetails.password,
                email = userDetails.email,
                displayName = if (isAdmin || fields.contains("displayname")) userDetails.displayname else "",
                quota = if (isAdmin || fields.contains("quota")) userDetails.quota else 0,
                phone = if(isAdmin || fields.contains("phone")) userDetails.phone else "",
                address = if(isAdmin || fields.contains("address")) userDetails.address else "",
                website = if(isAdmin || fields.contains("website")) userDetails.website else "",
                twitter = if(isAdmin || fields.contains("twitter")) userDetails.twitter else "",
                fediverse = if(isAdmin || fields.contains("fediverse")) userDetails.fediverse else "",
                organisation = if(isAdmin || fields.contains("organisation")) userDetails.organisation else "",
                role = if(isAdmin || fields.contains("role")) userDetails.role else "",
                headline = if(isAdmin || fields.contains("headline")) userDetails.headline else "",
                biography = if(isAdmin || fields.contains("biography")) userDetails.biography else "",
            )
            this.userProvisioningRequest.updateUser(userDetails.id, user)

            if(oldData != null) {
                if(userDetails.enabled && !oldData.enabled) {
                    this.userProvisioningRequest.enableUser(userDetails.id)
                }
                if(!userDetails.enabled && oldData.enabled) {
                    this.userProvisioningRequest.disableUser(userDetails.id)
                }

                if(isAdmin && !isNew) {
                    var newGroups = userDetails.groups.filter { group -> !oldData.groups.contains(group) }
                    var oldGroups = oldData.groups.filter { group -> !userDetails.groups.contains(group) }

                    oldGroups.forEach { this.userProvisioningRequest.removeUserFromGroup(userDetails.id, it) }
                    newGroups.forEach { this.userProvisioningRequest.addUserToGroup(userDetails.id, it) }


                    newGroups = userDetails.subadmin.filter { group -> !oldData.subadmin.contains(group) }
                    oldGroups = oldData.subadmin.filter { group -> !userDetails.subadmin.contains(group) }

                    oldGroups.forEach { this.userProvisioningRequest.demoteUserToSubadmin(userDetails.id, it) }
                    newGroups.forEach { this.userProvisioningRequest.promoteUserToSubadmin(userDetails.id, it) }
                }
            }
        }
        return true
    }

    override suspend fun delete(userDetails: UserDetails): Boolean {
        val ownDetails = this.getUser(this.getCurrentUser())
            ?: return false

        // get informations for permissions
        val isAdmin = ownDetails.groups.contains("admin")

        if(isAdmin || this.filterGroups(userDetails, ownDetails).isNotEmpty()) {
            this.userProvisioningRequest.deleteUser(userDetails.id)
            return true
        } else if(userDetails.id == ownDetails.id) {
            this.userProvisioningRequest.deleteUser(userDetails.id)
            return true
        }
        return false
    }

    override suspend fun isAdmin(): Boolean {
        val ownDetails = this.getUser(this.getCurrentUser())
            ?: return false

        // get informations for permissions
        return ownDetails.groups.contains("admin")
    }

    override suspend fun getCurrentUser(): String {
        val auth = this.authentication
        return auth?.userName ?: ""
    }

    override suspend fun getSubAdminGroups(): List<String> {
        val ownDetails = this.getUser(this.getCurrentUser())
            ?: return emptyList()

        // get informations for permissions
        return ownDetails.subadmin.toList()
    }

    private fun filterGroups(userDetails: UserDetails, ownDetails: UserDetails): List<String> {
        return userDetails.groups.filter { group ->
            ownDetails.subadmin.contains(group)
        }
    }
}