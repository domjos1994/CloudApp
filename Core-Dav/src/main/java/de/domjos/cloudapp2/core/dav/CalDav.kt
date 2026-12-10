/*
 * Copyright (c) 2025 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.dav

import de.domjos.cloudapp2.core.dav.model.Alarm
import de.domjos.cloudapp2.core.dav.model.Group
import net.fortuna.ical4j.model.Component
import net.fortuna.ical4j.model.DateTime
import net.fortuna.ical4j.model.TimeZoneRegistryFactory
import net.fortuna.ical4j.model.component.VAlarm
import net.fortuna.ical4j.model.parameter.Related
import net.fortuna.ical4j.model.property.Action
import net.fortuna.ical4j.model.property.Description
import net.fortuna.ical4j.model.property.Trigger
import okhttp3.Credentials
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import org.w3c.dom.Document
import org.xml.sax.InputSource
import java.io.StringReader
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.time.Duration
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import javax.xml.parsers.DocumentBuilderFactory
import javax.xml.transform.OutputKeys
import javax.xml.transform.TransformerFactory
import javax.xml.transform.dom.DOMSource
import javax.xml.transform.stream.StreamResult
import kotlin.time.toJavaDuration

@Suppress("HttpUrlsUsage")
open class CalDav(
    private val url: String,
    private val userName: String,
    private val password: String,
    private val type: String
) {

    companion object {
        protected const val V_EVENT = "VEVENT"
        protected const val V_TODO = "VTODO"
        protected const val V_CONTACT = "VCONTACT"
        const val V_ALL= "VALL"
    }

    protected fun buildClient(): OkHttpClient {
        val client = OkHttpClient.Builder()
            .addInterceptor { chain ->
                val original = chain.request()
                val requestWithAuth = original.newBuilder()
                    .header("Authorization", Credentials.basic(userName, password))
                    .build()
                chain.proceed(requestWithAuth)
            }
        client.callTimeout(Duration.ofMinutes(3))
        client.readTimeout(Duration.ofMinutes(3))
        client.writeTimeout(Duration.ofMinutes(5))
        client.connectTimeout(Duration.ofMinutes(3))
        return client.build()
    }

    protected fun buildRequest(url : String, action: String, body: RequestBody? = null, isXml: Boolean = false): Request {
        val rBuilder =  Request.Builder()
            .url(url)
            .addHeader("Authorization", Credentials.basic(userName, password))
            .method(action, body)

        return if(!isXml) {
            rBuilder.build()
        } else {
            rBuilder
                .addHeader("Content-Type", "text/xml")
                .build()
        }
    }


    private val getUrl: (String) -> String = { type ->
        if(type != V_CONTACT) {
            "${url}/remote.php/dav/calendars/${userName}"
        } else {
            "${url}/remote.php/dav/addressbooks/users/${userName}"
        }
    }

    fun getGroups(showDeleted: Boolean = false): List<Group> {
        val basePath = getUrl(type)

        // build request
        val factory = DocumentBuilderFactory.newInstance()
        val builder = factory.newDocumentBuilder()
        val document = builder.newDocument()

        val propFind = document.createElementNS("DAV:", "propfind")
        propFind.prefix = "d"
        document.appendChild(propFind)
        val prop = document.createElement("d:prop")
        propFind.appendChild(prop)
        val displayName = document.createElement("d:displayname")
        prop.appendChild(displayName)
        val privileges = document.createElement("d:current-user-privilege-set")
        prop.appendChild(privileges)
        val color = document.createElementNS("http://apple.com/ns/ical/", "calendar-color")
        color.prefix = "x1"
        prop.appendChild(color)
        val component = document.createElementNS("urn:ietf:params:xml:ns:caldav", "supported-calendar-component-set")
        component.prefix = "cal"
        prop.appendChild(component)
        val resourcetype = document.createElement("d:resourcetype")
        prop.appendChild(resourcetype)

        val output = domToString(document)

        val okHttp = this.buildClient()
        val request = Request.Builder()
            .url(basePath)
            .addHeader("Authorization", Credentials.basic(userName, password))
            .method("PROPFIND", output.toRequestBody())
            .build()

        val response = okHttp.newCall(request).execute()
        if(response.code <= 400) {
            val item = mutableListOf<Group>()
            val respBuilder = factory.newDocumentBuilder()
            val xml = InputSource(StringReader(response.body?.string()))
            val respDocument = respBuilder.parse(xml)

            if(respDocument.hasChildNodes()) {
                val responses = respDocument.childNodes.item(0)

                for(i in 0..<responses.childNodes.length) {
                    val responseElement = responses.childNodes.item(i)

                    if(responseElement.childNodes.length >= 2) {
                        val href = responseElement.childNodes.item(0)

                        val cPath = url + href.textContent
                        val cName = cPath.split("/").last { it.isNotEmpty() }
                        var cDisplay = ""
                        var cColor = ""

                        val propStat = responseElement.childNodes.item(1)
                        if(propStat.childNodes.item(1).textContent.contains("404")) {
                            continue
                        }

                        if(propStat.hasChildNodes()) {
                            val propElement = propStat.childNodes.item(0)

                            var isDeletedCalendar = false

                            for (x in 0..<propElement.childNodes.length) {
                                val element = propElement.childNodes.item(x)

                                if (element.nodeName == "d:resourcetype") {
                                    for (j in 0..<element.childNodes.length) {
                                        val resType = element.childNodes.item(j)
                                        if (resType.nodeName == "x2:deleted-calendar") {
                                            isDeletedCalendar = true
                                            break
                                        }
                                    }
                                }
                            }

                            if(!isDeletedCalendar || showDeleted) {
                                var write = false
                                var writeContent = false
                                for(x in 0..<propElement.childNodes.length) {
                                    val elements = propElement.childNodes.item(x)
                                    if(elements.nodeName == "d:displayname") {
                                        cDisplay = elements.textContent
                                    }
                                    if(elements.nodeName == "x1:calendar-color") {
                                        cColor = elements.textContent
                                    }
                                    if(elements.nodeName == "d:current-user-privilege-set") {
                                        for(z in 0..<elements.childNodes.length) {
                                            val privilege = elements.childNodes.item(z)
                                            val privilegeType = privilege.childNodes.item(0)
                                            when(privilegeType.nodeName) {
                                                "d:write" -> write = true
                                                "d:write-content" -> writeContent = true
                                            }
                                        }
                                    }

                                    // addressbook doesn't support color
                                    // save before searching for color
                                    if(elements.nodeName == "d:resourcetype" && type == V_CONTACT) {
                                        val model = Group(
                                            name = cName,
                                            label = cDisplay,
                                            path = "${getUrl(type)}/${cName}",
                                            color = cColor
                                        )
                                        model.isDeleted = isDeletedCalendar
                                        model.write = write
                                        model.writeContent = writeContent
                                        item.add(model)
                                    }
                                    if(elements.nodeName == "cal:supported-calendar-component-set" && type != V_CONTACT) {
                                        var isComponent = false
                                        for(z in 0..<elements.childNodes.length) {
                                            val elem = elements.childNodes.item(z)
                                            if(elem.attributes.item(0).textContent == type) {
                                                isComponent = true
                                                break
                                            }
                                        }
                                        if(isComponent) {
                                            val model = Group(
                                                name = cName,
                                                label = cDisplay,
                                                path = "${getUrl(type)}/${cName}",
                                                color = cColor
                                            )
                                            model.isDeleted = isDeletedCalendar
                                            model.write = write
                                            model.writeContent = writeContent
                                            item.add(model)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            return item
        }
        return listOf()
    }

    fun getAllGroups(): List<Group> {
        val groups = mutableListOf<Group>()

        for(type in listOf(V_CONTACT, V_TODO, V_EVENT)) {
            val basePath = getUrl(type)

            // build request
            val factory = DocumentBuilderFactory.newInstance()
            val builder = factory.newDocumentBuilder()
            val document = builder.newDocument()

            val propFind = document.createElementNS("DAV:", "propfind")
            propFind.prefix = "d"
            document.appendChild(propFind)
            val prop = document.createElement("d:prop")
            propFind.appendChild(prop)
            val displayName = document.createElement("d:displayname")
            prop.appendChild(displayName)
            val privileges = document.createElement("d:current-user-privilege-set")
            prop.appendChild(privileges)
            val color = document.createElementNS("http://apple.com/ns/ical/", "calendar-color")
            color.prefix = "x1"
            prop.appendChild(color)
            val component = document.createElementNS("urn:ietf:params:xml:ns:caldav", "supported-calendar-component-set")
            component.prefix = "cal"
            prop.appendChild(component)
            val resourcetype = document.createElement("d:resourcetype")
            prop.appendChild(resourcetype)

            val output = domToString(document)

            val okHttp = this.buildClient()
            val request = Request.Builder()
                .url(basePath)
                .addHeader("Authorization", Credentials.basic(userName, password))
                .method("PROPFIND", output.toRequestBody())
                .build()

            val response = okHttp.newCall(request).execute()
            if(response.code <= 400) {
                val respBuilder = factory.newDocumentBuilder()
                val xml = InputSource(StringReader(response.body?.string()))
                val respDocument = respBuilder.parse(xml)

                if(respDocument.hasChildNodes()) {
                    val responses = respDocument.childNodes.item(0)

                    for(i in 0..<responses.childNodes.length) {
                        val responseElement = responses.childNodes.item(i)

                        if(responseElement.childNodes.length >= 2) {
                            val href = responseElement.childNodes.item(0)

                            val cPath = url + href.textContent
                            val cName = cPath.split("/").last { it.isNotEmpty() }
                            var cDisplay = ""
                            var cColor = ""

                            val propStat = responseElement.childNodes.item(1)
                            if(propStat.childNodes.item(1).textContent.contains("404")) {
                                continue
                            }

                            if(propStat.hasChildNodes()) {
                                val propElement = propStat.childNodes.item(0)

                                var isDeletedCalendar = false

                                for (x in 0..<propElement.childNodes.length) {
                                    val element = propElement.childNodes.item(x)

                                    if (element.nodeName == "d:resourcetype") {
                                        for (j in 0..<element.childNodes.length) {
                                            val resType = element.childNodes.item(j)
                                            if (resType.nodeName == "x2:deleted-calendar") {
                                                isDeletedCalendar = true
                                                break
                                            }
                                        }
                                    }
                                }

                                if(!isDeletedCalendar) {
                                    var write = false
                                    var writeContent = false
                                    for(x in 0..<propElement.childNodes.length) {
                                        val elements = propElement.childNodes.item(x)
                                        if(elements.nodeName == "d:displayname") {
                                            cDisplay = elements.textContent
                                        }
                                        if(elements.nodeName == "x1:calendar-color") {
                                            cColor = elements.textContent
                                        }
                                        if(elements.nodeName == "d:current-user-privilege-set") {
                                            for(z in 0..<elements.childNodes.length) {
                                                val privilege = elements.childNodes.item(z)
                                                val privilegeType = privilege.childNodes.item(0)
                                                when(privilegeType.nodeName) {
                                                    "d:write" -> write = true
                                                    "d:write-content" -> writeContent = true
                                                }
                                            }
                                        }

                                        if(elements.nodeName == "d:resourcetype" || elements.nodeName == "cal:supported-calendar-component-set") {
                                            if(basePath.endsWith(cName)) {
                                                continue
                                            }
                                            val p = "${basePath}/${cName}"

                                            val index = groups.indexOfFirst { it.name == cName }
                                            if(index != -1) {
                                                groups[index] = groups[index].apply {
                                                    if(type == V_EVENT) {
                                                        this.isEvent = true
                                                    }
                                                    if(type == V_CONTACT) {
                                                        this.isContact = true
                                                        this.pathContacts = p
                                                    } else {
                                                        this.path = p
                                                    }
                                                    if(type == V_TODO) {
                                                        this.isToDo = true
                                                    }
                                                    if(cColor != "" && this.color == "") {
                                                        this.color = cColor
                                                    }
                                                }
                                            } else {
                                                if(cDisplay != "") {
                                                    groups.add(
                                                        Group(cName, cDisplay, color = cColor).apply {
                                                            this.write = write
                                                            this.writeContent = writeContent
                                                            if(type == V_EVENT) {
                                                                this.isEvent = true
                                                            }
                                                            if(type == V_CONTACT) {
                                                                this.isContact = true
                                                                this.pathContacts = p
                                                            } else {
                                                                this.path = p
                                                            }
                                                            if(type == V_TODO) {
                                                                this.isToDo = true
                                                            }
                                                        }
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        return groups
    }

    private fun domToString(document: Document): String {
        val tf = TransformerFactory.newInstance()
        val transformer = tf.newTransformer()
        transformer.setOutputProperty(OutputKeys.ENCODING, "UTF-8")
        val writer = StringWriter()
        transformer.transform(DOMSource(document), StreamResult(writer))
        return writer.buffer.toString()
    }

    fun insertGroup(group: Group): Group {
        if(type == V_CONTACT) {
            group.isContact = true
        }
        if(type == V_TODO) {
            group.isToDo = true
        }
        if(type == V_EVENT) {
            group.isEvent = true
        }

        var result: String
        if(group.isContact) {
            result = this.insertAddressBook(group)
            group.pathContacts = result
        }
        if(group.isEvent || group.isToDo) {
            result = "${getUrl(V_EVENT)}/${group.name}"
            val client = this.buildClient()
            val request = this.buildRequest(result, "MKCALENDAR")
            val response = client.newCall(request).execute()
            if(response.code >= 400) {
                throw Exception(response.message)
            }
            updateGroup(group)
            group.path = result
        }
        return group
    }

    fun updateDavGroup(group: Group): Group {
        var result: String
        val davGroup = this.getAllGroups().find { it.name == group.name }
        if(davGroup != null) {
            if(!davGroup.isContact && group.isContact) {
                result = this.insertAddressBook(group)
                group.pathContacts = result
            } else if(davGroup.isContact && !group.isContact) {
                this.deleteGroup(group, "${getUrl(V_CONTACT)}/${group.name}")
            }
            if(!davGroup.isEvent && group.isEvent) {
                result = "${getUrl(V_EVENT)}/${group.name}"
                val client = this.buildClient()
                val request = this.buildRequest(result, "MKCALENDAR")
                val response = client.newCall(request).execute()
                if(response.code >= 400) {
                    throw Exception(response.message)
                }
                updateGroup(group)
                group.path = result
            } else if(davGroup.isEvent && !group.isEvent) {
                this.deleteGroup(group, "${getUrl(V_EVENT)}/${group.name}")
            }
            updateGroup(group)
        }
        return group
    }

    fun insertAddressBook(group: Group): String {
        val factory = DocumentBuilderFactory.newInstance()
        val builder = factory.newDocumentBuilder()
        val document = builder.newDocument()


        val propertyUpdateElement = document.createElementNS("DAV:", "mkcol")
        propertyUpdateElement.prefix = "d"
        document.appendChild(propertyUpdateElement)

        val setElement = document.createElement("d:set")
        propertyUpdateElement.appendChild(setElement)

        val propElement = document.createElement("d:prop")
        setElement.appendChild(propElement)

        val resourceTypeElement = document.createElement("d:resourcetype")
        propElement.appendChild(resourceTypeElement)

        val collectionElement = document.createElement("d:collection")
        resourceTypeElement.appendChild(collectionElement)

        val addressBookElement = document.createElementNS("urn:ietf:params:xml:ns:carddav", "addressbook")
        addressBookElement.prefix = "cd"
        resourceTypeElement.appendChild(addressBookElement)

        val nameElement = document.createElement("d:displayname")
        nameElement.textContent = group.label
        propElement.appendChild(nameElement)

        val tf = TransformerFactory.newInstance()
        val transformer = tf.newTransformer()
        transformer.setOutputProperty(OutputKeys.ENCODING, "UTF-8")
        val writer = StringWriter()
        transformer.transform(DOMSource(document), StreamResult(writer))
        val output = writer.buffer.toString()

        val url = "${getUrl(V_CONTACT)}/${group.name}"
        val client = this.buildClient()
        val request = this.buildRequest(url, "MKCOL", output.toRequestBody(), isXml = true)
        val response = client.newCall(request).execute()
        if(response.code >= 400) {
            val body = response.body?.string() ?: ""
            throw Exception(response.message.ifEmpty { body })
        }
        return url
    }

    fun updateGroup(group: Group) {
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

        if(group.color.trim() != "") {
            val colorElement =
                document.createElementNS("http://apple.com/ns/ical/", "calendar-color")
            colorElement.textContent = group.color
            propElement.appendChild(colorElement)
        }

        val tf = TransformerFactory.newInstance()
        val transformer = tf.newTransformer()
        transformer.setOutputProperty(OutputKeys.ENCODING, "UTF-8")
        val writer = StringWriter()
        transformer.transform(DOMSource(document), StreamResult(writer))
        val output = writer.buffer.toString()

        val client = this.buildClient()


        val paths = mutableListOf<String>()
        if(group.isContact && group.pathContacts.isNotEmpty()) {
            paths.add(group.pathContacts)
        } else if(group.isContact && group.pathContacts.isEmpty()) {
            paths.add("${getUrl(V_CONTACT)}/${group.name}")
        }
        if((group.isEvent || group.isToDo) && group.path.isNotEmpty()) {
            paths.add(group.path)
        } else if((group.isEvent || group.isToDo) && group.path.isEmpty()) {
            paths.add("${getUrl(V_EVENT)}/${group.name}")
        }

        paths.forEach { path ->
            val request = this.buildRequest(path, "PROPPATCH", output.toRequestBody())
            val response = client.newCall(request).execute()
            if(response.code >= 400) {
                throw Exception(response.message)
            }
        }
    }

    fun deleteGroup(group: Group, path: String? = null) {
        if(path == null) {
            if(group.path != "") {
                val client = this.buildClient()
                val request = this.buildRequest(group.path, "DELETE")
                client.newCall(request).execute()
            }
            if(group.pathContacts != "") {
                val client = this.buildClient()
                val request = this.buildRequest(group.pathContacts, "DELETE")
                client.newCall(request).execute()
            }
        } else {
            val client = this.buildClient()
            val request = this.buildRequest(path, "DELETE")
            client.newCall(request).execute()
        }
    }

    protected fun getFileId(file: String, url: String, userName: String): Int {
        var fileNumber = -1

        // build request
        val factory = DocumentBuilderFactory.newInstance()
        val builder = factory.newDocumentBuilder()
        val document = builder.newDocument()

        val propFind = document.createElementNS("DAV:", "propfind")
        propFind.prefix = "d"
        document.appendChild(propFind)
        val prop = document.createElement("d:prop")
        propFind.appendChild(prop)
        val fileId = document.createElementNS("http://owncloud.org/ns", "fileid")
        fileId.prefix = "oc"
        prop.appendChild(fileId)

        val tf = TransformerFactory.newInstance()
        val transformer = tf.newTransformer()
        transformer.setOutputProperty(OutputKeys.ENCODING, "yes")
        val writer = StringWriter()
        transformer.transform(DOMSource(document), StreamResult(writer))
        val output = writer.buffer.toString()

        val okHttp = this.buildClient()
        val request = this.buildRequest(
            "${url}/remote.php/dav/files/${userName}${file}",
            "PROPFIND",
            output.toRequestBody()
        )

        val response = okHttp.newCall(request).execute()
        if(response.code <= 400) {
            val respBuilder = factory.newDocumentBuilder()
            val xml = InputSource(StringReader(response.body?.string()))
            val respDocument = respBuilder.parse(xml)

            if(respDocument.hasChildNodes()) {
                val responses = respDocument.childNodes.item(0)

                for(i in 0..<responses.childNodes.length) {
                    val responseElement = responses.childNodes.item(i)

                    if(responseElement.childNodes.length >= 2) {
                        val propStat = responseElement.childNodes.item(1)
                        if(propStat.childNodes.item(1).textContent.contains("404")) {
                            continue
                        }

                        if(propStat.hasChildNodes()) {
                            val propElement = propStat.childNodes.item(0)

                            for(x in 0..<propElement.childNodes.length) {
                                val elements = propElement.childNodes.item(x)
                                if(elements.nodeName == "oc:fileid") {
                                    fileNumber = elements.textContent.toInt()
                                    break
                                }
                            }
                        }
                    }
                }
            }
        }
        return fileNumber
    }

    protected fun buildAlarms(alarms: List<Alarm>, name: String, relation: String? = null): List<Component> {
        val components = mutableListOf<Component>()
        alarms.forEach { alarm ->
            val vAlarm = VAlarm()

            val trigger = Trigger()
            if(relation != null) {
                trigger.parameters.add(Related(relation))
            }
            if((alarm.timestamp ?: 0L) > 0L) {
                trigger.dateTime = DateTime(Date(alarm.timestamp ?: 0L).toICal(), getTimeZone())
            } else if(alarm.duration != null) {
                trigger.duration = kotlin.time.Duration.parse(alarm.duration.toString()).toJavaDuration()
            }
            val alarm = vAlarm
                .withProperty(trigger)
                .withProperty(Description(alarm.description.ifBlank { name }))
                .withProperty(Action(alarm.type.name))
                .getFluentTarget<VAlarm>()

            components.add(alarm)
        }
        return components
    }

    protected fun Date.toICal(): net.fortuna.ical4j.model.Date {
        val c = Calendar.getInstance()
        c.time = this
        return if(c.get(Calendar.HOUR_OF_DAY) != 0 || c.get(Calendar.MINUTE) != 0) {
            DateTime(this, getTimeZone())
        } else {
            val sdf = SimpleDateFormat("yyyyMMdd", Locale.getDefault())
            net.fortuna.ical4j.model.Date(sdf.format(this))
        }
    }

    protected fun getTimeZone(): net.fortuna.ical4j.model.TimeZone {
        val tz = TimeZone.getDefault()
        val tzr = TimeZoneRegistryFactory
            .getInstance()
            .createRegistry()
        return tzr.getTimeZone(tz.id)
    }
}