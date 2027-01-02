/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.data.repository

import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import de.domjos.cloudapp2.core.data.model.provisioning.UserDetails
import de.domjos.cloudapp2.core.data.test.BuildConfig
import de.domjos.cloudapp2.core.db.model.Authentication
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.util.UUID
import javax.inject.Inject
import kotlin.time.Duration

@HiltAndroidTest
class UserRepositoryTest  {

    @get:Rule
    var hiltRule = HiltAndroidRule(this)

    @Inject
    lateinit var userRepository: UserRepository

    private lateinit var admin: Authentication
    private lateinit var user: Authentication

    @Before
    fun before() {
        hiltRule.inject()

        admin = Authentication(
            id = 1L,
            title = "${BuildConfig.version} ${BuildConfig.username}",
            url = BuildConfig.url,
            userName = BuildConfig.username,
            password = BuildConfig.password,
            selected = true,
            description = "",
            thumbNail = null
        )
        user = Authentication(
            id = 2L,
            title = "${BuildConfig.version} ${BuildConfig.username2}",
            url = BuildConfig.url,
            userName = BuildConfig.username2,
            password = BuildConfig.password2,
            selected = true,
            description = "",
            thumbNail = null
        )
    }

    @Test
    fun testGetUsers() = runTest(timeout = Duration.INFINITE) {
        userRepository.changeAccount(admin)

        val users = userRepository.getUsers()
        assertNotNull(users)

        val user = users.firstOrNull()
        assertNotNull(user)

        val details = userRepository.getUser(user!!)
        assertNotNull(details)

        assertFalse(userRepository.sendWelcome(details?.id!!))
    }

    @Test
    fun testGetFields() = runTest(timeout = Duration.INFINITE) {
        userRepository.changeAccount(admin)

        val fields = userRepository.getFields()
        assertNotNull(fields)
    }

    @Test
    fun testInsertUpdateDelete() = runTest(timeout = Duration.INFINITE) {
        userRepository.changeAccount(admin)

        val userDetails = UserDetails(UUID.randomUUID().toString(), true, "developing@domjos.de")
        var result = userRepository.insertOrUpdateUser(userDetails)
        assertTrue(result)

        result = userRepository.sendWelcome(userDetails.id)
        assertTrue(result)

        result = userRepository.delete(userDetails)
        assertTrue(result)
    }

    @Test
    fun testInsertDeletePermissions() = runTest(timeout = Duration.INFINITE) {
        val userId = UUID.randomUUID().toString()
        val newUser = UserDetails(id = userId, email = "developing@domjos.de", groups = arrayOf("users"))

        userRepository.changeAccount(user)

        // user has no permissions
        var result = userRepository.insertOrUpdateUser(newUser)
        assertFalse(result)

        // make user a subadmin
        userRepository.changeAccount(admin)
        var userDetails = userRepository.getUser(user.userName)
        assertNotNull(userDetails)
        userDetails = userDetails?.copy(subadmin = arrayOf("users"))
        userRepository.insertOrUpdateUser(userDetails!!)

        // change to subadmin
        userRepository.changeAccount(user)

        result = userRepository.insertOrUpdateUser(newUser)
        assertTrue(result)

        result = userRepository.delete(newUser)
        assertTrue(result)
    }
}