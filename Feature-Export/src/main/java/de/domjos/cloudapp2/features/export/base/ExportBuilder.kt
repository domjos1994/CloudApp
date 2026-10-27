/*
 * Copyright (c) 2024 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.features.export.base

import de.domjos.cloudapp2.core.db.dao.AuthenticationDAO
import de.domjos.cloudapp2.core.db.dao.CalendarEventDAO
import de.domjos.cloudapp2.core.db.dao.ContactDAO
import de.domjos.cloudapp2.core.db.dao.ToDoItemDAO

interface ExportBuilder {
    fun setOverWrite(overwrite: Boolean)
    fun getSupportedTypes(): List<String>
    fun getExtension(): List<String>
    fun generatePath(name: String, ext: String)
    fun initData(contactDAO: ContactDAO, calendarEventDAO: CalendarEventDAO, toDoItemDAO: ToDoItemDAO, authenticationDAO: AuthenticationDAO)
    fun setUpdateLabel(action: (String) -> Unit)

    suspend fun doExport(id: Long?, type: String, open: Boolean = false, overwrite: Boolean = false): String
}