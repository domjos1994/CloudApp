/*
 * Copyright (c) 2024 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.rest.requests.administration

import android.util.Log
import de.domjos.cloudapp2.core.rest.model.capabilities.Data
import de.domjos.cloudapp2.core.rest.model.user.OCSObject
import de.domjos.cloudapp2.core.rest.model.user.User
import de.domjos.cloudapp2.core.db.model.Authentication
import de.domjos.cloudapp2.core.rest.base.BasicRequest

/**
 * Class to get user-data
 * @see User
 */
class UserRequest(private val authentication: Authentication?) : BasicRequest(authentication, "/ocs/v1.php/cloud/") {

    /**
     * Class to check right connection data
     * @param user the username
     * @return the user if user exists
     */
    @Throws(Exception::class)
    fun checkConnection(user: String = authentication?.userName?:"", timeOut: Long = 120L): User? {

        // build request
        val request = buildRequest("users/${user}?format=json", "get", null)
        val tmpClient = createClient(authentication!!, timeOut, 300L)
        try {
            tmpClient.newCall(request!!).execute().use { response ->
                var user: User? = null

                // string to object
                val content = response.body.string()
                val ocs =  super.json.decodeFromString<OCSObject>(content)

                // check status
                if(ocs.ocs.meta.statuscode==100) {
                    user = ocs.ocs.data
                }

                return user
            }
        } catch (ex: Exception) {
            Log.i("URL", request?.url?.toString() ?: "")
            Log.e("Error", ex.message, ex)
            return null
        }
    }

    /**
     * Get the capabilities by the users
     * @return the capabilities
     */
    @Throws(Exception::class)
    fun getCapabilities(): Data? {

        // build request
        val request = buildRequest("capabilities?format=json", "get", null)

        client.newCall(request!!).execute().use { response ->
            var data: Data? = null

            // string to object
            val content = response.body.string()
            val ocs =  super.json.decodeFromString<de.domjos.cloudapp2.core.rest.model.capabilities.OCSObject>(content)

            // check status
            if(ocs.ocs.meta.statuscode==100) {
                data = ocs.ocs.data
            }
            return data
        }
    }
}