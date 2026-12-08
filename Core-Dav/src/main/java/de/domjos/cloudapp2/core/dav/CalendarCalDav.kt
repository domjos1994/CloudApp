package de.domjos.cloudapp2.core.dav

import android.util.Log
import android.webkit.MimeTypeMap
import com.thegrizzlylabs.sardineandroid.impl.OkHttpSardine
import de.domjos.cloudapp2.core.dav.model.cal.CalendarEventModel
import de.domjos.cloudapp2.core.dav.model.Group
import de.domjos.cloudapp2.core.dav.model.cal.Alarm
import de.domjos.cloudapp2.core.dav.model.cal.AlarmType
import de.domjos.cloudapp2.core.dav.model.cal.Recurrence
import de.domjos.cloudapp2.core.dav.model.cal.RecurrenceType
import de.domjos.cloudapp2.core.dav.utils.Helper
import kotlinx.serialization.json.Json
import net.fortuna.ical4j.data.CalendarBuilder
import net.fortuna.ical4j.model.Calendar
import net.fortuna.ical4j.model.Date
import net.fortuna.ical4j.model.DateList
import net.fortuna.ical4j.model.DateTime
import net.fortuna.ical4j.model.Month
import net.fortuna.ical4j.model.MonthList
import net.fortuna.ical4j.model.NumberList
import net.fortuna.ical4j.model.Parameter
import net.fortuna.ical4j.model.ParameterBuilder
import net.fortuna.ical4j.model.Recur
import net.fortuna.ical4j.model.WeekDay
import net.fortuna.ical4j.model.WeekDayList
import net.fortuna.ical4j.model.component.CalendarComponent
import net.fortuna.ical4j.model.component.VAlarm
import net.fortuna.ical4j.model.component.VEvent
import net.fortuna.ical4j.model.parameter.FmtType
import net.fortuna.ical4j.model.parameter.Value
import net.fortuna.ical4j.model.property.Action
import net.fortuna.ical4j.model.property.Attach
import net.fortuna.ical4j.model.property.Categories
import net.fortuna.ical4j.model.property.Color
import net.fortuna.ical4j.model.property.Description
import net.fortuna.ical4j.model.property.DtEnd
import net.fortuna.ical4j.model.property.DtStamp
import net.fortuna.ical4j.model.property.DtStart
import java.time.Duration
import net.fortuna.ical4j.model.property.ExDate
import net.fortuna.ical4j.model.property.LastModified
import net.fortuna.ical4j.model.property.Location
import net.fortuna.ical4j.model.property.RRule
import net.fortuna.ical4j.model.property.RecurrenceId
import net.fortuna.ical4j.model.property.Sequence
import net.fortuna.ical4j.model.property.Status
import net.fortuna.ical4j.model.property.Summary
import net.fortuna.ical4j.model.property.Trigger
import net.fortuna.ical4j.model.property.Uid
import java.io.ByteArrayInputStream
import java.io.File
import java.net.URI
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.UUID
import kotlin.jvm.Throws


class CalendarCalDav(private val url: String, private val userName: String, private val password: String): CalDav(url, userName, password, V_EVENT) {
    private var sardine: OkHttpSardine? = null
    private var basePath = ""
    private var eventName = ""
    private val calDavModels = mutableMapOf<String, List<CalendarEventModel>>()

    private var attachPath = "/Calendar"
    private var json = Json { ignoreUnknownKeys = true }

    init {
        this.sardine = OkHttpSardine(super.buildClient())
        this.sardine?.setCredentials(userName, password)
        basePath = "${url}/remote.php/dav/calendars/${userName}"
    }

    @Suppress("unused")
    fun setAttachmentPath(path: String) {
        this.attachPath = path
    }

    fun loadCalendarEvents(group: Group, minimum: Boolean = false): List<CalendarEventModel> {
        val start = System.currentTimeMillis()

        val items = mutableListOf<CalendarEventModel>()
        if(this.sardine != null) {
            val lst = this.sardine?.list(group.path) ?: listOf()

            val name = group.name
            var item = 0
            lst.drop(1).forEach { element ->
                try {
                    if(element.isDirectory) return@forEach

                    val modified = element.modified?.time ?: -1
                    val fileUrl = "${group.path}/${element.name}"

                    if (minimum) {
                        val inputStream = this.sardine?.get(fileUrl, Helper.buildHeaders(this.userName, this.password))
                        val model = parseMinimalICal(inputStream, fileUrl, name, modified)
                        if (model != null) {
                            items.add(model)
                        }
                    } else {
                        val inputStream = this.sardine?.get(fileUrl, Helper.buildHeaders(this.userName, this.password))
                        val builder = CalendarBuilder()
                        val calendar = builder.build(inputStream)
                        items.addAll(this.iCalToModel(calendar, name, fileUrl, modified))
                    }
                } catch (ex: Throwable) {
                    Log.e("Error", ex.message, ex)
                } finally {
                    item += 1
                }
            }
        }
        val end = System.currentTimeMillis()
        Log.i("Time", "Time: ${end-start} ms")

        return items
    }

    private fun parseMinimalICal(inputStream: java.io.InputStream?, path: String, calendarName: String, modified: Long): CalendarEventModel? {
        if (inputStream == null) return null
        var uid = ""
        var sequence = 0
        var recurrenceId: java.util.Date? = null
        var lastModified: java.util.Date? = null
        var dtStamp: java.util.Date? = null

        try {
            inputStream.bufferedReader(Charsets.UTF_8).useLines { lines ->
                for (line in lines) {
                    val trimmed = line.trim()
                    when {
                        trimmed.startsWith("UID:") -> {
                            uid = trimmed.substring(4).trim()
                        }
                        trimmed.startsWith("SEQUENCE:") -> {
                            sequence = trimmed.substring(9).trim().toIntOrNull() ?: 0
                        }
                        trimmed.startsWith("RECURRENCE-ID") -> {
                            val parts = trimmed.split(":")
                            if (parts.size > 1) {
                                recurrenceId = parseIcalDate(parts[1].trim())
                            }
                        }
                        trimmed.startsWith("LAST-MODIFIED") -> {
                            val parts = trimmed.split(":")
                            if (parts.size > 1) {
                                lastModified = parseIcalDate(parts[1].trim())
                            }
                        }
                        trimmed.startsWith("DTSTAMP") -> {
                            val parts = trimmed.split(":")
                            if (parts.size > 1) {
                                dtStamp = parseIcalDate(parts[1].trim())
                            }
                        }
                    }
                }
            }
        } catch (_: Exception) {
            return null
        }

        val lastUpdated = if((lastModified?.time ?: -1L) != -1L) {
            lastModified?.time ?: -1L
        } else {
            if((dtStamp?.time ?: modified) != -1L) {
                dtStamp?.time ?: modified
            } else {
                modified
            }
        }

        return CalendarEventModel(
            uid = uid,
            sequence = sequence,
            recurrenceId = recurrenceId,
            lastUpdated = lastUpdated,
            path = path,
            calendar = calendarName,
            name = "",
            from = Date(0),
            to = Date(0),
            description = "",
            location = "",
            categories = "",
            confirmation = "",
            color = "",
            recurrence = ""
        )
    }

    private fun parseIcalDate(dateStr: String): java.util.Date? {
        try {
            val formats = arrayOf(
                SimpleDateFormat("yyyyMMdd'T'HHmmss'Z'", Locale.getDefault()),
                SimpleDateFormat("yyyyMMdd'T'HHmmss", Locale.getDefault()),
                SimpleDateFormat("yyyyMMdd", Locale.getDefault())
            )
            for (fmt in formats) {
                fmt.timeZone = java.util.TimeZone.getTimeZone("UTC")
                val d = fmt.parse(dateStr)
                if (d != null) return d
            }
        } catch (_: Exception) {}
        return null
    }

    fun findCalendarEvent(group: Group, uid: String, path: String): CalendarEventModel? {
        if(this.sardine != null) {
            val name = group.name
            val inputStream = this.sardine?.get(path, Helper.buildHeaders(this.userName, this.password))
            val modified = this.sardine?.list(path, 0)?.firstOrNull()?.modified?.time ?: -1

            val builder = CalendarBuilder()
            val calendar = builder.build(inputStream)
            val component = calendar.components.find { Helper.readPropertyToString<Uid>(it) == uid }

            if(component is VEvent) {
                val event = iCalComponentToModel(component, name, path, modified)

                if(event != null) {
                    event.alarms.clear()
                    component.components.filterIsInstance<VAlarm>().forEach { alarm ->
                        event.alarms.add(this.iCalComponentToModel(alarm))
                    }
                }

                return event
            }
        }
        return null
    }

    fun updateCalendarEvent(group: Group, calendarEvent: CalendarEventModel): CalendarEventModel? {
        if(this.sardine != null && group.writeContent) {
            if(calendarEvent.path == url) {
                return this.newCalendarEvent(group, calendarEvent)
            } else {
                val stream = this.sardine?.get(calendarEvent.path, Helper.buildHeaders(this.userName, this.password))
                val builder = CalendarBuilder()
                val old = builder.build(stream)

                val calendar = this.modelToICal(calendarEvent, old)
                if(calendar != null) {
                    this.sardine?.put(calendarEvent.path, Helper.getData(calendar), "text/calendar; charset=utf-8")
                }
                return this.getCalendarEventByPath(calendarEvent.path, calendarEvent.calendar, calendarEvent.uid)
            }
        }
        return null
    }

    fun newCalendarEvent(group: Group, calendarEvent: CalendarEventModel): CalendarEventModel? {
        try {
            if(this.sardine != null && group.writeContent) {
                if(calendarEvent.path == this.url || calendarEvent.path.isEmpty()) {
                    val uid = calendarEvent.uid.ifEmpty { UUID.randomUUID().toString() }
                    calendarEvent.uid = uid
                    calendarEvent.path = "${group.path}/$uid.ics"
                    val calendar = this.modelToICal(calendarEvent)
                    if(calendar != null) {
                        this.sardine?.put(calendarEvent.path, Helper.getData(calendar))
                    }
                    return this.getCalendarEventByPath(calendarEvent.path, calendarEvent.calendar, calendarEvent.uid)
                } else {
                    val stream = this.sardine?.get(
                        calendarEvent.path,
                        Helper.buildHeaders(this.userName, this.password)
                    )
                    val builder = CalendarBuilder()
                    val old = builder.build(stream)

                    val uid = calendarEvent.uid.ifEmpty { UUID.randomUUID().toString() }
                    calendarEvent.uid = uid
                    calendarEvent.path = calendarEvent.path.ifEmpty { "${group.path}/$uid.ics" }
                    val calendar = this.modelToICal(calendarEvent, old)
                    if (calendar != null) {
                        this.sardine?.put(calendarEvent.path, Helper.getData(calendar))
                    }
                    return this.getCalendarEventByPath(
                        calendarEvent.path,
                        calendarEvent.calendar,
                        calendarEvent.uid
                    )
                }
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
    fun checkCalendarEvent(calendarEvent: CalendarEventModel, group: Group): Boolean {
        if(calendarEvent.path.isEmpty()) {
            return false
        }

        if(group.isDeleted) {
            return false
        }

        val serverEvent = this.getCalendarEventByPath(
            path = calendarEvent.path,
            uid = calendarEvent.uid,
            name = group.name
        )
        return serverEvent != null && serverEvent == calendarEvent
    }

    private fun getCalendarEventByPath(path: String, name: String, uid: String): CalendarEventModel? {
        try {
            val serverData = this.sardine?.get(path, Helper.buildHeaders(this.userName, this.password)) ?: return null
            val modified = this.sardine?.list(path, 0)?.firstOrNull()?.modified?.time ?: -1

            val builder = CalendarBuilder()
            val calendar = builder.build(serverData)
            val component = calendar.components.find { Helper.readPropertyToString<Uid>(it) == uid }
            return if(component is VEvent) {
                val event = this.iCalComponentToModel(component, name, path, modified)

                if(event != null) {
                    event.alarms.clear()
                    component.components.filterIsInstance<VAlarm>().forEach { alarm ->
                        event.alarms.add(this.iCalComponentToModel(alarm))
                    }
                }

                event
            } else {
                null
            }
        } catch (_: Exception) {return null}
    }

    private fun iCalToModel(calendar: Calendar, name: String, path: String, modified: Long) : List<CalendarEventModel> {
        if(this.calDavModels.containsKey(path)) {
            return this.calDavModels[path]!!
        }

        val items = mutableListOf<CalendarEventModel>()
        try {
            val components = calendar.components
            components.forEach { component ->
                try {
                    if(component is VEvent) {
                        val event = iCalComponentToModel(component, name, path, modified)
                        if(event != null) {
                            event.alarms.clear()
                            component.components.filterIsInstance<VAlarm>().forEach { alarm ->
                                event.alarms.add(this.iCalComponentToModel(alarm))
                            }

                            items.add(event)
                        }
                    }
                } catch (ex:Exception) {
                    Log.e("Error", ex.message, ex)
                }
            }
        } catch (ex: Exception) {
            Log.e("Error", ex.message, ex)
        }
        this.calDavModels[path] = items
        return items
    }

    private fun iCalComponentToModel(component: VEvent, name: String, path: String, modified: Long): CalendarEventModel? {
        try {
            // read data
            val uid = Helper.readPropertyToString<Uid>(component)
            eventName = Helper.readPropertyToString<Summary>(component)
            val description = Helper.readPropertyToString<Description>(component)
            val location = Helper.readPropertyToString<Location>(component)
            val categories = Helper.readPropertyToString<Categories>(component)
            val confirmation = Helper.readPropertyToString<Status>(component)
            val color = Helper.readPropertyToString<Color>(component)
            val lastModified = buildLastModified(component, modified)
            var wholeDay = false
            val from = Helper.readPropertyToDate<DtStart>(component) {
                wholeDay = it
            }
            val to = Helper.readPropertyToDate<DtEnd>(component)
            val recurrence = buildRecurrence(component)
            val sequence = Helper.readPropertyToInt<Sequence>(component)
            val recurrenceId = Helper.readPropertyToDate<RecurrenceId>(component, "RECURRENCE-ID")

            if(from == null && to == null) {
                return null
            }

            val event = CalendarEventModel(
                uid = uid,
                from = from ?: to ?: Date(),
                to = to ?: from ?: Date(),
                name = eventName,
                location = location,
                description = description,
                confirmation = confirmation,
                categories = categories,
                color = color,
                lastUpdated = lastModified,
                path = path,
                recurrence = recurrence,
                calendar = name,
                sequence = sequence,
                recurrenceId = recurrenceId
            )
            event.wholeDay = wholeDay

            val df = SimpleDateFormat("yyyyMMdd", Locale.getDefault())
            val dtf = SimpleDateFormat("yyyyMMdd'T'HHmmss", Locale.getDefault())
            event.exclusions = try {
                component.getProperties<ExDate>(ExDate::class.simpleName?.uppercase())
                    .map {
                        if (it.value.contains("T")) {
                            dtf.parse(it.value)
                        } else {
                            df.parse(it.value)
                        }
                    }
            } catch (_: Exception) {
                listOf()
            }
            buildAttachmentData(component, event)

            return event
        } catch (_: Exception) {
            return null
        }
    }

    private fun iCalComponentToModel(component: VAlarm): Alarm {
        val actionProperty = component.action
        val triggerProperty = component.trigger
        val descriptionProperty = component.description

        val type = AlarmType.valueOf(actionProperty.value)
        val description = descriptionProperty.value
        var ts = 0L

        if(triggerProperty.dateTime != null) {
            ts = triggerProperty.dateTime.time
        } else if(triggerProperty.date != null) {
            ts = triggerProperty.date.time
        }

        val duration = triggerProperty.duration.toString()

        return Alarm(type, description, ts, duration)
    }

    private fun buildAttachmentData(component: CalendarComponent, event: CalendarEventModel) {
        try {
            val attachment = component.getProperty<Attach>(Attach::class.simpleName?.uppercase())
            if(attachment != null) {
                event.attachmentPath = attachment.getParameter<Parameter>("FILENAME").value
                event.attachmentData = try {
                    val data = this.pathToFile(event.attachmentPath ?: "")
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
            val frequency = component.getProperty<RRule>(RRule::class.simpleName?.uppercase())
            if(frequency != null) {

                val type = RecurrenceType.valueOf(frequency.recur.frequency.name)
                val interval = frequency.recur.interval
                val count = frequency.recur.count
                val until = frequency.recur.until?.time
                val byMonth = frequency.recur.monthList.map { it.monthOfYear }
                val byDay = frequency.recur.dayList.map { it.day.name }
                val bySetPos = frequency.recur.setPosList.map { it }
                val byMonthDays = frequency.recur.monthDayList.map { it }
                val recurrence = Recurrence(type, interval, count, until, byMonth, byDay, bySetPos, byMonthDays)
                val data = json.encodeToString(recurrence)

                return data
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

    private fun modelToICal(event: CalendarEventModel, calendar: Calendar? = null): Calendar? {
        try {
            val start = event.from.toICal()
            val end = event.to.toICal()

            if(!(start is DateTime || end is DateTime)) {
                if(start.time == end.time) {
                    val old = java.util.Calendar.getInstance()
                    old.timeInMillis = end.time
                    old.add(java.util.Calendar.DAY_OF_MONTH, 1)
                    end.time = old.time.time
                }
            }

            val vEvent = VEvent(start, end, event.name)
            vEvent.properties.add(Description(event.description))
            vEvent.properties.add(Location(event.location))
            vEvent.properties.add(Status(event.confirmation))
            vEvent.properties.add(Uid(event.uid))
            if(event.sequence != -1) {
                vEvent.properties.add(Sequence(event.sequence))
            }
            val rule = this.buildRecurrence(event.recurrence)
            if(rule != null) {
                vEvent.properties.add(rule)
            }
            if(event.recurrence.isBlank() && event.recurrenceId != null) {
                vEvent.properties.add(RecurrenceId(event.recurrenceId?.toICal()))
            }

            if(event.exclusions.isNotEmpty()) {
                val dates = DateList(Value.DATE_TIME)
                event.exclusions.forEach { exclusion ->
                    dates.add(exclusion.toICal())
                }
                val exDate = ExDate(dates)
                vEvent.properties.add(exDate)
            }

            this.buildAlarms(vEvent, event)

            this.addAttachmentData(vEvent, event)

            val cal = calendar ?: Calendar()
            var found = false

            cal.components.forEachIndexed { index, c ->
                val comp = if(c is VEvent) {
                    if(c.recurrenceId != null || vEvent.recurrenceId != null) {
                        if(
                            c.uid.value == vEvent.uid.value &&
                            c.recurrenceId?.date?.toICal() == vEvent.recurrenceId?.date?.toICal() &&
                            c.sequence.sequenceNo == vEvent.sequence.sequenceNo - 1
                        ) {
                            found = true
                            vEvent
                        } else {
                            c
                        }
                    } else {
                        if(c.uid.value == vEvent.uid.value && c.sequence == vEvent.sequence) {
                            found = true
                            vEvent
                        } else {
                            c
                        }
                    }
                } else { c }
                cal.components[index] = comp
            }
            if(!found) {
                cal.components.add(vEvent)
            }

            cal.components.add(getTimeZone().vTimeZone)

            return cal
        } catch (ex: Exception) {
            Log.e("Error", ex.message, ex)
        }
        return null
    }

    private fun buildAlarms(vEvent: VEvent, event: CalendarEventModel) {
        event.alarms.forEach { alarm ->
            val vAlarm = VAlarm()
            vAlarm.withProperty(Description(alarm.description))
            vAlarm.withProperty(Action(alarm.type.name))

            val trigger = Trigger()
            if((alarm.timestamp ?: 0L) > 0L) {
                trigger.dateTime = DateTime(alarm.timestamp ?: 0L)
            }
            if((alarm.duration ?: "").isNotEmpty()) {
                trigger.duration = Duration.parse(alarm.duration)
            }

            vEvent.components.add(vAlarm)
        }
    }

    private fun buildRecurrence(rule: String): RRule? {
        try {
            if (rule.isBlank()) return null
            val item = json.decodeFromString<Recurrence>(rule)
            val builder = Recur.Builder()

            when (item.type) {
                RecurrenceType.YEARLY -> builder.frequency(Recur.Frequency.YEARLY)
                RecurrenceType.MONTHLY -> builder.frequency(Recur.Frequency.MONTHLY)
                RecurrenceType.WEEKLY -> builder.frequency(Recur.Frequency.WEEKLY)
                else -> builder.frequency(Recur.Frequency.DAILY)
            }
            if((item.interval ?: 0) > 0) {
                builder.interval(item.interval)
            }
            if((item.until ?: 0L) > 0L) {
                builder.until(Date(item.until ?: 0L))
            } else {
                if ((item.count ?: 0) > 0) {
                    builder.count(item.count)
                }
            }
            if(item.byMonth?.isNotEmpty() == true) {
                val monthList = MonthList()
                item.byMonth.forEach { m ->
                    monthList.add(Month(m))
                }
                builder.monthList(monthList)
            }
            if(item.byDay?.isNotEmpty() == true) {
                val dayList = WeekDayList()
                item.byDay.forEach { d ->
                    dayList.add(WeekDay(d))
                }
                builder.dayList(dayList)
            }
            if(item.bySetPos?.isNotEmpty() == true) {
                val setPosList = NumberList()
                item.bySetPos.forEach { p ->
                    setPosList.add(p)
                }
                builder.setPosList(setPosList)
            }
            if(item.byMonthDay?.isNotEmpty() == true) {
                val monthDay = NumberList()
                item.byMonthDay.forEach { p ->
                    monthDay.add(p)
                }
                builder.monthDayList(monthDay)
            }
            return RRule(builder.build())

        } catch (ex: Exception) {
            Log.e("Error", "Fehler beim Erstellen der RRULE aus String: $rule", ex)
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
            if(event.attachmentPath?.isNotEmpty() == true) {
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
            attach.parameters?.add(ParameterBuilder().name("FILENAME").value(event.attachmentPath).build())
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