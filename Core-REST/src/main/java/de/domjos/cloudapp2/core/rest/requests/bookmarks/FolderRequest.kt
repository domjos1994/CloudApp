/*
 * Copyright (c) 2025 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.rest.requests.bookmarks

import android.content.Context
import de.domjos.cloudapp2.core.rest.RESTException
import de.domjos.cloudapp2.core.rest.model.bookmarks.Bookmark
import de.domjos.cloudapp2.core.rest.model.bookmarks.Content
import de.domjos.cloudapp2.core.rest.model.bookmarks.Folder
import de.domjos.cloudapp2.core.rest.model.bookmarks.Order
import de.domjos.cloudapp2.core.rest.model.bookmarks.Orders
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
 * This is the Endpoint for Folders
 * @see getHierarchy List folders
 * @see getFolder Get folder
 * @see insertOrUpdateFolder Insert or Update a Folder
 * @see deleteFolder Delete a Folder
 * @see addBookmark Add a Bookmark to a Folder
 * @see deleteBookmark Delete a Bookmark from a Folder
 * @see getOrder Get folder’s content order
 * @see setOrder Set folder’s content order
 * @see getContent Get folder’s content
 * @see countContent Get folder’s content count
 * @see getToken Get public token
 * @see createToken Create public token
 * @see deleteToken Delete public token
 */
class FolderRequest(
    context: Context,
    authentication: Authentication?
) : BasicRequest(authentication, "/index.php/apps/bookmarks/public/rest/v2/", File(context.cacheDir, "folders${authentication?.id}")) {

    /**
     * Returns the Folder-Hierarchy
     * @see [API-Docs](https://nextcloud-bookmarks.readthedocs.io/en/latest/folder.html#get-full-folder-hierarchy)
     * @param root int
     * the id of the root folder
     * if -1 than the root folder will be used
     * @param layers int
     * the number of layers to return
     * if null than all layers will be returned
     *
     * @return Flow<List<Folder>>
     *     List of Folders
     */
    fun getHierarchy(
        root: Int = -1,
        layers: Int? = 1
    ): Flow<List<Folder>> {
        val parameter = if(layers != null) {
            "&layers=$layers"
        } else { "" }

        // send request
        val request = buildRequest("folder?root=$root$parameter", "get", null)

        return flow {
            if(request != null) {
                client.newCall(request).execute().use { response ->

                    if(response.code < 300) {
                        // body to object
                        val content = response.body.string()
                        val statusResponse =
                            super.json
                                .decodeFromString<StatusResponse<Array<Folder>>>(content)

                        if(statusResponse.status == "error") {
                            throw RESTException(errorTitle, 501, "")
                        } else {
                            emit(statusResponse.data.toList())
                        }
                    } else {
                        throw RESTException(errorTitle, response.code, response.message)
                    }
                }
            }
        }.catch { ex ->
            setError(ex)
        }
    }

    /**
     * Returns a Folder by id
     * @see [API-Docs](https://nextcloud-bookmarks.readthedocs.io/en/latest/folder.html#get-single-folder)
     *
     * @param id Int
     *     id of the Folder
     * @return Flow<Folder>
     *     Folder
     */
    fun getFolder(id: Int): Flow<Folder> {
        val request = buildRequest("folder/$id", "get", null, useCache = true)

        return flow {
            if(request != null) {
                client.newCall(request).execute().use { response ->

                    if(response.code < 300) {
                        // body to object
                        val content = response.body.string()
                        val statusResponse =
                            super.json
                                .decodeFromString<StatusOptionalSingleResponse<Folder>>(content)

                        if(statusResponse.status == "error") {
                            throw RESTException(errorTitle, 501, "")
                        } else {
                            if(statusResponse.item != null) {
                                emit(statusResponse.item)
                            }
                        }
                    } else {
                        throw RESTException(errorTitle, response.code, response.message)
                    }
                }
            }
        }.catch { ex ->
            setError(ex)
        }
    }

    /**
     * Inserts or Updates a Folder
     * @see [API-Docs (Insert)](https://nextcloud-bookmarks.readthedocs.io/en/latest/folder.html#create-a-folder)
     * @see [API-Docs (Update)](https://nextcloud-bookmarks.readthedocs.io/en/latest/folder.html#edit-a-folder)
     * @param title String
     *     the title of the Folder
     * @param parentFolder Int
     *     the id of the parent Folder
     * @param id Int
     *     the id of the Folder
     *     if 0 a new Folder will be created
     *
     * @return Flow<Folder>
     *     the created or updated Folder
     */
    fun insertOrUpdateFolder(title: String, parentFolder: Int = -1, id: Int = 0): Flow<Folder> {
        val requestBody = "{\"title\": \"$title\", \"parent_folder\": \"$parentFolder\"}"
        val request = if( id == 0 ) {
            buildRequest("folder", "post", requestBody)
        } else {
            buildRequest("folder/$id", "put", requestBody)
        }

        return flow {
            if(request != null) {
                client.newCall(request).execute().use { response ->

                    if(response.code < 300) {
                        // body to object
                        val content = response.body.string()
                        val statusResponse =
                            super.json
                                .decodeFromString<StatusSingleResponse<Folder>>(content)

                        if(statusResponse.status == "error") {
                            throw RESTException(errorTitle, 501, "")
                        } else {
                            emit(statusResponse.item)
                        }
                    } else {
                        throw RESTException(errorTitle, response.code, response.message)
                    }
                }
            }
        }.catch { ex ->
            setError(ex)
        }
    }

    /**
     * Hash a Folder
     * @see [API-Docs](https://nextcloud-bookmarks.readthedocs.io/en/latest/folder.html#hash-a-folder)
     *
     * @param folder Folder
     *     the folder to hash
     *
     * @return Flow<String>
     *     the hash of the folder
     */
    fun hashFolder(folder: Folder): Flow<String> {
        val request = buildRequest("folder/${folder.id}/hash", "get", null)

        return flow {
            if(folder.id == 0) {
                throw RESTException(errorTitle, 501, "")
            }

            if(request != null) {
                client.newCall(request).execute().use { response ->

                    if(response.code < 300) {
                        val content = response.body.string()
                        val statusResponse = json.decodeFromString<StatusResponse<String>>(content)

                        if(statusResponse.status == "error") {
                            throw RESTException(errorTitle, 501, "")
                        } else {
                            emit(statusResponse.data)
                        }
                    } else {
                        throw RESTException(errorTitle, response.code, response.message)
                    }
                }
            }
        }.catch { ex ->
            setError(ex)
        }
    }

    /**
     * Deletes a Folder
     * @see [API-Docs](https://nextcloud-bookmarks.readthedocs.io/en/latest/folder.html#delete-a-folder)
     *
     * @param folder Folder
     *     the folder to delete
     */
    fun deleteFolder(folder: Folder) {
        try {
            if(folder.id != 0) {
                val request = buildRequest("folder/${folder.id}", "delete", null)
                if(request != null) {
                    client.newCall(request).execute().use { response ->
                        if(response.code >= 300) {
                            throw RESTException(errorTitle, response.code, response.message)
                        }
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
     * Adds a Bookmark to a Folder
     * @see [API-Docs](https://nextcloud-bookmarks.readthedocs.io/en/latest/folder.html#add-bookmark-to-folder)
     *
     * @param folder Folder
     *      the folder to add the bookmark
     *
     * @param bookmark Bookmark
     *      the bookmark to add
     */
    fun addBookmark(folder: Folder, bookmark: Bookmark) {
        try {
            val request = buildRequest("folder/${folder.id}/bookmarks/${bookmark.id}", "post", null)
            if(request != null) {
                client.newCall(request).execute().use { response ->
                    if(response.code >= 300) {
                        throw RESTException(errorTitle, response.code, response.message)
                    }
                }
            }
        } catch (ex: Exception) {
            setError(ex)
        }
    }

    /**
     * Deletes a Bookmark from a Folder
     * @see [API-Docs](https://nextcloud-bookmarks.readthedocs.io/en/latest/folder.html#remove-bookmark-from-folder)
     *
     * @param folder Folder
     *      the folder to remove the bookmark
     *
     * @param bookmark Bookmark
     *      the bookmark to remove
     */
    fun deleteBookmark(folder: Folder, bookmark: Bookmark) {
        try {
            val request = buildRequest("folder/${folder.id}/bookmarks/${bookmark.id}", "delete", null)
            if(request != null) {
                client.newCall(request).execute().use { response ->
                    if(response.code >= 300) {
                        throw RESTException(errorTitle, response.code, response.message)
                    }
                }
            }
        } catch (ex: Exception) {
            setError(ex)
        }
    }

    /**
     * Get folder’s content order
     * @see [API-Docs](https://nextcloud-bookmarks.readthedocs.io/en/latest/folder.html#get-folder-s-content-order)
     *
     * @param folder Folder
     *      the folder
     *
     * @param layers int
     *      The number of tree layers to return, defaults to 0 which returns only the immediate children
     *
     * @return Flow<List<Order>>
     *      the order of the folder
     */
    fun getOrder(folder: Folder, layers: Int? = null): Flow<List<Order>> {
        val parameter = if(layers != null) {
            "?layers=$layers"
        } else { "" }

        // send request
        val request = buildRequest("folder/${folder.id}/childorder$parameter", "get", null)

        return flow {
            if(request != null) {
                client.newCall(request).execute().use { response ->

                    if(response.code < 300) {
                        // body to object
                        val content = response.body.string()
                        val statusResponse =
                            super.json
                                .decodeFromString<StatusResponse<Array<Order>>>(content)

                        if(statusResponse.status == "error") {
                            throw RESTException(errorTitle, 501, "")
                        } else {
                            emit(statusResponse.data.toList())
                        }
                    } else {
                        throw RESTException(errorTitle, response.code, response.message)
                    }
                }
            }
        }.catch { ex ->
            setError(ex)
        }
    }

    /**
     * Set folder’s content order
     * @see [API-Docs](https://nextcloud-bookmarks.readthedocs.io/en/latest/folder.html#set-folder-s-content-order)
     *
     * @param folder Folder
     *      the folder
     *
     * @param order List<Order>
     *      the order of the folder
     *
     */
    fun setOrder(folder: Folder, order: List<Order>) {
        try {
            val obj = Orders(order.toTypedArray())
            val body = json.encodeToString(obj)

            val request = buildRequest("folder/${folder.id}/childorder", "patch", body)
            if(request != null) {
                client.newCall(request).execute().use { response ->
                    if(response.code >= 300) {
                        throw RESTException(errorTitle, response.code, response.message)
                    }
                }
            }
        } catch (ex: Exception) {
            setError(ex)
        }
    }

    /**
     * Get folder’s content
     * @see [API-Docs](https://nextcloud-bookmarks.readthedocs.io/en/latest/folder.html#get-folder-s-contents)
     *
     * @param folder Folder
     *      the folder
     *
     * @param layers int
     *      The number of tree layers to return, defaults to 0 which returns only the immediate children
     *
     * @return Flow<List<Content>>
     *      the content of the folder
     */
    fun getContent(folder: Folder, layers: Int? = null): Flow<List<Content>> {
        val parameter = if(layers != null) {
            "?layers=$layers"
        } else { "" }

        // send request
        val request = buildRequest("folder/${folder.id}/children$parameter", "get", null)

        return flow {
            if(request != null) {
                client.newCall(request).execute().use { response ->

                    if(response.code < 300) {
                        // body to object
                        val content = response.body.string()
                        val statusResponse =
                            super.json
                                .decodeFromString<StatusResponse<Array<Content>>>(content)

                        if(statusResponse.status == "error") {
                            throw RESTException(errorTitle, 501, "")
                        } else {
                            emit(statusResponse.data.toList())
                        }
                    } else {
                        throw RESTException(errorTitle, response.code, response.message)
                    }
                }
            }
        }.catch { ex ->
            setError(ex)
        }
    }

    /**
     * Get folder’s content count
     * @see [API-Docs](https://nextcloud-bookmarks.readthedocs.io/en/latest/folder.html#get-folder-s-content-count)
     *
     * @param folder Folder
     *      the folder to count
     *
     * @return Flow<Int>
     *      the count of the folder
     */
    fun countContent(folder: Folder): Flow<Int> {

        // send request
        val request = buildRequest("folder/${folder.id}/count", "get", null)

        return flow {
            if(request != null) {
                client.newCall(request).execute().use { response ->

                    if(response.code < 300) {
                        // body to object
                        val content = response.body.string()
                        val statusResponse =
                            super.json
                                .decodeFromString<StatusSingleResponse<Int>>(content)

                        if(statusResponse.status == "error") {
                            throw RESTException(errorTitle, 501, "")
                        } else {
                            emit(statusResponse.item)
                        }
                    } else {
                        throw RESTException(errorTitle, response.code, response.message)
                    }
                }
            }
        }.catch { ex ->
            setError(ex)
        }
    }

    /**
     * Get public token
     * @see [API-Docs](https://nextcloud-bookmarks.readthedocs.io/en/latest/folder.html#get-public-token)
     *
     * @param folder Folder
     *     the folder to get public token from
     *
     * @return Flow<String?>
     *     the public token
     */
    fun getToken(folder: Folder): Flow<String?> {
        // send request
        val request = buildRequest("folder/${folder.id}/publictoken", "get", null)

        return flow {
            if(request != null) {
                client.newCall(request).execute().use { response ->

                    if(response.code < 300) {
                        // body to object
                        val content = response.body.string()
                        val statusResponse =
                            super.json
                                .decodeFromString<StatusOptionalSingleResponse<String>>(content)

                        if(statusResponse.status == "error") {
                            throw RESTException(errorTitle, 501, "")
                        } else {
                            emit(statusResponse.item)
                        }
                    } else {
                        throw RESTException(errorTitle, response.code, response.message)
                    }
                }
            }
        }.catch { ex ->
            setError(ex)
        }
    }

    /**
     * Create public token
     * @see [API-Docs](https://nextcloud-bookmarks.readthedocs.io/en/latest/folder.html#create-public-token)
     *
     * @param folder Folder
     *     the folder to get public token from
     *
     * @return Flow<String?>
     *     the public token
     */
    fun createToken(folder: Folder): Flow<String?> {
        // send request
        val request = buildRequest("folder/${folder.id}/publictoken", "post", null)

        return flow {
            if(request != null) {
                client.newCall(request).execute().use { response ->

                    if(response.code < 300) {
                        // body to object
                        val content = response.body.string()
                        val statusResponse =
                            super.json
                                .decodeFromString<StatusOptionalSingleResponse<String>>(content)

                        if(statusResponse.status == "error") {
                            throw RESTException(errorTitle, 501, "")
                        } else {
                            emit(statusResponse.item)
                        }
                    } else {
                        throw RESTException(errorTitle, response.code, response.message)
                    }
                }
            }
        }.catch { ex ->
            setError(ex)
        }
    }

    /**
     * Delete public token
     * @see [API-Docs](https://nextcloud-bookmarks.readthedocs.io/en/latest/folder.html#delete-public-token)
     *
     * @param folder Folder
     *     the folder to get public token from
     */
    fun deleteToken(folder: Folder) {
        try {
            // send request
            val request = buildRequest("folder/${folder.id}/publictoken", "delete", null)

            if(request != null) {
                client.newCall(request).execute().use { response ->

                    if(response.code < 300) {
                        // body to object
                        val content = response.body.string()
                        val statusResponse =
                            super.json
                                .decodeFromString<StatusOptionalSingleResponse<String>>(content)

                        if(statusResponse.status == "error") {
                            throw RESTException(errorTitle, 501, "")
                        }
                    } else {
                        throw RESTException(errorTitle, response.code, response.message)
                    }
                }
            }
        } catch (ex: Exception) {
            setError(ex)
        }
    }
}