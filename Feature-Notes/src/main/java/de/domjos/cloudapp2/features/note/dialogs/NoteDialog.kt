/*
 * Copyright (c) 2025 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.features.note.dialogs

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewScreenSizes
import androidx.compose.ui.unit.dp
import com.mikepenz.markdown.m3.Markdown
import com.mikepenz.markdown.m3.markdownColor
import de.domjos.cloudapp2.core.ui.dialogs.CADialogWrapper
import de.domjos.cloudapp2.core.ui.R
import de.domjos.cloudapp2.core.ui.helper.Validator
import de.domjos.cloudapp2.core.ui.ui.theme.CloudAppTheme
import de.domjos.cloudapp2.features.note.screens.fake
import de.domjos.cloudapp2.core.db.model.notes.Note

@Composable
fun NoteDialog(
    note: Note?,
    setShowDialog: (Boolean) -> Unit,
    onSaveClick: (Note) -> Unit,
    onDeleteClick: (Note) -> Unit,
    colorForeground: Color,
    colorBackground: Color) {

    val id by remember { mutableLongStateOf(note?.id ?: 0L) }
    val noteId by remember { mutableLongStateOf(note?.noteId ?: -1L) }
    var title by remember { mutableStateOf(note?.title ?: "") }
    var isValidTitle by remember { mutableStateOf(note?.title?.isNotEmpty() == true) }
    var category by remember { mutableStateOf(note?.category ?: "") }
    var content by remember { mutableStateOf(note?.content ?: "") }
    var isValidContent by remember { mutableStateOf(note?.content?.isNotEmpty() == true) }
    var favorite by remember { mutableStateOf(note?.favorite ?: false) }

    CADialogWrapper(
        stringResource(R.string.notes),
        onShowDialog = setShowDialog,
        onSave = {
            val tmp = Note(
                id = id,
                title = title,
                content = content,
                category = category,
                favorite = favorite,
                deleted = 0,
                noteId = noteId
            )
            onSaveClick(tmp)
        },
        colorBackground = colorBackground,
        colorForeground = colorForeground,
        enabled = isValidTitle && isValidContent,
        buttons = { scheme ->
            IconButton(
                onClick = {
                    val tmp = Note(id, content, title, category, favorite, 0)
                    onDeleteClick(tmp)
                },
                enabled = id != 0L,
                colors = scheme) {
                Icon(
                    Icons.Filled.Delete,
                    "Delete $title",
                    Modifier.width(60.dp).height(60.dp))
            }
        }
    ) { scheme ->
        Row {
            OutlinedTextField(
                value = title,
                onValueChange = {
                    title = it
                    isValidTitle = Validator.check(false, 3, 255, it)
                },
                label = { Text(stringResource(id = R.string.notes_title)) },
                modifier = Modifier.fillMaxWidth(),
                isError = !isValidTitle,
                colors = scheme
            )
        }
        Row {
            OutlinedTextField(
                value = category,
                onValueChange = {
                    category = it
                },
                label = {Text(stringResource(id = R.string.notes_category))},
                modifier = Modifier.fillMaxWidth(),
                colors = scheme
            )
        }
        Row {
            OutlinedTextField(
                value = content,
                onValueChange = {
                    content = it
                    isValidContent = Validator.check(false, 3, 50000, it)
                },
                label = {Text(stringResource(id = R.string.notes_content))},
                modifier = Modifier.fillMaxWidth(),
                isError = !isValidContent,
                colors = scheme
            )
        }
        Row(modifier = Modifier
            .wrapContentHeight()
            .padding(top = 5.dp)
            .border(1.dp, colorForeground)) {
            Markdown(
                content = content,
                modifier =
                    Modifier.padding(2.dp).height(250.dp)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                colors = markdownColor(text = colorForeground)
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically) {
            Checkbox(
                checked = favorite,
                onCheckedChange = {
                    favorite = it
                },
                colors = CheckboxDefaults.colors(
                    checkedColor = colorForeground,
                    uncheckedColor = colorForeground,
                    checkmarkColor = colorBackground
                )
            )
            Text(stringResource(R.string.notes_favorite), color = colorForeground)
        }
    }
}

@Composable
@PreviewScreenSizes
@PreviewFontScale
private fun NotesDialogPreview() {
    CloudAppTheme {
        NoteDialog(fake(1), {}, {}, {}, Color.White, Color.Blue)
    }
}