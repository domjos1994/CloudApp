/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.data.repository

import de.domjos.cloudapp2.core.data.model.provisioning.UserDetails
import de.domjos.cloudapp2.core.db.dao.AuthenticationDAO
import de.domjos.cloudapp2.core.db.model.Authentication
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
}

class DefaultUserRepository @Inject constructor(
    private val authenticationDAO: AuthenticationDAO
) : UserRepository {
    private var userProvisioningRequest: UserProvisioningRequest

    init {
        val account = this.authenticationDAO.getSelectedItem()
        this.userProvisioningRequest = UserProvisioningRequest(account)
    }

    override suspend fun changeAccount(authentication: Authentication) {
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

}