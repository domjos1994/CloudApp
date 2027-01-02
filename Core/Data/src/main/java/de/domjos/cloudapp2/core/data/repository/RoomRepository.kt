package de.domjos.cloudapp2.core.data.repository

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import de.domjos.cloudapp2.core.db.dao.AuthenticationDAO
import de.domjos.cloudapp2.core.db.model.Authentication
import de.domjos.cloudapp2.core.rest.RESTException
import de.domjos.cloudapp2.core.rest.model.room.Room
import de.domjos.cloudapp2.core.rest.model.room.RoomInput
import de.domjos.cloudapp2.core.rest.requests.administration.AutocompleteRequest
import de.domjos.cloudapp2.core.rest.requests.chats.RoomRequest
import de.domjos.cloudapp2.core.rest.requests.administration.UserRequest
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flowOf
import javax.inject.Inject

interface RoomRepository {
    val rooms: Flow<List<Room>>

    fun changeAccount(authentication: Authentication)
    fun reload(): Flow<List<Room>>
    suspend fun getUsers(): List<String>
    suspend fun getGroups(): List<String>
    suspend fun insertRoom(input: RoomInput)
    suspend fun updateRoom(token: String, name: String? = null, description: String? = null, password: String? = null)
    suspend fun deleteRoom(room: Room)
    suspend fun getRoomVersion(): String
    fun hasAuthentications(): Boolean
    fun getUser(): String
}

class DefaultRoomRepository @Inject constructor(
    @ApplicationContext
    private val context: Context,
    private val authenticationDAO: AuthenticationDAO
) : RoomRepository {
    private lateinit var request: RoomRequest
    private lateinit var autocompleteRequest: AutocompleteRequest
    private lateinit var userRequest: UserRequest
    override var rooms: Flow<List<Room>> = reload()
    private var items: Flow<List<Room>>? = null


    override fun changeAccount(authentication: Authentication) {
        items = null
        request = RoomRequest(context, authentication)
        autocompleteRequest = AutocompleteRequest(authentication, true)
        userRequest = UserRequest(authentication)
    }

    @Throws(RESTException::class)
    override fun reload(): Flow<List<Room>> {
        request = RoomRequest(context, authenticationDAO.getSelectedItem())
        autocompleteRequest = AutocompleteRequest(authenticationDAO.getSelectedItem())
        userRequest = UserRequest(authenticationDAO.getSelectedItem())

        if(items == null) {
            items = this.request.getRooms()
        }
        return items?: flowOf()
    }

    override fun hasAuthentications(): Boolean {
        return authenticationDAO.selected()!=0L
    }

    override fun getUser(): String {
        return authenticationDAO.getSelectedItem()?.userName ?: ""
    }

    @Throws(RESTException::class)
    override suspend fun insertRoom(input: RoomInput) {
        request.addRoom(input)
    }

    @Throws(RESTException::class)
    override suspend fun updateRoom(token: String, name: String?, description: String?, password: String?) {
        if(name != null) {
            this.request.renameRoom(token, name)
        }
        if(description != null) {
            this.request.updateDescription(token, description)
        }
        if(password != null) {
            this.request.updatePassword(token, password)
        }
    }

    @Throws(RESTException::class)
    override suspend fun deleteRoom(room: Room) {
        if(room.type != 1 && room.type != 3) {
            request.deleteRoom(room.token)
        } else {
            request.removeFromConversation(room.token)
        }
    }

    override suspend fun getRoomVersion(): String {
        return userRequest.getCapabilities()?.capabilities?.spreed?.version ?: ""
    }

    @Throws(Exception::class)
    override suspend fun getUsers(): List<String> {
        return autocompleteRequest.getUsers().firstOrNull()?.map { it.id.trim() } ?: listOf()
    }

    @Throws(Exception::class)
    override suspend fun getGroups(): List<String> {
        return autocompleteRequest.getGroups().firstOrNull()?.map { it.id.trim() } ?: listOf()
    }
}