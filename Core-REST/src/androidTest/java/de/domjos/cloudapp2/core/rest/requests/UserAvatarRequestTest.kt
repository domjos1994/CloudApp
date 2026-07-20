/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.rest.requests

import androidx.test.ext.junit.runners.AndroidJUnit4
import de.domjos.cloudapp2.core.rest.BasicTest
import de.domjos.cloudapp2.core.rest.requests.AppRequest
import de.domjos.cloudapp2.core.rest.requests.StatusRequest
import de.domjos.cloudapp2.core.rest.requests.chat.AvatarRequest
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class UserAvatarRequestTest : BasicTest() {

    @Test
    fun testUserAvatarRequest() {

        runBlocking {
            val request = AutocompleteRequest(authentication)
            val userId = request.getUsers()
                .firstOrNull()
                ?.firstOrNull()
                ?.id ?: 0

            val avatarRequest = UserAvatarRequest(authentication)
            val avatar = avatarRequest.getUserAvatar("$userId", 1920)

            assertNotNull(avatar)
        }
    }
}