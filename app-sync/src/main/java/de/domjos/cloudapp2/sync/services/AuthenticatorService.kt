/*
 * Copyright (c) 2025 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.sync.services

import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.IBinder
import dagger.hilt.android.AndroidEntryPoint
import de.domjos.cloudapp2.sync.authenticator.Authenticator
import kotlinx.coroutines.DelicateCoroutinesApi
import javax.inject.Inject

@OptIn(DelicateCoroutinesApi::class)
@AndroidEntryPoint
class AuthenticatorService : Service() {

    @Inject
    lateinit var authenticator: Authenticator

    override fun onBind(intent: Intent?): IBinder {
        return authenticator.iBinder
    }
}