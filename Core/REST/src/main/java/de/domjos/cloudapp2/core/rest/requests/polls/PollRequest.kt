/*
 * Copyright (c) 2025 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.rest.requests.polls

import de.domjos.cloudapp2.core.db.model.Authentication
import de.domjos.cloudapp2.core.rest.model.polls.InputPoll
import de.domjos.cloudapp2.core.rest.model.polls.OCSPollResponse
import de.domjos.cloudapp2.core.rest.model.polls.OCSPollsResponse
import de.domjos.cloudapp2.core.rest.model.polls.Poll
import de.domjos.cloudapp2.core.rest.model.polls.PollData
import de.domjos.cloudapp2.core.rest.model.polls.UpdatePoll
import de.domjos.cloudapp2.core.rest.base.VersionedRequest
import de.domjos.cloudapp2.core.rest.model.polls.Addresses
import de.domjos.cloudapp2.core.rest.model.polls.OCSAddressesResponse
import de.domjos.cloudapp2.core.rest.model.polls.PollsData
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import okhttp3.Response

class PollRequest(authentication: Authentication?) :
    VersionedRequest(
        authentication,
        mapOf(
            "28" to "/index.php/apps/polls/api/v1.0/",
            "29" to "/index.php/apps/polls/api/v1.0/",
            "30" to "/ocs/v2.php/apps/polls/api/v1.0/",
            "31" to "/ocs/v2.php/apps/polls/api/v1.0/",
            "32" to "/ocs/v2.php/apps/polls/api/v1.0/",
            "33" to "/ocs/v2.php/apps/polls/api/v1.0/",
            "34" to "/ocs/v2.php/apps/polls/api/v1.0/",
            "35" to "/ocs/v2.php/apps/polls/api/v1.0/",
        )
    ) {

    /**
     * Get a List of Polls
     *
     * @return flow with list of polls
     */
    fun getPolls(): Flow<List<Poll>?> {

        // send request
        val request = buildRequest("polls?format=json", "get", null)

        return flow {
            if(request != null) {
                client.newCall(request).execute().use { response ->
                    when {
                        version.startsWith("28") || version.startsWith("29") -> {
                            if(response.code == 200) {
                                val data = json.decodeFromString<PollsData>(response.body.string())
                                emit(data.polls.toList())
                            }
                        }
                        else -> {
                            if(response.code == 200) {
                                val data = json.decodeFromString<OCSPollsResponse>(response.body.string())
                                emit(data.ocs.data.polls.toList())
                            }
                        }
                    }
                }
            }
        }.catch { ex ->
            setError(ex)
        }
    }

    /**
     * Get the poll with the id
     *
     * @param id ID of the poll
     *
     * @return flow with poll
     */
    fun getPoll(id: Int): Flow<PollData?> {
        // send request
        val request = buildRequest("poll/${id}?format=json", "get", null)

        return flow {
            if(request != null) {
                client.newCall(request).execute().use { response ->
                    emit(getVersionedPollResponse(response))
                }
            }
        }.catch { ex ->
            setError(ex)
        }
    }

    /**
     * Insert a new poll
     *
     * @param poll params to insert
     *
     * @return flow with poll-data
     */
    fun insertPoll(poll: InputPoll): Flow<PollData?> {

        // create String-Data
        val body = json.encodeToString(poll)

        // send request
        val request = buildRequest("poll?format=json", "post", body)

        return flow {
            if(request != null) {
                client.newCall(request).execute().use { response ->
                    emit(getVersionedPollResponse(response))
                }
            }
        }.catch { ex ->
            setError(ex)
        }
    }

    /**
     * Update an existing poll with more data
     *
     * @param id id of the poll to update
     * @param poll params to update
     *
     * @return flow with poll-data
     */
    fun updatePoll(id: Long, poll: UpdatePoll): Flow<PollData?> {
        // create String-Data
        val body = json.encodeToString(poll)

        // send request
        val request = buildRequest("poll/${id}?format=json", "put", body)

        return flow {
            if(request != null) {
                client.newCall(request).execute().use { response ->
                    emit(getVersionedPollResponse(response))
                }
            }
        }.catch { ex ->
            setError(ex)
        }
    }

    /**
     * Delete an existing poll
     *
     * @param id id of the poll
     *
     * @return flow with poll-data
     */
    fun deletePoll(id: Long): Flow<PollData?> {

        // send request
        val request = buildRequest("poll/${id}?format=json", "delete", null)

        return flow {
            if(request != null) {
                client.newCall(request).execute().use { response ->
                    emit(getVersionedPollResponse(response))
                }
            }
        }.catch { ex ->
            setError(ex)
        }
    }

    /**
     * Clone an existing poll
     *
     * @param id id of the poll
     *
     * @return flow with poll-data
     */
    fun clonePoll(id: Long): Flow<PollData?> {

        // build request
        val request = buildRequest("poll/${id}/clone?format=json", "post", null)

        return flow {
            if(request != null) {
                client.newCall(request).execute().use { response ->
                    emit(getVersionedPollResponse(response))
                }
            }
        }.catch { ex ->
            setError(ex)
        }

    }

    /**
     * Toggle-Archive state
     *
     * @param id id of the poll
     *
     * @return flow with poll-data
     */
    fun toggleArchived(id: Long): Flow<PollData?> {

        // build request
        val request = buildRequest("poll/${id}/archive/toggle?format=json", "put", null)
        return flow {
            if(request != null) {
                client.newCall(request).execute().use { response ->
                    emit(getVersionedPollResponse(response))
                }
            }
        }.catch { ex ->
            setError(ex)
        }
    }

    /**
     * Close poll
     *
     * @param id of the poll
     *
     * @return flow with poll-data
     */
    fun close(id: Long): Flow<PollData?> {

        // build request
        val request = buildRequest("poll/${id}/close?format=json", "put", null)
        return flow {
            if(request != null) {
                client.newCall(request).execute().use { response ->
                    emit(getVersionedPollResponse(response))
                }
            }
        }.catch { ex ->
            setError(ex)
        }
    }

    /**
     * Reopen poll
     *
     * @param id of the poll
     *
     * @return flow with poll-data
     */
    fun reopen(id: Long): Flow<PollData?> {

        // build request
        val request = buildRequest("poll/${id}/reopen?format=json", "put", null)
        return flow {
            if(request != null) {
                client.newCall(request).execute().use { response ->
                    emit(getVersionedPollResponse(response))
                }
            }
        }.catch { ex ->
            setError(ex)
        }
    }

    /**
     * List email-Addresses of the poll
     *
     * @param id of the poll
     *
     * @return flow with email-addresses
     */
    fun listEmailAddresses(id: Long): Flow<Addresses?> {
        // build request
        val request = buildRequest("poll/${id}/addresses?format=json", "get", null)
        return flow {
            if(request != null) {
                client.newCall(request).execute().use { response ->
                    try {
                        val obj = json.decodeFromString<OCSAddressesResponse>(response.body.string())
                        emit(obj.ocs.data)
                    } catch (ex: Exception) {
                        print(ex)
                    }
                }
            }
        }.catch { ex ->
            setError(ex)
        }
    }

    /**
     * Transfer the ownership of a poll
     *
     * @param id id of the poll
     * @param userName user to transfer to
     *
     * @return flow with state
     */
    fun transferOwnershipOfPoll(id: Long, userName: String): Flow<Boolean> {
        // build request
        val request = buildRequest("poll/${id}/transfer/$userName?format=json", "put", null)
        return flow {
            if(request != null) {
                client.newCall(request).execute().use { response ->
                    emit(response.code == 200)
                }
            }
        }.catch { ex ->
            setError(ex)
        }
    }

    /**
     * Transfer the ownership of all polls of a user
     *
     * @param currentUser user of the old polls
     * @param userName user to transfer to
     *
     * @return flow with state
     */
    fun transferOwnership(currentUser: String, userName: String): Flow<Boolean> {
        // build request
        val request = buildRequest("poll/transfer/$currentUser/$userName?format=json", "put", null)
        return flow {
            if(request != null) {
                client.newCall(request).execute().use { response ->
                    emit(response.code == 200)
                }
            }
        }.catch { ex ->
            setError(ex)
        }
    }

    /**
     * trash or un-trash a poll
     *
     * @param id id of the poll
     *
     * @return flow with poll
     */
    fun trashOrUnTrashPoll(id: Long): Flow<PollData?> {

        // build request
        val request = buildRequest("poll/${id}/trash?format=json", "post", null)

        return flow {
            if(request != null) {
                client.newCall(request).execute().use { response ->
                    emit(getVersionedPollResponse(response))
                }
            }
        }.catch { ex ->
            setError(ex)
        }
    }

    /**
     * Returns poll-data changed by version
     *
     * @param response the Response-body
     *
     * @return the poll-data
     */
    private fun getVersionedPollResponse(response: Response): PollData? {
        return when {
            version.startsWith("28") || version.startsWith("29") -> {
                if(response.code in 200..<300) {
                    val data = json.decodeFromString<PollData>(response.body.string())
                    data
                } else {
                    null
                }
            }
            else -> {
                if(response.code in 200..<300) {
                    val data = json.decodeFromString<OCSPollResponse>(response.body.string())
                    data.ocs.data
                } else {
                    null
                }
            }
        }
    }
}