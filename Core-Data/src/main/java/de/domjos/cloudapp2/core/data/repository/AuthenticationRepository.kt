package de.domjos.cloudapp2.core.data.repository

import android.os.Build
import de.domjos.cloudapp2.core.data.BuildConfig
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
import de.domjos.cloudapp2.core.rest.requests.administration.AppRequest
import de.domjos.cloudapp2.core.rest.requests.administration.UserRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.withContext
import java.net.URL
import javax.inject.Inject

interface AuthenticationRepository {
    val authentications: Flow<List<Authentication>>

    suspend fun check(authentication: Authentication)
    suspend fun insert(authentication: Authentication, msg: String): String
    suspend fun update(authentication: Authentication, msg: String): String
    suspend fun delete(authentication: Authentication)
    fun isEmulator(): Boolean
    suspend fun getLoggedInUser(): Authentication?
    suspend fun updateServer(authentication: Authentication, force: Boolean): Authentication
    suspend fun checkConnection(authentication: Authentication): User?
    suspend fun getCapabilities(authentication: Authentication?): Data?
    fun hasAuthentications(): Boolean

    suspend fun createDebugAccountsIfInEmulatorAndNotExists(onSelectedChange: (Authentication) -> Unit)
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

    override suspend fun check(authentication: Authentication) {
        authenticationDAO.unCheck()
        authentication.selected = true
        authenticationDAO.updateAuthentication(authentication)
        authentications = authenticationDAO.getAll()
    }

    override fun hasAuthentications(): Boolean {
        return authenticationDAO.selected() != 0L
    }

    override fun isEmulator(): Boolean {
        return (Build.FINGERPRINT.startsWith("generic")
                || Build.FINGERPRINT.startsWith("unknown")
                || Build.MODEL.contains("google_sdk")
                || Build.MODEL.contains("Emulator")
                || Build.MODEL.contains("Android SDK built for x86")
                || Build.BOARD == "QC_Reference_Phone" // Emulator-spezifisch
                || Build.MANUFACTURER.contains("Genymotion")
                || Build.HOST.startsWith("Build") // Häufig bei Google-Emulatoren
                || (Build.BRAND.startsWith("generic") && Build.DEVICE.startsWith("generic"))
                || "google_sdk" == Build.PRODUCT
                || Build.HARDWARE.contains("goldfish")
                || Build.HARDWARE.contains("ranchu")
                || Build.PRODUCT.contains("sdk")
                || Build.PRODUCT.contains("google_sdk")
                || Build.PRODUCT.contains("sdk_gphone")
                || Build.PRODUCT.contains("emulator")
                || Build.PRODUCT.contains("simulator"))
    }

    override suspend fun createDebugAccountsIfInEmulatorAndNotExists(onSelectedChange: (Authentication) -> Unit) {
        if(this.isEmulator()) {
            for(i in 32..35) {
                val url = BuildConfig.url.replace(BuildConfig.version, "n$i")

                val selectedCloud = BuildConfig.version.replace("n", "").toInt()

                val exists = this.authenticationDAO.getAllWithoutFlow()
                    .count { it.url == url } != 0
                if(!exists) {
                    try {
                        var tmp = Authentication(
                            id = 0,
                            title = "n$i ${BuildConfig.username}",
                            url = url,
                            userName = BuildConfig.username,
                            password = BuildConfig.password,
                            description = "",
                            thumbNail = null,
                            selected = i==selectedCloud
                        )
                        tmp.id = this.authenticationDAO.insertAuthentication(tmp)

                        if(i == selectedCloud) {
                            tmp = this.updateServer(tmp, true)
                            this.authenticationDAO.updateAuthentication(tmp)
                            onSelectedChange(tmp)
                        }

                        this.authenticationDAO.insertAuthentication(tmp.copy(
                            title = "n$i ${BuildConfig.username2}",
                            userName = BuildConfig.username2,
                            password = BuildConfig.password2,
                            selected = false
                        ))
                    } catch (_: Exception) {}
                }
            }
        }
    }

    override suspend fun insert(authentication: Authentication, msg: String): String {
        val auth = this.authenticationDAO.getItemByTitle(authentication.title)
        val id: Long
        if(auth == null) {
            id = this.authenticationDAO.insertAuthentication(authentication)
        } else {
            return msg
        }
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
        return ur.checkConnection(timeOut = 15)
    }

    override suspend fun updateServer(authentication: Authentication, force: Boolean): Authentication {
        if(force || authentication.colorForeground?.isEmpty() == true) {
            val capabilities = getCapabilities(authentication)
            authentication.colorBackground = capabilities?.capabilities?.theming?.color ?: ""
            authentication.colorForeground = capabilities?.capabilities?.theming?.`color-text` ?: ""
            authentication.serverVersion = capabilities?.version?.string ?: ""
            authentication.thUrl = capabilities?.capabilities?.theming?.url ?: ""

            try {
                val request = AppRequest(authentication)
                val apps = request.getApps().firstOrNull() ?: listOf()
                authentication.apps = apps.joinToString(";")
            } catch (_: Exception) {
                try {
                    val apps = mutableListOf<String>()
                    if(capabilities?.capabilities?.notifications != null) {
                        apps.add("notifications")
                    }
                    apps.add("data")
                    if(capabilities?.capabilities?.notes != null) {
                        apps.add("notes")
                    }
                    if(capabilities?.capabilities?.calendar != null) {
                        apps.add("calendar")
                    }
                    apps.add("contacts")
                    apps.add("tasks")
                    if(capabilities?.capabilities?.bookmarks != null) {
                        apps.add("bookmarks")
                    }
                    if(capabilities?.capabilities?.spreed != null) {
                        apps.add("spreed")
                    }
                    authentication.apps = apps.joinToString(";")
                } catch (_: Exception) {
                    authentication.apps = listOf(
                        "notifications", "data", "notes", "calendar", "contacts",
                        "tasks", "bookmarks", "spreed"
                    ).joinToString(";")
                }
            }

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
        this.bookmarkDAO.getFolders(id).forEach {
            this.bookmarkDAO.deleteBookmarkAndFolderByFolder(it.id)
            this.bookmarkDAO.deleteFolder(it)
        }

        // delete calendar
        this.calendarEventDAO.getAll(id).forEach { this.calendarEventDAO.deleteCalendarEvent(it) }

        // delete contacts
        this.contactDAO.getAll(id).forEach { c ->
            this.contactDAO.deleteAddresses(c.id.toInt())
            this.contactDAO.deleteEmails(c.id.toInt())
            this.contactDAO.deletePhones(c.id.toInt())

            this.contactDAO.deleteContact(c)
        }

        // delete logs
        this.logDAO.getReallyAll().forEach { log ->  logDAO.delete(log) }

        // delete notes
        this.noteDAO.getAll(id).forEach { this.noteDAO.deleteNote(it) }

        // delete notifications
        this.notificationDao.getAll(id).forEach { n ->
            val actions = this.notificationDao.getActions(n.id)
            actions.forEach { a ->
                this.notificationDao.deleteActions(a)
            }
        }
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