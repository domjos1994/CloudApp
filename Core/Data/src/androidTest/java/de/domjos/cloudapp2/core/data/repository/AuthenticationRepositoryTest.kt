/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.data.repository

import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import de.domjos.cloudapp2.core.data.test.BuildConfig
import de.domjos.cloudapp2.core.db.model.Authentication
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import javax.inject.Inject
import kotlin.time.Duration

@HiltAndroidTest
class AuthenticationRepositoryTest {

    @get:Rule
    var hiltRule = HiltAndroidRule(this)

    @Inject
    lateinit var authenticationRepository: AuthenticationRepository

    @Inject
    lateinit var dataRepository: DataRepository

    @Before
    fun before() {
        hiltRule.inject()
    }

    @Test
    fun testInsertDeleteAuthentication() = runTest {
        deleteAuthentication(authenticationRepository)

        val authentications = getList(authenticationRepository)
        assertNotNull(authentications)

        var msg = authenticationRepository.insert(authentication, "exists")
        assertNotEquals("exists", msg)

        val id = msg.toLong()
        msg = authenticationRepository.insert(authentication, "exists")
        assertEquals("exists", msg)

        var newAuthentications = getList(authenticationRepository)
        assertNotNull(authentications)
        assertNotEquals(authentications.size, newAuthentications.size)

        authentication.id = id
        authenticationRepository.delete(authentication)

        newAuthentications = getList(authenticationRepository)
        assertNotNull(authentications)
        assertEquals(authentications.size, newAuthentications.size)

        authentication.id = 0
    }

    @Test
    fun testSelectingAuthentication() = runTest {
        deleteAuthentication(authenticationRepository)

        val selectedBefore = authenticationRepository.getLoggedInUser()

        val authentications = getList(authenticationRepository)
        assertNotNull(authentications)

        val msg = authenticationRepository.insert(authentication, "exists")
        assertNotEquals("exists", msg)
        authentication.id = msg.toLong()

        authenticationRepository.check(authentication)

        val tmp = authenticationRepository.getLoggedInUser()
        assertNotNull(tmp)
        assertEquals(authentication.id, tmp?.id)
        assertTrue(authenticationRepository.hasAuthentications())
        assertNotNull(authenticationRepository.checkConnection(authentication))

        if(selectedBefore != null) {
            authenticationRepository.check(selectedBefore)
        }

        authenticationRepository.delete(authentication)

        authentication.id = 0
    }

    @Test
    fun testUpdateAuthentication() = runTest(timeout = Duration.INFINITE) {
        deleteAuthentication(authenticationRepository)

        val selectedBefore = authenticationRepository.getLoggedInUser()

        val authentications = getList(authenticationRepository)
        assertNotNull(authentications)

        var msg = authenticationRepository.insert(authentication, "exists")
        assertNotEquals("exists", msg)
        authentication.id = msg.toLong()

        authentication.description = "this is a test"
        msg = authenticationRepository.update(authentication, "exists")
        assertNotEquals("exists", msg)

        authentication.title = "${authentication.title}2"
        msg = authenticationRepository.update(authentication, "exists")
        assertNotEquals("exists", msg)

        msg = authenticationRepository.update(authentication, "exists")
        assertNotEquals("exists", msg)

        val item = getList(authenticationRepository).find { it.title == authentication.title }
        assertNotEquals(selectedBefore?.id, item?.id)
        assertEquals("this is a test", item?.description)
        val itemWithTheme = authenticationRepository.updateServer(item!!, true)
        authenticationRepository.update(itemWithTheme, "")
        assertNotEquals("", itemWithTheme.colorForeground)


        val contacts = authenticationRepository.getLoggedInUser()?.apps?.contains("contacts;") ?: false
        assertTrue(contacts)

        if(selectedBefore != null) {
            authenticationRepository.check(selectedBefore)
        }

        dataRepository.init(true)
        val items = dataRepository.getList(true)
        assertNotEquals(0, items.size)

        authenticationRepository.delete(authentication)

        authentication.id = 0
    }

    companion object {
        private val authentication = Authentication(
            id = 0L,
            title = BuildConfig.username,
            url = BuildConfig.url,
            userName = BuildConfig.username,
            password = BuildConfig.password,
            selected = false,
            description = BuildConfig.url,
            thumbNail = null
        )
        private var selectedBefore: Authentication? = null

        suspend fun createAndSelect(authenticationRepository: AuthenticationRepository): Authentication {
            selectedBefore = authenticationRepository.getLoggedInUser()

            authentication.id = 0
            val msg = authenticationRepository.insert(authentication, "exists")
            assertNotEquals("exists", msg)
            authentication.id = msg.toLong()
            authenticationRepository.check(authentication)
            return authentication
        }

        suspend fun deleteAuthentication(authenticationRepository: AuthenticationRepository) {
            val items = this.getList(authenticationRepository)
            val current = items.find { it.title == authentication.title || it.title == "${authentication.title}2" }
            if(current != null) {
                authenticationRepository.delete(current)
                if(selectedBefore != null)
                    authenticationRepository.check(selectedBefore!!)
            }
        }

        suspend fun getList(authenticationRepository: AuthenticationRepository): List<Authentication> {
            return authenticationRepository.authentications.firstOrNull() ?: listOf()
        }
    }
}