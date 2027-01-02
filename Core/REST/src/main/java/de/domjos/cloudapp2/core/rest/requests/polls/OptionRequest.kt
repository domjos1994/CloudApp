/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.rest.requests.polls

import de.domjos.cloudapp2.core.db.model.Authentication
import de.domjos.cloudapp2.core.rest.model.polls.Option
import de.domjos.cloudapp2.core.rest.base.VersionedRequest
import de.domjos.cloudapp2.core.rest.model.polls.InputOption
import de.domjos.cloudapp2.core.rest.model.polls.OCSOptionResponse
import de.domjos.cloudapp2.core.rest.model.polls.OCSOptionsResponse
import de.domjos.cloudapp2.core.rest.model.polls.OptionData
import de.domjos.cloudapp2.core.rest.model.polls.OptionsData
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow

class OptionRequest(authentication: Authentication?) :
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

    fun getOptions(id: Long): Flow<List<Option>?> {

        // build request
        val request = buildRequest("poll/${id}/options?format=json", "get", null)

        return flow {
            if(request != null) {
                client.newCall(request).execute().use { response ->
                    when {
                        version.startsWith("28") || version.startsWith("29") -> {
                            if(response.code == 200) {
                                val result = json.decodeFromString<OptionsData>(response.body.string())
                                emit(result.options.toList())
                            } else {
                                error.postValue(response.message)
                                emit(null)
                            }
                        }
                        else -> {
                            if(response.code == 200) {
                                val result = json.decodeFromString<OCSOptionsResponse>(response.body.string())
                                emit(result.ocs.data.options.toList())
                            } else {
                                error.postValue(response.message)
                                emit(null)
                            }
                        }
                    }
                }
            } else {
                emit(null)
            }
        }.catch { ex ->
            setError(ex)
        }
    }

    fun addOptionByText(id: Long, text: String): Flow<List<Option>?> {
        val body = "{\"text\": \"$text\" }"

        // build request
        val request = buildRequest("poll/${id}/options?format=json", "post", body)

        return flow {
            if(request != null) {
                client.newCall(request).execute().use { response ->
                    when {
                        version.startsWith("28") || version.startsWith("29") -> {
                            if(response.code == 200) {
                                val result = json.decodeFromString<OptionsData>(response.body.string())
                                emit(result.options.toList())
                            } else {
                                error.postValue(response.message)
                                emit(null)
                            }
                        }
                        else -> {
                            if(response.code == 201) {
                                val result = json.decodeFromString<OCSOptionsResponse>(response.body.string())
                                emit(result.ocs.data.options.toList())
                            } else {
                                error.postValue(response.message)
                                emit(null)
                            }
                        }
                    }
                }
            } else {
                emit(null)
            }
        }.catch { ex ->
            setError(ex)
        }
    }

    fun addOption(id: Long, inputOption: InputOption): Flow<List<Option>?> {
        val body = "{\"option\": ${json.encodeToString(inputOption)} }"

        // build request
        val request = buildRequest("poll/${id}/option?format=json", "post", body)

        return flow {
            if(request != null) {
                client.newCall(request).execute().use { response ->
                    when {
                        version.startsWith("28") || version.startsWith("29") -> {
                            if(response.code == 200) {
                                val result = json.decodeFromString<OptionData>(response.body.string())
                                emit(listOf(result.option))
                            } else {
                                error.postValue(response.message)
                                emit(null)
                            }
                        }
                        else -> {
                            if(response.code == 201) {
                                val result = json.decodeFromString<OCSOptionResponse>(response.body.string())
                                emit(listOf(result.ocs.data.option))
                            } else {
                                error.postValue(response.message)
                                emit(null)
                            }
                        }
                    }
                }
            } else {
                emit(null)
            }
        }.catch { ex ->
            setError(ex)
        }
    }

    fun updateOption(id: Long, inputOption: InputOption): Flow<List<Option>?> {
        // build request
        val request = buildRequest("option/${id}?format=json", "put", json.encodeToString(inputOption))

        return flow {
            if(request != null) {
                client.newCall(request).execute().use { response ->
                    when {
                        version.startsWith("28") || version.startsWith("29") -> {
                            if(response.code == 200) {
                                val result = json.decodeFromString<OptionData>(response.body.string())
                                emit(listOf(result.option))
                            } else {
                                error.postValue(response.message)
                                emit(null)
                            }
                        }
                        else -> {
                            if(response.code == 200) {
                                val result = json.decodeFromString<OCSOptionResponse>(response.body.string())
                                emit(listOf(result.ocs.data.option))
                            } else {
                                error.postValue(response.message)
                                emit(null)
                            }
                        }
                    }
                }
            } else {
                emit(null)
            }
        }.catch { ex ->
            setError(ex)
        }
    }

    fun deleteOption(id: Long): Flow<List<Option>?> {
        // build request
        val request = buildRequest("option/${id}?format=json", "delete", null)

        return flow {
            if(request != null) {
                client.newCall(request).execute().use { response ->
                    when {
                        version.startsWith("28") || version.startsWith("29") -> {
                            if(response.code == 200) {
                                val result = json.decodeFromString<OptionData>(response.body.string())
                                emit(listOf(result.option))
                            } else {
                                error.postValue(response.message)
                                emit(null)
                            }
                        }
                        else -> {
                            if(response.code == 200) {
                                val result = json.decodeFromString<OCSOptionResponse>(response.body.string())
                                emit(listOf(result.ocs.data.option))
                            } else {
                                error.postValue(response.message)
                                emit(null)
                            }
                        }
                    }
                }
            } else {
                emit(null)
            }
        }.catch { ex ->
            setError(ex)
        }
    }

    fun restoreOption(id: Long): Flow<List<Option>?> {
        // build request
        val request = buildRequest("option/${id}/restore?format=json", "put", null)

        return flow {
            if(request != null) {
                client.newCall(request).execute().use { response ->
                    when {
                        version.startsWith("28") || version.startsWith("29") -> {
                            if(response.code == 200) {
                                val result = json.decodeFromString<OptionData>(response.body.string())
                                emit(listOf(result.option))
                            } else {
                                error.postValue(response.message)
                                emit(null)
                            }
                        }
                        else -> {
                            if(response.code == 200) {
                                val result = json.decodeFromString<OCSOptionResponse>(response.body.string())
                                emit(listOf(result.ocs.data.option))
                            } else {
                                error.postValue(response.message)
                                emit(null)
                            }
                        }
                    }
                }
            } else {
                emit(null)
            }
        }.catch { ex ->
            setError(ex)
        }
    }

    /**
     * Always ends up in status: 400
     * No permission, can't set permission confirm-options in the polls request
     */
    fun switchConfirmOption(id: Long): Flow<List<Option>?> {
        // build request
        val request = buildRequest("option/${id}/confirm?format=json", "put", null)

        return flow {
            if(request != null) {
                client.newCall(request).execute().use { response ->
                    when {
                        version.startsWith("28") || version.startsWith("29") -> {
                            if(response.code == 200) {
                                val result = json.decodeFromString<OptionData>(response.body.string())
                                emit(listOf(result.option))
                            } else {
                                error.postValue(response.message)
                                emit(null)
                            }
                        }
                        else -> {
                            if(response.code == 200) {
                                val result = json.decodeFromString<OCSOptionResponse>(response.body.string())
                                emit(listOf(result.ocs.data.option))
                            } else {
                                error.postValue(response.message)
                                emit(null)
                            }
                        }
                    }
                }
            } else {
                emit(null)
            }
        }.catch { ex ->
            setError(ex)
        }
    }

    fun setOrderOfOption(id: Long, position: Int): Flow<List<Option>?> {
        // build request
        val request = buildRequest("option/${id}/order/$position?format=json", "put", null)

        return flow {
            if(request != null) {
                client.newCall(request).execute().use { response ->
                    when {
                        version.startsWith("28") || version.startsWith("29") -> {
                            if(response.code == 200) {
                                val result = json.decodeFromString<OptionsData>(response.body.string())
                                emit(result.options.toList())
                            } else {
                                error.postValue(response.message)
                                emit(null)
                            }
                        }
                        else -> {
                            if(response.code == 200) {
                                val result = json.decodeFromString<OCSOptionsResponse>(response.body.string())
                                emit(result.ocs.data.options.toList())
                            } else {
                                error.postValue(response.message)
                                emit(null)
                            }
                        }
                    }
                }
            } else {
                emit(null)
            }
        }.catch { ex ->
            setError(ex)
        }
    }
}