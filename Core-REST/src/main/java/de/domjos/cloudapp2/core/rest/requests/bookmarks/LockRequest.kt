/*
 * Copyright (c) 2025 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.rest.requests.bookmarks

import android.content.Context
import de.domjos.cloudapp2.core.rest.RESTException
import de.domjos.cloudapp2.core.rest.model.bookmarks.StatusOptionalResponse
import de.domjos.cloudapp2.core.rest.base.BasicRequest
import de.domjos.cloudapp2.core.db.model.Authentication
import java.io.File

/**
 * Request for the API of the Bookmarks-App
 * @see [Nextcloud-App](https://apps.nextcloud.com/apps/bookmarks)
 *
 * This is the Endpoint for the per-user locking
 * @see lock Lock the Bookmarks
 * @see unLock Unlock the Bookmarks
 */
class LockRequest(
    context: Context,
    authentication: Authentication?
) : BasicRequest(authentication, "/index.php/apps/bookmarks/public/rest/v2/", File(context.cacheDir, "locks")) {

    /**
     * Lock the Bookmarks
     * @see [API-Docs](https://nextcloud-bookmarks.readthedocs.io/en/latest/locking.html#acquire-lock)
     *
     * Acquire a lock for the authenticated user. This lock will be automatically released after a timeout of 30min.
     * If the client requesting the lock needs longer than 30min it has to repeat the request.
     */
    fun lock() {
        try {
            val request = buildRequest("lock", "post", null)

            if(request != null) {
                client.newCall(request).execute().use { response ->

                    if(response.code < 300) {
                        val body = response.body.string()
                        val data = json.decodeFromString<StatusOptionalResponse<Array<String>>>(body)

                        if(data.status == "error") {
                            if(data.data?.isNotEmpty() == true) {
                                throw RESTException(data.data[0], 500, "")
                            }
                            throw RESTException(errorTitle, 501, "")
                        }
                    } else {
                        throw RESTException(errorTitle, response.code, response.message)
                    }
                }
            } else {
                throw RESTException(errorTitle, 501, "")
            }
        } catch (ex: Exception) {
            setError(ex)
        }
    }

    /**
     * Unlock the Bookmarks
     * @see [API-Docs](https://nextcloud-bookmarks.readthedocs.io/en/latest/locking.html#release-lock)
     *
     * Release the lock for the authenticated user
     */
    fun unLock() {
        try {
            val request = buildRequest("lock", "delete", null)

            if(request != null) {
                client.newCall(request).execute().use { response ->

                    if(response.code < 300) {
                        val body = response.body.string()
                        val data = json.decodeFromString<StatusOptionalResponse<String>>(body)

                        if(data.status == "error") {
                            throw RESTException(data.data ?: "", 500, "")
                        }
                    } else {
                        throw RESTException(errorTitle, response.code, response.message)
                    }
                }
            } else {
                throw RESTException(errorTitle, 501, "")
            }
        } catch (ex: Exception) {
            setError(ex)
        }
    }
}