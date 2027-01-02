/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.sync.repositories

import android.accounts.Account
import android.accounts.AccountManager
import android.content.Context
import de.domjos.cloudapp2.core.db.dao.AuthenticationDAO
import de.domjos.cloudapp2.core.db.model.Authentication
import kotlinx.coroutines.flow.firstOrNull
import javax.inject.Inject

class LocalAccountRepository @Inject constructor(
    private val context: Context,
    private val authenticationDAO: AuthenticationDAO
) {

    private val accountManager = AccountManager.get(context)

    suspend fun getLocalAccounts(): List<Authentication> {
        val localAccounts = mutableListOf<Authentication>()
        val accounts = this.authenticationDAO.getAll().firstOrNull()
        this.accountManager.accounts.filter { it.type == TYPE }.forEach { account ->
            val id = this.accountManager.getUserData(account, ID_KEY)

            val found = accounts?.find { it.id == id.toLong() }
            if(found != null) {
                localAccounts.add(found)
            }
        }
        return localAccounts
    }

    fun insertLocalAccount(authentication: Authentication) {
        var account = getAccount(authentication.id, context)
        if(account != null) {
            this.updateLocalAccount(authentication)
        } else {
            account = Account(authentication.title, TYPE)
            accountManager.addAccountExplicitly(account, null, null)
            accountManager.setUserData(account, ID_KEY, authentication.id.toString())
        }
    }

    fun updateLocalAccount(authentication: Authentication) {
        val account = getAccount(authentication.id, context)

        if(account != null) {
            accountManager.renameAccount(account, authentication.title, null, null)
            accountManager.setUserData(account, ID_KEY, authentication.id.toString())
        } else {
            this.insertLocalAccount(authentication)
        }
    }

    fun deleteLocalAccount(authentication: Authentication) {
        val account = getAccount(authentication.id, context)

        if(account != null) {
            accountManager.removeAccountExplicitly(account)
        }
    }

    suspend fun deleteUnusedAccounts() {
        val accounts = this.authenticationDAO.getAll().firstOrNull()
        this.accountManager.accounts.filter { it.type == TYPE }.forEach { account ->
            val id = this.accountManager.getUserData(account, ID_KEY)

            val found = accounts?.find { it.id == id.toLong() }
            if(found == null) {
                this.accountManager.removeAccountExplicitly(account)
            }
        }
    }

    companion object {
        private var accountManager: AccountManager? = null
        private const val TYPE = "de.domjos.cloudapp2.account"
        private const val ID_KEY = "authentication-id"

        fun getAccount(id: Long, context: Context): Account? {
            if(accountManager == null) {
                accountManager = AccountManager.get(context)
            }

            val accounts = accountManager?.getAccountsByType(TYPE)
            return accounts?.find {
                val aid = accountManager?.getUserData(it, ID_KEY)
                id == aid?.toLong()
            }
        }
    }
}