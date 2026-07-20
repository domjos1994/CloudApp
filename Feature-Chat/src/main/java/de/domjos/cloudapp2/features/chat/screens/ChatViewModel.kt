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
import de.domjos.cloudapp2.core.data.repository.NotificationRepository
import de.domjos.cloudapp2.core.data.repository.RoomRepository
import java.util.Locale

@HiltViewModel
class ChatViewModel @Inject constructor(
    private val chatRepository: ChatRepository,
    private val roomRepository: RoomRepository,
    private val notificationRepository: NotificationRepository
) : LogViewModel() {
    private val _messages = MutableStateFlow(listOf<Message>())
    val messages: StateFlow<List<Message>> get() = _messages

    fun initChats(lookIntoFuture: Int, token: String) {
        chatRepository.lookIntoFuture = lookIntoFuture
        chatRepository.token = token

        viewModelScope.launch(Dispatchers.IO) {
            try {
                while (true) {
                    _messages.value = chatRepository.initChats()

                    val timeSpan = (5 * 1000L)
                    delay(timeSpan)

                    roomRepository.rooms.collect {
                        it.forEach { room ->
                            if(room.token == chatRepository.token) {
                                notificationRepository.stopNotification(room.id.toInt())
                            }
                        }
                    }
                }
            } catch (ex: Exception) {
                printException(ex, this)
            }
        }
    }

    fun sendMessage(msg: String) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                _messages.value = chatRepository.postChat(msg)
            } catch (ex: Exception) {
                printException(ex, this)
            }
        }
    }

    fun updateMessage(id: String, msg: String) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                _messages.value = chatRepository.updateChat(id, msg)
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
            chatRepository.shareFile(path, label)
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