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

interface UserRepository {

    suspend fun changeAccount(authentication: Authentication)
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