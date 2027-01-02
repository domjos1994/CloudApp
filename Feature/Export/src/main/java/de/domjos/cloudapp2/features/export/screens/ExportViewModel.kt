/*
 * Copyright (c) 2024 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.features.export.screens

import android.content.Context
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import de.domjos.cloudapp2.features.export.base.ExportBuilder
import de.domjos.cloudapp2.features.export.export.CSVExportBuilder
import de.domjos.cloudapp2.features.export.export.HTMLExportBuilder
import de.domjos.cloudapp2.features.export.export.ICSExportBuilder
import de.domjos.cloudapp2.features.export.export.JSONExportBuilder
import de.domjos.cloudapp2.features.export.export.MDExportBuilder
import de.domjos.cloudapp2.features.export.export.PDFExportBuilder
import de.domjos.cloudapp2.features.export.export.VCFExportBuilder
import de.domjos.cloudapp2.core.ui.helper.LogViewModel
import de.domjos.cloudapp2.core.db.dao.AuthenticationDAO
import de.domjos.cloudapp2.core.db.dao.CalendarEventDAO
import de.domjos.cloudapp2.core.db.dao.ContactDAO
import de.domjos.cloudapp2.core.db.dao.ToDoItemDAO
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ExportViewModel @Inject constructor(
    private val contactDAO: ContactDAO,
    private val calendarEventDAO: CalendarEventDAO,
    private val toDoItemDAO: ToDoItemDAO,
    private val authenticationDAO: AuthenticationDAO
): LogViewModel() {
    val extensions: StateFlow<List<String>>
        field = MutableStateFlow(listOf<String>())
    val types: StateFlow<List<String>>
        field = MutableStateFlow(listOf<String>())

    private var ext: String = ""
    private var type: String = ""
    private val exportBuilder = mutableListOf<ExportBuilder>()

    val progress = MutableLiveData<String>()

    fun initBuilder(context: Context) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                exportBuilder.add(CSVExportBuilder(context))
                exportBuilder.add(HTMLExportBuilder(context))
                exportBuilder.add(ICSExportBuilder(context))
                exportBuilder.add(JSONExportBuilder(context))
                exportBuilder.add(MDExportBuilder(context))
                exportBuilder.add(PDFExportBuilder(context))
                exportBuilder.add(VCFExportBuilder(context))

                val extensions = mutableListOf<String>()
                exportBuilder.forEach { builder ->
                    extensions.addAll(builder.getExtension())
                    builder.setUpdateLabel { progress.postValue(it) }
                }
                this@ExportViewModel.extensions.value = extensions
            } catch (ex: Exception) {
                printException(ex, this)
            }
        }
    }

    fun getTypes(extension: String) {
        this.ext = extension
        viewModelScope.launch(Dispatchers.IO) {
            try {
                exportBuilder.forEach { builder ->
                    if(builder.getExtension().contains(ext)) {
                        types.value = builder.getSupportedTypes()
                    }
                }
            } catch (ex: Exception) {
                printException(ex, this)
            }
        }
    }

    fun doExport(type: String, name: String, open: Boolean = false, overwrite: Boolean, id: Long?) {
        this.type = type
        viewModelScope.launch(Dispatchers.IO) {
            try {
                exportBuilder.forEach { builder ->
                    if(builder.getExtension().contains(ext)) {
                        builder.setOverWrite(overwrite)
                        builder.generatePath(name, ext)
                        builder.initData(contactDAO, calendarEventDAO, toDoItemDAO, authenticationDAO)
                        val path = builder.doExport(id, type, open, overwrite)
                        printMessage(path, this)
                    }
                }
            } catch (ex: Exception) {
                printException(ex, this)
            }
        }
    }
}