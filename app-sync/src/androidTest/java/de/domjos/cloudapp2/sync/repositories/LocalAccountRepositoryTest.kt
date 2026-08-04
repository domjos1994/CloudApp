/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.sync.repositories

import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import de.domjos.cloudapp2.core.db.dao.AuthenticationDAO
import de.domjos.cloudapp2.core.db.model.Authentication
import junit.framework.TestCase.assertEquals
import junit.framework.TestCase.assertNotNull
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertNotEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import javax.inject.Inject

@HiltAndroidTest
class LocalAccountRepositoryTest {

    @get:Rule
    var hiltRule = HiltAndroidRule(this)

    @Inject
    lateinit var localAccountRepository: LocalAccountRepository

    @Inject
    lateinit var authenticationDAO: AuthenticationDAO

    private val authentication = Authentication(0, "N34", "", "", "", false, "", null)

    @Before
    fun before() {
        hiltRule.inject()

        authentication.id = authenticationDAO.insertAuthentication(authentication)
    }

    @After
    fun after() {
        authenticationDAO.deleteAuthentication(authentication.id)
        runBlocking {
            localAccountRepository.deleteUnusedAccounts()
        }
    }


    @Test
    fun getAccounts() {
        runBlocking {
            val accounts = localAccountRepository.getLocalAccounts()
            assertNotNull(accounts)
        }
    }

    @Test
    fun insertGettingDeleting() {
        runBlocking {
            val accounts = localAccountRepository.getLocalAccounts()
            localAccountRepository.insertLocalAccount(authentication)

            var newAccounts = localAccountRepository.getLocalAccounts()
            assertNotEquals(accounts.size, newAccounts.size)

            localAccountRepository.deleteLocalAccount(authentication)

            newAccounts = localAccountRepository.getLocalAccounts()
            assertEquals(accounts.size, newAccounts.size)
        }
    }

    @Test
    fun updateGettingDeleting() {
        runBlocking {
            val accounts = localAccountRepository.getLocalAccounts()
            localAccountRepository.insertLocalAccount(authentication)

            var newAccounts = localAccountRepository.getLocalAccounts()
            assertNotEquals(accounts.size, newAccounts.size)

            authentication.title = "N35"
            localAccountRepository.updateLocalAccount(authentication)

            assertEquals(newAccounts.size, localAccountRepository.getLocalAccounts().size)

            localAccountRepository.deleteLocalAccount(authentication)

            newAccounts = localAccountRepository.getLocalAccounts()
            assertEquals(accounts.size, newAccounts.size)
        }
    }
}