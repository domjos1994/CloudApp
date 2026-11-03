package de.domjos.cloudapp2.core.data.repository

import android.graphics.Bitmap
import de.domjos.cloudapp2.core.db.dao.AuthenticationDAO
import de.domjos.cloudapp2.core.db.model.Authentication
import de.domjos.cloudapp2.core.rest.model.shares.InsertShare
import de.domjos.cloudapp2.core.rest.model.shares.Share as Share
import de.domjos.cloudapp2.core.rest.model.shares.UpdateShare
import de.domjos.cloudapp2.core.rest.model.autocomplete.Item as RItem
import de.domjos.cloudapp2.core.rest.requests.administration.AutocompleteRequest
import de.domjos.cloudapp2.core.rest.requests.ShareRequest
import de.domjos.cloudapp2.core.rest.requests.administration.UserAvatarRequest
import de.domjos.cloudapp2.core.dav.WebDav
import de.domjos.cloudapp2.core.dav.model.web.Item
import de.domjos.cloudapp2.core.rest.model.shares.Types
import de.domjos.cloudapp2.core.dav.model.web.Share as DavShare
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import java.io.File
import java.io.InputStream
import javax.inject.Inject


interface DataRepository {
    var path: String
    var users: MutableMap<String, Bitmap?>

    suspend fun init(connected: Boolean)
    suspend fun changeAccount(authentication: Authentication)
    fun setNull()
    suspend fun getList(connected: Boolean): List<Item>
    fun openFolder(item: Item, connected: Boolean, onFinish: () -> Unit = {})
    fun openFolder(path: String)

    fun copyOrMove(item: Item, copy: Boolean)

    fun createOrUpdateFolder(item: Item?, name: String)
    fun delete(item: Item)
    fun createFile(name: String, stream: InputStream, oldName: String? = null)
    fun openResource(item: Item, path: String, isConnected: Boolean, onFinish: (String) -> Unit)
    fun back(onFinish: () -> Unit = {}, connected: Boolean = true)

    fun hasAuthentications(): Boolean

    fun toDavShare(share: Share): DavShare

    suspend fun getShares(): Flow<List<Share>>
    suspend fun insertShare(share: InsertShare): Flow<Share?>
    suspend fun deleteShare(id: Long): Flow<String>
    suspend fun updateShare(id: Int, share: UpdateShare): Flow<Share?>

    suspend fun getGroups(): Flow<List<RItem>>
    suspend fun getUsers(): Flow<List<RItem>>
}

class DefaultDataRepository @Inject constructor(
    private val authenticationDAO: AuthenticationDAO,
    private val fileSystemRepository: FileSystemRepository
) : DataRepository {
    private var webDav: WebDav? = null
    override var path: String = ""
    private val shareRequest: ShareRequest
        get() = ShareRequest(authenticationDAO.getSelectedItem())
    private var shares: Flow<List<Share>>? = null
    private var sharesByMe: Flow<List<Share>>? = null

    override var users: MutableMap<String, Bitmap?> = mutableMapOf()
    private val autoRequest: AutocompleteRequest
        get() = AutocompleteRequest(authenticationDAO.getSelectedItem(), true)

    override suspend fun init(connected: Boolean) {
        try {
            if(webDav == null) {
                val auth = authenticationDAO.getSelectedItem()!!
                webDav = WebDav(auth.url, auth.userName, auth.password)
                path = webDav!!.getSimplePath()
            }
            if(connected) {
                this.loadShares()
                webDav!!.checkUser()

                val userRequest = AutocompleteRequest(authenticationDAO.getSelectedItem())
                val avatarRequest = UserAvatarRequest(authenticationDAO.getSelectedItem())
                userRequest.getUsers().collect {
                    it.forEach { u ->
                        if(!users.containsKey(u.id)) {
                            users[u.id] = avatarRequest.getUserAvatar(u.id, 32)
                        }
                    }
                }
            }
        } catch (_: Exception) {}
    }

    override suspend fun changeAccount(authentication: Authentication) {
        try {
            if(webDav == null) {
                val auth = authenticationDAO.getSelectedItem()!!
                webDav = WebDav(auth.url, auth.userName, auth.password)
                path = webDav!!.getSimplePath()
            }
            this.loadShares()
            webDav!!.checkUser()
        } catch (_: Exception) {}
    }

    override fun setNull() {
        webDav = null
    }

    override suspend fun getList(connected: Boolean): List<Item> {
        path = webDav!!.getSimplePath()

        return if(connected) {
            var items = webDav!!.getList()
            if(shares != null) {
                shares?.firstOrNull()?.forEach { share ->
                    items = items.map { item ->
                        if(share.path.endsWith("/${item.name}")) {
                            val newItem = item.copy()
                            newItem.sharedWithMe = this.toDavShare(share)
                            newItem.canRead = item.canRead
                            newItem.canCreate = item.canCreate
                            newItem.canUpdate = item.canUpdate
                            newItem.canMove = item.canMove
                            newItem.canDelete = item.canDelete
                            newItem.canShare = item.canShare
                            newItem.size = item.size

                            newItem
                        } else {
                            item
                        }
                    }
                }
            }
            if(sharesByMe != null) {
                sharesByMe?.firstOrNull()?.forEach { share ->
                    items = items.map { item ->
                        if(share.path.endsWith("/${item.name}")) {
                            val newItem = item.copy()
                            newItem.sharedFromMe = this.toDavShare(share)
                            newItem.canRead = item.canRead
                            newItem.canCreate = item.canCreate
                            newItem.canUpdate = item.canUpdate
                            newItem.canMove = item.canMove
                            newItem.canDelete = item.canDelete
                            newItem.canShare = item.canShare
                            newItem.size = item.size

                            newItem
                        } else {
                            item
                        }
                    }
                }
            }
            items
        } else {
            val content = fileSystemRepository.listFiles(path)
            val files = content.map { p ->
                val mimeType = fileSystemRepository.getMimeType(p)
                val f = File(p)

                val i = Item(f.name, !f.isFile, mimeType, f.path)
                i.size = f.length()
                i
            }.toMutableList()
            if(path.isNotEmpty() && path != "/") {
                files.add(0, Item("..", true, "", path))
            }
            files
        }
    }

    override fun openFolder(item: Item, connected: Boolean, onFinish: () -> Unit) {
        if(!connected) {
            path = item.path
        }
        webDav?.openFolder(item, onFinish)!!
    }

    override fun openFolder(path: String) {
        webDav?.openFolder(path)
    }

    override fun copyOrMove(item: Item, copy: Boolean) {
        webDav?.moveOrCopy(item, copy)
    }

    override fun createOrUpdateFolder(item: Item?, name: String) {
        this.webDav?.createOrUpdateFolder(item, name)
    }

    override fun createFile(name: String, stream: InputStream, oldName: String?) {
        if(oldName == null) {
            this.webDav?.uploadFile(name, stream)
        } else {
            if(oldName == name) {
                this.webDav?.uploadFile(name, stream)
            } else {
                this.webDav?.updateFile(name, oldName, stream)
            }
        }
    }

    override fun delete(item: Item) {
        this.webDav?.delete(item)
    }

    override fun openResource(item: Item, path: String, isConnected: Boolean, onFinish: (String) -> Unit) {
        webDav?.openResource(item, path, isConnected, onFinish)!!
    }

    override fun back(onFinish: () -> Unit, connected: Boolean) {
        if(connected) {
            webDav?.back(onFinish)!!
        } else {
            val absPath = fileSystemRepository.getAbsolutePath(path, false)
            val parent = File(absPath).parent ?: ""
            path = "/" + parent.replace(fileSystemRepository.parentPath(), "")
            openFolder(Item(path, true, "", path), false, onFinish)
        }
    }

    override fun hasAuthentications(): Boolean {
        return authenticationDAO.selected()!=0L
    }

    override fun toDavShare(share: Share): DavShare {
        val sh = DavShare(
            id = share.id,
            share_type = share.shareType,
            share_with = share.shareWith,
            uid_owner = share.uidOwner,
            displayname_owner = share.displaynameOwner,
            permissions = share.permissions,
            can_edit = share.canEdit,
            can_delete = share.canDelete,
            path = share.path,
            item_type = share.itemType,
            file_target = share.fileTarget,
            note = share.note,
            password = share.password,
            expiration = share.expiration,
            url = share.url ?: ""
        )
        return sh
    }

    override suspend fun getShares(): Flow<List<Share>> {
        return shareRequest.getShares(false)
    }

    @Throws(Exception::class)
    override suspend fun insertShare(share: InsertShare): Flow<Share?> {
        val result = shareRequest.addShare(share)
        this.loadShares()
        return result
    }

    override suspend fun deleteShare(id: Long): Flow<String> {
        val result = shareRequest.deleteShare(id)
        this.loadShares()
        return result
    }

    override suspend fun updateShare(id: Int, share: UpdateShare): Flow<Share?> {
        val result = shareRequest.updateShare(id, share)
        this.loadShares()
        return result
    }

    override suspend fun getGroups(): Flow<List<RItem>> {
        return autoRequest.getGroups()
            .map {
                it.map { i ->
                    i.types = Types.Group
                    i
                }
            }
    }

    override suspend fun getUsers(): Flow<List<RItem>> {
        return autoRequest.getUsers()
            .map {
                it.map { i ->
                    i.types = Types.User
                    i
                }
            }
    }

    private fun loadShares() {
        shares = this.shareRequest.getShares(true)
        sharesByMe = this.shareRequest.getShares(false)
    }
}