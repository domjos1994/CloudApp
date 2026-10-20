/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.data.repository

import de.domjos.cloudapp2.core.db.dao.AuthenticationDAO
import de.domjos.cloudapp2.core.db.model.Authentication
import de.domjos.cloudapp2.core.rest.requests.provisioning.GroupProvisioningRequest
import kotlinx.coroutines.flow.firstOrNull
import javax.inject.Inject

interface GroupRepository {
    /**
     * Change the current Account
     * @param authentication the Account
     */
    suspend fun changeAccount(authentication: Authentication)

    /**
     * Get a List of Groups
     *
     * @param search optional Search
     *
     * @return List of Groups
     */
    suspend fun getGroups(search: String = ""): List<String>

    /**
     * Get Members or Subadmins of a Group
     *
     * @param group ID of group
     * @param subadmin members or subadmins
     *
     * @return List of users
     */
    suspend fun getMembers(group: String, subadmin: Boolean = false): List<String>
}

class DefaultGroupRepository @Inject constructor(
    authenticationDAO: AuthenticationDAO
) : GroupRepository {
    private var groupProvisioningRequest: GroupProvisioningRequest
    private var authentication: Authentication?

    init {
        val account = authenticationDAO.getSelectedItem()
        this.authentication = account
        this.groupProvisioningRequest = GroupProvisioningRequest(account)
    }

    override suspend fun changeAccount(authentication: Authentication) {
        this.authentication = authentication
        groupProvisioningRequest = GroupProvisioningRequest(authentication)
    }

    override suspend fun getGroups(search: String): List<String> {
        return this.groupProvisioningRequest.getGroups(search)
            .firstOrNull() ?: emptyList()
    }

    override suspend fun getMembers(group: String, subadmin: Boolean): List<String> {
        return if(subadmin) {
            this.groupProvisioningRequest.getSubadmins(group)
                .firstOrNull() ?: emptyList()
        } else {
            this.groupProvisioningRequest.getMembers(group)
                .firstOrNull() ?: emptyList()
        }
    }


}