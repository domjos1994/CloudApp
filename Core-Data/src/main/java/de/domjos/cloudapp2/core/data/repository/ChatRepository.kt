package de.domjos.cloudapp2.core.data.repository

import de.domjos.cloudapp2.core.db.dao.AuthenticationDAO
import de.domjos.cloudapp2.core.rest.model.msg.Message
import de.domjos.cloudapp2.core.rest.model.shares.InsertShare
import de.domjos.cloudapp2.core.rest.requests.chat.ChatRequest
import de.domjos.cloudapp2.core.rest.requests.ShareRequest
import kotlinx.coroutines.flow.collect
import javax.inject.Inject

interface ChatRepository {
    val request: ChatRequest
    val shareRequest: ShareRequest
    var lookIntoFuture: Int
    var token: String

    fun initChats(): List<Message>
    fun postChat(msg: String): List<Message>
    fun updateChat(id: String, msg: String): List<Message>
    fun getUserName(): String
    suspend fun shareFile(path: String, label: String)
}

class DefaultChatRepository @Inject constructor(
    private val authenticationDAO: AuthenticationDAO
) : ChatRepository {
    override val request: ChatRequest
        get() = ChatRequest(authenticationDAO.getSelectedItem())
    override val shareRequest: ShareRequest
        get() = ShareRequest(authenticationDAO.getSelectedItem())

    override var lookIntoFuture: Int = 0
    override var token: String = ""

    override fun initChats(): List<Message> {
        return request.getChats(lookIntoFuture, token)
    }

    override fun postChat(msg: String): List<Message> {
        return request.insertChats(token, msg)
    }

    override fun updateChat(
        id: String,
        msg: String
    ): List<Message> {
        return request.updateChats(token, id, msg)
    }


    override fun getUserName(): String {
        return this.authenticationDAO.getSelectedItem()?.userName!!
    }

    override suspend fun shareFile(path: String, label: String) {
        val share = InsertShare(
            path = path,
            shareType = 10,
            shareWith = token,
            password = "",
            permissions = 1,
            expireDate = "",
            note = label
        )

        this.shareRequest.addShare(share).collect()
    }
}