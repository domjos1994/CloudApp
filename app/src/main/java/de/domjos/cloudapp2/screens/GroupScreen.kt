/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.FloatingToolbarDefaults.ScreenOffset
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.core.graphics.toColorInt
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.domjos.cloudapp2.R
import de.domjos.cloudapp2.core.dav.model.Group
import de.domjos.cloudapp2.core.ui.model.CAToolbarItem
import de.domjos.cloudapp2.core.ui.dialogs.CADialogWrapper
import de.domjos.cloudapp2.core.ui.components.CAToolbar
import de.domjos.cloudapp2.core.ui.effects.rememberCAShimmerBrush
import de.domjos.cloudapp2.core.ui.extensions.isColorValid
import de.domjos.cloudapp2.core.ui.extensions.toColor
import de.domjos.cloudapp2.core.ui.helper.ConnectivityViewModel
import de.domjos.cloudapp2.core.ui.ui.theme.CloudAppTheme
import com.github.skydoves.colorpicker.compose.HsvColorPicker
import com.github.skydoves.colorpicker.compose.rememberColorPickerController
import de.domjos.cloudapp2.core.ui.extensions.toColorString

@Composable
fun GroupScreen(
    viewModel: GroupScreenViewModel = hiltViewModel(),
    colorForeground: Color,
    colorBackground: Color
) {
    val groups by viewModel.groups.collectAsStateWithLifecycle()
    val loading by viewModel.loading.collectAsStateWithLifecycle()

    val showDialog = remember { mutableStateOf(false) }
    val group = remember { mutableStateOf<Group?>(null) }

    val owner = LocalLifecycleOwner.current
    val context = LocalContext.current

    ConnectivityViewModel.Init(viewModel)

    if(showDialog.value) {
        DavGroupDialog(
            onShowDialog = { showDialog.value = it },
            group = group.value,
            onSave = { viewModel.insertOrUpdateGroup(it!!) },
            onDelete = { viewModel.deleteGroup(it!!) },
            colorForeground = colorForeground,
            colorBackground = colorBackground
        )
    }

    if(!viewModel.error.hasObservers()) {

        viewModel.error.observe(owner) {
            if (it != null) {
                Toast.makeText(context, it.message, Toast.LENGTH_LONG).show()
                viewModel.error.postValue(null)
            }
        }
    }

    GroupList(
        groups = groups,
        loading = loading,
        onEdit = {
            group.value = it
            showDialog.value = true
        },
        colorBackground = colorBackground,
        colorForeground = colorForeground
    )
}

@Composable
fun GroupList(
    groups: List<Group>,
    loading: Boolean,
    onEdit: (Group?) -> Unit,
    colorForeground: Color,
    colorBackground: Color
) {
    Box(modifier = Modifier.fillMaxWidth().background(colorBackground)) {
        LazyColumn(
            modifier = Modifier.fillMaxSize()) {
            if(loading) {
                items(10) {
                    Box(
                        modifier = Modifier.fillMaxWidth().height(50.dp).padding(2.dp)
                            .background(rememberCAShimmerBrush(), RoundedCornerShape(5.dp))
                    )
                }
            } else {
                items(groups) { group ->
                    GroupItem(
                        group = group,
                        onEdit = {onEdit(it)},
                        colorForeground = colorForeground,
                        colorBackground = colorBackground
                    )
                }
            }
        }

        CAToolbar(
            expanded = true,
            item = null,
            actions =
                listOf(
                    CAToolbarItem(
                        name = "add",
                        icon = Icons.Default.Add,
                        action = {
                            onEdit(null)
                            true
                        },
                        default = true
                    )
                ),
            colorForeground = colorForeground,
            colorBackground = colorBackground,
            modifier = Modifier.align(Alignment.BottomCenter).offset(y = -ScreenOffset).zIndex(1f)
        )
    }
}

@Composable
fun GroupItem(
    group: Group,
    onEdit: (Group) -> Unit,
    colorForeground: Color,
    colorBackground: Color) {


    Row(modifier = Modifier
        .height(50.dp)
        .fillMaxWidth()
        .background(colorBackground)) {

        Column(
            modifier = Modifier
                .padding(2.dp)
                .height(46.dp)
                .weight(1f),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center) {

            val color = try {
                Color(group.color.toColorInt())
            } catch (_: Exception) { colorForeground }

            Icon(
                imageVector = Icons.AutoMirrored.Default.List,
                contentDescription = group.name,
                tint = color
            )
        }
        Column(
            modifier = Modifier
                .padding(2.dp)
                .height(46.dp)
                .weight(9f)) {

            Row {
                Text(
                    text = group.label,
                    fontWeight = FontWeight.Bold,
                    color = colorForeground,
                    modifier = Modifier.basicMarquee()
                )
            }
            HorizontalDivider(thickness = 1.dp, color = colorForeground)
            Row(modifier = Modifier.padding(1.dp)) {
                if(group.writeContent) {
                    Icon(
                        painter = painterResource(R.drawable.baseline_lock_open_24),
                        contentDescription = group.name,
                        tint = colorForeground
                    )
                } else {
                    Icon(
                        painter = painterResource(R.drawable.baseline_lock_outline_24),
                        contentDescription = group.name,
                        tint = colorForeground
                    )
                }
                VerticalDivider(thickness = 1.dp, color = colorForeground)
                if(group.isContact) {
                    Icon(
                        imageVector = Icons.Default.Person,
                        contentDescription = group.name,
                        tint = colorForeground
                    )
                }
                if(group.isEvent) {
                    Icon(
                        imageVector = Icons.Default.DateRange,
                        contentDescription = group.name,
                        tint = colorForeground
                    )
                }
                if(group.isToDo) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = group.name,
                        tint = colorForeground
                    )
                }
            }
        }
        Column(
            modifier = Modifier
                .padding(2.dp)
                .height(46.dp)
                .weight(1f),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center) {

            IconButton(
                onClick = {onEdit(group)},
                enabled = group.write,
                colors = IconButtonDefaults.iconButtonColors(
                    containerColor = colorBackground,
                    contentColor = colorForeground
                )
            ) {
                Icon(
                    imageVector = Icons.Default.Edit,
                    contentDescription = group.name
                )
            }
        }
    }
    HorizontalDivider(thickness = 3.dp, color = colorForeground)
}

@Composable
fun DavGroupDialog(
    onShowDialog: (Boolean) -> Unit,
    group: Group? = null,
    onSave: (Group?) -> Unit,
    onDelete: (Group?) -> Unit,
    colorForeground: Color,
    colorBackground: Color
) {
    var title by remember { mutableStateOf(TextFieldValue(group?.label ?: "")) }
    var titleValid by remember { mutableStateOf(title.text.isNotEmpty()) }
    var color by remember { mutableStateOf(TextFieldValue(group?.color ?: "")) }
    var colorValid by remember { mutableStateOf(color.text.isColorValid() || color.text.isEmpty()) }
    var todo by remember { mutableStateOf(group?.isToDo ?: false) }
    var event by remember { mutableStateOf(group?.isEvent ?: false) }
    var contact by remember { mutableStateOf(group?.isContact ?: false) }



    CADialogWrapper(
        title = if(group != null) stringResource(R.string.group_title_update_generic) else stringResource(R.string.group_title_insert_generic),
        onShowDialog = onShowDialog,
        onSave = {
            val newGroup = Group(
                name = group?.name ?: title.text.replace(" ", "_").replace("-", "_"),
                label = title.text,
                color = color.text,
                path = group?.path ?: "",
                pathContacts = group?.pathContacts ?: ""
            ).apply {
                isEvent = event
                isContact = contact
                isToDo = todo
                write = group?.write ?: true
                writeContent = group?.writeContent ?: true
            }
            onSave(newGroup)
            onShowDialog(false)
        },
        onCancel = {
            onShowDialog(false)
        },
        colorBackground = colorBackground,
        colorForeground = colorForeground,
        enabled = titleValid && colorValid,
        buttons = { colors ->
            if(group != null) {
                IconButton(
                    onClick = {
                        onDelete(group)
                        onShowDialog(false)
                    },
                    colors = colors
                ) {
                    Icon(Icons.Default.Delete, "Delete ${group.label}")
                }
            }
        }
    ) { scheme ->
        Row(modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(
                value = title,
                onValueChange = { change ->
                    title = change
                    titleValid = change.text.isNotEmpty()
                },
                label = { Text(stringResource(de.domjos.cloudapp2.core.ui.R.string.bookmarks_folder_title))},
                colors = scheme,
                isError = !titleValid
            )
        }

        var showColorPicker by remember { mutableStateOf(false) }
        val controller = rememberColorPickerController()
        var colorPickerValue by remember { mutableStateOf(Color.Transparent) }
        if(showColorPicker) {
            CADialogWrapper(
                title = stringResource(de.domjos.cloudapp2.core.ui.R.string.todos_list_color),
                onShowDialog = { showColorPicker = it },
                onSave = {
                    color = TextFieldValue(colorPickerValue.toColorString())
                    showColorPicker = false
                },
                colorBackground = colorBackground,
                colorForeground = colorForeground
            ) {
                HsvColorPicker(
                    modifier = Modifier.fillMaxWidth().height(300.dp),
                    controller = controller,
                    onColorChanged = { ce ->
                        colorPickerValue = ce.color
                    },
                    initialColor = colorPickerValue
                )
            }
        }

        Row(modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(
                value = color,
                onValueChange = { change ->
                    color = change
                    colorValid = change.text.isColorValid() || change.text.isEmpty()
                },
                label = { Text(stringResource(de.domjos.cloudapp2.core.ui.R.string.todos_list_color))},
                trailingIcon = {
                    if(color.text.isColorValid()) {
                        Row(
                            modifier = Modifier.width(30.dp).height(30.dp)
                                .background(color.text.toColor())
                                .clickable {
                                    colorPickerValue = color.text.toColor()
                                    showColorPicker = true
                                },
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {}
                    } else {
                        Row(
                            modifier = Modifier.width(30.dp).height(30.dp)
                                .background(Color.Black)
                                .clickable {
                                    colorPickerValue = color.text.toColor()
                                    showColorPicker = true
                                },
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {}
                    }
                },
                colors = scheme,
                isError = !colorValid
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth().height(30.dp)) {
            Column(
                modifier = Modifier.height(30.dp),
                verticalArrangement = Arrangement.Center
            ) {
                Checkbox(
                    checked = todo,
                    onCheckedChange = { todo = it },
                    colors = CheckboxDefaults.colors(
                        checkedColor = colorForeground,
                        uncheckedColor = colorForeground,
                        checkmarkColor = colorBackground
                    )
                )
            }
            Column(
                modifier = Modifier.height(30.dp),
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = "todo",
                    tint = colorForeground
                )
            }
            Column(
                modifier = Modifier.height(30.dp),
                verticalArrangement = Arrangement.Center
            ) {
                Checkbox(
                    checked = event,
                    onCheckedChange = { event = it },
                    colors = CheckboxDefaults.colors(
                        checkedColor = colorForeground,
                        uncheckedColor = colorForeground,
                        checkmarkColor = colorBackground
                    )
                )
            }
            Column(
                modifier = Modifier.height(30.dp),
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Default.DateRange,
                    contentDescription = "event",
                    tint = colorForeground
                )
            }
            Column(
                modifier = Modifier.height(30.dp),
                verticalArrangement = Arrangement.Center
            ) {
                Checkbox(
                    checked = contact,
                    onCheckedChange = { contact = it },
                    colors = CheckboxDefaults.colors(
                        checkedColor = colorForeground,
                        uncheckedColor = colorForeground,
                        checkmarkColor = colorBackground
                    )
                )
            }
            Column(
                modifier = Modifier.height(30.dp),
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Person,
                    contentDescription = "person",
                    tint = colorForeground
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun GroupItemPreview() {
    val group = Group(name = "test", label = "test", color = "#ffffff").apply {
        write = true
        writeContent = true
        isEvent = true
        isToDo = true
        isContact = true
    }

    CloudAppTheme {
        Column(modifier = Modifier.fillMaxSize()) {
            GroupItem(
                group = group,
                onEdit = {},
                colorForeground = Color.White,
                colorBackground = Color.Blue
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
fun GroupListPreview() {
    val group = Group(name = "test", label = "test", color = "#ffffff").apply {
        write = true
        writeContent = true
        isEvent = true
        isToDo = true
        isContact = true
    }

    CloudAppTheme {
        GroupList(
            groups = listOf(group, group, group),
            loading = false,
            onEdit = {},
            colorForeground = Color.White,
            colorBackground = Color.Blue
        )
    }
}