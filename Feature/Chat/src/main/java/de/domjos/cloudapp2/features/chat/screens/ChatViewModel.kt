package de.domjos.cloudapp2.features.chat.screens

import android.content.Context
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import de.domjos.cloudapp2.core.data.repository.ChatRepository
import de.domjos.cloudapp2.core.rest.model.msg.Message
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import javax.inject.Inject
import de.domjos.cloudapp2.core.ui.R
import de.domjos.cloudapp2.core.ui.helper.LogViewModel
import de.domjos.cloudapp2.core.data.repository.RoomRepository
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.isActive
import java.util.Locale
import kotlin.time.Duration.Companion.seconds

@HiltViewModel
class ChatViewModel @Inject constructor(
    private val chatRepository: ChatRepository,
    private val roomRepository: RoomRepository
) : LogViewModel() {
    val messages: StateFlow<List<Message>>
        field = MutableStateFlow(listOf<Message>())
    val users: StateFlow<List<String>>
        field  = MutableStateFlow(listOf())
    val readOnly: StateFlow<Boolean>
        field  = MutableStateFlow(false)

    fun initChats(token: String) {
        chatRepository.token = token



        viewModelScope.launch(Dispatchers.IO) {
            try {
                users.value = roomRepository.getUsers()
                readOnly.value = roomRepository.reload()
                    .firstOrNull()
                    ?.find { it.token == token }
                    ?.readOnly == 1

                getChatsStream()
                    .onEach { msg ->
                        messages.value = msg
                    }.launchIn(this)
            } catch (ex: Exception) {
                printException(ex, this)
            }
        }
    }

    fun getChatsStream(): Flow<List<Message>> = flow {
        while (currentCoroutineContext().isActive) {
            val chats = chatRepository.initChats()
            emit(chats)
            delay(5.seconds)
        }
    }

    fun sendMessage(msg: String) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                messages.value = chatRepository.postChat(msg)
            } catch (ex: Exception) {
                printException(ex, this)
            }
        }
    }

    fun updateMessage(id: String, msg: String) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                messages.value = chatRepository.updateChat(id, msg)
            } catch (ex: Exception) {
                if(ex.message == "Not Editable") {
                    printMessage(R.string.chats_msg_edit_error, msg)
                } else {
                    printException(ex, this)
                }
            }
        }
    }

    fun shareFile(path: String, label: String = "") {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                chatRepository.shareFile(path, label)
            } catch (ex: Exception) {
                printException(ex, this)
            }
        }
    }

    fun getDate(ts: Long, context: Context): String {
        val dt = Date(ts * 1000)
        val sdf = SimpleDateFormat(context.getString(R.string.sys_format), Locale.ENGLISH)
        return sdf.format(dt)
    }

    fun getUserName(): String {
        return chatRepository.getUserName()
    }
}