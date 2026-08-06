/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.sync.repositories

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.util.Log
import androidx.core.content.ContextCompat
import de.domjos.cloudapp2.core.db.dao.AuthenticationDAO
import de.domjos.cloudapp2.core.db.dao.ContactDAO
import de.domjos.cloudapp2.core.db.dao.GroupDAO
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

            }

            printMessage("Stop syncing App-Contacts with local contacts!")
        } catch (ex: Exception) {
            this.printMessage(ex)
        }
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