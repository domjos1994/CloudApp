/*
 * Copyright (c) 2025 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.rest.requests.bookmarks

import android.content.Context
import de.domjos.cloudapp2.core.rest.RESTException
import de.domjos.cloudapp2.core.rest.model.bookmarks.Share
import de.domjos.cloudapp2.core.rest.model.bookmarks.StatusOptionalSingleResponse
import de.domjos.cloudapp2.core.rest.model.bookmarks.StatusResponse
import de.domjos.cloudapp2.core.rest.model.bookmarks.StatusSingleResponse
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
 * This is the Endpoint for the shares
 * @see getSharesOfFolder Get the shares of a folder
 * @see getShare Get a share by id
 * @see insertOrUpdateShare Insert or Update a Share
 * @see deleteShare Delete a Share
 */
class ShareRequest(
    context: Context,
    authentication: Authentication?
) : BasicRequest(authentication, "/index.php/apps/bookmarks/public/rest/v2/", File(context.cacheDir, "shares")) {

    /**
     * Get the shares of a folder
     * @see [API-Docs](https://nextcloud-bookmarks.readthedocs.io/en/latest/share.html#get-folder-s-shares)
     *
     * @param folderId int
     *      id of the folder
     *
     * @return Flow<List<Share>>
     *      List of Shares
     */
    fun getSharesOfFolder(folderId: Int): Flow<List<Share>> {

        val request = buildRequest("folder/$folderId/shares", "get", null)

        return flow {
            if(folderId != -1) {
                if(request != null) {
                    client.newCall(request).execute().use { response ->

                        if(response.code < 300) {
                            val content = response.body.string()
                            val result = json.decodeFromString<StatusResponse<Array<Share>>>(content)

                            if(result.status != "error") {
                                emit(result.data.toList())
                            } else {
                                throw RESTException(
                                    "Error in Request",
                                    501,
                                    ""
                                )
                            }
                        } else {
                            throw RESTException(errorTitle, response.code, response.message)
                        }
                    }
                } else {
                    throw RESTException(errorTitle, 501, "")
                }
            } else {
                throw RESTException(errorTitle, 501, "")
            }
        }.catch { ex ->
            setError(ex)
        }
    }

    /**
     * Get a share by id
     * @see [API-Docs](https://nextcloud-bookmarks.readthedocs.io/en/latest/share.html#get-share)
     *
     * @param shareId int
     *      id of the share
     *
     * @return Flow<Share>
     *      Share
     */
    fun getShare(shareId: Int): Flow<Share> {

        val request = buildRequest("share/$shareId", "get", null)

        return flow {
            if(request != null) {
                client.newCall(request).execute().use { response ->

                    if(response.code < 300) {
                        val content = response.body.string()
                        val result = json.decodeFromString<StatusSingleResponse<Share>>(content)

                        if(result.status != "error") {
                            emit(result.item)
                        } else {
                            throw RESTException(errorTitle, 501, "")
                        }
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
     * Insert or Update a Share
     * @see [API-Docs (Insert)](https://nextcloud-bookmarks.readthedocs.io/en/latest/share.html#create-a-share)
     * @see [API-Docs (Update)](https://nextcloud-bookmarks.readthedocs.io/en/latest/share.html#edit-share)
     *
     *
     *
     * @param share Share
     *      the share to insert or update
     *
     * @return Flow<Share>
     *      the inserted or updated share
     */
    fun insertOrUpdateShare(share: Share): Flow<Share> {
        val content = json.encodeToString(share)

        val request = if(share.id != 0) {
            buildRequest("share/${share.id}", "put", content)
        } else {
            buildRequest("folder/${share.folderId}/shares", "post", content)
        }

        return flow {
            if(request != null) {
                client.newCall(request).execute().use { response ->

                    if(response.code < 300) {
                        val content = response.body.string()
                        val result = json.decodeFromString<StatusOptionalSingleResponse<Share>>(content)

                        if(result.status != "error") {
                            if(result.item != null) {
                                emit(result.item)
                            }
                        } else {
                            throw RESTException(errorTitle, 501, "")
                        }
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
     * Delete a Share
     * @see [API-Docs](https://nextcloud-bookmarks.readthedocs.io/en/latest/share.html#delete-share)
     *
     * @param share Share
     *      the Share to delete
     */
    fun deleteShare(share: Share) {
        try {
            val request = buildRequest("share/${share.id}", "delete", null)

            if(request != null) {
                client.newCall(request).execute().use { response ->

                    if(response.code < 300) {
                        val content = response.body.string()
                        val result = json.decodeFromString<StatusOptionalSingleResponse<String>>(content)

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