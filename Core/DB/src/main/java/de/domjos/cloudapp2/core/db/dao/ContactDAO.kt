/*
 * Copyright (c) 2024 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.db.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import de.domjos.cloudapp2.core.db.model.contacts.Address
import de.domjos.cloudapp2.core.db.model.contacts.Contact
import de.domjos.cloudapp2.core.db.model.contacts.ContactWithAddresses
import de.domjos.cloudapp2.core.db.model.contacts.ContactWithEmails
import de.domjos.cloudapp2.core.db.model.contacts.ContactWithGroup
import de.domjos.cloudapp2.core.db.model.contacts.ContactWithPhones
import de.domjos.cloudapp2.core.db.model.contacts.Email
import de.domjos.cloudapp2.core.db.model.contacts.Phone

/**
 * Getting, inserting, updating, deleting contacts
 * Getting:
 * @property getAll
 * @property getAddressBook
 * inserting:
 * @property insertContact
 * updating:
 * @property updateContactSync
 * @property updateContact
 * deleting:
 * @property deleteContact
 *
 * addresses:
 * @property getAllWithAddresses
 * @property getAddressBookWithAddresses
 * @property insertAddress
 * @property updateAddress
 * @property deleteAddresses
 *
 * phone:
 * @property getAllWithPhones
 * @property getAddressBookWithPhones
 * @property insertPhone
 * @property updatePhone
 * @property deletePhone
 *
 * email-addresses:
 * @property getAllWithEmails
 * @property getAddressBookWithEmails
 * @property insertEmail
 * @property updateEmail
 * @property deleteEmail
 */
@Dao
interface ContactDAO {

    /**
     * Get all contacts
     * @param authId id of authentication
     * @return list of contacts
     */
    @Query("SELECT * FROM contacts WHERE authId=:authId AND deleted=0")
    fun getAll(authId: Long): List<Contact>

    /**
     * Get all deleted contacts
     * @param authId id of authentication
     * @return list of deleted contacts
     */
    @Query("SELECT * FROM contacts WHERE authId=:authId AND deleted=1")
    fun getDeletedItems(authId: Long): List<Contact>

    /**
     * Get contact
     * @param authId id of authentication
     * @param id id of contact
     * @return contact
     */
    @Query("SELECT * FROM contacts WHERE authId=:authId and id=:id AND deleted=0")
    fun getAll(authId: Long, id: Int): Contact?

    /**
     * Get all contacts with addresses
     * @param authId id of authentication
     * @return list of contacts with addresses
     */
    @Query("SELECT * FROM contacts WHERE authId=:authId AND deleted=0")
    @Transaction
    fun getAllWithAddresses(authId: Long): List<ContactWithAddresses>

    /**
     * Get all contacts with emails
     * @param authId id of authentication
     * @return list of contacts with emails
     */
    @Query("SELECT * FROM contacts WHERE authId=:authId AND deleted=0")
    @Transaction
    fun getAllWithEmails(authId: Long): List<ContactWithEmails>

    /**
     * Get all contacts with phones
     * @param authId id of authentication
     * @return list of contacts with phones
     */
    @Query("SELECT * FROM contacts WHERE authId=:authId AND deleted=0")
    @Transaction
    fun getAllWithPhones(authId: Long): List<ContactWithPhones>

    /**
    * Get all contacts with Group
    * @param authId id of authentication
    * @return list of contacts with Group
    */
    @Query("SELECT * FROM contacts WHERE authId=:authId AND deleted=0")
    @Transaction
    fun getAllWitGroup(authId: Long): List<ContactWithGroup>

    /**
     * Get all contacts
     * @param authId id of authentication
     * @param id id of group
     * @return list of contacts
     */
    @Query("SELECT * FROM contacts WHERE groupId=:id and authId=:authId AND deleted=0")
    fun getAddressBook(id: Int, authId: Long): List<Contact>

    /**
     * Get all contacts and addresses
     * @param authId id of authentication
     * @param id id of group
     * @return list of contacts and addresses
     */
    @Query("SELECT * FROM contacts WHERE groupId=:id and authId=:authId AND deleted=0")
    @Transaction
    fun getAddressBookWithAddresses(id: Int, authId: Long): List<ContactWithAddresses>

    /**
     * Get all contacts and emails
     * @param authId id of authentication
     * @param id id of group
     * @return list of contacts and emails
     */
    @Query("SELECT * FROM contacts WHERE groupId=:id and authId=:authId AND deleted=0")
    @Transaction
    fun getAddressBookWithEmails(id: Int, authId: Long): List<ContactWithEmails>

    /**
     * Get all contacts and phones
     * @param authId id of authentication
     * @param id id of group
     * @return list of contacts and phones
     */
    @Query("SELECT * FROM contacts WHERE groupId=:id and authId=:authId AND deleted=0")
    @Transaction
    fun getAddressBookWithPhones(id: Int, authId: Long): List<ContactWithPhones>

    /**
     * Update synced contacts
     * @param contactId id of contact
     * @param lastUpdated timestamp
     * @param id id
     */
    @Query("UPDATE contacts SET contactId=:contactId, lastUpdatedContactPhone=:lastUpdated WHERE id=:id AND deleted=0")
    fun updateContactSync(contactId: String, lastUpdated: Long, id: Long)

    /**
     * Insert a contact
     * @param contact the contact
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun insertContact(contact: Contact): Long

    /**
     * Update a contact
     * @param contact the contact
     */
    @Update
    fun updateContact(contact: Contact)

    /**
     * Delete a contact
     * @param contact the contact
     */
    @Delete
    fun deleteContact(contact: Contact)

    @Query("UPDATE contacts SET deleted=1 WHERE id=:id")
    fun deleteContact(id: Long)

    /**
     * Delete a contact by uid
     * @param uid the contact
     */
    @Query("UPDATE contacts SET deleted=1 WHERE uid=:uid")
    fun deleteContact(uid: String)

    /**
     * Insert an address
     * @param address the address
     */
    @Insert
    fun insertAddress(address: Address): Long

    /**
     * Update an address
     * @param address the address
     */
    @Update
    fun updateAddress(address: Address)

    /**
     * Delete an address
     * @param address the address
     */
    @Delete
    fun deleteAddress(address: Address)

    /**
     * Delete an address by uid
     * @param id the id
     */
    @Query("DELETE FROM addresses where contactId=:id")
    fun deleteAddresses(id: Int)

    /**
     * Insert an email
     * @param email the email
     */
    @Insert
    fun insertEmail(email: Email): Long

    /**
     * Update an email
     * @param email the email
     */
    @Update
    fun updateEmail(email: Email)

    /**
     * Delete an email
     * @param email the email
     */
    @Delete
    fun deleteEmail(email: Email)

    /**
     * Delete an email by uid
     * @param id the id
     */
    @Query("DELETE FROM emails where contactId=:id")
    fun deleteEmails(id: Int)

    /**
     * Insert a phone
     * @param phone the phone
     */
    @Insert
    fun insertPhone(phone: Phone): Long

    /**
     * Update a phone
     * @param phone the phone
     */
    @Update
    fun updatePhone(phone: Phone)

    /**
     * Delete a phone
     * @param phone the phone
     */
    @Delete
    fun deletePhone(phone: Phone)

    /**
     * Delete a phone by uid
     * @param id the id
     */
    @Query("DELETE FROM phones where contactId=:id")
    fun deletePhones(id: Int)


    /**
     * Delete all Contacts
     */
    @Query("DELETE FROM contacts")
    fun deleteAll()

    /**
     * Delete all addresses
     */
    @Query("DELETE FROM addresses")
    fun deleteAllAddresses()

    /**
     * Delete all phones
     */
    @Query("DELETE FROM phones")
    fun deleteAllPhones()

    /**
     * Delete all Emails
     */
    @Query("DELETE FROM emails")
    fun deleteAllEmails()
}