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
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertNotNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import javax.inject.Inject
import kotlin.time.Duration

@HiltAndroidTest
class GroupRepositoryTest  {

    @get:Rule
    var hiltRule = HiltAndroidRule(this)

    @Inject
    lateinit var groupRepository: GroupRepository

    private lateinit var admin: Authentication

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
        runTest {
            groupRepository.changeAccount(admin)
        }
    }

    @Test
    fun testGetUsers() = runTest(timeout = Duration.INFINITE) {

        val groups = groupRepository.getGroups()
        assertNotNull(groups)

        val group = groups.firstOrNull()
        assertNotNull(group)

        val subAdmins = groupRepository.getMembers(group!!, true)
        assertNotNull(subAdmins)

        val members = groupRepository.getMembers(group, false)
        assertNotNull(members)
    }
}