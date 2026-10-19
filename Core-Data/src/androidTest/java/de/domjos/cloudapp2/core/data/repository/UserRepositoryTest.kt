/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.data.repository

import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import de.domjos.cloudapp2.core.data.model.provisioning.UserDetails
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import javax.inject.Inject
import kotlin.time.Duration

@HiltAndroidTest
class UserRepositoryTest  {

    @get:Rule
    var hiltRule = HiltAndroidRule(this)

    @Inject
    lateinit var authenticationRepository: AuthenticationRepository

    @Inject
    lateinit var userRepository: UserRepository

    @Before
    fun before() {
        hiltRule.inject()

        runTest {
            val authentication = AuthenticationRepositoryTest.createAndSelect(authenticationRepository)
            userRepository.changeAccount(authentication)
        }
    }

    @After
    fun after() {
        runTest {
            AuthenticationRepositoryTest.deleteAuthentication(authenticationRepository)
        }
    }

    @Test
    fun testGetUsers() = runTest(timeout = Duration.INFINITE) {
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
        val fields = userRepository.getFields()
        assertNotNull(fields)
    }

    @Test
    fun testInsertUpdateDelete() = runTest(timeout = Duration.INFINITE) {
        val userDetails = UserDetails("dojo", true, "developing@domjos.de")
        var result = userRepository.insertOrUpdateUser(userDetails)
        assertTrue(result)

        result = userRepository.sendWelcome(userDetails.id)
        assertTrue(result)

        result = userRepository.delete(userDetails)
        assertTrue(result)
    }
}