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
import de.domjos.cloudapp2.core.rest.model.polls.AddressesData
import de.domjos.cloudapp2.core.rest.model.polls.OCSAddressesResponse
import de.domjos.cloudapp2.core.rest.model.polls.OCSTransferResponse
import de.domjos.cloudapp2.core.rest.model.polls.OCSTransfersResponse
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

    fun toggleArchived(id: Long): Flow<PollData?> {

        // build request
        val request = buildRequest("poll/${id}/archive/toggle?format=json", "post", null)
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

    fun close(id: Long): Flow<PollData?> {

        // build request
        val request = buildRequest("poll/${id}/close?format=json", "post", null)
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

    fun reopen(id: Long): Flow<PollData?> {

        // build request
        val request = buildRequest("poll/${id}/reopen?format=json", "post", null)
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

    fun listEmailAddresses(id: Long): Flow<AddressesData?> {
        // build request
        val request = buildRequest("poll/${id}/addresses?format=json", "post", null)
        return flow {
            if(request != null) {
                client.newCall(request).execute().use { response ->
                    val obj = json.decodeFromString<OCSAddressesResponse>(response.body.string())
                    emit(obj.ocs.data)
                }
            }
        }.catch { ex ->
            setError(ex)
        }
    }

    fun transferOwnershipOfPoll(id: Long, userName: String): Flow<PollData?> {
        // build request
        val request = buildRequest("poll/${id}/transfer/$userName?format=json", "post", null)
        return flow {
            if(request != null) {
                client.newCall(request).execute().use { response ->
                    val obj = json.decodeFromString<OCSTransferResponse>(response.body.string())
                    emit(obj.ocs.data.transferred)
                }
            }
        }.catch { ex ->
            setError(ex)
        }
    }

    fun transferOwnership(currentUser: String, userName: String): Flow<List<PollData>> {
        // build request
        val request = buildRequest("poll/transfer/$currentUser/$userName?format=json", "post", null)
        return flow {
            if(request != null) {
                client.newCall(request).execute().use { response ->
                    val obj = json.decodeFromString<OCSTransfersResponse>(response.body.string())
                    emit(obj.ocs.data.transferred.toList())
                }
            }
        }.catch { ex ->
            setError(ex)
        }
    }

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
}