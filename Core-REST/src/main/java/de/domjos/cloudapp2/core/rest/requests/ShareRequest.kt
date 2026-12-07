/*
 * Copyright (c) 2024 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.rest.requests

import de.domjos.cloudapp2.core.rest.model.shares.InsertShare
import de.domjos.cloudapp2.core.rest.model.shares.OCSObject
import de.domjos.cloudapp2.core.rest.model.shares.OCSObject2
import de.domjos.cloudapp2.core.rest.model.shares.Share
import de.domjos.cloudapp2.core.rest.model.shares.UpdateShare
import de.domjos.cloudapp2.core.db.model.Authentication
import de.domjos.cloudapp2.core.rest.base.BasicRequest
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import java.net.URLDecoder
import java.nio.charset.StandardCharsets

/**
 * Class to getting your own shares and getting files that are shared for you.
 * Creating, updating and deleting shares
 * @see Share
 * @author Dominic Joas
 */
class ShareRequest(private val authentication: Authentication?) : BasicRequest(authentication, "/ocs/v2.php/apps/files_sharing/api/v1/") {

    /**
     * Getting a list of shares
     * @param sharedWithMe if true show files that are shared with you
     * if false get your own shares
     * @return flow with a list of shares
     */
    @Throws(Exception::class)
    fun getShares(sharedWithMe: Boolean): Flow<List<Share>> {

        val request = buildRequest("shares?format=json${if(sharedWithMe) "&shared_with_me=true" else ""}", "GET", null)

        return flow {
            if(request!=null) {
                if(sharedWithMe && (sharedWithMeTS == null || (sharedWithMeTS ?: 0L) + (300 * 1000) <= System.currentTimeMillis())) {
                    client.newCall(request).execute().use { response ->

                        // string to object
                        val content = response.body.string()
                        val ocsObject =  super.json.decodeFromString<OCSObject>(content)

                        // check status
                        if(ocsObject.ocs.meta.statuscode == 200) {
                            val result = ocsObject.ocs.data.toList()
                            sharedWithMeList = result
                            sharedWithMeTS = System.currentTimeMillis()
                            emit(sharedWithMeList ?: listOf())
                        }
                    }
                } else if(!sharedWithMe && (sharedByMeTS == null || (sharedByMeTS ?: 0L) + (300 * 1000) <= System.currentTimeMillis())) {
                    client.newCall(request).execute().use { response ->

                        // string to object
                        val content = response.body.string()
                        val ocsObject =  super.json.decodeFromString<OCSObject>(content)

                        // check status
                        if(ocsObject.ocs.meta.statuscode == 200) {
                            val result = ocsObject.ocs.data.toList()
                            sharedByMeList = result
                            sharedByMeTS = System.currentTimeMillis()
                            emit(sharedByMeList ?: listOf())
                        }
                    }
                } else {
                    if(sharedWithMe) emit(sharedWithMeList ?: listOf()) else emit(sharedByMeList ?: listOf())
                }
            }
        }
    }

    companion object {
        private var sharedWithMeList: List<Share>? = null
        private var sharedByMeList: List<Share>? = null
        private var sharedWithMeTS: Long? = null
        private var sharedByMeTS: Long? = null
    }

    /**
     * Add a new share
     * @param share the new share to add
     * @see InsertShare
     * @return the flow with the new share
     */
    @Throws(Exception::class)
    fun addShare(share: InsertShare): Flow<Share?> {

        sharedByMeTS = null

        // edit path and build request
        val user = authentication?.userName ?: ""
        share.path = if(share.path.contains(user)) {
            share.path.split(user)[1]
        } else { share.path }
        share.path = URLDecoder.decode(share.path, StandardCharsets.UTF_8.name())
        val content = super.json.encodeToString<InsertShare>(share)
        val request = buildRequest("shares?format=json", "POST", content)

        return flow {
            if(request != null) {
                client.newCall(request).execute().use { response ->

                    // check status
                    if(response.code == 200) {

                        // create object with data
                        val res = response.body.string()
                        val ocsObject = super.json.decodeFromString<OCSObject2>(res)
                        emit(ocsObject.ocs.data)
                    } else {
                        throw Exception("State: ${response.code}")
                    }
                }
            }
        }
    }

    /**
     * Delete an existing share
     * @param id the id of the share
     * @return flow with message if something is wrong
     */
    @Throws(Exception::class)
    fun deleteShare(id: Long): Flow<String> {

        sharedByMeTS = null

        // create request
        val request = buildRequest("shares/${id}?format=json", "DELETE", null)

        return flow {
            if(request != null) {
                client.newCall(request).execute().use { response ->

                    // check status
                    if(response.code == 200) {
                        emit("")
                    }
                }
            }
        }
    }

    /**
     * Update an existing share
     * @see UpdateShare
     * @param id the id of the share
     * @param updateShare the updated data
     * @return flow with updated share
     */
    @Throws(Exception::class)
    fun updateShare(id: Int, updateShare: UpdateShare): Flow<Share?> {

        sharedByMeTS = null

        // create request
        val request = buildRequest("shares/${id}?format=json", "PUT", super.json.encodeToString<UpdateShare>(updateShare))

        return flow {
            if(request != null) {
                client.newCall(request).execute().use { response ->

                    // check status
                    if(response.code == 200) {

                        // string to object
                        val res = response.body.string()
                        val ocsObject = super.json.decodeFromString<OCSObject2>(res)
                        emit(ocsObject.ocs.data)
                    } else {
                        throw Exception("State: ${response.code}")
                    }
                }
            }
        }
    }
}