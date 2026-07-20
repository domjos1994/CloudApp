package de.domjos.cloudapp2.core.data.repository

import de.domjos.cloudapp2.core.db.dao.AuthenticationDAO
import de.domjos.cloudapp2.core.db.dao.BookmarkDAO
import de.domjos.cloudapp2.core.db.dao.CalendarEventDAO
import de.domjos.cloudapp2.core.db.dao.ContactDAO
import de.domjos.cloudapp2.core.db.dao.GroupDAO
import de.domjos.cloudapp2.core.db.dao.LogDAO
import de.domjos.cloudapp2.core.db.dao.NoteDAO
import de.domjos.cloudapp2.core.db.dao.NotificationDao
import de.domjos.cloudapp2.core.db.dao.ToDoItemDAO
import de.domjos.cloudapp2.core.db.model.Authentication
import de.domjos.cloudapp2.core.rest.model.capabilities.Data
import de.domjos.cloudapp2.core.rest.model.user.User
import de.domjos.cloudapp2.core.rest.requests.AppRequest
import de.domjos.cloudapp2.core.rest.requests.UserRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.net.URL
import javax.inject.Inject

interface AuthenticationRepository {
    val authentications: Flow<List<Authentication>>

    suspend fun check(authentication: Authentication)
    suspend fun insert(authentication: Authentication, msg: String): String
    suspend fun update(authentication: Authentication, msg: String): String
    suspend fun delete(authentication: Authentication)

    suspend fun getLoggedInUser(): Authentication?
    suspend fun updateTheme(authentication: Authentication, force: Boolean): Authentication
    suspend fun checkConnection(authentication: Authentication): User?
    suspend fun getCapabilities(authentication: Authentication?): Data?
    fun hasAuthentications(): Boolean

    suspend fun hasApp(app: APP, connected: Boolean): Boolean
}

class DefaultAuthenticationRepository @Inject constructor(
    private val authenticationDAO: AuthenticationDAO,
    private val bookmarkDAO: BookmarkDAO,
    private val calendarEventDAO: CalendarEventDAO,
    private val contactDAO: ContactDAO,
    private val groupDAO: GroupDAO,
    private val logDAO: LogDAO,
    private val noteDAO: NoteDAO,
    private val notificationDao: NotificationDao,
    private val toDoItemDAO: ToDoItemDAO
) : AuthenticationRepository {

    override var authentications: Flow<List<Authentication>> =
        authenticationDAO.getAll()

    private var request = AppRequest(authenticationDAO.getSelectedItem())

    override suspend fun check(authentication: Authentication) {
        authenticationDAO.unCheck()
        authentication.selected = true
        authenticationDAO.updateAuthentication(authentication)
        authentications = authenticationDAO.getAll()
        this.request = AppRequest(authenticationDAO.getSelectedItem())
    }

    override fun hasAuthentications(): Boolean {
        return authenticationDAO.selected() != 0L
    }

    override suspend fun hasApp(app: APP, connected: Boolean): Boolean {
        var state = true
        try {
            if(connected) {
                val apps = this.request.getApps().first()
                state = apps.contains(app.key)
            }
        } catch (_: Exception) {}
        return state
    }

    override suspend fun insert(authentication: Authentication, msg: String): String {
        val auth = this.authenticationDAO.getItemByTitle(authentication.title)
        val id: Long
        if(auth == null) {
            id = this.authenticationDAO.insertAuthentication(authentication)
        } else {
            return msg
        }
        this.request = AppRequest(authenticationDAO.getSelectedItem())
        return "$id"
    }

    override suspend fun update(authentication: Authentication, msg: String): String {
        val auth = this.authenticationDAO.getItemByTitle(authentication.title)

        return if(auth == null) {
            this.authenticationDAO.updateAuthentication(authentication)
            ""
        } else {
            if(auth.id != authentication.id) {
                msg
            } else {
                this.authenticationDAO.updateAuthentication(authentication)
                ""
            }
        }
    }

    override suspend fun getLoggedInUser(): Authentication? {
        return this.authenticationDAO.getSelectedItem()
    }

    override suspend fun checkConnection(authentication: Authentication): User? {
        val ur = UserRequest(authentication)
        return ur.checkConnection()
    }

    override suspend fun updateTheme(authentication: Authentication, force: Boolean): Authentication {
        if(force || authentication.colorForeground?.isEmpty() == true) {
            val capabilities = getCapabilities(authentication)
            authentication.colorBackground = capabilities?.capabilities?.theming?.color ?: ""
            authentication.colorForeground = capabilities?.capabilities?.theming?.`color-text` ?: ""
            authentication.serverVersion = capabilities?.version?.string ?: ""
            authentication.spreed = if(capabilities?.capabilities?.spreed != null) "true" else "false"
            authentication.notes = if(capabilities?.capabilities?.notes != null) "true" else "false"
            authentication.thUrl = capabilities?.capabilities?.theming?.url ?: ""
            val icon = capabilities?.capabilities?.theming?.logo ?: ""
            if(icon.isNotEmpty()) {
                val stream = withContext(Dispatchers.IO) {
                    URL(icon).openStream()
                }
                authentication.thumbNail = stream.readBytes()
                withContext(Dispatchers.IO) {
                    stream.close()
                }
            }
        }
        return authentication
    }

    override suspend fun delete(authentication: Authentication) {
        val id = authentication.id

        // delete bookmarks
        this.bookmarkDAO.getBookmarks(id).forEach { this.bookmarkDAO.deleteBookmark(it) }
        this.bookmarkDAO.getFolders(id).forEach { this.bookmarkDAO.deleteFolder(it) }

        // delete calendar
        this.calendarEventDAO.getAll(id).forEach { this.calendarEventDAO.deleteCalendarEvent(it) }

        // delete contacts
        this.contactDAO.getAll(id).forEach { this.contactDAO.deleteContact(it) }

        // delete logs
        this.logDAO.getReallyAll().forEach { log ->  logDAO.delete(log) }

        // delete notes
        this.noteDAO.getAll(id).forEach { this.noteDAO.deleteNote(it) }

        // delete notifications
        this.notificationDao.deleteNotifications(id)

        // delete todoItems
        this.toDoItemDAO.getAll(id).forEach { this.toDoItemDAO.deleteToDoItem(it) }

        // delete groups
        this.groupDAO.getGroups(id, Type.Calendar.toString()).forEach { this.groupDAO.delete(it) }
        this.groupDAO.getGroups(id, Type.ToDo.toString()).forEach { this.groupDAO.delete(it) }
        this.groupDAO.getGroups(id, Type.Contact.toString()).forEach { this.groupDAO.delete(it) }
        this.authenticationDAO.deleteAuthentication(authentication.id)
    }

    override suspend fun getCapabilities(authentication: Authentication?): Data? {
        val tmp: Authentication? = authentication ?: this.authenticationDAO.getSelectedItem()
        var data: Data? = null
        if(tmp != null) {
            val ur = UserRequest(tmp)
            val cap = ur.getCapabilities()
            cap?.capabilities?.theming?.url = tmp.title
            data = cap
        }
        return data
    }
}

enum class APP(val key: String) {
    NOTIFICATION("notifications"),
    NOTES("notes"),
    CALENDAR("calendar"),
    CONTACTS("contacts"),
    TODOS("tasks"),
    BOOKMARKS("bookmarks"),
    CHATS("spreed")
}