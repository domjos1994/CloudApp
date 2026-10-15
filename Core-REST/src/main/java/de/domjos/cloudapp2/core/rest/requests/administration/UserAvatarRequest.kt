/*
 * Copyright (c) 2025 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.rest.requests.administration

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import de.domjos.cloudapp2.core.db.model.Authentication
import de.domjos.cloudapp2.core.rest.base.BasicRequest
import kotlin.jvm.Throws

class UserAvatarRequest(authentication: Authentication?) : BasicRequest(authentication, "/index.php/") {

    @Throws(Exception::class)
    fun getUserAvatar(userId: String, size: Int): Bitmap? {
        // send request
        val request = buildRequest("avatar/$userId/$size", "get", null)

        client.newCall(request!!).execute().use { response ->
            if(response.code == 200) {
                val input = response.body
                val inputStream = input.byteStream()
                val options = BitmapFactory.Options()
                options.outConfig = Bitmap.Config.ARGB_8888
                return BitmapFactory.decodeStream(inputStream, null, options)
            }
            return null
        }
    }
}