/*
 * Copyright (c) 2024 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.dav

import android.util.Log
import com.thegrizzlylabs.sardineandroid.impl.OkHttpSardine
import de.domjos.cloudapp2.core.dav.model.Alarm
import de.domjos.cloudapp2.core.dav.model.AlarmType
import de.domjos.cloudapp2.core.dav.model.Group
import de.domjos.cloudapp2.core.dav.model.todo.Todo
import de.domjos.cloudapp2.core.dav.utils.Helper
import net.fortuna.ical4j.data.CalendarBuilder
import net.fortuna.ical4j.model.Calendar
import net.fortuna.ical4j.model.DateTime
import net.fortuna.ical4j.model.component.VAlarm
import net.fortuna.ical4j.model.component.VToDo
import net.fortuna.ical4j.model.property.Action
import net.fortuna.ical4j.model.property.Categories
import net.fortuna.ical4j.model.property.Created
import net.fortuna.ical4j.model.property.Description
import net.fortuna.ical4j.model.property.DtStamp
import net.fortuna.ical4j.model.property.DtStart
import net.fortuna.ical4j.model.property.Due
import net.fortuna.ical4j.model.property.LastModified
import net.fortuna.ical4j.model.property.Location
import net.fortuna.ical4j.model.property.PercentComplete
import net.fortuna.ical4j.model.property.Priority
import net.fortuna.ical4j.model.property.Status
import net.fortuna.ical4j.model.property.Summary
import net.fortuna.ical4j.model.property.Trigger
import net.fortuna.ical4j.model.property.Uid
import net.fortuna.ical4j.model.property.Url
import java.net.URI
import java.time.Duration
import java.util.UUID
import kotlin.jvm.Throws

class ToDoCalDav(url: String, private val userName: String, private val password: String): CalDav(url, userName, password, V_TODO) {
    private var sardine: OkHttpSardine? = null
    private var basePath = ""

    init {
        this.sardine = OkHttpSardine(super.buildClient())
        this.sardine?.setCredentials(userName, password)
        basePath = "${url}/remote.php/dav/calendars/${userName}"
    }

    fun getToDos(group: Group, updateProgress: (Float, String) -> Unit, progressLabel: String): List<Todo> {
        val items = mutableListOf<Todo>()
        if(this.sardine != null) {
            val lst = this.sardine?.list(group.path)

            val percentage = 100.0f / lst?.size!!
            var item = 0
            lst.drop(1).forEach { element ->
                try {
                    val path = "${group.path}/${element.name}"
                    val inputStream = this.sardine?.get(path, Helper.buildHeaders(userName, password))
                    val modified = this.sardine?.list(path, 0)?.firstOrNull()?.modified?.time ?: -1L

                    val builder = CalendarBuilder()
                    val calendar = builder.build(inputStream)
                    items.addAll(this.iCalToModel(calendar, path, group, modified))
                } catch (ex: Throwable) {
                    Log.e("Error", ex.message, ex)
                } finally {
                    item += 1
                    updateProgress((percentage*item)/100.0f, String.format(progressLabel, group.path))
                }
            }
        }
        return items
    }

    fun getToDos(updateProgress: (Float, String) -> Unit, progressLabel: String): Map<Group, List<Todo>> {
        val mp = mutableMapOf<Group, List<Todo>>()
        this.getGroups().forEach { calendar ->
            mp[calendar] = this.getToDos(calendar, updateProgress, progressLabel)
        }
        return mp
    }

    fun insertToDo(group: Group, todo: Todo): Todo {
        if(this.sardine != null && group.writeContent) {
            val uid = UUID.randomUUID().toString()
            todo.uid = uid
            todo.path = "${group.path}/$uid.ics"
            val toDo = this.modelToICal(todo)
            if(toDo != null) {
                this.sardine?.put(todo.path, Helper.getData(toDo))
            }
        }
        return todo
    }

    fun updateToDo(group: Group, todo: Todo): Todo? {
        if(this.sardine != null && group.writeContent) {
            val toDo = this.modelToICal(todo)
            if(toDo != null) {
                this.sardine?.put(todo.path, Helper.getData(toDo))
            }
            return this.getToDoByPath(todo.path, todo.uid, todo.group)
        }
        return null
    }

    fun deleteToDo(group: Group, todo: Todo) {
        if(this.sardine != null && group.writeContent) {
            this.sardine?.delete(todo.path)
        }
    }

    @Throws(Exception::class)
    fun checkTodo(toDo: Todo): Boolean {
        if(toDo.path.isEmpty()) {
            return false
        }

        val serverPerson = this.getToDoByPath(
            path = toDo.path,
            uid = toDo.uid,
            group = toDo.group
        )
        return serverPerson != null && serverPerson == toDo
    }

    private fun getToDoByPath(path: String, uid: String, group: Group): Todo? {
        try {
            val serverData = this.sardine?.get(path, Helper.buildHeaders(this.userName, this.password)) ?: return null
            val tmp = this.sardine?.list(path, 0)?.firstOrNull()?.modified?.time ?: -1L

            val builder = CalendarBuilder()
            val calendar = builder.build(serverData)
            val todos = this.iCalToModel(calendar, path, group, tmp)
            return todos.find { it.uid == uid }
        } catch (ex: Exception) {
            Log.e("Error", ex.message, ex)
            return null
        }
    }

    private fun iCalToModel(calendar: Calendar, path: String, group: Group, modified: Long) : List<Todo> {
        val items = mutableListOf<Todo>()
        try { val components = calendar.components
            components.forEach { component ->
                try {
                    if(component is VToDo) {

                        // read data
                        val uid = Helper.readPropertyToString<Uid>(component)
                        val created = Helper.readPropertyToDate<Created>(component)
                        val lastModified = Helper.readPropertyToDate<LastModified>(component)
                        val timestamp = Helper.readPropertyToDate<DtStamp>(component)
                        val summary = Helper.readPropertyToString<Summary>(component)
                        val start = Helper.readPropertyToDate<DtStart>(component)
                        val end = Helper.readPropertyToDate<Due>(component)
                        val status = Helper.readPropertyToString<Status>(component)

                        val completed = try {
                            val item: PercentComplete = component.percentComplete
                            item.percentage
                        } catch (_: Exception) {0}
                        val priority = try {
                            val item: Priority = component.priority
                            item.level
                        } catch (_: Exception) {0}

                        val location = Helper.readPropertyToString<Location>(component)
                        val url = Helper.readPropertyToString<Url>(component)
                        val categories = Helper.readPropertyToString<Categories>(component)

                        val todo = Todo(
                            uid, created, timestamp, summary, start, end,
                            status, completed, priority, location, url, categories, path,
                            group
                        )
                        todo.lastUpdated = lastModified?.time ?: modified

                        component.components.filterIsInstance<VAlarm>().forEach { alarm ->
                            todo.alarms.add(this.iCalToModel(alarm))
                        }

                        items.add(todo)
                    }
                } catch (ex:Exception) {
                    Log.e("Error", ex.message, ex)
                }
            }
        } catch (ex: Exception) {
            Log.e("error importing", ex.message, ex)
        }
        return items
    }

    private fun iCalToModel(component: VAlarm): Alarm {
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

    private fun modelToICal(todo: Todo): Calendar? {
        try {
            val vToDo = VToDo()

            // insert summary
            vToDo.properties.add(Summary(todo.summary))

            // insert dates
            if(todo.start != null) {
                vToDo.properties.add(DtStart(todo.start?.toICal()))
            }
            if(todo.end != null) {
                vToDo.properties.add(Due(todo.end?.toICal()))
            }

            // insert priority
            vToDo.properties.add(Priority(todo.priority))

            // insert status
            try {
                vToDo.properties.add(Status(todo.status))
            } catch (_: Exception) {
                vToDo.properties.add(Status("DRAFT"))
            }

            vToDo.properties.add(PercentComplete(todo.completed))
            vToDo.properties.add(Location(todo.location))
            if(todo.url.isNotEmpty()) {
                try {vToDo.properties.add(Url(URI.create(todo.url)))} catch (_:Exception) {}
            }
            vToDo.properties.add(Categories(todo.categories))
            vToDo.properties.add(Uid(todo.uid))

            this.buildAlarms(vToDo, todo)

            val cal = Calendar()
            cal.components.add(vToDo)
            cal.components.add(getTimeZone().vTimeZone)
            return cal
        } catch (ex: Exception) {
            Log.e("Error", ex.message, ex)
        }
        return null
    }

    private fun buildAlarms(vToDo: VToDo, todo: Todo) {
        todo.alarms.forEach { alarm ->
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

            vToDo.components.add(vAlarm)
        }
    }
}