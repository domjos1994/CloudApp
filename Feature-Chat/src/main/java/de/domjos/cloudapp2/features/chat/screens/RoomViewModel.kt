package de.domjos.cloudapp2.features.chat.screens

import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import de.domjos.cloudapp2.core.data.repository.RoomRepository
import de.domjos.cloudapp2.core.ui.R
import de.domjos.cloudapp2.core.ui.helper.ConnectivityViewModel
import de.domjos.cloudapp2.core.rest.RESTException
import de.domjos.cloudapp2.core.rest.model.room.Room
import de.domjos.cloudapp2.core.rest.model.room.RoomInput
import de.domjos.cloudapp2.core.rest.model.room.Type
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class RoomViewModel @Inject constructor(
    private val roomRepository: RoomRepository
) : ConnectivityViewModel() {
    private val _rooms = MutableStateFlow(listOf<Room>())
    val rooms: StateFlow<List<Room>> get() = _rooms
    private val _users = MutableStateFlow(listOf<String>())
    val users: StateFlow<List<String>> get() = _users
    private val _groups = MutableStateFlow(listOf<String>())
    val groups: StateFlow<List<String>> get() = _groups
    private val _loading = MutableStateFlow(false)
    val loading: StateFlow<Boolean> get() = _loading

    override fun init() {
        loadUsers()
        loadGroups()
    }

    fun reload() {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                _loading.value = true
                if(isConnected()) {
                    roomRepository.reload().collect {
                        _rooms.value = it
                    }
                } else {
                    _rooms.value = listOf()
                }
            } catch (ex: RESTException) {
                when(ex.status) {
                    401 -> printException(ex, R.string.msg_unauthorized, this)
                    600 -> printException(ex, R.string.msg_requestProblem, this)
                    601 -> printException(ex, R.string.msg_requestNull, this)
                }
            } finally {
                _loading.value = false
            }
        }
    }

    fun insertRoom(roomInput: RoomInput) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                _loading.value = true
                val version = roomRepository.getRoomVersion()
                val major = try {version.split(".")[0]} catch(_: Exception) {""}
                val input = if(major.isEmpty() || major.toInt()<18) {
                    if(roomInput.roomType == Type.NoteToSelf.value) {
                        roomInput.roomType = Type.OneToOne.value
                    }
                    roomInput
                } else { roomInput }

                roomRepository.insertRoom(input)
                printMessage(R.string.chats_rooms_created, this)
                reload()
            } catch (ex: RESTException) {
                when(ex.status) {
                    400 -> when(ex.name) {
                        "PasswordInvalid" ->printException(ex, R.string.msg_rooms_passwordInvalid, this)
                        "NameIsEmpty" ->printException(ex, R.string.msg_rooms_nameIsEmpty, this)
                        "InvalidType" ->printException(ex, R.string.msg_rooms_invalidType, this)
                    }
                    401 -> printException(ex, R.string.msg_unauthorized, this)
                    404 -> printException(ex, R.string.msg_rooms_inviteNotExists, this)
                    600 -> printException(ex, R.string.msg_requestProblem, this)
                    601 -> printException(ex, R.string.msg_requestNull, this)
                    else -> printException(ex, this)
                }
            } finally {
                _loading.value = false
            }
        }
    }

    fun updateRoom(token: String, roomInput: RoomInput) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                _loading.value = true
                roomRepository.updateRoom(
                    token,
                    roomInput.roomName,
                    ""
                )
                reload()
            } catch (ex: RESTException) {
                when(ex.status) {
                    400 -> when(ex.name) {
                        "EmptyLongOneToOne" ->printException(ex, R.string.msg_rooms_emptyLongOneToOne, this)
                        "LongOneToOne" ->printException(ex, R.string.msg_rooms_longOneToOne, this)
                        "InvalidBreakOut" ->printException(ex, R.string.msg_rooms_InvalidBreakOut, this)
                    }
                    401 -> when(ex.name) {
                        "NotModerator" -> printException(ex, R.string.msg_rooms_notModerator, this)
                        "NotModeratorNotPublic" -> printException(ex, R.string.msg_rooms_notModeratorNotPublic, this)
                    }
                    404 -> printException(ex, R.string.msg_rooms_notFound, this)
                    600 -> printException(ex, R.string.msg_requestProblem, this)
                    601 -> printException(ex, R.string.msg_requestNull, this)
                }
            } finally {
                _loading.value = false
            }
        }
    }

    fun deleteRoom(room: Room) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                _loading.value = true
                roomRepository.deleteRoom(room)
                reload()
            } catch (ex: RESTException) {
                when(ex.status) {
                    401 -> printException(ex, R.string.msg_rooms_oneToOne, this)
                    403 -> printException(ex, R.string.msg_rooms_notModeratorNotPublic, this)
                    404 -> printException(ex, R.string.msg_rooms_notFound, this)
                    600 -> printException(ex, R.string.msg_requestProblem, this)
                    601 -> printException(ex, R.string.msg_requestNull, this)
                }
            } finally {
                _loading.value = false
            }
        }
    }

    fun hasAuthentications(): Boolean {
        return roomRepository.hasAuthentications()
    }

    fun getUser(): String {
        return roomRepository.getUser()
    }

    private fun loadUsers() {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                _loading.value = true
                if(isConnected()) {
                    _users.value = roomRepository.getUsers()
                }
            } catch (ex: Exception) {
                printException(ex, this)
            } finally {
                _loading.value = false
            }
        }
    }

    private fun loadGroups() {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                _loading.value = true
                if(isConnected()) {
                    _groups.value = roomRepository.getGroups()
                }
            } catch (ex: Exception) {
                printException(ex, this)
            } finally {
                _loading.value = false
            }
        }
    }
}