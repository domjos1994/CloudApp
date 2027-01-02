/*
 * Copyright (c) 2025 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.rest.requests.bookmarks

import android.content.Context
import de.domjos.cloudapp2.core.rest.RESTException
import de.domjos.cloudapp2.core.rest.model.bookmarks.Bookmark
import de.domjos.cloudapp2.core.rest.model.bookmarks.StatusOptionalSingleResponse
import de.domjos.cloudapp2.core.rest.model.bookmarks.StatusResponse
import de.domjos.cloudapp2.core.rest.model.bookmarks.StatusSingleResponse
import de.domjos.cloudapp2.core.rest.base.BasicRequest
import de.domjos.cloudapp2.core.db.model.Authentication
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import java.io.File
import java.net.URLEncoder

/**
 * Request for the API of the Bookmarks-App
 * @see [Nextcloud-App](https://apps.nextcloud.com/apps/bookmarks)
 *
 * This is the Endpoint for the Bookmarks
 * @see getBookmarks List Bookmarks
 * @see getBookmark Get Bookmark
 * @see insertOrUpdateBookmark Insert or Update a Bookmark
 * @see deleteBookmark Delete a Bookmark
 * @see getBookmarkImage Get the Image of a Bookmark
 * @see getBookmarkFavicon Get the Favicon of a Bookmark
 * @see clickBookmark Click a Bookmark
 */
class BookmarkRequest(
    context: Context,
    authentication: Authentication?
) : BasicRequest(authentication, "/index.php/apps/bookmarks/public/rest/v2/", File(context.cacheDir, "bookmarks${authentication?.id}")) {
    private val exApi = "No API-Key provided"
    private val exApiMessage = "Please provide an API-Key for the Preview: ${authentication?.url}/settings/admin/bookmarks"

    /**
     * Returns a List of Bookmarks
     * @see [API-Docs](https://nextcloud-bookmarks.readthedocs.io/en/latest/bookmark.html#query-bookmarks)
     * @return Flow<List<Bookmark>>
     *     List of Bookmarks
     */
    fun getBookmarks(folder: Int? = null): Flow<List<Bookmark>> {
        val param = if(folder != null) {
            "?folder=$folder"
        } else { "" }

        // send request
        val request = buildRequest("bookmark$param", "get", null, useCache = true)

        return flow {
            if(request != null) {
                client.newCall(request).execute().use { response ->

                    if(response.code < 300) {
                        // body to object
                        val content = response.body.string()
                        val statusResponse =
                            super.json
                                .decodeFromString<StatusResponse<Array<Bookmark>>>(content)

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
     * Returns a Bookmark by id
     * @see [API-Docs](https://nextcloud-bookmarks.readthedocs.io/en/latest/bookmark.html#get-a-bookmark)
     * @param id Int
     *     id of the Bookmark
     * @return Flow<Bookmark>
     *     Bookmark
     */
    fun getBookmark(id: Int): Flow<Bookmark> {
        val request = buildRequest("bookmark/$id", "get", null)

        return flow {
            if(request != null) {
                client.newCall(request).execute().use { response ->

                    if(response.code < 300) {
                        // body to object
                        val content = response.body.string()
                        val statusResponse =
                            super.json
                                .decodeFromString<StatusSingleResponse<Bookmark>>(content)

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
     * Inserts or Updates a Bookmark
     * @see [API-Docs (Insert)](https://nextcloud-bookmarks.readthedocs.io/en/latest/bookmark.html#create-a-bookmark)
     * @see [API-Docs (Update)](https://nextcloud-bookmarks.readthedocs.io/en/latest/bookmark.html#edit-a-bookmark)
     * @param bookmark Bookmark
     *     the Bookmark to insert or update
     *     if id is 0 a new Bookmark will be created
     * @return Flow<Bookmark>
     *     the created Bookmark
     */
    fun insertOrUpdateBookmark(bookmark: Bookmark): Flow<Bookmark> {
        val body = super.json.encodeToString(bookmark)
        val request = if(bookmark.id != 0) {
            buildRequest("bookmark/${bookmark.id}", "put", body)
        } else {
            buildRequest("bookmark", "post", body)
        }

        return flow {
            if(request != null) {
                client.newCall(request).execute().use { response ->

                    if(response.code < 300) {
                        // body to object
                        val content = response.body.string()
                        val statusResponse =
                            super.json
                                .decodeFromString<StatusOptionalSingleResponse<Bookmark>>(content)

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
     * Deletes an existing Bookmark
     * @see [API-Docs](https://nextcloud-bookmarks.readthedocs.io/en/latest/bookmark.html#delete-a-bookmark)
     * @param bookmark Bookmark
     *      the bookmark to delete
     */
    fun deleteBookmark(bookmark: Bookmark) {
        try {
            if(bookmark.id != 0) {
                val request = buildRequest("bookmark/${bookmark.id}", "delete", null)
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
     * Returns the Image of a Bookmark
     * @see [API-Docs](https://nextcloud-bookmarks.readthedocs.io/en/latest/bookmark.html#get-a-preview-image)
     * @param bookmark Bookmark
     *     the bookmark to get the image from
     *
     * @return Flow<ByteArray>
     *     the image of the bookmark
     */
    fun getBookmarkImage(bookmark: Bookmark): Flow<ByteArray> {
        val request = buildRequest("bookmark/${bookmark.id}/image", "get", null)
        return flow {
            if(request != null) {
                client.newCall(request).execute().use { response ->
                    if(response.code < 300) {
                        response.body.byteStream().use { stream ->
                            emit(stream.readBytes())
                        }
                    } else {
                        if(response.code == 404) {
                            throw RESTException(exApi, 404, exApiMessage)
                        } else {
                            throw RESTException(errorTitle, response.code, response.message)
                        }
                    }
                }
            }
        }.catch { ex ->
            setError(ex)
        }
    }


    /**
     * Returns the Favicon of a Bookmark
     * @see [API-Docs](https://nextcloud-bookmarks.readthedocs.io/en/latest/bookmark.html#get-a-favicon)
     * @param bookmark Bookmark
     *     the bookmark to get the favicon from
     *
     * @return Flow<ByteArray>
     *     the favicon of the bookmark
     */
    fun getBookmarkFavicon(bookmark: Bookmark): Flow<ByteArray> {
        val request = buildRequest("bookmark/${bookmark.id}/favicon", "get", null)
        return flow {
            if(request != null) {
                client.newCall(request).execute().use { response ->
                    if(response.code < 300) {
                        response.body.byteStream().use { stream ->
                            emit(stream.readBytes())
                        }
                    } else {
                        if(response.code == 404) {
                            throw RESTException(exApi, 404, exApiMessage)
                        } else {
                            throw RESTException(errorTitle, response.code, response.message)
                        }
                    }
                }
            }
        }.catch { ex ->
            setError(ex)
        }
    }

    /**
     * Clicks a Bookmark
     * @see [API-Docs](https://nextcloud-bookmarks.readthedocs.io/en/latest/bookmark.html#register-that-a-bookmark-was-opened)
     * @param url String
     *     the url of the bookmark to click
     */
    fun clickBookmark(url: String) {
        try {
            val encodedUrl = URLEncoder.encode(url, "UTF-8")

            val request = buildRequest("bookmark/click?url=$encodedUrl", "post", null)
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
}