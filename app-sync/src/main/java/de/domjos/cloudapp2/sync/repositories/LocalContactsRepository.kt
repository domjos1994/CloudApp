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
import de.domjos.cloudapp2.core.data.repository.Type
import de.domjos.cloudapp2.core.db.dao.AuthenticationDAO
import de.domjos.cloudapp2.core.db.dao.ContactDAO
import de.domjos.cloudapp2.core.db.dao.GroupDAO
import de.domjos.cloudapp2.core.db.model.Group
import kotlinx.coroutines.flow.firstOrNull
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

    /**
     * Sync App-Contacts with Local Contacts
     */
    suspend fun sync() {

        try {
            printMessage("Start syncing App-Contacts with local contacts!")

            printMessage("Check Contact-Permission...")
            if(ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_CONTACTS) == PackageManager.PERMISSION_DENIED) return

            printMessage("Get all App-Accounts...")
            authenticationDAO.getAll().firstOrNull()?.forEach { auth ->

                var account = LocalAccountRepository.getAccount(auth.id, context)
                if(account == null) {
                    val item = LocalAccountRepository(context, authenticationDAO)
                    item.insertLocalAccount(auth)
                    account = LocalAccountRepository.getAccount(auth.id, context) ?: return@forEach
                }
                printMessage("Load Account ${account.name}!")

                printMessage("Create non-existing contact-Lists!")
                val dbGroups = groupDAO.getGroups(auth.id, Type.Contact.name)
                val localContactLists = this.getContactListsFromAccount(account)

                dbGroups.forEach { group ->

                    printMessage("Update or create contact-list ${group.name}!")
                    this.insertOrUpdateContactList(group, account)
                }

                localContactLists.forEach { localContactList ->
                    val find = dbGroups.find { localContactList.id == it.id }
                    if(find == null) {

                        printMessage("Delete local contact-list ${localContactList.name}!")
                        this.deleteContactList(localContactList, account)
                    }
                }
            }

            printMessage("Stop syncing App-Contacts with local contacts!")
        } catch (ex: Exception) {
            this.printMessage(ex)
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
    private fun getId(group: Group, account: Account): Long {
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
    private fun getContactListsFromAccount(account: Account): List<Group> {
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
    private fun insertOrUpdateContactList(group: Group, account: Account) {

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
    private fun deleteContactList(group: Group, account: Account) {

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
     * Get Data from Cursor or return default
     *
     * @param name Name of Column
     * @param default Default-Value
     * @param cursor Cursor
     *
     * @return the Value
     */
    @Suppress("UNCHECKED_CAST")
    private fun <T> getData(name: String, default: T, cursor: Cursor): T {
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
    private fun printMessage(message: Any, mode: Int = 0) {
        if(message is String) {
            when(mode) {
                1 -> Log.e("de.domjos.cloudapp2.sync.4302", message)
                2 -> Log.i("de.domjos.cloudapp2.sync.4302", message)
                else -> Log.d("de.domjos.cloudapp2.sync.4302", message)
            }
        } else if(message is Exception) {
            Log.e("de.domjos.cloudapp2.sync.4302", message.message, message)
        }
    }
}