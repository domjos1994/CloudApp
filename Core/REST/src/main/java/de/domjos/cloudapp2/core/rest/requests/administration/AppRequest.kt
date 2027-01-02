/*
 * Copyright (c) 2025 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.rest.requests.administration

import de.domjos.cloudapp2.core.rest.model.Apps
import de.domjos.cloudapp2.core.db.model.Authentication
import de.domjos.cloudapp2.core.rest.base.BasicRequest
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

class AppRequest(authentication: Authentication?) : BasicRequest(authentication, "/ocs/v1.php/cloud/") {

    fun getApps(): Flow<List<String>> {

        val request = buildRequest("apps?format=json", "get", null)

        return flow {
            if(request != null) {
                super.client.newCall(request).execute().use { response ->

                    val body = response.body.string()
                    val appsObject = super.json.decodeFromString<Apps>(body)

                    if(appsObject.ocs.meta.statuscode == 100) {
                        emit(appsObject.ocs.data.apps.toList())
                    }
                }
            }
        }
    }

}