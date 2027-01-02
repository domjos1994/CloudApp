/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.rest.requests.administration

import de.domjos.cloudapp2.core.db.model.Authentication
import de.domjos.cloudapp2.core.rest.base.BasicRequest
import de.domjos.cloudapp2.core.rest.model.Status
import kotlinx.serialization.json.Json
import okhttp3.Request

class StatusRequest(private val authentication: Authentication?) : BasicRequest(authentication, "/status.php") {

    fun getStatus(): Status? {
        var status: Status? = null

        val fixRequest = Request.Builder()
            .url("${authentication?.url}/status.php")
            .build()
        val fixResponse = client.newCall(fixRequest).execute()

        if(fixResponse.isSuccessful) {
            val json = Json { ignoreUnknownKeys = true }
            status = json.decodeFromString<Status>(fixResponse.body.string())
            fixResponse.close()
        }
        return status
    }


}