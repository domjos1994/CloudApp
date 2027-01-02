/*
 * Copyright (c) 2025 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.features.note.screens

import android.content.res.Configuration.UI_MODE_NIGHT_NO
import android.content.res.Configuration.UI_MODE_NIGHT_YES
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.constraintlayout.compose.ConstraintLayout
import androidx.constraintlayout.compose.Dimension
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.domjos.cloudapp2.core.ui.ui.theme.CloudAppTheme
import de.domjos.cloudapp2.core.db.model.notes.Note
import de.domjos.cloudapp2.core.ui.R
import de.domjos.cloudapp2.core.ui.dialogs.CADeleteDialog
import de.domjos.cloudapp2.core.ui.model.CAActionItem
import de.domjos.cloudapp2.core.ui.components.CAFilterElement
import de.domjos.cloudapp2.core.ui.model.CAListItem
import de.domjos.cloudapp2.core.ui.components.CAListView
import de.domjos.cloudapp2.core.ui.components.CARTEEditor
import de.domjos.cloudapp2.core.ui.model.CAListViewConfig
import de.domjos.cloudapp2.core.ui.model.CAToolbarItem
import de.domjos.cloudapp2.features.note.dialogs.NoteDialog

@Composable
fun NotesScreen(
    viewModel: NotesViewModel = hiltViewModel(),
    onSyncFinished: (() -> Unit) -> Unit,
    colorBackground: Color,
    colorForeground: Color,
    id: Int
) {
    val notes by viewModel.notes.collectAsStateWithLifecycle()
    val categories by viewModel.categories.collectAsStateWithLifecycle()
    val category by viewModel.category.collectAsStateWithLifecycle()
    val loading by viewModel.loading.collectAsStateWithLifecycle()
    val context = LocalContext.current

    val painter = painterResource(R.drawable.baseline_note_24)
    val painterFav = painterResource(R.drawable.outline_info_24)

    LaunchedEffect(Unit) {
        onSyncFinished {
            viewModel.reload(category, context)
        }
    }

    NotesScreen(
        notes = notes,
        categories = categories,
        category = category,
        loading = loading,
        onReload = {viewModel.reload(it, context)},
        items = notes.map { note ->
            CAListItem(
                id = note.id.toString(),
                title = note.title,
                description = note.category,
                painter = if (note.favorite) painterFav else painter
            )
        },
        onSaveClick = {viewModel.save(it, context)},
        onDeleteClick = {viewModel.delete(it, context)},
        onCopy = viewModel::copy,
        colorBackground = colorBackground,
        colorForeground = colorForeground,
        id = id
    )
}


@Composable
fun NotesScreen(
    notes: List<Note>,
    categories: Map<String, Int>,
    category: String?,
    loading: Boolean,
    items: List<CAListItem>,
    onReload: (String?) -> Unit,
    onSaveClick: (Note) -> Unit,
    onCopy: (Note) -> Note,
    onDeleteClick: (Note) -> Unit,
    colorBackground: Color,
    colorForeground: Color,
    id: Int
) {

    var searchId by remember { mutableIntStateOf(id) }
    val showDialog =  remember { mutableStateOf(id == 0) }
    val showDeleteDialog = remember { mutableStateOf(false) }
    var selectedItem by remember { mutableStateOf<Note?>(null) }
    val selectedCategory = remember { mutableStateOf<String?>("") }

    LaunchedEffect(searchId) {
        if(searchId != -1) {
            selectedItem = notes.find { it.id.toInt() == searchId }
        }
    }

    if(showDialog.value) {
        NoteDialog(
            note = selectedItem,
            setShowDialog = { showDialog.value = it },
            onSaveClick = {
                selectedItem = it
                onSaveClick(selectedItem!!)
                showDialog.value = false
            },
            onDeleteClick = {
                selectedItem = it
                showDeleteDialog.value = true
                showDialog.value = false
            },
            colorBackground = colorBackground,
            colorForeground = colorForeground
        )
    }
    if(showDeleteDialog.value) {
        CADeleteDialog({showDeleteDialog.value = it}, {
            onDeleteClick(selectedItem!!)
            selectedItem = null
        })
    }

    LaunchedEffect(selectedCategory.value) {
        onReload(selectedCategory.value)
    }

    ConstraintLayout(modifier = Modifier.fillMaxSize()) {
        val (list) = createRefs()

        Column(modifier = Modifier
            .constrainAs(list) {
                top.linkTo(parent.top)
                start.linkTo(parent.start)
                end.linkTo(parent.end)
                bottom.linkTo(parent.bottom)
                height = Dimension.fillToConstraints
                width = Dimension.fillToConstraints
            }) {

            val map = mutableMapOf<String, @Composable ((Boolean) -> Unit, (String) -> Unit) -> Unit>()
            categories.filter { it.key.isNotEmpty() }.forEach { (c, number) ->
                map[c] = { isFiltered, updateFilter ->
                    CAFilterElement(
                        selectedFilter = category ?: "",
                        count = number,
                        title = c,
                        colorForeground = colorForeground,
                        isFiltered = isFiltered,
                        updateFilter = {
                            selectedCategory.value = it
                            updateFilter(it)
                        }
                    )
                }
            }

            CAListView(
                items = items,
                loading = loading,
                onLoadList = {},
                onLoadDetails = { element ->
                    selectedItem = notes.find { it.id.toString() == element.id }
                    selectedItem ?: Note(0L, "", "")
                },
                colorBackground = colorBackground,
                colorForeground = colorForeground,
                selectedId = if(searchId == 0) "-1L" else "${searchId.toLong()}",
                contextMenu = listOf(
                    CAActionItem(
                        name = stringResource(R.string.sys_list_edit),
                        icon = Icons.Default.Edit,
                        action = { listItem ->
                            searchId = -1
                            val note = notes.find { it.id.toString() == listItem.id }
                            if (note != null) {
                                selectedItem = note
                                showDialog.value = true
                                true
                            } else {
                                false
                            }
                        }
                    ),
                    CAActionItem(
                        name = stringResource(R.string.sys_list_copy),
                        painter = painterResource(R.drawable.outline_content_copy_24),
                        action = { listItem ->
                            searchId = -1
                            val note = notes.find { it.id.toString() == listItem.id }
                            if (note != null) {
                                selectedItem = onCopy(note)
                                showDialog.value = true
                                true
                            } else {
                                false
                            }
                        }
                    ),
                    CAActionItem(
                        name = stringResource(R.string.sys_list_delete),
                        icon = Icons.Default.Delete,
                        action = { listItem ->
                            searchId = -1
                            val note = notes.find { it.id.toString() == listItem.id }
                            if (note != null) {
                                selectedItem = note
                                showDeleteDialog.value = true
                                true
                            } else {
                                false
                            }
                        },
                    )
                ),
                toolbarMenu = listOf(
                    CAToolbarItem(
                        name = "Add",
                        icon = Icons.Default.Add,
                        action = {
                            searchId = -1
                            selectedItem = null
                            showDialog.value = true
                            true
                        },
                        default = true
                    )
                ),
                detailsPane = { note ->
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(40.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center) {

                            Text(note.title, fontSize = 32.sp, fontWeight = FontWeight.Bold, color = colorForeground)
                        }
                        HorizontalDivider(thickness = 1.dp, color = colorForeground)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .wrapContentHeight()
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center) {


                            CARTEEditor(
                                value = note.content,
                                onValueChange = {},
                                isReadOnly = true,
                                colorForeground = colorForeground,
                                colorBackground = colorBackground,
                                modifier = Modifier.fillMaxSize()
                                    .verticalScroll(rememberScrollState())
                            )
                        }
                    }
                },
                config = CAListViewConfig(customFilter = true),
                filters = map
            )
        }
    }
}

@Composable
@Preview(uiMode = UI_MODE_NIGHT_NO)
@Preview(uiMode = UI_MODE_NIGHT_YES)
fun NotesScreenPreview() {
    CloudAppTheme {
        val items = listOf(fake(1), fake(2), fake(3))

        NotesScreen(
            notes = items,
            loading = false,
            categories = mapOf(),
            category = "",
            onReload = {},
            items = items.map { CAListItem("", it.title, it.category) },
            onSaveClick = {},
            onCopy = {it},
            onDeleteClick = {},
            colorBackground = Color.Blue,
            colorForeground = Color.White,
            id = 0
        )
    }
}

fun fake(id: Long): Note {
    return Note(
        id, "Hello, this is a very long test $id",
        "This is a test! $id", "test $id", false, 0
    )
}