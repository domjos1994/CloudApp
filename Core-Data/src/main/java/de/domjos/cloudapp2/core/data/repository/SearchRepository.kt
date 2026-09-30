/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.data.repository

import android.content.Context
import de.domjos.cloudapp2.core.db.dao.AuthenticationDAO
import de.domjos.cloudapp2.core.db.dao.BookmarkDAO
import de.domjos.cloudapp2.core.db.dao.CalendarEventDAO
import de.domjos.cloudapp2.core.db.dao.ContactDAO
import de.domjos.cloudapp2.core.db.dao.GroupDAO
import de.domjos.cloudapp2.core.db.dao.NoteDAO
import de.domjos.cloudapp2.core.db.dao.NotificationDao
import de.domjos.cloudapp2.core.db.dao.ToDoItemDAO
import de.domjos.cloudapp2.core.db.model.Authentication
import de.domjos.cloudapp2.core.db.model.calendar.CalendarEvent
import de.domjos.cloudapp2.core.ui.extensions.frontend
import java.util.Date
import javax.inject.Inject
import kotlin.reflect.KClass
import kotlin.reflect.full.declaredMemberProperties
import kotlin.reflect.jvm.isAccessible

interface SearchRepository {

    suspend fun changeAccount(authentication: Authentication)

    suspend fun <R: Any> search(search: String, cls: KClass<R>): List<R>
}

class DefaultSearchRepository @Inject constructor(
    private val context: Context,
    private val authenticationDAO: AuthenticationDAO,
    private val bookmarkDAO: BookmarkDAO,
    private val calendarEventDAO: CalendarEventDAO,
    private val contactDAO: ContactDAO,
    private val groupDAO: GroupDAO,
    private val noteDAO: NoteDAO,
    private val notificationDao: NotificationDao,
    private val todoItemDao: ToDoItemDAO
) : SearchRepository {
    private var authentication: Authentication? = null

    init {
        this.authentication = this.authenticationDAO.getSelectedItem()
    }

    override suspend fun changeAccount(authentication: Authentication) {
        this.authentication = authentication
    }

    @Suppress("UNCHECKED_CAST")
    override suspend fun <R: Any> search(search: String, cls: KClass<R>): List<R> {
        if(authentication == null) return emptyList()

        when(cls.simpleName) {
            CalendarEvent::class.simpleName ->
                return this.searchEvents(search) as List<R>
            else ->
                return emptyList()
        }
    }

    private fun searchEvents(search: String): List<CalendarEvent> {
        val items = this.calendarEventDAO.getAll(this.authentication?.id ?: -1L)
            .toMutableList()
        items.addAll(this.calendarEventDAO.getDeletedItems(this.authentication?.id ?: -1L))

        return this.search(search, "title", listOf("from", "to", "title", "categories", "location", "description"), items)
    }

    @Suppress("SameParameterValue")
    private fun <T> search(search: String, defaultField: String, searchableFields: List<String>, items: List<T>): List<T> {
        if(!search.contains(":")) {
            return this.containsKeywords(search, defaultField, items)
        } else {
            val data = search.split(";")
            var result = items
            data.forEach { fields ->
                val field = fields.split(":")[0].trim()
                val value = fields.split(":")[1].trim()
                if(searchableFields.contains(field)) {
                    result = this.containsKeywords(value, field, result)
                }
            }
            return result
        }
    }

    private fun <T> containsKeywords(search: String, field: String, items: List<T>): List<T> {
        if(search.contains(",")) {
            return items.filter { item ->
                val keywords = search.split(",")

                var contains = true
                keywords.forEach { keyword ->
                    val result = this.hasString(item as Any, field, keyword)
                    if(!result) {
                        contains = false
                    }
                }
                contains
            }
        } else if(search.contains(" ")) {
            return items.filter { item ->
                val keywords = search.split(" ")

                var contains = false
                keywords.forEach { keyword ->
                    val result = this.hasString(item as Any, field, keyword)
                    if(result) {
                        contains = true
                    }
                }
                contains
            }
        } else {
            return items.filter { item -> this.hasString(item as Any, field, search) }
        }
    }

    private fun <T : Any> hasString(
        item: T,
        propertyName: String,
        value: String,
        ignoreCase: Boolean = true
    ): Boolean {
        val property = item::class.declaredMemberProperties.find { it.name == propertyName }
            ?: return false

        try {
            property.isAccessible = true
            val propertyValue = property.getter.call(item) ?: return false

            return when(propertyValue) {
                is Date -> {
                    val string = propertyValue.frontend(context, false)
                    string.contains(value, ignoreCase = ignoreCase)
                }
                else -> propertyValue.toString().contains(value, ignoreCase = ignoreCase)
            }
        } catch (_: Exception) {
            return false
        }
    }
}