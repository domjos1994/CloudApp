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
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import java.io.File

/**
 * Request for the API of the Bookmarks-App
 * @see [Nextcloud-App](https://apps.nextcloud.com/apps/bookmarks)
 *
 * This is the Endpoint for the tags
 * @see getTags list tags
 * @see renameTag rename a tag
 * @see deleteTag delete a tag
 */
class TagRequest(
    context: Context,
    authentication: Authentication?
) : BasicRequest(authentication, "/index.php/apps/bookmarks/public/rest/v2/", File(context.cacheDir, "tags")) {

    /**
     * Get all Tags
     * @see [API-Docs](https://nextcloud-bookmarks.readthedocs.io/en/latest/tag.html#get-list-of-tags)
     *
     * @return Flow<List<String>>
     *      List of Tags
     */
    fun getTags(): Flow<List<String>> {

        val request = buildRequest("tag", "get", null, useCache = true)

        return flow {
            if(request != null) {
                client.newCall(request).execute().use { response ->

                    if(response.code < 300) {
                        val content = response.body.string()
                        val result = json.decodeFromString<Array<String>>(content)

                        emit(result.toList())
                    } else {
                        throw RESTException(errorTitle, response.code, response.message)
                    }
                }
            } else {
                throw RESTException(errorTitle, 501, "")
            }
        }.catch { ex ->
            setError(ex)
        }
    }

    /**
     * Rename a Tag
     * @see [API-Docs](https://nextcloud-bookmarks.readthedocs.io/en/latest/tag.html#rename-a-tag)
     *
     * @param old String
     *      the old name of the Tag
     *
     * @param new String
     *      the new name of the Tag
     */
    fun renameTag(old: String, new: String) {
        try {
            val body = "{\"name\":\"$new\"}"
            val request = buildRequest("tag/$old", "put", body)

            if(request != null) {
                client.newCall(request).execute().use { response ->

                    if(response.code < 300) {
                        val content = response.body.string()
                        val result = json.decodeFromString<StatusOptionalResponse<String>>(content)

                        if(result.status == "error") {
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
     * Delete a Tag
     *
     * @param tag String
     *      the name of the tag to delete
     */
    fun deleteTag(tag: String) {
        try {
            val request = buildRequest("tag/$tag", "delete", null)

            if(request != null) {
                client.newCall(request).execute().use { response ->

                    if(response.code < 300) {
                        val content = response.body.string()
                        val result = json.decodeFromString<StatusOptionalResponse<String>>(content)

                        if(result.status == "error") {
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
}