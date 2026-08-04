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
import android.content.Intent
import android.os.Bundle
import de.domjos.cloudapp2.core.db.model.Authentication
import javax.inject.Inject

class Authenticator @Inject constructor(
    private val context: Context?
) : AbstractAccountAuthenticator(context) {

    private val accountManager: AccountManager? = if(this.context != null) {
        AccountManager.get(this.context)
    } else {
        null
    }

    override fun addAccount(
        response: AccountAuthenticatorResponse?,
        accountType: String?,
        authTokenType: String?,
        requiredFeatures: Array<out String?>?,
        options: Bundle?
    ): Bundle {
        val bundle = Bundle()

        // Context prüfen
        if (context != null) {
            val intent = Intent(
                context,
                Class.forName("de.domjos.cloudapp2.ui.login.LoginActivity")
            ).apply {
                putExtra(AccountManager.KEY_ACCOUNT_TYPE, accountType)
                putExtra(AccountManager.KEY_ACCOUNT_AUTHENTICATOR_RESPONSE, response)
            }

            bundle.putParcelable(AccountManager.KEY_INTENT, intent)
        }

        return bundle
    }

    override fun confirmCredentials(
        response: AccountAuthenticatorResponse?,
        account: Account?,
        options: Bundle?
    ): Bundle {
        val bundle = Bundle()
        bundle.putBoolean(AccountManager.KEY_BOOLEAN_RESULT, true)
        return bundle
    }

    override fun editProperties(
        response: AccountAuthenticatorResponse?,
        accountType: String?
    ): Bundle? {
        return null
    }

    override fun getAuthToken(
        response: AccountAuthenticatorResponse?,
        account: Account?,
        authTokenType: String?,
        options: Bundle?
    ): Bundle? {
        val bundle = Bundle()

        if (accountManager != null && account != null) {
            // Versuche vorhandenes Passwort / Token abzurufen
            val authToken = accountManager.peekAuthToken(account, authTokenType)

            if (!authToken.isNullOrEmpty()) {
                bundle.putString(AccountManager.KEY_ACCOUNT_NAME, account.name)
                bundle.putString(AccountManager.KEY_ACCOUNT_TYPE, account.type)
                bundle.putString(AccountManager.KEY_AUTHTOKEN, authToken)
                return bundle
            }
        }

        // Falls kein Token existiert, Login-Intent zurückgeben
        return addAccount(response, account?.type, authTokenType, null, options)
    }

    override fun getAuthTokenLabel(authTokenType: String?): String? {
        return null
    }

    override fun hasFeatures(
        response: AccountAuthenticatorResponse?,
        account: Account?,
        features: Array<out String?>?
    ): Bundle? {
        val bundle = Bundle()
        bundle.putBoolean(AccountManager.KEY_BOOLEAN_RESULT, false)
        return bundle
    }

    override fun updateCredentials(
        response: AccountAuthenticatorResponse?,
        account: Account?,
        authTokenType: String?,
        options: Bundle?
    ): Bundle? {
        return null
    }
}