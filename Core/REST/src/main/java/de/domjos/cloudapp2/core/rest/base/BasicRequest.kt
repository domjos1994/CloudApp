/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.rest.base

import android.util.Log
import androidx.lifecycle.MutableLiveData
import de.domjos.cloudapp2.core.rest.model.ocs.Meta
import de.domjos.cloudapp2.core.db.model.Authentication
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.Cache
import okhttp3.CacheControl
import okhttp3.Call
import okhttp3.Credentials
import okhttp3.Interceptor
import okhttp3.MediaType
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import java.io.File
import java.io.IOException
import java.net.InetSocketAddress
import java.net.Proxy
import java.util.concurrent.TimeUnit
import kotlin.time.Duration.Companion.minutes


open class BasicRequest(authentication: Authentication?, urlPart: String, private val cachFolder: File? = null) {
    private val jsonType: MediaType = "application/json".toMediaType()
    private val urlFormEncodedType: MediaType = "application/x-www-form-urlencoded".toMediaType()
    protected val errorTitle = "Error in Request"

    protected val json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
        coerceInputValues = true
    }
    protected val client: OkHttpClient
    private val url: String
    val error = MutableLiveData<String?>()

    init {
        if(authentication!=null) {
            this.client = createClient(authentication, 120L, 300L, cachFolder)
            this.url = "${authentication.url}$urlPart"
        } else {
            this.client = OkHttpClient()
            this.url = ""
        }
    }

    @Suppress("SameParameterValue")
    protected fun createClient(authentication: Authentication, cTimeoutSeconds: Long, wTimeoutSeconds: Long, cachFolder: File? = null): OkHttpClient {
        val listener = object : okhttp3.EventListener() {
            override fun dnsEnd(
                call: Call,
                domainName: String,
                inetAddressList: List<java.net.InetAddress>
            ) {
                Log.i("NET", "DNS $domainName -> $inetAddressList")
            }

            override fun connectStart(
                call: Call,
                inetSocketAddress: InetSocketAddress,
                proxy: Proxy
            ) {
                Log.i("NET", "connectStart ${inetSocketAddress.hostString} proxy=$proxy")
            }

            override fun connectFailed(
                call: Call,
                inetSocketAddress: InetSocketAddress,
                proxy: Proxy,
                protocol: Protocol?,
                ioe: IOException
            ) {
                Log.e("NET", "connectFailed ${inetSocketAddress.hostString}: ${ioe.message}", ioe)
            }

            override fun callFailed(call: Call, ioe: IOException) {
                Log.e("NET", "callFailed ${call.request().url}: ${ioe.message}", ioe)
            }
        }


        var builder = OkHttpClient.Builder()
            .addInterceptor(BasicAuthInterceptor(authentication.userName, authentication.password))
            .callTimeout(cTimeoutSeconds, TimeUnit.SECONDS)
            .readTimeout(cTimeoutSeconds, TimeUnit.SECONDS)
            .writeTimeout(wTimeoutSeconds, TimeUnit.SECONDS)
            .connectTimeout(cTimeoutSeconds, TimeUnit.SECONDS)
            .eventListener(listener)

        if(cachFolder != null) {
            builder = builder.cache(Cache(cachFolder, 10 * 1024 * 1024))
        }

        return builder.build()
    }

    protected fun setError(ex: Throwable) {
        this.error.postValue(ex.message)
        Log.e("REST-Exception", ex.message, ex)
    }

    protected fun buildRequest(endPoint: String, method: String, body: String?, headers: Map<String, String> = mapOf(), useCache: Boolean = false, isUrlFormEncoded: Boolean = false): Request? {
        val type = if(isUrlFormEncoded) {
            urlFormEncodedType
        } else {
            jsonType
        }

        if(this.url != "") {
            val builder = if(method.lowercase()=="get") {
                Request.Builder()
                    .url("$url$endPoint")
                    .addHeader("OCS-APIRequest", "true")
            } else if(method.lowercase()=="post") {
                if(body==null) {
                    Request.Builder()
                        .url("${this.url}$endPoint")
                        .addHeader("OCS-APIRequest", "true")
                        .post(RequestBody.EMPTY)
                } else {
                    Request.Builder()
                        .url("${this.url}$endPoint")
                        .addHeader("OCS-APIRequest", "true")
                        .post(body.toRequestBody(type))
                }
            } else if(method.lowercase()=="delete") {
                Request.Builder()
                    .url("${this.url}$endPoint")
                    .addHeader("OCS-APIRequest", "true")
                    .delete(body?.toRequestBody(type))
            } else if(method.lowercase()=="patch") {
                Request.Builder()
                    .url("${this.url}$endPoint")
                    .addHeader("OCS-APIRequest", "true")
                    .patch(body?.toRequestBody(type)!!)
            } else if(method.lowercase()=="put") {
                if(body != null) {
                    Request.Builder()
                        .url("${this.url}$endPoint")
                        .addHeader("OCS-APIRequest", "true")
                        .put(body.toRequestBody(type))
                } else {
                    Request.Builder()
                        .url("${this.url}$endPoint")
                        .addHeader("OCS-APIRequest", "true")
                }
            } else {
                null
            }
            if(builder != null) {
                if(this.cachFolder != null) {
                    if(useCache) {
                        builder.cacheControl(CacheControl.Builder().maxAge(5.minutes).build())
                    } else {
                        builder.cacheControl(CacheControl.Builder().noCache().build())
                    }
                }

                headers.forEach { (key, value) ->  builder.addHeader(key, value)}
                return builder.build()
            }
        }
        return null
    }

    @Serializable
    data class JSONResult(val ocs: OCS)

    @Serializable
    data class OCS(val meta: Meta)
}


class BasicAuthInterceptor(user: String, password: String) : Interceptor {
    private val credentials: String = Credentials.basic(user, password)

    @Throws(IOException::class)
    override fun intercept(chain: Interceptor.Chain): Response {
        val request: Request = chain.request()
        val authenticatedRequest: Request = request.newBuilder()
            .header("Authorization", credentials).build()
        return chain.proceed(authenticatedRequest)
    }
}