/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.rest.requests.administration

import androidx.test.ext.junit.runners.AndroidJUnit4
import de.domjos.cloudapp2.core.rest.BasicTest
import de.domjos.cloudapp2.core.rest.model.autocomplete.Item
import de.domjos.cloudapp2.core.rest.model.shares.Types
import de.domjos.cloudapp2.rest.BuildConfig
import junit.framework.TestCase.assertEquals
import junit.framework.TestCase.assertNotNull
import kotlinx.coroutines.runBlocking
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Tests for the Autocomplete-Request
 * @see AutocompleteRequest
 * @author Dominic Joas
 */
@RunWith(AndroidJUnit4::class)
class AutocompleteRequestTest : BasicTest() {
    private var request: AutocompleteRequest? = null

    /**
     * Open autocomplete-request
     */
    @Before
    fun before() {
        request = AutocompleteRequest(authentication)
    }

    /**
     * Test entering do and get domjos as user
     */
    @Test
    fun testAutocompleteUser() {
        // request shouldn't be null
        assertNotNull(request)

        // request user domjos
        runBlocking {
            val asyncItems = request?.getItem(Types.User, BuildConfig.username2)
            assertNotNull(asyncItems)
            asyncItems!!.collect { items ->
                assertEquals(1, items.size)
                assertEquals(BuildConfig.name2, items[0])
            }
        }
    }

    /**
     * Test entering ad and get admin as group
     */
    @Test
    fun testAutocompleteGroup() {
        // request shouldn't be null
        assertNotNull(request)

        // request user domjos
        runBlocking {
            val asyncItems = request?.getItem(Types.Group, "ad")
            assertNotNull(asyncItems)
            asyncItems!!.collect { items ->
                assertEquals(1, items.size)
                assertEquals(BuildConfig.username, items[0])
            }
        }
    }

    @Test
    fun testAutocompleteGroupMethod() {
        // request shouldn't be null
        assertNotNull(request)

        // request user domjos
        runBlocking {
            var asyncItems = listOf<String>()
            request?.getItem(Types.Group, "")?.collect {
                asyncItems = it
            }
            assertNotNull(asyncItems)

            var groups = listOf<Item>()
            request?.getGroups()?.collect {
                groups = it
            }
            assertEquals(groups.size, asyncItems.size)
        }
    }

    @Test
    fun testAutocompleteUserMethod() {
        // request shouldn't be null
        assertNotNull(request)

        // request user domjos
        runBlocking {
            var asyncItems = listOf<String>()
            request?.getItem(Types.User, "")?.collect {
                asyncItems = it
            }
            assertNotNull(asyncItems)

            var groups = listOf<Item>()
            request?.getUsers()?.collect {
                groups = it
            }
            assertEquals(groups.size, asyncItems.size)
        }
    }
}