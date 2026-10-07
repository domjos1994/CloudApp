/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.sync.activities

import android.app.ComponentCaller
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import dagger.hilt.android.AndroidEntryPoint
import de.domjos.cloudapp2.features.chat.screens.ChatScreen

@AndroidEntryPoint
class ConversationActivity: ComponentActivity() {
    private var chatIdState by mutableStateOf("")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            Surface(modifier = Modifier.fillMaxSize()) {
                chatIdState = intent.getStringExtra("id") ?: ""

                ChatScreen(
                    lookIntoFuture = 0,
                    token = chatIdState,
                    search = "",
                    colorForeground = Color.White,
                    colorBackground = Color.Blue
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent, caller: ComponentCaller) {
        super.onNewIntent(intent, caller)
        setIntent(intent)

        val newChatId = intent.getStringExtra("id")
        if (!newChatId.isNullOrEmpty()) {
            chatIdState = newChatId
        }
    }
}