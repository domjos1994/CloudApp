/*
 * Copyright (c) 2025 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.rest.requests.bookmarks

import de.domjos.cloudapp2.core.rest.BasicTest
import de.domjos.cloudapp2.core.rest.model.bookmarks.Bookmark
import junit.framework.TestCase.assertNotNull
import junit.framework.TestCase.assertNull
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Test

class TagRequestTest : BasicTest() {

    private var tagRequest: TagRequest? = null
    private var bookmarkRequest: BookmarkRequest? = null
    private var bookmark = Bookmark("https://google.comn", "Google", tags = arrayOf("SearchEngine"))

    @Before
    fun before() {
        tagRequest = TagRequest(context!!, authentication)
        bookmarkRequest = BookmarkRequest(context!!, authentication)

        runBlocking {
            bookmarkRequest?.insertOrUpdateBookmark(bookmark)?.collect { bookmark = it }
        }
    }

    @After
    fun after() {
        bookmarkRequest?.deleteBookmark(bookmark)
    }

    @Test
    fun testTags() {
        runBlocking {
            var tags: List<String>? = null
            tagRequest?.getTags()?.collect { tags = it }
            assertNotNull(tags)

            var tag = tags?.find { it == "SearchEngine" }
            assertNotNull(tag)

            tagRequest?.renameTag(tag!!, "SearchEngines")

            tagRequest?.getTags()?.collect { tags = it }
            assertNotNull(tags)

            tag = tags?.find { it == "SearchEngine" }
            assertNull(tag)

            tag = tags?.find { it == "SearchEngines" }
            assertNotNull(tag)

            tagRequest?.deleteTag("SearchEngines")

            tagRequest?.getTags()?.collect { tags = it }
            assertNotNull(tags)

            tag = tags?.find { it == "SearchEngines" }
            assertNull(tag)
        }
    }
}