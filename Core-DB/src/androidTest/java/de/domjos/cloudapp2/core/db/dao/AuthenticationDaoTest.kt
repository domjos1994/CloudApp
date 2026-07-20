/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.db.dao

import androidx.test.ext.junit.runners.AndroidJUnit4
import de.domjos.cloudapp2.core.db.BaseTest
import de.domjos.cloudapp2.core.db.model.Authentication
import junit.framework.TestCase.assertEquals
import junit.framework.TestCase.assertNotNull
import junit.framework.TestCase.assertNull
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertNotEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Class to test Getting, Creating, Updating and Deleting authentication
 * @see de.domjos.cloudapp2.core.db.model.Authentication
 * @author Dominic Joas
 */
@RunWith(AndroidJUnit4::class)
class AuthenticationDaoTest : BaseTest() {
    private lateinit var authenticationDAO: AuthenticationDAO
    private lateinit var authentication: Authentication

    /**
     * Initialize DAO and object
     */
    @Before
    fun before() {
        super.init()
        authenticationDAO = super.db.authenticationDao()
        authentication = Authentication(
            0,
            "test",
            "https://test.de",
            "test",
            "test",
            false,
            null,
            null
        )
    }

    /**
     * Test getting, creating and deleting Authentication
     */
    @Test
    fun testCreateAndDeletingAuthentication() {
        runBlocking {
            // check items are empty
            var items = authenticationDAO.getAllWithoutFlow()
            assertEquals(0, items.size)

            // insert object
            val id = authenticationDAO.insertAuthentication(authentication)
            assertNotEquals(0, id)

            items = authenticationDAO.getAllWithoutFlow()
            assertNotEquals(0, items.count())

            // items contains object
            items = authenticationDAO.getAll().firstOrNull()!!
            assertEquals(1, items.size)

            // delete object
            authentication.id = id
            authenticationDAO.deleteAuthentication(authentication.id)

            // check items are empty
            items = authenticationDAO.getAllWithoutFlow()
            assertEquals(0, items.size)
        }
    }

    /**
     * Test getting, updating and deleting Authentication
     */
    @Test
    fun testCreateAndUpdatingAuthentication() {
        // check items are empty
        var items = authenticationDAO.getAllWithoutFlow()
        assertEquals(0, items.size)

        // insert object
        val id = authenticationDAO.insertAuthentication(authentication)
        assertNotEquals(0, id)

        items = authenticationDAO.getAllWithoutFlow()
        assertNotEquals(0, items.count())

        // get object
        var item = authenticationDAO.getItemByTitle("test")
        assertNotNull(item)

        // update object
        item?.title = "test2"
        authenticationDAO.updateAuthentication(item!!)

        // get updated object
        item = authenticationDAO.getItemByTitle("test2")
        assertNotNull(item)

        // delete object
        authenticationDAO.deleteAuthentication(item!!.id)

        // check items are empty
        items = authenticationDAO.getAllWithoutFlow()
        assertEquals(0, items.size)
    }

    /**
     * Test selecting and deselecting class
     */
    @Test
    fun testSelectingAndDeselectingAuthentication() {

        // get data
        var items = authenticationDAO.getAllWithoutFlow()
        assertEquals(0, items.count())

        // insert selected object
        val id = authenticationDAO.insertAuthentication(authentication)
        authentication.id = id
        assertNotEquals(0, id)

        items = authenticationDAO.getAllWithoutFlow()
        assertNotEquals(0, items.count())

        var selected = authenticationDAO.selected()
        assertEquals(0, selected)

        authentication.selected = true
        authenticationDAO.updateAuthentication(authentication)

        selected = authenticationDAO.selected()
        assertEquals(1, selected)

        // check selected item
        var auth = authenticationDAO.getSelectedItem()
        assertNotNull(auth)

        // deselect object
        authenticationDAO.unCheck()

        selected = authenticationDAO.selected()
        assertEquals(0, selected)

        // check selected item
        auth = authenticationDAO.getSelectedItem()
        assertNull(auth)
    }
}