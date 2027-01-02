/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.sync.repositories

import android.Manifest
import android.accounts.Account
import android.content.ContentValues
import android.content.Context
import android.content.pm.PackageManager
import android.database.Cursor
import android.net.Uri
import android.provider.ContactsContract
import android.util.Log
import androidx.core.content.ContextCompat
import androidx.core.database.getDoubleOrNull
import androidx.core.database.getFloatOrNull
import androidx.core.database.getIntOrNull
import androidx.core.database.getLongOrNull
import androidx.core.database.getStringOrNull
import androidx.work.Data
import androidx.work.ListenableWorker
import androidx.work.workDataOf
import de.domjos.cloudapp2.core.data.repository.DefaultContactRepository
import de.domjos.cloudapp2.core.data.repository.Type
import de.domjos.cloudapp2.core.db.dao.AuthenticationDAO
import de.domjos.cloudapp2.core.db.dao.ContactDAO
import de.domjos.cloudapp2.core.db.dao.GroupDAO
import de.domjos.cloudapp2.core.db.model.Authentication
import de.domjos.cloudapp2.core.db.model.Group
import de.domjos.cloudapp2.core.db.model.contacts.AddressType
import de.domjos.cloudapp2.core.db.model.contacts.Contact
import de.domjos.cloudapp2.core.db.model.contacts.PhoneType
import de.domjos.cloudapp2.sync.R
import de.domjos.cloudapp2.sync.work.LocalContactWorker
import kotlinx.coroutines.flow.firstOrNull
import java.text.SimpleDateFormat
import java.util.Locale
import javax.inject.Inject

/**
 * Repository to Sync local Contacts with App-Contacts
 *
 * @param context the Android-Context
 * @param authenticationDAO the dao for Accounts
 * @param groupDAO the GroupDao
 * @param contactDAO the Contact-Dao
 */
class LocalContactsRepository @Inject constructor(
    private val context: Context,
    private val authenticationDAO: AuthenticationDAO,
    private val groupDAO: GroupDAO,
    private val contactDAO: ContactDAO
) {

    private lateinit var onProgress: suspend (Data) -> Unit
    private var progress: Int = 0


    /**
     * Sync App-Contacts with Local Contacts
     */
    suspend fun sync(onProgress: suspend (Data) -> Unit): ListenableWorker.Result {
        try {
            this.onProgress = onProgress

            this.progress = 0
            printMessage(context.getString(R.string.contact_message_start))

            printMessage(context.getString(R.string.contact_message_permission))
            if(ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_CONTACTS) == PackageManager.PERMISSION_DENIED)
                return ListenableWorker.Result.failure()

            printMessage(context.getString(R.string.contact_message_accounts))

            authenticationDAO.getAll().firstOrNull()?.forEach { auth ->
                this.progress += 1

                var account = LocalAccountRepository.getAccount(auth.id, context)
                if(account == null) {
                    val item = LocalAccountRepository(context, authenticationDAO)
                    item.insertLocalAccount(auth)
                    account = LocalAccountRepository.getAccount(auth.id, context) ?: return@forEach
                }
                printMessage(context.getString(R.string.contact_message_account_load, account.name))

                printMessage(context.getString(R.string.contact_message_account_create))
                val dbGroups = groupDAO.getGroups(auth.id, Type.Contact.name)
                var localContactLists = this.getContactListsFromAccount(account)

                dbGroups.forEach { group ->

                    printMessage(context.getString(R.string.contact_message_account_update, group.name))
                    this.insertOrUpdateContactList(group, account)
                }

                localContactLists.forEach { localContactList ->
                    val find = dbGroups.find { localContactList.id == it.id }
                    if(find == null) {

                        printMessage(context.getString(R.string.contact_message_account_delete, localContactList.name))
                        this.deleteContactList(localContactList, account)
                    }
                }

                printMessage(context.getString(R.string.contact_message_account_refresh))
                localContactLists = this.getContactListsFromAccount(account)


                localContactLists.forEach { localContactList ->
                    printMessage(context.getString(R.string.contact_message_contact_sync, localContactList.name))

                    val contacts = this.getAppContacts(localContactList, auth)
                    contacts.forEach { contact ->
                        this.insertOrUpdateLocalContacts(contact, localContactList, auth)
                        printMessage(
                            context.getString(
                                R.string.contact_message_contact_update,
                                "${contact.givenName} ${contact.familyName}(${contact.id})"
                            )
                        )
                    }

                    val localEvents = this.getLocalContacts(localContactList, auth)
                    localEvents
                        .filter { !contacts.map { i -> i.id }.contains(it.id) }
                        .forEach { e ->
                            printMessage(
                                context.getString(
                                    R.string.contact_message_contact_delete,
                                    "${e.givenName} ${e.familyName}(${e.id})"
                                )
                            )
                            this.deleteLocalContacts(e, auth)
                        }
                }
            }

            printMessage(context.getString(R.string.contact_message_finish))
            return ListenableWorker.Result.success()
        } catch (ex: Exception) {
            this.printMessage(ex)
            return ListenableWorker.Result.failure()
        }
    }

    /**
     * Get the ID of the Contact by Account and Group
     *
     * @param account the Account
     * @param group the Group
     *
     * @return id of local Calendar
     */
    private suspend fun getId(group: Group, account: Account): Long {
        var cId = 0L

        try {

            val id = ContactsContract.Groups._ID

            // prepare data
            val uri = this.createContactListUri(account).build()
            val selection = arrayOf(id)
            val where = "${ContactsContract.Groups.SOURCE_ID}=?"
            val args = arrayOf(group.id.toString())

            // execute query
            context.contentResolver.query(uri, selection, where, args, null)?.use { cursor ->
                while (cursor.moveToNext()) {
                    cId = this.getData(id, 0L, cursor)
                }
            }
        } catch (ex: Exception) {
            printMessage(ex)
        }

        return cId
    }

    /**
     * Get Local groups from Account
     *
     * @param account the Account
     *
     * @return List of groups
     */
    private suspend fun getContactListsFromAccount(account: Account): List<Group> {
        val groups = mutableListOf<Group>()

        try {

            // columns
            val name = ContactsContract.Groups.TITLE
            val sourceId = ContactsContract.Groups.SOURCE_ID

            // prepare query
            val uri = this.createContactListUri(account).build()
            val selection = arrayOf(name, sourceId)

            // execute Query
            context.contentResolver.query(uri, selection, null, null)?.use { cursor ->

                while(cursor.moveToNext()) {
                    val groupId = this.getData(sourceId, 0L, cursor)
                    val groupName = this.getData(name, "", cursor)

                    groups.add(Group(groupId, groupName, groupName))
                }
            }

        } catch (ex: Exception) {
            printMessage(ex)
        }

        return groups
    }

    /**
     * Insert or update a Contact-List
     *
     * @param group the Group (contact-list)
     * @param account the Account
     */
    private suspend fun insertOrUpdateContactList(group: Group, account: Account) {

        try {

            val name = ContactsContract.Groups.TITLE
            val sourceId = ContactsContract.Groups.SOURCE_ID

            // prepare query
            val uri = this.createContactListUri(account).build()
            val selection = arrayOf(name, sourceId)
            val where = "$sourceId=?"
            val args = arrayOf(group.id.toString())

            // checks if dataset exists
            var exists = false
            context.contentResolver.query(uri, selection, where, args, null)?.use { cursor ->
                while (cursor.moveToNext()) {
                    exists = true
                }
            }

            // set data
            val values = ContentValues().apply {
                put(ContactsContract.Groups.ACCOUNT_NAME, account.name)
                put(ContactsContract.Groups.ACCOUNT_TYPE, account.type)
                put(ContactsContract.Groups.TITLE, group.label)
                put(ContactsContract.Groups.GROUP_IS_READ_ONLY, 1)
                put(ContactsContract.Groups.SOURCE_ID, group.id)
            }

            // execute query
            if(exists) {
                context.contentResolver.update(uri, values, where, args)
            } else {
                context.contentResolver.insert(uri, values)
            }
        } catch (ex: Exception) {
            printMessage(ex)
        }
    }

    /**
     * Delete a local contact-list
     *
     * @param group the group (contact-list)
     * @param account the Account
     */
    private suspend fun deleteContactList(group: Group, account: Account) {

        try {

            // prepare data
            val uri = this.createContactListUri(account).build()
            val where = "${ContactsContract.Groups.SOURCE_ID}=?"
            val args = arrayOf(group.id.toString())

            // execute query
            context.contentResolver.delete(uri, where, args)
        } catch (ex: Exception) {
            printMessage(ex)
        }
    }

    /**
     * Get Contacts from Contact-List
     *
     * @param group the current Group (Contact-List)
     * @param authentication the current Authentication (Account)
     *
     * @return List of Events
     */
    private suspend fun getAppContacts(group: Group, authentication: Authentication): List<Contact> {

        try {
            // initialize repository
            val repository = DefaultContactRepository(authenticationDAO, context, groupDAO, contactDAO)
            repository.changeAccount(authentication)

            // get all event data of group
            return repository.loadContacts(group.id)
        } catch (ex: Exception) {
            this.printMessage(ex)
        }
        return listOf()
    }

    /**
     * Get the Local Contacts
     *
     * @param group the Group (Contact-List)
     * @param authentication the Authentication (account)
     *
     * @return  list of Local-Contacts
     */
    private suspend fun getLocalContacts(group: Group, authentication: Authentication): List<Contact> {
        val contacts = mutableListOf<Contact>()

        try {

            // find account by authentication
            val account = LocalAccountRepository.getAccount(authentication.id, context)
            if(account != null) {

                val localGroupId = this.getId(group, account)

                this.getRawContactIdsFromGroup(localGroupId).forEach { data ->
                    this.getContactNameFromRawContactId(data.key, data.value)
                        ?.let { contacts.add(it) }
                }
            }
        } catch (ex: Exception) {
            printMessage(ex)
        }

        return contacts
    }

    /**
     * Get a list of raw contacts by group
     *
     * @param groupId local group id
     *
     * @return list of raw-contact ids
     */
    private suspend fun getRawContactIdsFromGroup(groupId: Long): Map<Long, Long> {
        val items = mutableMapOf<Long, Long>()

        try {
            // prepare Query
            val uri = this.createContactUri().build()
            val selection = arrayOf(
                COL_RAW,
                ContactsContract.RawContacts.SOURCE_ID
            )
            val where = "${ContactsContract.CommonDataKinds.GroupMembership.GROUP_ROW_ID}=? AND ${COL_MIME}=?"
            val args = arrayOf(groupId.toString(), MIME_GROUP)

            // execute query
            this.context.contentResolver.query(uri, selection, where, args, null)?.use { cursor ->

                while (cursor.moveToNext()) {
                    items[this.getData(COL_RAW, 0L, cursor)] =
                        this.getData(ContactsContract.RawContacts.SOURCE_ID, 0L, cursor)
                }
            }

        } catch (ex: Exception) {
            printMessage(ex)
        }

        return items
    }

    /**
     * Insert the relation between raw-contact and the group
     *
     * @param rawContactId id of the raw-contact
     * @param groupId id of the local group
     */
    private suspend fun insertGroupMembership(rawContactId: Long, groupId: Long) {

        try {

            // set values
            val uri = this.createContactUri().build()
            val values = ContentValues().apply {
                put(COL_RAW, rawContactId)
                put(COL_MIME, MIME_GROUP)
                put(ContactsContract.CommonDataKinds.GroupMembership.GROUP_ROW_ID, groupId)
            }

            // execute queries
            context.contentResolver.insert(uri, values)
        } catch (ex: Exception) {
            printMessage(ex)
        }
    }

    /**
     * Delete the relation between raw-contact and the group
     *
     * @param rawContactId id of the raw-contact
     */
    private suspend fun deleteGroupMembership(rawContactId: Long) {

        try {
            // prepare query
            val uri = this.createContactUri().build()
            val where = "${COL_RAW}=? AND ${COL_MIME}=?"
            val args = arrayOf(rawContactId.toString(), MIME_GROUP)

            // execute query
            this.context.contentResolver.delete(uri, where, args)
        } catch (ex: Exception) {
            printMessage(ex)
        }
    }

    /**
     * Get a contact by raw contact-id
     *
     * @param rawContactId ID of the raw-contact
     *
     * @return the contact
     */
    private suspend fun getContactNameFromRawContactId(rawContactId: Long, contactId: Long): Contact? {
        var contact: Contact? = null

        try {

            // prepare Query
            val uri = this.createContactUri().build()
            val selection = arrayOf(
                ContactsContract.CommonDataKinds.StructuredName.GIVEN_NAME,
                ContactsContract.CommonDataKinds.StructuredName.FAMILY_NAME
            )
            val where = "${COL_RAW}=? AND ${COL_MIME}=?"
            val args = arrayOf(rawContactId.toString(), MIME_NAME)

            // execute query
            this.context.contentResolver.query(uri, selection, where, args, null)?.use { cursor ->


                while (cursor.moveToNext()) {
                    contact = Contact(
                        id = contactId,
                        uid = "",
                        givenName = this.getData(ContactsContract.CommonDataKinds.StructuredName.GIVEN_NAME, "", cursor),
                        familyName = this.getData(ContactsContract.CommonDataKinds.StructuredName.FAMILY_NAME, "", cursor),
                        groupId = 0L,
                        authId = 0
                    )
                }
            }

        } catch (ex: Exception) {
            printMessage(ex)
        }

        return contact
    }

    /**
     * Insert Or Update the contact name
     *
     * @param contact the App-Contact
     * @param rawContactId  ID of the raw-contact
     */
    private suspend fun insertOrUpdateContactName(contact: Contact, rawContactId: Long, account: Account) {
        try {
            // prepare data
            val uri = this.createContactUri(account).build()
            val where = "${COL_RAW}=? AND ${COL_MIME}=?"
            val args = arrayOf(rawContactId.toString(), MIME_NAME)

            // build displayname
            val displayName = "${contact.givenName} ${contact.familyName}".trim()

            val values = ContentValues().apply {
                put(COL_RAW, rawContactId)
                put(COL_MIME, MIME_NAME)
                put(ContactsContract.CommonDataKinds.StructuredName.DISPLAY_NAME, displayName)
                put(ContactsContract.CommonDataKinds.StructuredName.GIVEN_NAME, contact.givenName)
                put(ContactsContract.CommonDataKinds.StructuredName.FAMILY_NAME, contact.familyName)
                put(ContactsContract.CommonDataKinds.StructuredName.PREFIX, contact.prefix)
                put(ContactsContract.CommonDataKinds.StructuredName.SUFFIX, contact.suffix)
                put(ContactsContract.CommonDataKinds.StructuredName.MIDDLE_NAME, contact.additional)
            }

            var exists = false
            this.context.contentResolver.query(uri, arrayOf(ContactsContract.Data._ID), where, args, null)?.use { cursor ->
                if (cursor.moveToNext()) {
                    exists = true
                }
            }

            if (exists) {
                this.context.contentResolver.update(uri, values, where, args)
            } else {
                this.context.contentResolver.insert(uri, values)
            }
        } catch (ex: Exception) {
            printMessage(ex)
        }
    }

    /**
     * Delete the contact name
     *
     * @param rawContactId  ID of the raw-contact
     */
    private suspend fun deleteContactName(rawContactId: Long) {

        try {

            // prepare Query
            val uri = this.createContactUri().build()
            val where = "${COL_RAW}=? and ${COL_MIME}=?"
            val args = arrayOf(rawContactId.toString(), MIME_NAME)

            this.context.contentResolver.delete(uri, where, args)
        } catch (ex: Exception) {
            printMessage(ex)
        }
    }

    /**
     * Insert Or Update the photo of a contact
     *
     * @param contact the App-Contact
     * @param rawContactId  ID of the raw-contact
     */
    private suspend fun insertOrUpdatePhoto(contact: Contact, rawContactId: Long, account: Account) {
        try {
            if(contact.photo == null) return

            // prepare data
            val uri = this.createContactUri(account).build()
            val where = "${COL_RAW}=? AND ${COL_MIME}=?"
            val args = arrayOf(rawContactId.toString(), MIME_PHOTO)
            val values = ContentValues().apply {
                put(COL_RAW, rawContactId)
                put(COL_MIME, MIME_PHOTO)
                put(ContactsContract.CommonDataKinds.Photo.PHOTO, contact.photo)
            }

            var exists = false
            this.context.contentResolver.query(uri, arrayOf(ContactsContract.Data._ID), where, args, null)?.use { cursor ->
                if (cursor.moveToNext()) {
                    exists = true
                }
            }

            if (exists) {
                this.context.contentResolver.update(uri, values, where, args)
            } else {
                this.context.contentResolver.insert(uri, values)
            }
        } catch (ex: Exception) {
            printMessage(ex)
        }
    }

    /**
     * Delete the photo
     *
     * @param rawContactId  ID of the raw-contact
     */
    private suspend fun deletePhoto(rawContactId: Long) {

        try {

            // prepare Query
            val uri = this.createContactUri().build()
            val where = "${COL_RAW}=? and ${COL_MIME}=?"
            val args = arrayOf(rawContactId.toString(), MIME_PHOTO)

            this.context.contentResolver.delete(uri, where, args)
        } catch (ex: Exception) {
            printMessage(ex)
        }
    }

    /**
     * Insert Or Update the phone numbers of a contact
     *
     * @param contact the App-Contact
     * @param rawContactId  ID of the raw-contact
     */
    private suspend fun insertOrUpdatePhone(contact: Contact, rawContactId: Long, account: Account) {
        try {
            if(contact.phoneNumbers.isEmpty()) return

            this.deletePhone(rawContactId)

            // prepare data
            val uri = this.createContactUri(account).build()

            contact.phoneNumbers.forEach { phoneNumber ->
                val values = ContentValues().apply {
                    put(COL_RAW, rawContactId)
                    put(COL_MIME, MIME_PHONE)
                    put(ContactsContract.CommonDataKinds.Phone.NUMBER, phoneNumber.value)
                    put(
                        ContactsContract.CommonDataKinds.Phone.TYPE,
                        when(phoneNumber.types.firstOrNull()) {
                            PhoneType.FAX -> ContactsContract.CommonDataKinds.Phone.TYPE_FAX_HOME
                            PhoneType.HOME -> ContactsContract.CommonDataKinds.Phone.TYPE_HOME
                            PhoneType.WORK -> ContactsContract.CommonDataKinds.Phone.TYPE_WORK
                            else -> ContactsContract.CommonDataKinds.Phone.TYPE_MOBILE
                        }
                    )
                }

                this.context.contentResolver.insert(uri, values)
            }
        } catch (ex: Exception) {
            printMessage(ex)
        }
    }

    /**
     * Delete the phone-numbers
     *
     * @param rawContactId  ID of the raw-contact
     */
    private suspend fun deletePhone(rawContactId: Long) {

        try {

            // prepare Query
            val uri = this.createContactUri().build()
            val where = "${COL_RAW}=? and ${COL_MIME}=?"
            val args = arrayOf(rawContactId.toString(), MIME_PHONE)

            this.context.contentResolver.delete(uri, where, args)
        } catch (ex: Exception) {
            printMessage(ex)
        }
    }

    /**
     * Insert Or Update the email-addresses of a contact
     *
     * @param contact the App-Contact
     * @param rawContactId  ID of the raw-contact
     */
    private suspend fun insertOrUpdateEmail(contact: Contact, rawContactId: Long, account: Account) {
        try {
            if(contact.emailAddresses.isEmpty()) return

            this.deleteEmail(rawContactId)

            // prepare data
            val uri = this.createContactUri(account).build()

            contact.emailAddresses.forEach { email ->
                val values = ContentValues().apply {
                    put(COL_RAW, rawContactId)
                    put(COL_MIME, MIME_EMAIL)
                    put(ContactsContract.CommonDataKinds.Email.ADDRESS, email.value)
                }

                this.context.contentResolver.insert(uri, values)
            }
        } catch (ex: Exception) {
            printMessage(ex)
        }
    }

    /**
     * Delete the email-addresses
     *
     * @param rawContactId  ID of the raw-contact
     */
    private suspend fun deleteEmail(rawContactId: Long) {

        try {

            // prepare Query
            val uri = this.createContactUri().build()
            val where = "${COL_RAW}=? and ${COL_MIME}=?"
            val args = arrayOf(rawContactId.toString(), MIME_EMAIL)

            this.context.contentResolver.delete(uri, where, args)
        } catch (ex: Exception) {
            printMessage(ex)
        }
    }

    /**
     * Insert Or Update the address of a contact
     *
     * @param contact the App-Contact
     * @param rawContactId  ID of the raw-contact
     */
    private suspend fun insertOrUpdateAddress(contact: Contact, rawContactId: Long, account: Account) {
        try {
            if(contact.addresses.isEmpty()) return

            this.deleteAddress(rawContactId)

            // prepare data
            val uri = this.createContactUri(account).build()

            contact.addresses.forEach { address ->
                val values = ContentValues().apply {
                    put(COL_RAW, rawContactId)
                    put(COL_MIME, MIME_ADDRESS)
                    put(
                        ContactsContract.CommonDataKinds.StructuredPostal.TYPE,
                        when(address.types.firstOrNull()) {
                            AddressType.work -> ContactsContract.CommonDataKinds.StructuredPostal.TYPE_WORK
                            AddressType.home -> ContactsContract.CommonDataKinds.StructuredPostal.TYPE_HOME
                            else -> ContactsContract.CommonDataKinds.StructuredPostal.TYPE_OTHER
                        }
                    )
                    put(ContactsContract.CommonDataKinds.StructuredPostal.STREET, address.street)
                    put(ContactsContract.CommonDataKinds.StructuredPostal.CITY, address.locality)
                    put(ContactsContract.CommonDataKinds.StructuredPostal.COUNTRY, address.country)
                    put(ContactsContract.CommonDataKinds.StructuredPostal.POSTCODE, address.postalCode)
                    put(ContactsContract.CommonDataKinds.StructuredPostal.POBOX, address.postOfficeAddress)
                    put(ContactsContract.CommonDataKinds.StructuredPostal.REGION, address.region)
                }

                this.context.contentResolver.insert(uri, values)
            }
        } catch (ex: Exception) {
            printMessage(ex)
        }
    }

    /**
     * Delete the addresses
     *
     * @param rawContactId  ID of the raw-contact
     */
    private suspend fun deleteAddress(rawContactId: Long) {

        try {

            // prepare Query
            val uri = this.createContactUri().build()
            val where = "${COL_RAW}=? and ${COL_MIME}=?"
            val args = arrayOf(rawContactId.toString(), MIME_ADDRESS)

            this.context.contentResolver.delete(uri, where, args)
        } catch (ex: Exception) {
            printMessage(ex)
        }
    }

    /**
     * Insert Or Update the birthday of a contact
     *
     * @param contact the App-Contact
     * @param rawContactId  ID of the raw-contact
     */
    private suspend fun insertOrUpdateBirthday(contact: Contact, rawContactId: Long, account: Account) {
        try {
            if(contact.birthDay == null) return

            this.deleteBirthdate(rawContactId)

            // prepare data
            val uri = this.createContactUri(account).build()

            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            val startDate = sdf.format(contact.birthDay!!)

            val values = ContentValues().apply {
                put(COL_RAW, rawContactId)
                put(COL_MIME, MIME_EVENT)
                put(ContactsContract.CommonDataKinds.Event.TYPE, ContactsContract.CommonDataKinds.Event.TYPE_BIRTHDAY)
                put(ContactsContract.CommonDataKinds.Event.START_DATE, startDate)
            }

            this.context.contentResolver.insert(uri, values)
        } catch (ex: Exception) {
            printMessage(ex)
        }
    }

    /**
     * Delete the birthday
     *
     * @param rawContactId  ID of the raw-contact
     */
    private suspend fun deleteBirthdate(rawContactId: Long) {

        try {

            // prepare Query
            val uri = this.createContactUri().build()
            val where = "${COL_RAW}=? and ${COL_MIME}=?"
            val args = arrayOf(rawContactId.toString(), MIME_EVENT)

            this.context.contentResolver.delete(uri, where, args)
        } catch (ex: Exception) {
            printMessage(ex)
        }
    }

    /**
     * Get the raw-contactId of the contact
     *
     * @param contactId id of the app-contact
     * @param account the Account
     *
     * @return 0: id 1:ts
     */
    private suspend fun getRawContactId(contactId: Long, account: Account): Array<Long> {
        var result = arrayOf(0L, 0L)

        try {

            // prepare query
            val rawContactUri = this.createRawContactUri(account).build()
            val selection = arrayOf(ContactsContract.RawContacts._ID, ContactsContract.RawContacts.SYNC1)
            val where = "${ContactsContract.RawContacts.SOURCE_ID}=? AND ${ContactsContract.RawContacts.DELETED}=0"
            val args = arrayOf(contactId.toString())

            // execute query
            this.context.contentResolver.query(rawContactUri, selection, where, args, null)?.use { cursor ->

                while(cursor.moveToNext()) {
                    result = arrayOf(
                        this.getData(ContactsContract.RawContacts._ID, 0L, cursor),
                        this.getData(ContactsContract.RawContacts.SYNC1, -1L, cursor)
                    )
                }
            }
        } catch (ex: Exception) {
            printMessage(ex)
        }

        return result
    }

    /**
     * Insert the Raw-Contact of the app-contact
     *
     * @param contact the app-contact
     * @param account the Account
     *
     * @return 0: id 1: ts
     */
    private suspend fun insertRawContact(contact: Contact, account: Account): Array<Long> {
        var result = arrayOf(0L, 0L)

        try {

            // prepare query
            val rawContactUri = this.createRawContactUri(account).build()
            val contentValues = ContentValues().apply {
                put(ContactsContract.RawContacts.SOURCE_ID, contact.id)
                put(ContactsContract.RawContacts.ACCOUNT_NAME, account.name)
                put(ContactsContract.RawContacts.ACCOUNT_TYPE, account.type)
                put(ContactsContract.RawContacts.VERSION, 1)
                put(ContactsContract.RawContacts.RAW_CONTACT_IS_READ_ONLY, 1)
                put(ContactsContract.RawContacts.SYNC1, contact.lastUpdatedContactApp ?: -1)
            }

            // execute query and return id
            this.context.contentResolver.insert(rawContactUri, contentValues)
            result = this.getRawContactId(contact.id, account)
        } catch (ex: Exception) {
            printMessage(ex)
        }

        return result
    }

    /**
     * Delete the Raw-Contact of the app-contact
     *
     * @param contactId id of the app-contact
     * @param account the Account
     */
    private suspend fun deleteRawContact(contactId: Long, account: Account) {

        try {

            // prepare query
            val rawContactUri = this.createRawContactUri(account).build()
            val where = "${ContactsContract.RawContacts.SOURCE_ID}=?"
            val args = arrayOf(contactId.toString())

            // execute query
            this.context.contentResolver.delete(rawContactUri, where, args)
        } catch (ex: Exception) {
            printMessage(ex)
        }

    }

    /**
     * Reaggregate contact
     *
     * @param rawContactId ID of raw contact
     * @param account the account
     */
    private suspend fun reaggregateRawContact(rawContactId: Long, account: Account) {
        try {
            val rawContactUri = createRawContactUri(account).build()
            val where = "${ContactsContract.RawContacts._ID} = ?"
            val args = arrayOf(rawContactId.toString())

            val disableValues = ContentValues().apply {
                put(
                    ContactsContract.RawContacts.AGGREGATION_MODE,
                    ContactsContract.RawContacts.AGGREGATION_MODE_DISABLED
                )
            }
            context.contentResolver.update(rawContactUri, disableValues, where, args)

            val defaultValues = ContentValues().apply {
                put(
                    ContactsContract.RawContacts.AGGREGATION_MODE,
                    ContactsContract.RawContacts.AGGREGATION_MODE_DEFAULT
                )
            }
            context.contentResolver.update(rawContactUri, defaultValues, where, args)

        } catch (ex: Exception) {
            printMessage(ex)
        }
    }

    /**
     * Insert or Update a Contact
     *
     * @param contact the Contact to update
     * @param group the Group (Calendar)
     * @param authentication the Authentication (account)
     */
    private suspend fun insertOrUpdateLocalContacts(contact: Contact, group: Group, authentication: Authentication) {
        try {

            // find account by authentication
            val account = LocalAccountRepository.getAccount(authentication.id, context)

            if(account != null) {

                // get the local calendar-id
                val contactListId = getId(group, account)

                var result = this.getRawContactId(contact.id, account)
                var rawContactId = result[0]
                val ts = result[1]
                if(rawContactId == 0L) {
                    printMessage("Contact ${contact.givenName} ${contact.familyName} doesn't exists, insert the data!")
                    result = this.insertRawContact(contact, account)
                    rawContactId = result[0]
                    if(rawContactId == 0L) {
                        return
                    }
                } else {
                    // nothing changed
                    if(ts >= (contact.lastUpdatedContactApp ?: -1)) {
                        return
                    } else {
                        printMessage("Contact ${contact.givenName} ${contact.familyName} exists, update the data!")
                    }
                }

                this.deleteGroupMembership(rawContactId)
                this.insertGroupMembership(rawContactId, contactListId)
                this.insertOrUpdateContactName(contact, rawContactId, account)
                this.insertOrUpdatePhoto(contact, rawContactId, account)
                this.insertOrUpdatePhone(contact, rawContactId, account)
                this.insertOrUpdateEmail(contact, rawContactId, account)
                this.insertOrUpdateAddress(contact, rawContactId, account)
                this.insertOrUpdateBirthday(contact, rawContactId, account)
            }
        } catch (ex: Exception) {
            printMessage(ex)
        }
    }

    /**
     * Delete a local Contact
     *
     * @param contact the Contact to Delete
     * @param authentication the Authentication (account)
     */
    private suspend fun deleteLocalContacts(contact: Contact, authentication: Authentication) {

        try {
            // find account by authentication
            val account = LocalAccountRepository.getAccount(authentication.id, context)

            if(account != null) {

                val rawContactId = this.getRawContactId(contact.id, account)[0]


                this.deleteGroupMembership(rawContactId)
                this.deleteContactName(rawContactId)
                this.deletePhoto(rawContactId)
                this.deletePhone(rawContactId)
                this.deleteEmail(rawContactId)
                this.deleteAddress(rawContactId)
                this.deleteBirthdate(rawContactId)
                this.deleteRawContact(contact.id, account)
                this.reaggregateRawContact(rawContactId, account)
            }
        } catch (ex: Exception) {
            this.printMessage(ex)
        }
    }

    /**
     * Create the Uri to get data for contact-groups
     * @param account the current Android-App-Account
     * @return the Builder for the uri
     */
    private fun createContactListUri(account: Account): Uri.Builder {
        return ContactsContract.Groups.CONTENT_URI.buildUpon()
            .appendQueryParameter(ContactsContract.CALLER_IS_SYNCADAPTER, "true")
            .appendQueryParameter(ContactsContract.Groups.ACCOUNT_NAME, account.name)
            .appendQueryParameter(ContactsContract.Groups.ACCOUNT_TYPE, account.type)
    }

    /**
     * Create the Uri to get data for raw-contacts
     * @param account the current Android-App-Account
     * @return the Builder for the uri
     */
    private fun createRawContactUri(account: Account): Uri.Builder {
        return ContactsContract.RawContacts.CONTENT_URI.buildUpon()
            .appendQueryParameter(ContactsContract.CALLER_IS_SYNCADAPTER, "true")
            .appendQueryParameter(ContactsContract.RawContacts.ACCOUNT_NAME, account.name)
            .appendQueryParameter(ContactsContract.RawContacts.ACCOUNT_TYPE, account.type)
    }

    /**
     * Create the Uri to get data for contacts
     * @return the Builder for the uri
     */
    private fun createContactUri(account: Account? = null): Uri.Builder {
        val builder = ContactsContract.Data.CONTENT_URI.buildUpon()
            .appendQueryParameter(ContactsContract.CALLER_IS_SYNCADAPTER, "true")
        account?.let {
            builder.appendQueryParameter(ContactsContract.RawContacts.ACCOUNT_NAME, it.name)
            builder.appendQueryParameter(ContactsContract.RawContacts.ACCOUNT_TYPE, it.type)
        }
        return builder
    }

    /**
     * Get Data from Cursor or return default
     *
     * @param name Name of Column
     * @param default Default-Value
     * @param cursor Cursor
     *
     * @return the Value
     */
    @Suppress("UNCHECKED_CAST")
    private suspend fun <T> getData(name: String, default: T, cursor: Cursor): T {
        try {
            val index = cursor.getColumnIndex(name)
            if(index != -1) {
                return (when(default) {
                    is Long -> cursor.getLongOrNull(index)
                    is Int -> cursor.getIntOrNull(index)
                    is Float -> cursor.getFloatOrNull(index)
                    is Double -> cursor.getDoubleOrNull(index)
                    else -> cursor.getStringOrNull(index)
                } ?: default) as T
            }
            return default
        } catch (ex: Exception) {
            this.printMessage(ex)
        }
        return default
    }

    /**
     * Print Message to Log
     *
     * @param message the Message or exception
     * @param mode 1 for error, 2 for info anything else for debug
     */
    private suspend fun printMessage(message: Any, mode: Int = 0) {
        if(message is String) {
            when(mode) {
                1 -> Log.e(LocalContactWorker.NAME, message)
                2 -> Log.i(LocalContactWorker.NAME, message)
                else -> Log.d(LocalContactWorker.NAME, message)
            }
            this.onProgress(workDataOf(message to progress))
        } else if(message is Exception) {
            Log.e(LocalContactWorker.NAME, message.message, message)
            this.onProgress(workDataOf((message.message ?: "") to progress))
        }
    }

    companion object {
        private const val COL_RAW = ContactsContract.Data.RAW_CONTACT_ID
        private const val COL_MIME = ContactsContract.Data.MIMETYPE

        private const val MIME_GROUP = ContactsContract.CommonDataKinds.GroupMembership.CONTENT_ITEM_TYPE
        private const val MIME_NAME = ContactsContract.CommonDataKinds.StructuredName.CONTENT_ITEM_TYPE
        private const val MIME_PHONE = ContactsContract.CommonDataKinds.Phone.CONTENT_ITEM_TYPE
        private const val MIME_ADDRESS = ContactsContract.CommonDataKinds.StructuredPostal.CONTENT_ITEM_TYPE
        private const val MIME_EMAIL = ContactsContract.CommonDataKinds.Email.CONTENT_ITEM_TYPE
        private const val MIME_EVENT = ContactsContract.CommonDataKinds.Event.CONTENT_ITEM_TYPE
        private const val MIME_PHOTO = ContactsContract.CommonDataKinds.Photo.CONTENT_ITEM_TYPE
    }
}