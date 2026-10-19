/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.data.repository

import de.domjos.cloudapp2.core.db.dao.AuthenticationDAO
import de.domjos.cloudapp2.core.db.model.Authentication
import de.domjos.cloudapp2.core.rest.requests.provisioning.UserProvisioningRequest
import de.domjos.cloudapp2.core.ui.model.CAListItem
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

}