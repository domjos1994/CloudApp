/*
 * Copyright (c) 2025 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.features.bookmark.dialogs

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.tooling.preview.Preview
import de.domjos.cloudapp2.core.ui.R
import de.domjos.cloudapp2.core.ui.dialogs.CADialogWrapper
import de.domjos.cloudapp2.core.ui.ui.theme.CloudAppTheme
import de.domjos.cloudapp2.core.data.model.bookmarks.Bookmark
import de.domjos.cloudapp2.core.data.model.bookmarks.Folder
import de.domjos.cloudapp2.core.ui.components.CAAutocompleteTextField

@Composable
fun BookmarkDialog(
    onShowDialog: (Boolean) -> Unit,
    bookmark: Bookmark?,
    folder: Folder?,
    tagList: List<String>,
    onSave: (Bookmark) -> Unit,
    colorForeground: Color,
    colorBackground: Color
) {
    // create title of dialog
    val header = if(bookmark == null)
        stringResource(R.string.bookmarks_bookmark_new)
    else
        stringResource(R.string.bookmarks_bookmark_edit)

    // properties

    // title-data
    var title by remember { mutableStateOf(TextFieldValue(bookmark?.title ?: "")) }
    val titleL = stringResource(R.string.bookmarks_bookmark_title).replace("*", "")
    val titlePH = stringResource(R.string.bookmarks_bookmark_title_description)

    // url-data
    var url by remember { mutableStateOf(TextFieldValue(bookmark?.url ?: "")) }
    val urlChecker: (String) -> Boolean = { url ->
        val p = "^https?://(?:www\\.)?[-a-zA-Z0-9@:%._+~#=]{1,256}\\.[a-zA-Z0-9()]{1,6}\\b[-a-zA-Z0-9()@:%_+.~#?&/=]*$".toRegex()
        p.matches(url)
    }
    var urlValid by remember { mutableStateOf(urlChecker(url.text)) }
    val urlL = stringResource(R.string.bookmarks_bookmark_url)
    val urlPH = stringResource(R.string.bookmarks_bookmark_url_description)
    val urlInv = stringResource(R.string.bookmarks_bookmark_url_invalid)

    // description-data
    var description by remember { mutableStateOf(TextFieldValue(bookmark?.description ?: "")) }
    var descriptionValid by remember { mutableStateOf(description.text.length <= 5000) }
    val descriptionL = stringResource(R.string.bookmarks_bookmark_description)
    val descriptionPH = stringResource(R.string.bookmarks_bookmark_description_description)
    val descriptionInv = stringResource(R.string.bookmarks_bookmark_description_invalid)

    // tags-data
    var tags by remember { mutableStateOf(TextFieldValue(bookmark?.tags ?: "")) }
    val tagsChecker: (String) -> Boolean = { tags ->
        val p = "^[\\D,\\s]*$".toRegex()
        p.matches(tags)
    }
    var tagsValid by remember { mutableStateOf(tagsChecker(tags.text)) }
    val tagsL = stringResource(R.string.bookmarks_bookmark_tags)


    CADialogWrapper(
        title = header,
        onShowDialog = onShowDialog,
        onSave = {
            val b = Bookmark(
                id = bookmark?.id ?: 0L,
                title = title.text,
                description = description.text,
                url = url.text,
                tags = tags.text,
                restId = bookmark?.restId ?: 0
            )
            b.parent = folder
            onSave(b)
            onShowDialog(false)
        },
        onCancel = {
            onShowDialog(false)
        },
        colorBackground = colorBackground,
        colorForeground = colorForeground,
        enabled = urlValid && descriptionValid && tagsValid,
        canCancel = true,
        buttons = {}
    ) { colors ->
        Row {
            // TextField for Title
            OutlinedTextField(
                value = title,
                onValueChange = { newVal ->
                    title = newVal
                },
                label = {
                    Text(text = titleL, fontWeight = FontWeight.Bold, color = colorForeground)
                },
                placeholder = {
                    Text(text = titlePH, color = colorForeground)
                },
                colors = colors,
                modifier = Modifier.fillMaxWidth()
            )
        }

        Row {
            // TextField for Url
            OutlinedTextField(
                value = url,
                onValueChange = { newVal ->
                    url = newVal
                    urlValid = urlChecker(newVal.text)
                },
                label = {
                    Text(text = urlL, fontWeight = FontWeight.Bold, color = colorForeground)
                },
                placeholder = {
                    Text(text = urlPH, color = colorForeground)
                },
                supportingText = {
                    if(!urlValid) {
                        Text(text = urlInv, color = Color.Red)
                    }
                },
                isError = !urlValid,
                colors = colors,
                modifier = Modifier.fillMaxWidth()
            )
        }

        Row {
            // TextField for description
            OutlinedTextField(
                value = description,
                onValueChange = { newVal ->
                    description = newVal
                    descriptionValid = newVal.text.length <= 5000
                },
                label = {
                    Text(text = descriptionL, fontWeight = FontWeight.Bold, color = colorForeground)
                },
                placeholder = {
                    Text(text = descriptionPH, color = colorForeground)
                },
                supportingText = {
                    if(!descriptionValid) {
                        Text(text = descriptionInv, color = Color.Red)
                    }
                },
                isError = !descriptionValid,
                colors = colors,
                modifier = Modifier.fillMaxWidth()
            )
        }

        Row {
            CAAutocompleteTextField(
                value = tags,
                onValueChange = { newVal ->
                    tags = newVal
                    tagsValid = tagsChecker(newVal.text)
                },
                initValues = tagList,
                multi = true,
                label = {
                    Text(text = tagsL, fontWeight = FontWeight.Bold, color = colorForeground)
                },
                onAutoCompleteChange = { newVal ->
                    val lastItem = newVal.text.split(",")[newVal.text.split(",").size - 1].trim()
                    tagList.filter { it.contains(lastItem) }
                },
                modifier = Modifier.fillMaxWidth(),
                isError = !tagsValid,
                colors = colors
            )
        }
    }
}

@Preview
@Composable
private fun BookmarkDialogPreview() {
    CloudAppTheme {
        val bookmark = Bookmark(
            title = "Test",
            url = "http://google.com",
            description = "Test",
            tags = "test, test"
        )

        BookmarkDialog(
            onShowDialog = {},
            bookmark = bookmark,
            folder = null,
            tagList = listOf(),
            onSave = {},
            colorForeground = Color.White,
            colorBackground = Color.Blue
        )
    }
}

@Preview
@Composable
private fun NewBookmarkDialogPreview() {
    CloudAppTheme {

        BookmarkDialog(
            onShowDialog = {},
            bookmark = null,
            folder = null,
            tagList = listOf(),
            onSave = {},
            colorForeground = Color.White,
            colorBackground = Color.Blue
        )
    }
}