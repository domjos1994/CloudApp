/*
 * Copyright (c) 2025 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.dav

import android.Manifest
import android.content.Context
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.rule.GrantPermissionRule
import de.domjos.cloudapp2.core.dav.model.web.Item
import de.domjos.cloudapp2.dav.BuildConfig
import de.domjos.cloudapp2.dav.test.R

import org.junit.runner.RunWith

import org.junit.BeforeClass
import org.junit.Rule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

@RunWith(AndroidJUnit4::class)
class WebDavTest {

    @Rule
    @JvmField
    var runtimePermission: GrantPermissionRule = GrantPermissionRule.grant(Manifest.permission.INTERNET)

    companion object {
        private var context: Context? = null
        @JvmStatic
        private var url: String = ""
        @JvmStatic
        private var userName: String = ""
        @JvmStatic
        private var password: String = ""

        /**
         * Read connection
         * and initialize authentication
         */
        @JvmStatic
        @BeforeClass
        fun before() {
            this.context = InstrumentationRegistry.getInstrumentation().targetContext

            this.url = BuildConfig.url
            this.userName = BuildConfig.username
            this.password = BuildConfig.password
        }
    }

    @Test
    fun testConnect() {

        // check authentication
        assertNotNull(url)
        val webdav = WebDav(url, userName, password)

        // connect
        webdav.checkUser()
        assertNotEquals(0, webdav.getList().size)
    }

    @Test
    fun testConnectAndGoForwardAndBackward() {
        val webdav = WebDav(url, userName, password)
        webdav.checkUser()

        // get items
        val items = webdav.getList()
        assertNotEquals(0, items.size)
        val basePath = webdav.getPath()

        // go to first directory
        val directory = items.filter { item -> item.directory }[0]
        webdav.openFolder(directory)
        assertNotEquals(basePath, webdav.getPath())

        // go back
        webdav.back()
        assertEquals(basePath, webdav.getPath())
    }

    @Test
    fun createDeleteFile() {
        val webdav = WebDav(url, userName, password)
        webdav.checkUser()

        val items = webdav.getList()

        val stream = context?.resources?.openRawResource(R.raw.unknown)
        assertNotNull(stream)
        webdav.uploadFile("unknonwn.jpg", stream!!)
        stream.close()

        var newItems = webdav.getList()
        assertNotEquals(items.size, newItems.size)
        val selected = newItems.find { it.name == "unknonwn.jpg" }
        assertNotNull(selected)
        webdav.openResource(selected!!, context!!.filesDir.path, true) { path ->
            assertNotNull(path)
        }

        webdav.delete(selected)
        newItems = webdav.getList()
        assertEquals(items.size, newItems.size)
    }

    @Test
    fun copyOrMove() {
        val webdav = WebDav(url, userName, password)
        webdav.checkUser()

        webdav.createOrUpdateFolder(null, "test-folder")

        val items = webdav.getList()

        val stream = context?.resources?.openRawResource(R.raw.unknown)
        assertNotNull(stream)
        webdav.uploadFile("unknonwn.jpg", stream!!)
        stream.close()

        var newItems = webdav.getList()
        assertNotEquals(items.size, newItems.size)
        var selected = newItems.find { it.name == "unknonwn.jpg" }
        val item = newItems.find { it.name == "test-folder" }
        assertNotNull(selected)

        webdav.openFolder(item!!)
        webdav.moveOrCopy(selected!!, false)
        newItems = webdav.getList()
        selected = newItems.find { it.name == "unknonwn.jpg" }
        webdav.back {  }

        newItems = webdav.getList()
        assertEquals(items.size, newItems.size)

        webdav.delete(selected!!)
        webdav.delete(item)
    }
}