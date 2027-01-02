/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.rest.base

import android.util.Log
import androidx.lifecycle.MutableLiveData
import de.domjos.cloudapp2.core.db.model.Authentication
import de.domjos.cloudapp2.core.rest.requests.administration.StatusRequest
import kotlinx.serialization.json.Json
import okhttp3.MediaType
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit

open class VersionedRequest(authentication: Authentication?, versionedPaths: Map<String, String>) {
    private val jsonType: MediaType = "application/json".toMediaType()

    protected val json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
        coerceInputValues = true
    }
    protected val client: OkHttpClient
    private val urls: Map<String, String>
    val error = MutableLiveData<String?>()
    protected var version = ""

    init {
        if(authentication!=null) {
            this.client = OkHttpClient.Builder()
                .addInterceptor(BasicAuthInterceptor(authentication.userName, authentication.password))
                .callTimeout(120L, TimeUnit.SECONDS)
                .readTimeout(120L, TimeUnit.SECONDS)
                .writeTimeout(300L, TimeUnit.SECONDS)
                .connectTimeout(120L, TimeUnit.SECONDS)
                .build()
            this.urls = versionedPaths.map {
                val url = "${authentication.url}${it.value}"
                it.key to url
            }.toMap()

            if(version.isEmpty()) {
                version = StatusRequest(authentication).getStatus()?.versionstring ?: ""
            }
        } else {
            this.client = OkHttpClient()
            this.urls = emptyMap()
        }
    }

    protected fun buildRequest(endPoint: String, method: String, body: String?, headers: Map<String, String> = mapOf()): Request? {
        val filtered = this.urls.filter { version.startsWith(it.key) }
        val url = if(filtered.isNotEmpty()) {
            filtered.values.firstOrNull() ?: ""
        } else {
            ""
        }

        if(url != "") {
            val builder = if(method.lowercase()=="get") {
                Request.Builder()
                    .url("$url$endPoint")
                    .addHeader("OCS-APIRequest", "true")
            } else if(method.lowercase()=="post") {
                if(body==null) {
                    Request.Builder()
                        .url("${url}$endPoint")
                        .addHeader("OCS-APIRequest", "true")
                        .post(RequestBody.EMPTY)
                } else {
                    Request.Builder()
                        .url("${url}$endPoint")
                        .addHeader("OCS-APIRequest", "true")
                        .post(body.toRequestBody(jsonType))
                }
            } else if(method.lowercase()=="delete") {
                Request.Builder()
                    .url("${url}$endPoint")
                    .addHeader("OCS-APIRequest", "true")
                    .delete(body?.toRequestBody(jsonType))
            } else if(method.lowercase()=="patch") {
                Request.Builder()
                    .url("${url}$endPoint")
                    .addHeader("OCS-APIRequest", "true")
                    .patch(body?.toRequestBody(jsonType)!!)
            } else if(method.lowercase()=="put") {
                if(body != null) {
                    Request.Builder()
                        .url("${url}$endPoint")
                        .addHeader("OCS-APIRequest", "true")
                        .put(body.toRequestBody(jsonType))
                } else {
                    Request.Builder()
                        .url("${url}$endPoint")
                        .addHeader("OCS-APIRequest", "true")
                        .put(RequestBody.EMPTY)
                }
            } else {
                null
            }
            if(builder != null) {
                headers.forEach { (key, value) ->  builder.addHeader(key, value)}
                return builder.build()
            }
        }
        return null
    }

    protected fun setError(ex: Throwable) {
        this.error.postValue(ex.message)
        Log.e("REST-Exception", ex.message, ex)
    }
}