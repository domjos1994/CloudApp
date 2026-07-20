package de.domjos.cloudapp2.core.data.repository

import de.domjos.cloudapp2.core.db.dao.AuthenticationDAO
import de.domjos.cloudapp2.core.db.dao.CalendarEventDAO
import de.domjos.cloudapp2.core.db.dao.GroupDAO
import de.domjos.cloudapp2.core.db.model.Authentication
import de.domjos.cloudapp2.core.db.model.Group
import de.domjos.cloudapp2.core.db.model.calendar.CalendarEvent
import de.domjos.cloudapp2.core.ui.extensions.readPath
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.LinkedList
import java.util.Locale
import javax.inject.Inject

interface CalendarRepository {
    suspend fun changeAccount(authentication: Authentication)
    fun loadData(calendar: Int, startTime: Long, endTime:Long): List<CalendarEvent>
    fun getGroups(): List<Group>
    fun countData(): LinkedList<Int>
    fun insert(calendarEvent: CalendarEvent): Long
    fun update(calendarEvent: CalendarEvent)
    fun delete(calendarEvent: CalendarEvent)
    fun getAuthenticationId(): Long
}

class DefaultCalendarRepository @Inject constructor(
    authenticationDAO: AuthenticationDAO,
    private val groupDAO: GroupDAO,
    private val calendarEventDAO: CalendarEventDAO
) : CalendarRepository {
    private val days = LinkedList<Int>()
    private var authentication: Authentication? = authenticationDAO.getSelectedItem()

    override suspend fun changeAccount(authentication: Authentication) {
        this.authentication = authentication
        groups = null
    }

    companion object {
        private var groups: List<Group>? = null

        fun getGroups(authentication: Authentication?, groupDAO: GroupDAO): List<Group> {
            if(authentication != null) {
                groups = groupDAO.getGroups(authentication.id, Type.Calendar.toString())
                return groups!!
            }
            return listOf()
        }
    }



    override fun loadData(calendar: Int, startTime: Long, endTime: Long): List<CalendarEvent> {
        return if(this.authentication!=null) {
            getCountData(calendar, startTime, endTime)
            getRepeatedItems(calendar, startTime, endTime)
        } else {
            listOf()
        }
    }

    override fun getGroups(): List<Group> {
        return getGroups(this.authentication, groupDAO)
    }

    override fun countData(): LinkedList<Int> {
        return days
    }

    override fun insert(calendarEvent: CalendarEvent): Long {
        calendarEvent.authId = this.authentication?.id!!
        val item = getGroups(this.authentication, groupDAO).find { it.id == calendarEvent.groupId }

        if(item != null) {
            calendarEvent.authId = this.authentication!!.id
            calendarEvent.lastUpdatedEventApp = Date().time
            calendarEvent.id = this.calendarEventDAO.insertCalendarEvent(calendarEvent)
        }
        return calendarEvent.id
    }

    override fun update(calendarEvent: CalendarEvent) {
        calendarEvent.authId = this.authentication?.id!!
        val item = getGroups(this.authentication, groupDAO).find { it.id == calendarEvent.groupId }

        if(item != null) {
            calendarEvent.lastUpdatedEventApp = Date().time
            this.calendarEventDAO.updateCalendarEvent(calendarEvent)
        }
    }

    override fun delete(calendarEvent: CalendarEvent) {
        this.calendarEventDAO.deleteCalendarEvent(calendarEvent.id)
    }

    override fun getAuthenticationId(): Long {
        return if(this.authentication != null) {
            this.authentication?.id ?: 0L
        } else {
            0L
        }
    }

    private fun getRepeatedItems(calendar: Int, startTime: Long, endTime: Long): List<CalendarEvent> {
        val allEvents = this.getAllData(calendar, startTime, endTime)
        val fStart = Date(this.replaceMillis(startTime))
        val fEnd = Date(this.replaceMillis(endTime + 1000))

        val tmp =  allEvents.filter {
            val start = it.from
            val end = it.to

            if(start.before(fStart) && end.before(fStart)) {
                false
            } else if(start.after(fEnd) && end.after(fEnd)) {
                false
            } else {
                true
            }
        }.sortedBy { it.from }
        return tmp
    }

    private fun getAllData(calendar: Int, startTime: Long, endTime: Long): List<CalendarEvent> {
        val startCal = this.start(startTime)
        val endCal = this.end(endTime)

        var events = calendarEventDAO.getAll(this.authentication?.id!!)
        events = events.map {
            try {
                if(it.attachmentPathLocal?.isNotEmpty() == true) {
                    it.data = it.attachmentPathLocal?.readPath()
                }
            } catch (_: Exception) {}
            it
        }
        val filteredEvents = mutableListOf<CalendarEvent>()
        if(calendar == 0) {
            filteredEvents.addAll(events)
        } else {
            filteredEvents.addAll(events.filter { it.groupId == calendar.toLong() })
        }
        val allEvents = mutableListOf<CalendarEvent>()
        filteredEvents.forEach { event ->
            allEvents.addAll(addRecurrences(event, startCal.time.time, endCal.time.time))
        }
        return allEvents
    }

    private fun start(time: Long): Calendar {
        val cal = Calendar.getInstance()
        cal.time = Date(time)
        cal.set(Calendar.DAY_OF_MONTH, 1)
        return cal
    }

    private fun end(time: Long): Calendar {
        val cal = Calendar.getInstance()
        cal.time = Date(time)
        cal.set(Calendar.DAY_OF_MONTH, cal.getActualMaximum(Calendar.DAY_OF_MONTH))
        return cal
    }

    private fun replaceMillis(time: Long): Long {
        val cal = Calendar.getInstance()
        cal.time = Date(time)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.time.time
    }

    private fun getCountData(calendar: Int, startTime: Long, endTime: Long) {
        val allEvents = this.getAllData(calendar, startTime, endTime)

        val tmp =  allEvents.filter {
            val start = it.from
            val end = it.to
            val fStart = Date(this.start(startTime).time.time)
            val fEnd = Date(this.end(endTime).time.time)

            start.after(fStart) && end.before(fEnd)
        }
        days.clear()
        tmp.forEach { event ->
            val start = event.from
            val end = event.to
            val cStart = Calendar.getInstance()
            cStart.time = start
            val cEnd = Calendar.getInstance()
            cEnd.time = end

            val endDay =
                if(cEnd.get(Calendar.HOUR) == 0 && cEnd.get(Calendar.MINUTE) == 0 && cEnd.get(Calendar.DAY_OF_MONTH) != cStart.get(Calendar.DAY_OF_MONTH))
                    cEnd.get(Calendar.DAY_OF_MONTH) - 1
                else cEnd.get(Calendar.DAY_OF_MONTH)

            for(day in cStart.get(Calendar.DAY_OF_MONTH)..endDay) {
                if(!days.contains(day)) {
                    days.add(day)
                }
            }
        }
    }

    private fun addRecurrences(event: CalendarEvent, startTime: Long, endTime: Long): List<CalendarEvent> {
        val recurrences = mutableListOf<CalendarEvent>()
        if(event.recurrence.isEmpty()) {
            recurrences.add(event)
        } else {
            try {
                val req = event.recurrence
                val type = req.split("(")[0].lowercase()
                val items = req.split("),")[1]
                val index = req.indexOf("(") + 1
                val length = req.indexOf(")")
                val recurItems = req.substring(index, length)
                var interval = items.split(",")[0].trim().toInt()
                val repeats = items.split(",")[1].trim().toInt()
                var until = items.split(",")[2].trim().toLong()
                val lst = try {
                    recurItems.split(",").toList().map { it.trim().toInt() }
                } catch (_: Exception) {
                    listOf()
                }



                interval = if(interval == -1) 1 else interval
                until = if(until == 0L) endTime else until
                val calStart = Calendar.getInstance()
                calStart.timeInMillis = startTime

                val calFrom = Calendar.getInstance()
                calFrom.time = event.from
                val calTo = Calendar.getInstance()
                calTo.time = event.to
                var currentFrom: Calendar = calFrom.clone() as Calendar

                var count = 0
                when(type) {
                    "yearly" -> {
                        while(currentFrom.time.before(Date(until))) {
                            val currentTo = calTo.clone() as Calendar
                            currentFrom = calFrom.clone() as Calendar
                            currentTo.add(Calendar.YEAR, interval * count)
                            currentFrom.add(Calendar.YEAR, interval * count)
                            if (lst.isEmpty()) {
                                val tmpEvent = event.copy()
                                tmpEvent.from = currentFrom.time
                                tmpEvent.to = currentTo.time

                                if(currentFrom.get(Calendar.YEAR) == calStart.get(Calendar.YEAR)) {
                                    recurrences.add(tmpEvent)
                                }
                                count++
                            } else {
                                lst.forEach { month ->
                                    val tmpTo = currentTo.clone() as Calendar
                                    val tmpFrom = currentFrom.clone() as Calendar
                                    tmpTo.set(Calendar.MONTH, month)
                                    tmpFrom.set(Calendar.MONTH, month)
                                    val tmpEvent = event.copy()
                                    tmpEvent.from = currentFrom.time
                                    tmpEvent.to = currentTo.time

                                    if(tmpFrom.get(Calendar.YEAR) == calStart.get(Calendar.YEAR)) {
                                        recurrences.add(tmpEvent)
                                    }

                                }
                                count++
                            }
                            if(repeats != -1 && repeats <= count) {
                                break
                            }
                        }
                    }
                    "monthly" -> {
                        while(currentFrom.time.before(Date(until))) {
                            val currentTo = calTo.clone() as Calendar
                            currentFrom = calFrom.clone() as Calendar
                            currentTo.add(Calendar.MONTH, interval * count)
                            currentFrom.add(Calendar.MONTH, interval * count)
                            if (lst.isEmpty()) {
                                val tmpEvent = event.copy()
                                tmpEvent.from = currentFrom.time
                                tmpEvent.to = currentTo.time

                                if(currentFrom.get(Calendar.YEAR) == calStart.get(Calendar.YEAR)) {
                                    recurrences.add(tmpEvent)
                                }
                                count++
                            } else {
                                lst.forEach { day ->
                                    val tmpTo = currentTo.clone() as Calendar
                                    val tmpFrom = currentFrom.clone() as Calendar
                                    tmpTo.set(Calendar.DAY_OF_MONTH, day)
                                    tmpFrom.set(Calendar.DAY_OF_MONTH, day)
                                    val tmpEvent = event.copy()
                                    tmpEvent.from = currentFrom.time
                                    tmpEvent.to = currentTo.time

                                    if(tmpFrom.get(Calendar.YEAR) == calStart.get(Calendar.YEAR)) {
                                        recurrences.add(tmpEvent)
                                    }
                                }
                                count++
                            }
                            if(repeats != -1 && repeats <= count) {
                                break
                            }
                        }
                    }
                    "weekly" -> {
                        while(currentFrom.time.before(Date(until))) {
                            val currentTo = calTo.clone() as Calendar
                            currentFrom = calFrom.clone() as Calendar
                            currentTo.add(Calendar.DAY_OF_MONTH, interval * count * 7)
                            currentFrom.add(Calendar.DAY_OF_MONTH, interval * count * 7)
                            if (lst.isEmpty()) {
                                val tmpEvent = event.copy()
                                tmpEvent.from = currentFrom.time
                                tmpEvent.to = currentTo.time

                                if(currentFrom.get(Calendar.YEAR) == calStart.get(Calendar.YEAR)) {
                                    recurrences.add(tmpEvent)
                                }
                                count++
                            } else {
                                lst.forEach { day ->
                                    val tmpTo = currentTo.clone() as Calendar
                                    val tmpFrom = currentFrom.clone() as Calendar
                                    tmpTo.set(Calendar.DAY_OF_WEEK, day)
                                    tmpFrom.set(Calendar.DAY_OF_WEEK, day)
                                    val tmpEvent = event.copy()
                                    tmpEvent.from = currentFrom.time
                                    tmpEvent.to = currentTo.time

                                    if(tmpFrom.get(Calendar.YEAR) == calStart.get(Calendar.YEAR)) {
                                        recurrences.add(tmpEvent)
                                    }
                                }
                                count++
                            }
                            if(repeats != -1 && repeats <= count) {
                                break
                            }
                        }
                    }
                    "daily" -> {
                        while(currentFrom.time.before(Date(until))) {
                            val currentTo = calTo.clone() as Calendar
                            currentFrom = calFrom.clone() as Calendar
                            currentTo.add(Calendar.DAY_OF_MONTH, interval * count)
                            currentFrom.add(Calendar.DAY_OF_MONTH, interval * count)
                            if (lst.isEmpty()) {
                                val tmpEvent = event.copy()
                                tmpEvent.from = currentFrom.time
                                tmpEvent.to = currentTo.time

                                if(currentFrom.get(Calendar.YEAR) == calStart.get(Calendar.YEAR)) {
                                    recurrences.add(tmpEvent)
                                }
                                count++
                            } else {
                                lst.forEach { day ->
                                    val tmpTo = currentTo.clone() as Calendar
                                    val tmpFrom = currentFrom.clone() as Calendar
                                    tmpTo.set(Calendar.DAY_OF_WEEK, day)
                                    tmpFrom.set(Calendar.DAY_OF_WEEK, day)
                                    val tmpEvent = event.copy()
                                    tmpEvent.from = currentFrom.time
                                    tmpEvent.to = currentTo.time

                                    if(tmpFrom.get(Calendar.YEAR) == calStart.get(Calendar.YEAR)) {
                                        recurrences.add(tmpEvent)
                                    }
                                }
                                count++
                            }
                            if(repeats != -1 && repeats <= count) {
                                break
                            }
                        }
                    }
                }
            } catch (_: Exception) {
                recurrences.add(event)
            }
        }
        return recurrences
    }
}

fun stringToTimeSpan(start: Date, end: Date): String {
    try {
        val format = if(Locale.getDefault() == Locale.GERMANY) {
            "dd.MM.yyyy"
        } else {
            "yyyy-MM-dd"
        }
        val time = " HH:mm:ss"

        val calStart = Calendar.getInstance()
        calStart.time = start
        val calEnd = Calendar.getInstance()
        calEnd.time = end
        val tsWholeDay = 24L * 60L * 60L * 1000L
        val isWholeDay = (calStart.time.time == calEnd.time.time) || (calEnd.time.time - calStart.time.time == tsWholeDay)

        val startFormat = if(
            calStart.get(Calendar.HOUR_OF_DAY) == 0 &&
            calStart.get(Calendar.MINUTE) == 0 &&
            calStart.get(Calendar.SECOND) == 0) {
            val sdf = SimpleDateFormat(format, Locale.getDefault())
            sdf.format(calStart.time)
        } else {
            val sdf = SimpleDateFormat(format + time, Locale.getDefault())
            sdf.format(calStart.time)
        }
        val endFormat = if(
            calEnd.get(Calendar.HOUR_OF_DAY) == 0 &&
            calEnd.get(Calendar.MINUTE) == 0 &&
            calEnd.get(Calendar.SECOND) == 0) {
            val sdf = SimpleDateFormat(format, Locale.getDefault())
            sdf.format(calEnd.time)
        } else {
            val sdf = SimpleDateFormat(format + time, Locale.getDefault())
            sdf.format(calEnd.time)
        }

        return if(isWholeDay) {
            startFormat
        } else {
            "$startFormat - $endFormat"
        }
    } catch (_: Exception) {return ""}
}