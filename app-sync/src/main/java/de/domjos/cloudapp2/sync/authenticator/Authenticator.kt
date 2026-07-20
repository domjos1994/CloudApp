/*
 * Copyright (c) 2025 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.sync.authenticator

import android.accounts.AbstractAccountAuthenticator
import android.accounts.Account
import android.accounts.AccountAuthenticatorResponse
import android.accounts.AccountManager
import android.content.Context
import android.os.Bundle
import de.domjos.cloudapp2.core.db.model.Authentication

class Authenticator(
    private val context: Context?,
    private val authentications: List<Authentication>
) : AbstractAccountAuthenticator(context) {

    private val accountManager: AccountManager?

    init {
        this.accountManager = if(this.context != null) {
            AccountManager.get(this.context)
        } else {
            null
        }
    }

    override fun addAccount(
        response: AccountAuthenticatorResponse?,
        accountType: String?,
        authTokenType: String?,
        requiredFeatures: Array<out String?>?,
        options: Bundle?
    ): Bundle {
        this.accountManager?.accounts?.forEach { account ->
            val found = this.authentications.find { auth -> auth.id.toString() == account.type }
            if(found == null) {
                this.accountManager.removeAccountExplicitly(account)
            } else {
                this.accountManager.renameAccount(account, found.title, null, null)
            }
        }

        this.authentications.forEach { authentication ->
            val found = this.accountManager?.accounts?.find { account -> authentication.id.toString() == account.type }

            if(found == null) {

            }
        }
        return Bundle()
    }

    override fun confirmCredentials(
        response: AccountAuthenticatorResponse?,
        account: Account?,
        options: Bundle?
    ): Bundle {
        return Bundle()
    }

    override fun editProperties(
        response: AccountAuthenticatorResponse?,
        accountType: String?
    ): Bundle? {
        TODO("Not yet implemented")
    }

    override fun getAuthToken(
        response: AccountAuthenticatorResponse?,
        account: Account?,
        authTokenType: String?,
        options: Bundle?
    ): Bundle? {
        TODO("Not yet implemented")
    }

    override fun getAuthTokenLabel(authTokenType: String?): String? {
        TODO("Not yet implemented")
    }

    override fun hasFeatures(
        response: AccountAuthenticatorResponse?,
        account: Account?,
        features: Array<out String?>?
    ): Bundle? {
        TODO("Not yet implemented")
    }

    override fun updateCredentials(
        response: AccountAuthenticatorResponse?,
        account: Account?,
        authTokenType: String?,
        options: Bundle?
    ): Bundle? {
        TODO("Not yet implemented")
    }
}