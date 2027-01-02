/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.db.dao

import androidx.test.ext.junit.runners.AndroidJUnit4
import de.domjos.cloudapp2.core.db.model.Authentication
import de.domjos.cloudapp2.core.db.model.Group
import de.domjos.cloudapp2.core.db.BaseTest
import de.domjos.cloudapp2.core.db.model.contacts.Address
import de.domjos.cloudapp2.core.db.model.contacts.AddressType
import de.domjos.cloudapp2.core.db.model.contacts.Contact
import de.domjos.cloudapp2.core.db.model.contacts.Email
import de.domjos.cloudapp2.core.db.model.contacts.Phone
import de.domjos.cloudapp2.core.db.model.contacts.PhoneType
import junit.framework.TestCase.assertEquals
import org.junit.After
import org.junit.Assert
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.util.LinkedList
import java.util.UUID

/**
 * Testing the contact dao
 * @see ContactDAO
 * @author Dominic Joas
 */
@RunWith(AndroidJUnit4::class)
class ContactDaoTest : BaseTest() {
    private lateinit var contactDAO: ContactDAO
    private lateinit var groupDAO: GroupDAO
    private lateinit var dummy: Contact
    private lateinit var dummyAddress: Address
    private lateinit var dummyMail: Email
    private lateinit var dummyPhone: Phone

    private var group = Group(name = "Test")
    private var auth = Authentication(
        id = 0L,
        title = "Test",
        url = "",
        userName = "",
        password = "",
        selected = true,
        description = null,
        thumbNail = null
    )

    /**
     * Initialize Tests
     */
    @Before
    fun before() {
        super.init()
        contactDAO = super.db.contactDao()
        groupDAO = super.db.groupDao()
        group.id = groupDAO.insert(group)
        val authenticationDAO = super.db.authenticationDao()
        auth.id = authenticationDAO.insertAuthentication(auth)

        dummy = Contact(
            id = 0L,
            uid = UUID.randomUUID().toString(),
            suffix = "",
            prefix = "",
            familyName = "Doe",
            givenName = "John",
            additional = "",
            birthDay = null,
            organization = "",
            photo = null,
            authId = auth.id,
            groupId = group.id
        )
        dummy.id = contactDAO.insertContact(dummy)

        val lst = LinkedList<AddressType>()
        lst.add(AddressType.home)
        dummyAddress = Address(
            id = 0L,
            uid = "",
            types = lst,
            postOfficeAddress = "",
            extendedAddress = "",
            street = "Test-Street 1",
            locality = "Test-City",
            region = "",
            postalCode = "12345",
            country = "",
            contactId = dummy.id
        )
        dummyMail = Email(
            id = 0L,
            uid = "",
            value = "test@test.de",
            contactId = dummy.id
        )
        val ph = LinkedList<PhoneType>()
        ph.add(PhoneType.HOME)
        dummyPhone = Phone(
            id = 0L,
            uid = "",
            value = "12345 67890",
            types = ph,
            contactId = dummy.id
        )
    }

    @After
    override fun after() {
        contactDAO.deleteAllEmails()
        contactDAO.deleteAllPhones()
        contactDAO.deleteAllAddresses()
        contactDAO.deleteAll()
        groupDAO.delete(group)
        super.db.authenticationDao().deleteAuthentication(auth.id)
        super.after()
    }

    /**
     * Testing Inserting and deleting contact
     */
    @Test
    fun testInsertingAndDeletingContact() {
        this.testInsert()

        this.testDelete()
    }

    /**
     * Testing updating and deleting contact
     */
    @Test
    fun testUpdatingAndDeletingContact() {
        this.testInsert()

        // update and check data
        dummy.familyName = "Test2"
        this.contactDAO.updateContact(dummy)
        dummy = dummy.id.let { this.contactDAO.getAll(auth.id, it.toInt()) }!!
        Assert.assertEquals("Test2", dummy.familyName)

        this.testDelete()
    }

    /**
     * Testing Inserting and deleting address
     */
    @Test
    fun testInsertingAndDeletingAddress() {
        this.testInsert()

        // insert address
        this.contactDAO.insertAddress(this.dummyAddress)
        var lst = this.contactDAO.getAllWithAddresses(auth.id)
        Assert.assertEquals(1, lst.size)
        Assert.assertEquals(1, lst[0].addresses.size)
        Assert.assertEquals(this.dummyAddress.street, lst[0].addresses[0].street)
        this.dummyAddress = lst[0].addresses[0]

        // delete address
        this.contactDAO.deleteAddress(this.dummyAddress)
        lst = this.contactDAO.getAllWithAddresses(auth.id)

        val tmp = this.contactDAO.getAddressBookWithAddresses(group.id.toInt(), auth.id)
        assertNotEquals(0, tmp.size)

        Assert.assertEquals(1, lst.size)
        Assert.assertEquals(0, lst[0].addresses.size)

        contactDAO.deleteAddresses(dummy.id.toInt())

        this.testDelete()
    }

    /**
     * Testing updating and deleting address
     */
    @Test
    fun testUpdatingAndDeletingAddress() {
        this.testInsert()

        // insert address
        this.contactDAO.insertAddress(this.dummyAddress)
        var lst = this.contactDAO.getAllWithAddresses(auth.id)
        Assert.assertEquals(1, lst.size)
        Assert.assertEquals(1, lst[0].addresses.size)
        Assert.assertEquals(this.dummyAddress.street, lst[0].addresses[0].street)
        this.dummyAddress = lst[0].addresses[0]

        this.dummyAddress.street = "Test"
        this.contactDAO.updateAddress(this.dummyAddress)
        Assert.assertEquals(
            this.dummyAddress.street,
            this.contactDAO.getAllWithAddresses(auth.id)[0].addresses[0].street
        )

        // delete address
        this.contactDAO.deleteAddress(this.dummyAddress)
        lst = this.contactDAO.getAllWithAddresses(auth.id)

        val tmp = this.contactDAO.getAddressBookWithAddresses(group.id.toInt(), auth.id)
        assertNotEquals(0, tmp.size)

        Assert.assertEquals(1, lst.size)
        Assert.assertEquals(0, lst[0].addresses.size)

        contactDAO.deleteAddresses(dummy.id.toInt())

        this.testDelete()
    }

    /**
     * Testing Inserting and deleting phone
     */
    @Test
    fun testInsertingAndDeletingPhone() {
        this.testInsert()

        // insert phone
        this.contactDAO.insertPhone(this.dummyPhone)
        var lst = this.contactDAO.getAllWithPhones(auth.id)
        Assert.assertEquals(1, lst.size)
        Assert.assertEquals(1, lst[0].phones.size)
        Assert.assertEquals(this.dummyPhone.value, lst[0].phones[0].value)
        this.dummyPhone = lst[0].phones[0]

        // delete phone
        this.contactDAO.deletePhone(this.dummyPhone)
        lst = this.contactDAO.getAllWithPhones(auth.id)

        val tmp = this.contactDAO.getAddressBookWithPhones(group.id.toInt(), auth.id)
        assertNotEquals(0, tmp.size)

        Assert.assertEquals(1, lst.size)
        Assert.assertEquals(0, lst[0].phones.size)

        contactDAO.deletePhones(dummy.id.toInt())

        this.testDelete()
    }

    /**
     * Testing updating and deleting phone
     */
    @Test
    fun testUpdatingAndDeletingPhone() {
        this.testInsert()

        // insert phone
        this.contactDAO.insertPhone(this.dummyPhone)
        var lst = this.contactDAO.getAllWithPhones(auth.id)
        Assert.assertEquals(1, lst.size)
        Assert.assertEquals(1, lst[0].phones.size)
        Assert.assertEquals(this.dummyPhone.value, lst[0].phones[0].value)
        this.dummyPhone = lst[0].phones[0]

        this.dummyPhone.value = "Test"
        this.contactDAO.updatePhone(this.dummyPhone)
        Assert.assertEquals(
            this.dummyPhone.value,
            this.contactDAO.getAllWithPhones(auth.id)[0].phones[0].value
        )

        // delete phone
        this.contactDAO.deletePhone(this.dummyPhone)
        lst = this.contactDAO.getAllWithPhones(auth.id)

        val tmp = this.contactDAO.getAddressBookWithPhones(group.id.toInt(), auth.id)
        assertNotEquals(0, tmp.size)

        Assert.assertEquals(1, lst.size)
        Assert.assertEquals(0, lst[0].phones.size)

        contactDAO.deletePhones(dummy.id.toInt())

        this.testDelete()
    }

    /**
     * Testing Inserting and deleting mail
     */
    @Test
    fun testInsertingAndDeletingMail() {
        this.testInsert()

        // insert email
        this.contactDAO.insertEmail(this.dummyMail)
        var lst = this.contactDAO.getAllWithEmails(auth.id)
        Assert.assertEquals(1, lst.size)
        Assert.assertEquals(1, lst[0].emails.size)
        Assert.assertEquals(this.dummyMail.value, lst[0].emails[0].value)
        this.dummyMail = lst[0].emails[0]

        // delete email
        this.contactDAO.deleteEmail(this.dummyMail)
        lst = this.contactDAO.getAllWithEmails(auth.id)

        val tmp = this.contactDAO.getAddressBookWithEmails(group.id.toInt(), auth.id)
        assertNotEquals(0, tmp.size)

        Assert.assertEquals(1, lst.size)
        Assert.assertEquals(0, lst[0].emails.size)

        contactDAO.deleteEmails(dummy.id.toInt())

        this.testDelete()
    }

    /**
     * Testing updating and deleting mail
     */
    @Test
    fun testUpdatingAndDeletingMail() {
        this.testInsert()

        // insert email
        this.contactDAO.insertEmail(this.dummyMail)
        var lst = this.contactDAO.getAllWithEmails(auth.id)
        Assert.assertEquals(1, lst.size)
        Assert.assertEquals(1, lst[0].emails.size)
        Assert.assertEquals(this.dummyMail.value, lst[0].emails[0].value)
        this.dummyMail = lst[0].emails[0]

        this.dummyMail.value = "Test"
        this.contactDAO.updateEmail(this.dummyMail)
        Assert.assertEquals(
            this.dummyMail.value,
            this.contactDAO.getAllWithEmails(auth.id)[0].emails[0].value
        )

        // delete email
        this.contactDAO.deleteEmail(this.dummyMail)
        lst = this.contactDAO.getAllWithEmails(auth.id)

        val tmp = this.contactDAO.getAddressBookWithEmails(group.id.toInt(), auth.id)
        assertNotEquals(0, tmp.size)

        Assert.assertEquals(1, lst.size)
        Assert.assertEquals(0, lst[0].emails.size)

        contactDAO.deleteEmails(dummy.id.toInt())

        this.testDelete()
    }

    @Test
    fun testGroups() {
        this.testInsert()

        val addressBook = this.contactDAO.getAddressBook(group.id.toInt(), auth.id)
        assertNotNull(addressBook)

        val aWithG = this.contactDAO.getAllWitGroup(auth.id)
        assertNotEquals(0, aWithG.size)

        this.testDelete()
    }

    /**
     * Test inserting contact
     */
    private fun testInsert() {
        // check contact doesn't exist
        var contacts = contactDAO.getAll(auth.id)
        val countBefore = contacts.size

        // insert contact
        //contactDAO.insertContact(dummy)
        dummy = dummy.id.let { contactDAO.getAll(auth.id, it.toInt()) }!!

        contactDAO.updateContactSync(dummy.contactId ?: "", dummy.lastUpdatedContactPhone ?: 0L, dummy.id)

        // check contact exist
        contacts = contactDAO.getAll(auth.id)
        Assert.assertEquals(countBefore, contacts.size)
    }

    /**
     * Test deleting contact
     */
    private fun testDelete() {
        // check contact doesn't exist
        var contacts = contactDAO.getAll(auth.id)
        val countBefore = contacts.size

        // set to delete
        contactDAO.deleteContact(dummy.id)
        var deletedItems = contactDAO.getDeletedItems(auth.id)
        assertNotEquals(0, deletedItems.size)

        contactDAO.deleteContact(dummy.uid ?: "")
        deletedItems = contactDAO.getDeletedItems(auth.id)
        assertNotEquals(0, deletedItems.size)

        // insert contact
        contactDAO.deleteContact(dummy)

        deletedItems = contactDAO.getDeletedItems(auth.id)
        assertEquals(0, deletedItems.size)

        // check contact exist
        contacts = contactDAO.getAll(auth.id)
        assertNotEquals(countBefore, contacts.size)
    }
}