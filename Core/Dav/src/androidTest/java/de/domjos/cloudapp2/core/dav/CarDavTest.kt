/*
 * Copyright (c) 2025 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.dav

import android.Manifest
import android.content.Context
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.rule.GrantPermissionRule
import de.domjos.cloudapp2.core.dav.model.car.Address
import de.domjos.cloudapp2.core.dav.model.Group
import de.domjos.cloudapp2.core.dav.model.car.EmailAddress
import de.domjos.cloudapp2.core.dav.model.car.Person
import de.domjos.cloudapp2.core.dav.model.car.PhoneNumber
import org.junit.Assert
import org.junit.Before
import org.junit.BeforeClass
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.util.Calendar
import java.util.Locale
import de.domjos.cloudapp2.core.dav.utils.Converter
import de.domjos.cloudapp2.dav.BuildConfig
import de.domjos.cloudapp2.dav.test.R
import junit.framework.TestCase.assertEquals
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import java.util.UUID

/**
 * Example local unit test, which will execute on the development machine (host).
 *
 * See [testing documentation](http://d.android.com/tools/testing).
 */
@RunWith(AndroidJUnit4::class)
class CarDavTest {
    private lateinit var carDav: CarDav
    private lateinit var group: Group

    @Rule
    @JvmField
    var runtimePermission: GrantPermissionRule = GrantPermissionRule.grant(Manifest.permission.INTERNET, Manifest.permission.ACCESS_NETWORK_STATE)

    companion object {
        private var context: Context? = null
        @JvmStatic
        private var url: String = ""
        @JvmStatic
        private var userName: String = ""
        @JvmStatic
        private var password: String = ""

        /**
         * Read connection
         * and initialize authentication
         */
        @JvmStatic
        @BeforeClass
        fun before() {
            this.context = InstrumentationRegistry.getInstrumentation().targetContext

            this.url = BuildConfig.url
            this.userName = BuildConfig.username
            this.password = BuildConfig.password
        }
    }

    @Before
    fun init() {
        this.carDav = CarDav(
            url = url,
            userName = userName,
            password = password
        )
        val uuid = UUID.randomUUID().toString()
        this.group = Group(uuid, uuid).apply { writeContent = true }
        this.group = this.carDav.insertGroup(group)
    }

    @After
    fun after() {
        this.carDav.deleteGroup(this.group)
    }

    @Test
    fun testGettingGroups() {
        runBlocking {
            val lst = carDav.getGroups()
            assertNotEquals(0, lst.size)
        }
    }

    @Test
    fun testInsertingDeletingGroups() {
        runBlocking {
            // get items
            val lst = carDav.getGroups()
            val count = lst.size

            // insert items
            val uuid = UUID.randomUUID().toString()
            var lists = Group(name = uuid, color = "", label = uuid)
            lists.writeContent = true
            lists = carDav.insertGroup(lists)

            // compare items
            val find = carDav.getGroups().find { it.name == uuid }
            assertNotNull(find)
            Assert.assertEquals(uuid, find?.label)


            // delete items
            carDav.deleteGroup(lists)
            Assert.assertEquals(count, carDav.getGroups().size)
        }
    }

    @Test
    fun getContactsTest() {
        val contacts = loadAll()
        assertNotEquals(0, contacts.size)
    }

    @Test
    fun insertAndDeleteMinContactTest() {
        // check contacts
        val contacts = loadAll()
        assertNotEquals(0, contacts.size)

        // insert contact
        var person = Person(
            firstName = "test",
            addressBook = this.group.name
        )
        person = this.carDav.insertContact(this.group, person)!!
        assertNotEquals(contacts.size, this.loadAll().size)

        // delete the contacts
        this.carDav.deleteContact(this.group, person)
        Assert.assertEquals(contacts.size, this.loadAll().size)
    }

    @Test
    fun updateMinContactTest() {
        // check contacts
        val contacts = loadAll()
        assertNotEquals(0, contacts.size)

        // insert contact
        var contact = Person(
            firstName = "test",
            addressBook = group.name
        )
        contact = this.carDav.insertContact(this.group, contact)!!
        assertNotEquals(contacts.size, this.loadAll().size)

        contact.firstName = "test-2"
        this.carDav.updateContact(this.group, contact)

        val newContacts = this.loadAll()
        val item = newContacts.find { it.firstName == contact.firstName }
        assertNotNull(item)

        // delete the contacts
        this.carDav.deleteContact(this.group, contact)
        Assert.assertEquals(contacts.size, this.loadAll().size)
    }

    @Test
    fun insertAndDeleteMaxContactTest() {
        // check contacts
        val contacts = loadAll()
        assertNotEquals(0, contacts.size)

        // insert contact
        var contact = this.buildContact()
        contact = this.carDav.insertContact(this.group, contact)!!
        val items = this.loadAll()
        assertNotEquals(contacts.size, items.size)

        val insertedContact = items.find { it.firstName == contact.firstName && it.lastName == contact.lastName }!!
        assertNotNull(insertedContact)
        val code = insertedContact.hashCode()
        assertNotEquals(-1, code)
        val copy = insertedContact.copy(prefix = "test")
        assertFalse(insertedContact == copy)

        assertEquals(Converter.dateToString(contact.birthDate!!), Converter.dateToString(insertedContact.birthDate!!))
        assertEquals(contact.prefix, insertedContact.prefix)
        assertEquals(contact.phoneNumbers.size, insertedContact.phoneNumbers.size)
        assertEquals(contact.emailAddresses.size, insertedContact.emailAddresses.size)
        assertEquals(contact.addresses.size, insertedContact.addresses.size)

        // delete the contacts
        this.carDav.deleteContact(this.group, contact)
        Assert.assertEquals(contacts.size, this.loadAll().size)
    }

    @Test
    fun testFileToModels() {
        val uuid = UUID.randomUUID().toString()
        var group = Group(uuid, uuid).apply { isEvent = true }
        group = carDav.insertGroup(group)

        val stream = context?.resources?.openRawResource(R.raw.test_vcf)
        assertNotNull(stream)

        val ba = stream?.readAllBytes()!!
        val events = carDav.fileToModels(ba, group)
        assertNotEquals(0, events.size)

        events.forEach { event ->
            event.path = "https://test.de"
            val state = carDav.checkContact(event)
            assertFalse(state)
        }

        carDav.deleteGroup(group)
    }

    private fun loadAll(): List<Person> {
        val contacts = mutableListOf<Person>()
        val groups = mutableListOf<Group>()
        groups.addAll(this.carDav.getGroups())
        groups.forEach { addressBook ->
            contacts.addAll(this.carDav.getContacts(addressBook))
        }
        return contacts
    }

    private fun buildContact(): Person {
        val person = Person(
            firstName = "Beck",
            lastName = "Margery",
            prefix = "M.",
            addressBook = group.name
        )
        val birthDay = Calendar.getInstance(Locale.getDefault())
        birthDay.set(Calendar.YEAR, 1967)
        birthDay.set(Calendar.MONTH, Calendar.DECEMBER)
        birthDay.set(Calendar.DAY_OF_MONTH, 16)
        person.birthDate = birthDay.time

        val address =
            Address(street = "805 Francis Mine", postalCode = "96137", locality = "Lake Almanor")
        person.addresses.add(address)

        val email = EmailAddress(mail = "MargeryMBeck@jourrapide.com")
        person.emailAddresses.add(email)

        val phone = PhoneNumber(number = "530-259-4753")
        person.phoneNumbers.add(phone)

        return person
    }
}