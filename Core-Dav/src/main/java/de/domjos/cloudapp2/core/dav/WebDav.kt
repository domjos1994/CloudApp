package de.domjos.cloudapp2.core.dav

import com.thegrizzlylabs.sardineandroid.impl.OkHttpSardine
import de.domjos.cloudapp2.core.dav.model.web.Item
import de.domjos.cloudapp2.core.dav.utils.Helper
import de.domjos.cloudapp2.core.dav.utils.toBaseUrl
import okhttp3.Credentials
import okhttp3.Headers
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.xml.sax.InputSource
import java.io.File
import java.io.InputStream
import java.io.StringReader
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.time.Duration
import java.util.Base64
import java.util.Locale
import java.util.Stack
import javax.xml.parsers.DocumentBuilderFactory
import javax.xml.transform.OutputKeys
import javax.xml.transform.TransformerFactory
import javax.xml.transform.dom.DOMSource
import javax.xml.transform.stream.StreamResult


class WebDav(private val url: String, private val userName: String, private val password: String) {
    private lateinit var sardine: OkHttpSardine
    private var currentUrl = ""
    private var lastUrls = Stack<String>()
    private var basePath = ""

    fun checkUser() {
        this.connect()
    }

    fun getPath(): String {
        return Helper.decode(currentUrl)
    }

    fun getSimplePath(): String {
        return Helper.decode(currentUrl.replace("${url}${basePath}", ""))
    }

    fun getList(): List<Item> {
        if(this.currentUrl.isEmpty()) {
            return listOf()
        }

        val items = mutableListOf<Item>()
        // build request
        val factory = DocumentBuilderFactory.newInstance()
        val builder = factory.newDocumentBuilder()
        val document = builder.newDocument()

        val propFind = document.createElementNS("DAV:", "propfind")
        propFind.prefix = "d"
        propFind.setAttribute("xmlns:oc", "http://owncloud.org/ns")
        document.appendChild(propFind)
        val prop = document.createElement("d:prop")
        propFind.appendChild(prop)
        prop.appendChild(document.createElement("d:displayname"))
        prop.appendChild(document.createElement("d:getlastmodified"))
        prop.appendChild(document.createElement("d:getcontentlength"))
        prop.appendChild(document.createElement("d:getcontenttype"))
        prop.appendChild(document.createElement("oc:permissions"))
        prop.appendChild(document.createElement("oc:size"))

        val tf = TransformerFactory.newInstance()
        val transformer = tf.newTransformer()
        transformer.setOutputProperty(OutputKeys.ENCODING, "UTF-8")
        val writer = StringWriter()
        transformer.transform(DOMSource(document), StreamResult(writer))
        val output = writer.buffer.toString()

        val client = OkHttpClient.Builder()
        client.callTimeout(Duration.ofMinutes(3))
        client.readTimeout(Duration.ofMinutes(3))
        client.writeTimeout(Duration.ofMinutes(5))
        client.connectTimeout(Duration.ofMinutes(3))
        val okHttp = client.build()
        val request = Request.Builder()
            .url(Helper.decode(this.currentUrl))
            .addHeader("Authorization", Credentials.basic(userName, password))
            .method("PROPFIND", output.toRequestBody())
            .build()

        val formatter = SimpleDateFormat("EEE, dd MMM yyyy HH:mm:ss z", Locale.ENGLISH)
        val response = okHttp.newCall(request).execute()
        if(response.code <= 400) {
            val respBuilder = factory.newDocumentBuilder()
            val xml = InputSource(StringReader(response.body?.string()))
            val respDocument = respBuilder.parse(xml)

            if(respDocument.hasChildNodes()) {
                val responses = respDocument.childNodes.item(0)

                if(this.currentUrl != "${url}${basePath}/") {
                    items.add(Item("..", true, "", ""))
                }

                for(i in 0..<responses.childNodes.length) {

                    var dDisplay = ""
                    var dLastModified = ""
                    var dContentLength = 0L
                    var dContentType: String? = null
                    var ocPermissions = ""
                    var ocSize = 0L
                    var path = ""

                    val responseElement = responses.childNodes.item(i)

                    if(responseElement.childNodes.length >= 2) {
                        val href = responseElement.childNodes.item(0)

                        path = "${url.toBaseUrl()}${href.textContent}"

                        if(this.currentUrl == path) {
                            continue
                        }

                        val propStat = responseElement.childNodes.item(1)
                        if(propStat.childNodes.item(1).textContent.contains("404")) {
                            continue
                        }

                        val props = propStat.childNodes.item(0)
                        for(propCounter in 0..<props.childNodes.length) {
                            val attribute = props.childNodes.item(propCounter)

                            when(attribute.nodeName) {
                                "d:displayname" -> dDisplay = attribute.textContent
                                "d:getlastmodified" -> dLastModified = attribute.textContent
                                "d:getcontentlength" -> dContentLength = attribute.textContent.toLong()
                                "d:getcontenttype" -> dContentType = attribute.textContent
                                "oc:permissions" -> ocPermissions = attribute.textContent
                                "oc:size" -> ocSize = attribute.textContent.toLong()
                            }
                        }
                    }

                    items.add(
                        Item(dDisplay, dContentType == null, dContentType ?: "", path).apply {
                            lastModified = formatter.parse(dLastModified)
                            size = if(dContentLength != 0L) dContentLength else ocSize

                            if(ocPermissions.contains("R")) {
                                canShare = true
                            }
                            if(ocPermissions.contains("G")) {
                                canRead = true
                            }
                            if(ocPermissions.contains("D")) {
                                canDelete = true
                            }
                            if(ocPermissions.contains("V")) {
                                canMove = true
                            }
                            if(ocPermissions.contains("CK")) {
                                canCreate = true
                            }
                            if(ocPermissions.contains("S")) {
                                isShared = true
                            }

                            if(dContentType == null) {
                                if(ocPermissions.contains("N")) {
                                    canUpdate = true
                                }
                            } else {
                                if(ocPermissions.contains("W")) {
                                    canUpdate = true
                                }
                            }
                        }
                    )
                }
            }
        }
        return items
    }

    fun openFolder(item: Item, onFinish: () -> Unit = {}) {
        try {
            if(item.directory) {
                if(this.currentUrl != item.path) {
                    this.lastUrls.push(this.currentUrl)
                    this.currentUrl = item.path
                }
            }
        } catch (ex: Exception) {
            throw ex
        } finally {
            onFinish()
        }
    }

    fun openFolder(path: String) {
        try {
            this.lastUrls.push(path)
            this.currentUrl = path
        } catch (ex: Exception) {
            throw ex
        }
    }

    fun back(onFinish: () -> Unit = {}) {
        try {
            this.currentUrl = this.lastUrls.pop()
        } catch (ex: Exception) {
            throw ex
        } finally {
            onFinish()
        }
    }

    fun openResource(item: Item, path: String, isConnected: Boolean, onFinish: (String) -> Unit) {
        try {
            if(!item.directory) {
                if(isConnected) {
                    this.sardine.get(Helper.decode(item.path), getHeader()).use { input ->
                        var file = File("$path/${item.name.replace(" ", "_")}")
                        file.parentFile?.mkdirs()
                        var i = 0

                        do {
                            try {
                                writeFile(file, input)
                                break
                            } catch (_: Exception) {}
                            i++
                            file = File("$path/${i}_${item.name.replace(" ", "_")}")
                        } while( i <= 10)
                        onFinish(file.path)
                    }
                } else {
                    var file: File?
                    var i = 0
                    do {
                        i++
                        file = File("$path/${i}_${item.name.replace(" ", "_")}")
                    } while(!file.exists())
                    onFinish(file.path)
                }
            }
        } catch (_: Exception) {
            onFinish("")
        }
    }

    private fun writeFile(file: File, input: InputStream) {
        if(file.exists() && file.length() == 0L) {
            file.delete()
        }
        if(!file.exists()) {
            file.createNewFile()
        }
        file.outputStream().use { output ->
            input.copyTo(output)
        }
    }


    fun delete(item: Item) {
        this.sardine.delete(Helper.decode(item.path))
    }

    fun createOrUpdateFolder(item: Item?, name: String) {
        if(item == null) {
            this.sardine.createDirectory("${this.currentUrl}/${Helper.encode(name)}")
        } else {
            val baseUrl = Helper.decode(item.path).replace("/${item.name}", "")
            this.sardine.move(item.path, "$baseUrl/${Helper.encode(name)}")
        }
    }

    fun moveOrCopy(source: Item, copy: Boolean) {
        if(copy) {
            this.sardine.copy(source.path, "${this.currentUrl}/${Helper.encode(source.name)}")
        } else {
            this.sardine.move(source.path, "${this.currentUrl}/${Helper.encode(source.name)}")
        }
    }

    fun uploadFile(name: String, stream: InputStream) {
        this.sardine.put("${this.currentUrl}/${Helper.encode(name)}", stream.readBytes())
        stream.close()
    }

    fun updateFile(name: String, oldName: String, stream: InputStream) {
        this.sardine.put("${this.currentUrl}/${Helper.encode(oldName)}", stream.readBytes())
        stream.close()

        this.sardine.move("${this.currentUrl}/${Helper.encode(oldName)}", "${this.currentUrl}/${Helper.encode(name)}")
    }

    private fun connect() {
        val client = OkHttpClient.Builder()
        client.callTimeout(Duration.ofMinutes(3))
        client.readTimeout(Duration.ofMinutes(3))
        client.writeTimeout(Duration.ofMinutes(5))
        client.connectTimeout(Duration.ofMinutes(3))
        this.sardine = OkHttpSardine(client.build())
        this.sardine.setCredentials(userName, password)
        if(this.currentUrl.isEmpty()) {
            this.basePath = "/remote.php/dav/files/${userName}"
            this.currentUrl = "${url}$basePath/"
        }
    }

    private fun getHeader(): Headers {
        val builder = Headers.Builder()
        builder.add("Authorization",
            "Basic " + Base64.getEncoder().encodeToString(
                "${userName}:${password}".toByteArray()
            )
        )
        return builder.build()
    }
}