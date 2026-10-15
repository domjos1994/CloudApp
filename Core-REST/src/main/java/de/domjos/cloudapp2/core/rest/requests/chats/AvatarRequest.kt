/*
 * Copyright (c) 2025 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.rest.requests.chats

import android.content.Context
import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import coil.ImageLoader
import coil.decode.SvgDecoder
import coil.request.ImageRequest
import coil.request.SuccessResult
import de.domjos.cloudapp2.core.rest.base.BasicRequest
import de.domjos.cloudapp2.core.db.model.Authentication

/**
 * Get Avatars from Rooms by Token
 * @author Dominic Joas
 */
class AvatarRequest(
    private val context: Context,
    authentication: Authentication?
) : BasicRequest(authentication, "/ocs/v2.php/apps/spreed/api/v1/") {

    /**
     * Get The avatar by a room-token
     * @param token the token of the room
     * @return the Bitmap of Avatar
     */
    @Throws(Exception::class)
    suspend fun getAvatar(token: String): Bitmap? {

        // send request
        val request = buildRequest("room/$token/avatar", "get", null)

        if(request != null) {
            val url = request.url.toString()

            val loader = ImageLoader.Builder(context)
                .okHttpClient(client)
                .components {
                    add(SvgDecoder.Factory())
                }
                .build()

            val request = ImageRequest.Builder(context)
                .data(url)
                .allowHardware(true)
                .build()

            val result = loader.execute(request)
            if(result is SuccessResult) {
                if(result.drawable is BitmapDrawable) {
                    return (result.drawable as BitmapDrawable).bitmap
                }
            }
        }
        return null
    }
}