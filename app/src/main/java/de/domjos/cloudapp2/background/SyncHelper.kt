/*
 * Copyright (c) 2025 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.background

import android.accounts.Account
import android.accounts.AccountManager
import android.content.Context
import android.database.Cursor
import android.os.Bundle
import de.domjos.cloudapp2.R
import de.domjos.cloudapp2.core.db.model.Authentication

private const val id = "de.domjos.cloudapp2.account"
private const val key = "id"

fun getOrCreateSyncAccount(context: Context, authentication: Authentication): Account {
    removeOldData(context)
    return getAccount(context, authentication) ?: createSyncAccount(context, authentication)
}

fun deleteSyncAccount(context: Context, authentication: Authentication) {
    val account = getAccount(context, authentication)
    if(account != null) {
        val accountManager = context.getSystemService(Context.ACCOUNT_SERVICE) as AccountManager
        accountManager.removeAccountExplicitly(account)
    }
}

@Suppress("UNCHECKED_CAST")
fun <T> getValue(cursor: Cursor, column: String, default: T): T? {
    val index = cursor.getColumnIndex(column)
    return if(index >= 0) {
        when(default) {
            is String -> cursor.getString(index) as T?
            is Int -> cursor.getInt(index) as T?
            is Long -> cursor.getLong(index) as T?
            is Float -> cursor.getFloat(index) as T?
            is Double -> cursor.getDouble(index) as T?
            is ByteArray -> cursor.getBlob(index) as T?
            else -> null
        }
    } else {
        default
    }
}

private fun createSyncAccount(context: Context, authentication: Authentication): Account {
    val account = Account(authentication.title, id)
    val accountManager = context.getSystemService(Context.ACCOUNT_SERVICE) as AccountManager

    val bundle = Bundle()
    bundle.putString("displayName", authentication.title)
    bundle.putString(key, authentication.id.toString())
    accountManager.addAccountExplicitly(account, null, bundle)

    return account
}

private fun removeOldData(context: Context) {
    val accountManager = context.getSystemService(Context.ACCOUNT_SERVICE) as AccountManager
    val accounts = accountManager.getAccountsByType(id)
    accounts.filter {
        it.name == context.getString(R.string.app_name) ||
            accountManager.getUserData(it, key) == null }.forEach { account ->
        accountManager.removeAccountExplicitly(account)
    }
}

private fun getAccount(context: Context, authentication: Authentication): Account? {
    return try {
        val accountManager = context.getSystemService(Context.ACCOUNT_SERVICE) as AccountManager
        val accounts = accountManager.getAccountsByType(id)
        return accounts.find { accountManager.getUserData(it, key) == authentication.id.toString() }
    } catch (_: Exception) { null }
}