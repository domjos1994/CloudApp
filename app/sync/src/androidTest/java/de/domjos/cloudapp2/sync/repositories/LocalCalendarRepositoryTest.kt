/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.sync.repositories

import android.Manifest
import androidx.test.rule.GrantPermissionRule
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import de.domjos.cloudapp2.core.data.repository.Type
import de.domjos.cloudapp2.core.db.dao.AuthenticationDAO
import de.domjos.cloudapp2.core.db.dao.GroupDAO
import de.domjos.cloudapp2.core.db.model.Authentication
import de.domjos.cloudapp2.core.db.model.Group
import junit.framework.TestCase.assertTrue
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import javax.inject.Inject

@HiltAndroidTest
class LocalCalendarRepositoryTest {

    @get:Rule
    var hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    var grantPermissionRule: GrantPermissionRule = GrantPermissionRule.grant(
        Manifest.permission.READ_CALENDAR,
        Manifest.permission.WRITE_CALENDAR
    )

    @Inject
    lateinit var localCalendarRepository: LocalCalendarRepository

    @Inject
    lateinit var localAccountRepository: LocalAccountRepository

    @Inject
    lateinit var authenticationDAO: AuthenticationDAO

    @Inject
    lateinit var groupDAO: GroupDAO

    private val authentication = Authentication(0, "N34", "", "", "", false, "", null)

    @Before
    fun before() {
        hiltRule.inject()

        authentication.id = authenticationDAO.insertAuthentication(authentication)
        localAccountRepository.insertLocalAccount(authentication)
    }

    @After
    fun after() {
        authenticationDAO.deleteAuthentication(authentication.id)
        runBlocking {
            localAccountRepository.deleteUnusedAccounts()
        }
    }

    @Test
    fun testSynchronisation() {
        val group1 = Group(0, "1 Test-Title", "1 Test-Display", authId = authentication.id, type = Type.Calendar.name)
        val group2 = Group(0, "2 Test-Title", "2 Test-Display", authId = authentication.id, type = Type.Calendar.name)
        group1.id = groupDAO.insert(group1)
        group2.id = groupDAO.insert(group2)

        runBlocking {
            try {
                localCalendarRepository.sync {

                }
                assertTrue(true)
            } catch (_: Exception) {
                assertTrue(false)
            }
        }

        groupDAO.delete(group1)
        groupDAO.delete(group2)
    }
}