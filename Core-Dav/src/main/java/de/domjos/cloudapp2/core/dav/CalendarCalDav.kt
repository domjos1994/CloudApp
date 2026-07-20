package de.domjos.cloudapp2.core.dav

import android.util.Log
import android.webkit.MimeTypeMap
import com.thegrizzlylabs.sardineandroid.impl.OkHttpSardine
import de.domjos.cloudapp2.core.dav.model.cal.CalendarEventModel
import de.domjos.cloudapp2.core.dav.model.Group
import de.domjos.cloudapp2.core.dav.utils.Helper
import net.fortuna.ical4j.data.CalendarBuilder
import net.fortuna.ical4j.model.Calendar
import net.fortuna.ical4j.model.Parameter
import net.fortuna.ical4j.model.ParameterBuilder
import net.fortuna.ical4j.model.component.CalendarComponent
import net.fortuna.ical4j.model.component.VEvent
import net.fortuna.ical4j.model.parameter.FmtType
import net.fortuna.ical4j.model.property.Attach
import net.fortuna.ical4j.model.property.Categories
import net.fortuna.ical4j.model.property.Color
import net.fortuna.ical4j.model.property.Description
import net.fortuna.ical4j.model.property.DtEnd
import net.fortuna.ical4j.model.property.DtStamp
import net.fortuna.ical4j.model.property.DtStart
import net.fortuna.ical4j.model.property.LastModified
import net.fortuna.ical4j.model.property.Location
import net.fortuna.ical4j.model.property.RRule
import net.fortuna.ical4j.model.property.Status
import net.fortuna.ical4j.model.property.Summary
import net.fortuna.ical4j.model.property.Uid
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.ByteArrayInputStream
import java.io.File
import java.io.StringWriter
import java.net.URI
import java.util.UUID
import javax.xml.parsers.DocumentBuilderFactory
import javax.xml.transform.OutputKeys
import javax.xml.transform.TransformerFactory
import javax.xml.transform.dom.DOMSource
import javax.xml.transform.stream.StreamResult
import kotlin.jvm.Throws


class CalendarCalDav(private val url: String, private val userName: String, private val password: String): CalDav(url, userName, password, V_EVENT) {
    private var sardine: OkHttpSardine? = null
    private var basePath = ""
    private var eventName = ""

    private var attachPath = "/Calendar"

    init {
        this.sardine = OkHttpSardine(super.buildClient())
        this.sardine?.setCredentials(userName, password)
        basePath = "${url}/remote.php/dav/calendars/${userName}"
    }

    @Suppress("unused")
    fun setAttachmentPath(path: String) {
        this.attachPath = path
    }

    fun insertCalendar(group: Group): String {
        val url = "${this.basePath}/${group.name}"
        val okHttp = super.buildClient()
        val request = super.buildRequest(url, "MKCALENDAR", null, false)
        val response = okHttp.newCall(request).execute()
        if(response.code >= 400) {
            throw Exception(response.message)
        }
        group.path = url
        updateCalendar(group)
        return url
    }

    fun updateCalendar(group: Group) {
        val factory = DocumentBuilderFactory.newInstance()
        val builder = factory.newDocumentBuilder()
        val document = builder.newDocument()


        val propertyUpdateElement = document.createElementNS("DAV:", "propertyupdate")
        propertyUpdateElement.prefix = "d"
        document.appendChild(propertyUpdateElement)

        val setElement = document.createElement("d:set")
        propertyUpdateElement.appendChild(setElement)

        val propElement = document.createElement("d:prop")
        setElement.appendChild(propElement)

        val displayNameElement = document.createElement("d:displayname")
        displayNameElement.textContent = group.label
        propElement.appendChild(displayNameElement)

        val tf = TransformerFactory.newInstance()
        val transformer = tf.newTransformer()
        transformer.setOutputProperty(OutputKeys.ENCODING, "UTF-8")
        val writer = StringWriter()
        transformer.transform(DOMSource(document), StreamResult(writer))
        val output = writer.buffer.toString()

        val okHttp = super.buildClient()
        val request = super.buildRequest(group.path, "PROPPATCH", output.toRequestBody(), false)
        val response = okHttp.newCall(request).execute()
        if(response.code >= 400) {
            throw Exception(response.message)
        }
    }

    fun deleteCalendar(group: Group) {
        this.sardine!!.delete(group.path)
    }

    fun loadCalendarEvents(group: Group): List<CalendarEventModel> {
        val items = mutableListOf<CalendarEventModel>()
        if(this.sardine != null) {
            val lst = this.sardine?.list(group.path) ?: listOf()

            val name = group.name
            var item = 0
            lst.drop(1).forEach { element ->
                try {
                    val inputStream =
                        this.sardine?.get(
                            "${group.path}/${element.name}", Helper.buildHeaders(this.userName, this.password)
                        )
                    val modified = this.sardine?.list("${group.path}/${element.name}", 0)?.firstOrNull()?.modified?.time ?: -1

                    val builder = CalendarBuilder()
                    val calendar = builder.build(inputStream)
                    items.addAll(this.iCalToModel(calendar, name, "${group.path}/${element.name}", modified))
                } catch (ex: Throwable) {
                    Log.e("Error", ex.message, ex)
                } finally {
                    item += 1
                }
            }
        }
        return items
    }

    fun reloadCalendarEvents(): Map<String, List<CalendarEventModel>> {
        val mp = mutableMapOf<String, List<CalendarEventModel>>()
        val calendars = this.getGroups()
        calendars.forEach { calendar ->
            mp[calendar.name] = this.loadCalendarEvents(calendar)
        }
        return mp
    }

    fun updateCalendarEvent(group: Group, calendarEvent: CalendarEventModel): CalendarEventModel? {
        if(this.sardine != null && group.writeContent) {
            val calendar = this.modelToICal(calendarEvent)
            if(calendar != null) {
                this.sardine?.put(calendarEvent.path, Helper.getData(calendar))
            }
            return this.getCalendarEventByPath(calendarEvent.path, calendarEvent.calendar, calendarEvent.uid)
        }
        return null
    }

    fun newCalendarEvent(group: Group, calendarEvent: CalendarEventModel): CalendarEventModel? {
        try {
            if(this.sardine != null && group.writeContent) {
                val uid = UUID.randomUUID().toString()
                calendarEvent.uid = uid
                calendarEvent.path = "${group.path}/$uid.ics"
                val calendar = this.modelToICal(calendarEvent)
                if(calendar != null) {
                    this.sardine?.put(calendarEvent.path, Helper.getData(calendar))
                }
                return this.getCalendarEventByPath(calendarEvent.path, calendarEvent.calendar, calendarEvent.uid)
            }
        } catch (ex: Exception) {
            print(ex)
        }
        return null
    }

    fun deleteCalendarEvent(group: Group, calendarEvent: CalendarEventModel) {
        try {
            if(this.sardine != null && group.writeContent) {
                this.sardine?.delete(calendarEvent.path)
            }
        } catch (_: Exception) {
            if(this.sardine != null && group.writeContent) {
                this.sardine?.delete("${url}/${calendarEvent.path}")
            }
        }
    }

    fun fileToModels(data: ByteArray, cm: Group): List<CalendarEventModel> {
        val baStream = ByteArrayInputStream(data)
        var calendar: Calendar?
        baStream.use { stream ->
            val builder = CalendarBuilder()
            calendar = builder.build(stream)
        }
        if(calendar != null) {
            return iCalToModel(calendar, cm.name, "", -1)
        }
        return listOf()
    }

    @Throws(Exception::class)
    fun checkCalendarEvent(calendarEvent: CalendarEventModel): Boolean {
        if(calendarEvent.path.isEmpty()) {
            return false
        }

        val serverEvent = this.getCalendarEventByPath(
            path = calendarEvent.path,
            uid = calendarEvent.uid,
            name = calendarEvent.calendar
        )
        return if(serverEvent == null) {
            false
        } else {
            serverEvent == calendarEvent
        }
    }

    private fun getCalendarEventByPath(path: String, name: String, uid: String): CalendarEventModel? {
        try {
            val serverData = this.sardine?.get(path, Helper.buildHeaders(this.userName, this.password)) ?: return null
            val modified = this.sardine?.list(path, 0)?.firstOrNull()?.modified?.time ?: -1

            val builder = CalendarBuilder()
            val calendar = builder.build(serverData)
            val todos = this.iCalToModel(calendar, name, path, modified)
            return todos.find { it.uid == uid }
        } catch (_: Exception) {return null}
    }

    private fun iCalToModel(calendar: Calendar, name: String, path: String, modified: Long) : List<CalendarEventModel> {
        val items = mutableListOf<CalendarEventModel>()
        try {
            val components = calendar.components
            components.forEach { component ->
                try {
                    if(component is VEvent) {

                        // read data
                        val uid = Helper.readPropertyToString<Uid>(component)
                        eventName = Helper.readPropertyToString<Summary>(component)
                        val description = Helper.readPropertyToString<Description>(component)
                        val location = Helper.readPropertyToString<Location>(component)
                        val categories = Helper.readPropertyToString<Categories>(component)
                        val confirmation = Helper.readPropertyToString<Status>(component)
                        val color = Helper.readPropertyToString<Color>(component)
                        val lastModified = buildLastModified(component, modified)
                        val from = Helper.readPropertyToDate<DtStart>(component)!!
                        val to = Helper.readPropertyToDate<DtEnd>(component)!!
                        val recurrence = buildRecurrence(component)

                        val event = CalendarEventModel(
                            uid = uid,
                            from = from,
                            to = to,
                            name = eventName,
                            location = location,
                            description = description,
                            confirmation = confirmation,
                            categories = categories,
                            color = color,
                            lastUpdated = lastModified,
                            path = path,
                            recurrence = recurrence,
                            calendar = name
                        )
                        buildAttachmentData(component, event)

                        items.add(event)
                    }
                } catch (ex:Exception) {
                    Log.e("Error", ex.message, ex)
                }
            }
        } catch (ex: Exception) {
            Log.e("Error", ex.message, ex)
        }
        return items
    }

    private fun buildAttachmentData(component: CalendarComponent, event: CalendarEventModel) {
        try {
            val attachment = component.getProperty<Attach>(Attach::class.simpleName?.uppercase())
            if(attachment != null) {
                event.attachmentPath = attachment.getParameter<Parameter>("FILENAME").value
                event.attachmentData = try {
                    val data = this.pathToFile(event.attachmentPath!!)
                    data ?: this.pathToFile("${attachPath}${event.attachmentPath}")
                } catch (_: Exception) {null}
            }
        } catch (_: Exception) {
            event.attachmentPath = ""
            event.attachmentPathLocal = ""
            event.attachmentData = null
        }
    }

    private fun buildLastModified(component: CalendarComponent, modified: Long): Long {
        var lastModified: Long = -1
        try {
            lastModified = component.getProperty<LastModified>("LAST-MODIFIED").date?.time ?: modified
        } catch (_: Exception) {}
        try {
            if(lastModified == -1L) {
                lastModified = component.getProperty<DtStamp>("DTSTAMP").date?.time ?: modified
            }
        } catch (_: Exception) {}
        return lastModified
    }

    private fun buildRecurrence(component: CalendarComponent): String {
        try {
            val itemList = mutableListOf<Int>()
            val frequency = component.getProperty<RRule>(RRule::class.simpleName?.uppercase())
            if(frequency != null) {

                val type = frequency.recur.frequency.name.lowercase()
                var freq: Frequency = Frequency.None
                when(type) {
                    "yearly" -> {
                        freq = Frequency.Yearly
                        frequency.recur.monthList.forEach {m -> itemList.add(m.monthOfYear)}
                    }
                    "monthly" -> {
                        freq = Frequency.Monthly
                        frequency.recur.dayList.forEach {d -> itemList.add(d.day.ordinal)}
                    }
                    "weekly" -> {
                        freq = Frequency.Weekly
                        frequency.recur.weekNoList.forEach {w -> itemList.add(w)}
                    }
                    "daily" -> {freq = Frequency.Daily}
                    else -> Frequency.None
                }
                val interval = frequency.recur.interval
                val repeats = frequency.recur.count
                val untilDate = frequency.recur.until?.time ?: 0L

                return "${freq.name}(${itemList.joinToString(",")}), $interval, $repeats, $untilDate"
            }
        } catch (ex: Exception) {
            Log.e("Error", ex.message, ex)
        }
        return ""
    }

    private fun pathToFile(path: String): ByteArray? {
        try {
            val url = "${url}/remote.php/dav/files/${userName}${path}"
            if(this.sardine != null) {
                if(this.sardine!!.exists(url)) {
                    val stream = this.sardine!!.get(url, Helper.buildHeaders(this.userName, this.password))
                    val data = stream.readBytes()
                    stream.close()
                    return data
                }
            }
        } catch (ex: Exception) {
            Log.e("Error", ex.message, ex)
        }
        return null
    }

    private fun buildPath(path: String) {
        try {
            var url = "${url}/remote.php/dav/files/${userName}"
            val dirs = path.substring(1).split("/")

            dirs.dropLast(1).forEach { dir ->
                try {
                    if(this.sardine != null) {
                        url = "$url/$dir"
                        this.sardine?.createDirectory(url)
                    }
                } catch (_: Exception) {}
            }
        } catch (ex: Exception) {
            Log.e("Error", ex.message, ex)
        }
    }

    /**
     * Upload file to Webdav
     * @param data Content of File
     * @param path absolute Server path from root
     * @return The Absolute Path, if Result is Ok
     */
    private fun fileToPath(data: ByteArray?, path: String): String {
        try {
            this.buildPath(path)
            val url = "${url}/remote.php/dav/files/${userName}${path}"
            if(this.sardine != null) {
                this.sardine!!.put(url, data)
            }
            return path
        } catch (ex: Exception) {
            Log.e("Error", ex.message, ex)
            return ""
        }
    }

    private fun modelToICal(event: CalendarEventModel): Calendar? {
        try {
            val vEvent =
                VEvent(
                    event.from.toICal(),
                    event.to.toICal(),
                    event.name
                )


            vEvent.properties.add(Description(event.description))
            vEvent.properties.add(Location(event.location))
            vEvent.properties.add(Status(event.confirmation))
            vEvent.properties.add(Uid(event.uid))
            this.addAttachmentData(vEvent, event)

            val cal = Calendar()
            cal.components.add(vEvent)
            return cal
        } catch (ex: Exception) {
            Log.e("Error", ex.message, ex)
        }
        return null
    }



    /**
     * Uploads an Attachment
     * if attachmentPathLocal exists, upload file
     * if data-bytearray exists us local-path to upload file
     * if server path is not empty, use ist as path
     * @param vEvent the event to upload
     * @param event the database-model
     */
    private fun addAttachmentData(vEvent: VEvent, event: CalendarEventModel) {

        // upload file
        event.attachmentPath = try {
            if(event.attachmentPathLocal != null) {
                val file = File(event.attachmentPathLocal!!)

                // use path or server-path if not empty
                val path = if((event.attachmentPath ?: "").isEmpty()) {
                    "${attachPath}/${file.name}"
                } else {
                    if(event.attachmentPath != null) {
                        if(event.attachmentPath?.startsWith("/") != true) {
                            "/${event.attachmentPath}"
                        } else {
                            event.attachmentPath ?: ""
                        }
                    } else {
                        "${attachPath}/${file.name}"
                    }
                }

                // get data from file if exists
                if(file.exists()) {
                    val data = file.readBytes()
                    this.fileToPath(data, path)
                } else {
                    if(event.attachmentData != null) {
                        this.fileToPath(event.attachmentData, path)
                    } else {
                        ""
                    }
                }
            } else {
                ""
            }
        } catch (ex: Exception) {
            Log.e("Error", ex.message, ex)
            ""
        }

        // get the file-id of the uploaded file
        val fileId = try {
            if(event.attachmentPath!!.isNotEmpty()) {
                val id = super.getFileId(event.attachmentPath.toString(), url, userName)
                if(id != -1) {
                    id
                } else {
                    super.getFileId("${attachPath}/${event.attachmentPath}", url, userName)
                }
            } else {
                -1
            }
        } catch (ex: Exception) {
            Log.e("Error", ex.message, ex)
            try {
                super.getFileId("${attachPath}/${event.attachmentPath}", url, userName)
            } catch (e: Exception) {
                Log.e("Error", e.message, e)
                0
            }
        }

        // create attachment
        var attach: Attach? = null
        if(fileId != -1) {
            attach = Attach(URI("index.php/f/${fileId}"))
        }

        if(attach != null) {
            attach.parameters?.add(FmtType(this.getMimeType(event.attachmentPath)))
            attach.parameters?.add(ParameterBuilder().name("FIlENAME").value(event.attachmentPath).build())
            attach.parameters?.add(ParameterBuilder().name("X-NC-HAS-PREVIEW").value("true").build())
            attach.parameters?.add(ParameterBuilder().name("X-NC-FILE-ID").value("$fileId").build())
            vEvent.properties.add(attach)
        }
    }

    private fun getMimeType(url: String?): String? {
        var type: String? = null
        val extension: String? = MimeTypeMap.getFileExtensionFromUrl(url)
        if (extension != null) {
            type = MimeTypeMap.getSingleton().getMimeTypeFromExtension(extension)
        }
        return type
    }
}

private enum class Frequency {
    Yearly,
    Monthly,
    Weekly,
    Daily,
    None
}