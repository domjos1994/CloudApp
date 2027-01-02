/*
 * Copyright (c) 2025 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

@file:Suppress("LocalVariableName")

package de.domjos.cloudapp2.features.data.screens

import android.annotation.SuppressLint
import android.content.Context
import android.database.Cursor
import android.graphics.Bitmap
import android.net.Uri
import android.provider.OpenableColumns
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.domjos.cloudapp2.core.ui.R
import de.domjos.cloudapp2.core.ui.dialogs.CADialogWrapper
import de.domjos.cloudapp2.core.ui.views.CANoAuthenticationItem
import de.domjos.cloudapp2.core.ui.dialogs.CADeleteDialog
import de.domjos.cloudapp2.core.ui.helper.ConnectivityViewModel
import de.domjos.cloudapp2.core.ui.helper.ConnectionState
import de.domjos.cloudapp2.core.ui.helper.connectivityState
import de.domjos.cloudapp2.core.data.Settings
import de.domjos.cloudapp2.features.data.dialogs.ShareDialog
import de.domjos.cloudapp2.core.rest.model.shares.InsertShare
import de.domjos.cloudapp2.core.rest.model.shares.Permissions
import de.domjos.cloudapp2.core.dav.model.web.Share
import de.domjos.cloudapp2.core.rest.model.shares.Types
import de.domjos.cloudapp2.core.dav.model.web.Item
import java.io.File
import java.io.InputStream
import de.domjos.cloudapp2.features.data.dialogs.FolderDialog
import de.domjos.cloudapp2.features.data.dialogs.PublicShareDialog
import de.domjos.cloudapp2.features.data.viewer.FileViewer
import de.domjos.cloudapp2.features.data.viewer.ImageViewer
import de.domjos.cloudapp2.features.data.viewer.MarkDownViewer
import de.domjos.cloudapp2.features.data.viewer.PDFViewer
import de.domjos.cloudapp2.features.data.viewer.VideoViewer
import kotlinx.coroutines.ExperimentalCoroutinesApi
import java.text.SimpleDateFormat
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.Preferences
import de.domjos.cloudapp2.core.ui.model.CAActionItem
import de.domjos.cloudapp2.core.ui.components.CAFilterElement
import de.domjos.cloudapp2.core.ui.model.CAListItem
import de.domjos.cloudapp2.core.ui.components.CAListView
import de.domjos.cloudapp2.core.ui.extensions.bytesToHumanReadableSize
import de.domjos.cloudapp2.core.ui.model.CAListViewConfig
import de.domjos.cloudapp2.core.ui.model.CAToolbarItem
import de.domjos.cloudapp2.features.data.dialogs.FileDialog


@SuppressLint("StateFlowValueCalledInComposition")
@Composable
fun DataScreen(
    viewModel: DataViewModel = hiltViewModel(),
    colorBackground: Color,
    colorForeground: Color,
    toAuths: () -> Unit,
    onBreadCrumbChange: (String) -> Unit,
    searchPath: String?
) {

    val items by viewModel.items.collectAsStateWithLifecycle()
    val parentItem by viewModel.item.collectAsStateWithLifecycle()
    val loading by viewModel.loading.collectAsStateWithLifecycle()
    val path by viewModel.path.collectAsStateWithLifecycle()

    ConnectivityViewModel.Init(viewModel)

    LaunchedEffect(path, searchPath) {
        if(searchPath != null && searchPath != "") {
            viewModel.openFolder(searchPath)
        }
        onBreadCrumbChange(pathToHumanReadableText(path))
    }

    val onClick = {item: Item?, o: () -> Unit ->
        val element = item ?: parentItem

        if(element?.name == ".." && parentItem != null) {
            element.canCreate = parentItem!!.canCreate
            element.canMove = parentItem!!.canMove
            element.canDelete = parentItem!!.canDelete
            element.canShare = parentItem!!.canShare
            element.canUpdate = parentItem!!.canUpdate
            element.canRead = parentItem!!.canRead
        }

        if(element != null) {
            viewModel.openElement(element) {
                o()
            }
        } else {
            viewModel.reload {}
            o()
        }
    }

    val download = {items: List<Item> ->
        val files = items.filter { item ->
            !item.directory && item.name != ".."
        }
        viewModel.downloadFiles(files)
    }

    val clipboardManager = LocalClipboard.current

    DataScreen(
        items = items,
        loading = loading,
        parentItem = parentItem,
        hasAuths = viewModel.hasAuthentications(),
        toAuths = toAuths,
        colorBackground = colorBackground,
        colorForeground = colorForeground,
        onClick = {a, b -> onClick(a, b)},
        download = download,
        onExists = { item: Item -> viewModel.exists(item) },
        onDelete = { item: Item -> viewModel.deleteFolder(item)},
        onCreateFolder = { item: Item?, data: String -> viewModel.createOrUpdateFolder(item, data)},
        uploadFile = {name, stream ->
            viewModel.createFile(name, stream)
        },
        onInsertShare = {share: InsertShare, onFinish: (Share?) -> Unit ->
            viewModel.insertShare(share) { res ->
                onFinish(res)
                viewModel.reload()
            }
        },
        copyStringToClipBoard = { data ->
            viewModel.setClipBoard(data, clipboardManager)
        },
        getImage = {viewModel.getImage(it)},
        loadUnknownFile = {
            viewModel.loadElement(it)
        },
        openElement = viewModel::openElement,
        getSetting = viewModel::getSetting,
        onCopyOrPasteElement = {item, copy ->
            viewModel.copyOrMove(item, copy)
        },
        openTextContent = viewModel::openTextContent,
        saveTextFile = viewModel::saveTextFile,
        saveImageFile = viewModel::saveImageFile
    )
}

@Composable
fun DataDialog(
    onShowDialog: (Boolean) -> Unit,
    onFinish: (String) -> Unit,
    viewModel: DataViewModel = hiltViewModel(),
    colorBackground: Color,
    colorForeground: Color
) {
    ConnectivityViewModel.Init(viewModel)

    val items by viewModel.items.collectAsStateWithLifecycle()
    val parentItem by viewModel.item.collectAsStateWithLifecycle()
    val loading by viewModel.loading.collectAsStateWithLifecycle()

    var path by remember { mutableStateOf(viewModel.path.value) }

    val onClick = {item: Item?, o: () -> Unit ->
        val element = item ?: parentItem

        if(element != null) {
            viewModel.openElement(element) {
                path = element.path
            }
        } else {
            viewModel.reload {}
            o()
        }
    }

    CADialogWrapper(
        title = "Share",
        onShowDialog = onShowDialog,
        onSave = {
            onFinish(path)
            onShowDialog(false)
        },
        onCancel = {
            onShowDialog(false)
        },
        scrollable = false,
        colorForeground = colorForeground,
        colorBackground = colorBackground
    ) {

        Column {

            var selected by remember { mutableStateOf<Item?>(null) }

            val dataItems = items.map { item ->
                dataItem(
                    item = item,
                    parentItem = parentItem,
                    colorBackground = colorBackground,
                    colorForeground = colorForeground,
                    onClick = { a, b ->
                        selected = a
                        onClick(a, b)
                    },
                    isDialogItem = true,
                    onExists = {true},
                    onDelete = {},
                    onInsertShare = {_,_->},
                    onShowFolderDialog = {},
                    onShowFileDialog = {},
                    copyStringToClipBoard = {},
                    readOnly = true,
                    getImage = {null},
                    onSetCopyOrMove = {_,_->},
                    onReload = {
                        onClick(parentItem) {}
                    },
                    selected = item.path == (selected?.path ?: "")
                )
            }
            CAListView(
                loading = loading,
                items = dataItems,
                onLoadList = {},
                onLoadDetails = {it},
                colorBackground = colorBackground,
                colorForeground = colorForeground,
                config = CAListViewConfig(defaultActionOnClick = true, detailsOnClick = false, detailsOnLongClick = true),
                detailsPane = null
            )
        }
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
@Composable
fun DataScreen(
    items: List<Item>,
    parentItem: Item?,
    loading: Boolean,
    hasAuths: Boolean,
    toAuths: () -> Unit,
    colorBackground: Color, colorForeground: Color,
    onClick: (Item?, () -> Unit) -> Unit,
    download: ((List<Item>) -> Unit)? = null,
    onExists: (Item) -> Boolean,
    onDelete: (Item) -> Unit,
    onCreateFolder: (Item?, String) -> Unit,
    onCopyOrPasteElement: (Item, Boolean) -> Unit,
    uploadFile: (String, InputStream) -> Unit,
    onInsertShare: (InsertShare, (Share?) -> Unit) -> Unit,
    copyStringToClipBoard: (String) -> Unit,
    getImage: (String) -> Bitmap?,
    loadUnknownFile: (String) -> Unit,
    openElement: (Item, (String) -> Unit) -> Unit,
    openTextContent: (Item, (String) -> Unit) -> Unit,
    saveTextFile: (String, String, String, String, () -> Unit) -> Unit,
    saveImageFile: (String, String, String, ByteArray, () -> Unit) -> Unit,
    getSetting: suspend (Preferences.Key<Boolean>, Boolean) -> Boolean) {

    val connection by connectivityState()
    val isConnected = connection === ConnectionState.Available

    val can_edit = parentItem?.sharedWithMe?.canUpdate() != false

    var folder by remember { mutableStateOf<Item?>(null) }
    var showFolderDialog by remember { mutableStateOf(false) }
    var file by remember { mutableStateOf<Item?>(null) }
    var showFileDialog by remember { mutableStateOf(false) }

    if(showFolderDialog) {
        FolderDialog(
            item = folder,
            showDialog = { showFolderDialog = it },
            onSave = onCreateFolder,
            colorBackground = colorBackground,
            colorForeground = colorForeground
        )
    }

    if(showFileDialog) {
        FileDialog(
            file = file,
            openTextContent = openTextContent,
            saveTextFile = saveTextFile,
            saveImageFile = saveImageFile,
            showDialog = {
                showFileDialog = it
                onClick(null) {}
            },
            colorBackground = colorBackground,
            colorForeground = colorForeground
        )
    }

    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) {item ->
        if(item != null) {
            val inputStream = context.contentResolver.openInputStream(item)
            if(inputStream!=null) {
                uploadFile(getFileName(item, context), inputStream)
            }
        }
    }

    Column(Modifier.fillMaxSize()) {
        var copyOrPasteElement by remember { mutableStateOf<Item?>(null) }
        var copyElement by remember { mutableStateOf(false) }
        var dwl by remember { mutableStateOf(false) }

        if (hasAuths) {
            val filter = remember { mutableStateOf("") }

            val filterFileCount = items.count { !it.directory }
            val filterFolderCount = items.count { it.directory && it.name != ".." }
            val filterFileTitle = stringResource(R.string.data_filter_file)
            val filterFolderTitle = stringResource(R.string.data_filter_folder)
            var filteredItems = remember { listOf<CAListItem>() }
            var filteredList = remember { listOf<Item>() }

            key(filter.value) {
                filteredList = when (filter.value) {
                    filterFileTitle -> {
                        items.filter { !it.directory }
                    }
                    filterFolderTitle -> {
                        items.filter { it.directory || it.name == ".." }
                    }
                    else -> {
                        items
                    }
                }

                filteredItems = filteredList.map { item ->
                    dataItem(
                        item = item,
                        parentItem = parentItem,
                        colorBackground = colorBackground,
                        colorForeground = colorForeground,
                        onClick = onClick,
                        isDialogItem = false,
                        onExists = {
                            dwl = onExists(it)
                            dwl
                        },
                        onDelete = onDelete,
                        onInsertShare = onInsertShare,
                        onShowFolderDialog = { i ->
                            folder = i
                            showFolderDialog = true
                        },
                        onShowFileDialog = { i ->
                            file = i
                            showFileDialog = true
                        },
                        copyStringToClipBoard = copyStringToClipBoard,
                        getImage = getImage,
                        onSetCopyOrMove = {copy, item ->
                            copyOrPasteElement = item
                            copyElement = copy
                        },
                        onReload = {
                            onClick(parentItem) {}
                        }
                    )
                }
            }

            val toolbarItems = mutableListOf<CAToolbarItem>()
            if (isConnected && can_edit) {
                toolbarItems.add(
                    CAToolbarItem(
                        name = stringResource(R.string.data_file_add),
                        painter = painterResource(R.drawable.baseline_upload_file_24),
                        enabled = parentItem?.canCreate ?: true,
                        action = {
                            launcher.launch(
                                arrayOf(
                                    "text/*",
                                    "image/*",
                                    "audio/*",
                                    "video/*",
                                    "application/*"
                                )
                            )
                            true
                        }
                    )
                )
                toolbarItems.add(
                    CAToolbarItem(
                        name = stringResource(R.string.data_file_add),
                        painter = painterResource(R.drawable.outline_add_notes_24),
                        enabled = parentItem?.canCreate ?: true,
                        action = {
                            file = null
                            showFileDialog = true
                            true
                        }
                    )
                )
                toolbarItems.add(
                    CAToolbarItem(
                        name = stringResource(R.string.data_folder_add),
                        painter = painterResource(R.drawable.baseline_create_new_folder_24),
                        enabled = parentItem?.canCreate ?: true,
                        action = {
                            folder = null
                            showFolderDialog = true
                            true
                        }
                    )
                )
                if(download != null) {
                    toolbarItems.add(
                        CAToolbarItem(
                            name = stringResource(R.string.data_download_folder),
                            painter = painterResource(R.drawable.outline_download_24),
                            trailing = false,
                            action = {
                                download(filteredList)
                                true
                            }
                        )
                    )
                }
                toolbarItems.add(
                    CAToolbarItem(
                        name = stringResource(R.string.data_paste),
                        painter = painterResource(R.drawable.baseline_content_paste_24),
                        enabled = copyOrPasteElement != null,
                        trailing = false,
                        action = {
                            onCopyOrPasteElement(copyOrPasteElement!!, copyElement)
                            copyOrPasteElement = null
                            copyElement = false
                            true
                        }
                    )
                )
            }

            val filters = mutableMapOf<String, @Composable ((Boolean) -> Unit, (String) -> Unit) -> Unit>()
            filters["files"] = { isFilter, updateFilter ->
                CAFilterElement(
                    selectedFilter = filter.value,
                    count = filterFileCount,
                    title = filterFileTitle,
                    colorForeground = colorForeground,
                    updateFilter = { f ->
                        updateFilter(f)
                        filter.value = f
                    },
                    isFiltered = isFilter
                )
            }
            filters["folder"] = { isFilter, updateFilter ->
                CAFilterElement(
                    selectedFilter = filter.value,
                    count = filterFolderCount,
                    title = filterFolderTitle,
                    colorForeground = colorForeground,
                    updateFilter = { f ->
                        updateFilter(f)
                        filter.value = f
                    },
                    isFiltered = isFilter
                )
            }

            CAListView(
                items = filteredItems,
                onLoadList = {},
                onLoadDetails = {it},
                colorBackground = colorBackground,
                colorForeground = colorForeground,
                loading = loading,
                config = CAListViewConfig(defaultActionOnClick = true, detailsOnLongClick = true, detailsOnClick = false, customFilter = true),
                filters = filters,
                initialFilter = filter.value,
                detailsPane = { item ->
                    val isDir = item.id.startsWith("directory:")
                    val path = if(isDir) item.id.replace("directory:", "") else item.id.replace("item:", "")

                    val currentItem = filteredList.find { it.path == path }

                    if(currentItem != null) {
                        if(isDir) {
                            ShowDirectory(
                                item = currentItem,
                                colorForeground = colorForeground
                            )
                        } else {
                            ShowFile(
                                item = currentItem,
                                loadUnknownFile = loadUnknownFile,
                                openElement = openElement,
                                getSetting = getSetting,
                                colorForeground = colorForeground,
                                colorBackground = colorBackground
                            )
                        }
                    }
                },
                toolbarMenu = toolbarItems
            )
        } else {
            CANoAuthenticationItem(colorForeground, colorBackground, toAuths)
        }
    }
}

fun getFileName(uri: Uri, context: Context): String {
    var result: String? = null
    if (uri.scheme == "content") {
        val cursor: Cursor = context.contentResolver.query(uri, null, null, null, null)!!
        cursor.use { curs ->
            if (curs.moveToFirst()) {
                val index = curs.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if(index >= 0) {
                    result = curs.getString(index)
                }
            }
        }
    }
    if (result == null) {
        result = uri.path
        val cut = result!!.lastIndexOf('/')
        if (cut != -1) {
            result = result.substring(cut + 1)
        }
    }
    return result
}

fun pathToHumanReadableText(path: String): String {
    return path
        .replace("%20", " ")
        .replace("%c3%84", "Ä")
        .replace("%c3%96", "Ö")
        .replace("%c3%9c", "Ü")
        .replace("%c3%9f", "ß")
        .replace("%c3%a4", "ä")
        .replace("%c3%b6", "ö")
        .replace("%c3%bc", "ü")
}



@Composable
fun dataItem(
    item: Item,
    parentItem: Item?,
    onReload: () -> Unit,
    colorBackground: Color,
    colorForeground: Color,
    onClick: (Item, () -> Unit) -> Unit,
    onExists: (Item) -> Boolean,
    onDelete: (Item) -> Unit,
    onSetCopyOrMove: (Boolean, Item) -> Unit,
    onInsertShare: (InsertShare, onFinish: (Share?) -> Unit) -> Unit,
    onShowFolderDialog: (Item) -> Unit,
    onShowFileDialog: (Item) -> Unit,
    getImage: (String) -> Bitmap?,
    copyStringToClipBoard: (String) -> Unit,
    isDialogItem: Boolean,
    readOnly: Boolean = false,
    selected: Boolean = false
): CAListItem {
    val showDeleteDialog = remember { mutableStateOf(false) }
    val showShareDialog = remember { mutableStateOf(false) }
    val showPublicShareDialog = remember { mutableStateOf(false) }

    val canDelete = parentItem?.sharedWithMe?.canDelete() != false
    var share by remember(item) { mutableStateOf(item.sharedFromMe) }
    val context = LocalContext.current
    val msg = stringResource(R.string.data_shared_copied)
    var downloaded by remember { mutableStateOf(item.downloaded) }

    var image by remember {
        mutableStateOf(
            if(item.sharedFromMe != null) {
                null
            } else if(item.sharedWithMe != null) {
                getImage(item.sharedWithMe?.uid_owner ?: "")
            } else {
                null
            }
        )
    }

    val action: () -> Unit = {
        onClick(item) {
            if (!item.directory && onExists(item)) {
                downloaded = true
            }
        }
    }

    if(showDeleteDialog.value && !readOnly) {
        CADeleteDialog(
            onShowDialog = {
                showDeleteDialog.value = it
            },
            deleteAction = {onDelete(item)},
            foregroundColor = colorForeground,
            backgroundColor = colorBackground
        )
    }
    if(showShareDialog.value && !readOnly) {
        ShareDialog(
            showDialog = {showShareDialog.value = it},
            onFinish = {
                share = it
                if(share != null) {
                    copyStringToClipBoard(share!!.url)
                }
                onReload()
            },
            share = share,
            item = item,
            colorForeground = colorForeground,
            colorBackground = colorBackground
        )
    }
    if(showPublicShareDialog.value && !readOnly) {
        PublicShareDialog(
            onShowDialog = {
                showPublicShareDialog.value = it
            },
            onOkay = {
                val type = Types.Public.value
                val permission = Permissions.Read.value
                val path = item.path

                val insertShare = InsertShare(
                    path, type, "",
                    "", permission, "", ""
                )
                onInsertShare(insertShare) {
                    share = it
                }
            },
            colorForeground = colorForeground,
            colorBackground = colorBackground
        )
    }

    val key = stringResource(R.string.data_item_descr)
    val sdf = SimpleDateFormat(stringResource(R.string.sys_format), LocalLocale.current.platformLocale)
    val size = item.size.bytesToHumanReadableSize()
    val dt = if(item.lastModified!=null) sdf.format(item.lastModified!!) else ""
    val description = if(item.name != "..") String.format(key, size, dt) else ""

    var id = R.drawable.baseline_folder_24
    if(!item.directory) {
        id = R.drawable.baseline_insert_drive_file_24

        val file = item.name.trim().lowercase()
        if(file.endsWith(".pdf")) {
            id = R.drawable.baseline_picture_as_pdf_24
        }
        if(file.endsWith(".mp4") || file.endsWith(".avi") || file.endsWith(".3gp")) {
            id = R.drawable.baseline_video_file_24
        }
        if(file.endsWith(".mp3") || file.endsWith(".wav") || file.endsWith("orf")) {
            id = R.drawable.baseline_audio_file_24
        }
        if(file.endsWith(".jpg") || file.endsWith(".jpeg") || file.endsWith("png") || file.endsWith(".gif") || file.endsWith(".ico")) {
            id = R.drawable.baseline_image_24
        }
    }

    val icons = mutableListOf<@Composable () -> Unit>()
    if(downloaded && item.name != ".." && !isDialogItem) {
        icons.add {
            Icon(
                painter = painterResource(R.drawable.outline_download_24),
                contentDescription = "Exists",
                tint = colorForeground
            )
        }
    }
    if((item.sharedFromMe != null || item.sharedWithMe != null)  && item.name != ".." && !isDialogItem) {
        icons.add {
            if(image == null) {
                Icon(
                    painter = painterResource(R.drawable.baseline_share_24),
                    contentDescription = "Shared",
                    tint = colorForeground
                )
            } else {
                Image(
                    bitmap = image!!.asImageBitmap(),
                    stringResource(R.string.data_copy_shar)
                )
            }
        }
    }

    val listItem = CAListItem(
        id = if(item.directory) "directory:${item.path}" else "item:${item.path}",
        title = item.name,
        description = description,
        painter = painterResource(id),
        icons = icons
    )
    listItem.selected = selected
    if(item.name != "..") {
        listItem.customDescription = {
            Text(text = it, color = colorForeground, fontSize = 12.sp, fontStyle = FontStyle.Italic, modifier = Modifier.basicMarquee())
        }
    }
    if(!item.directory) {
        listItem.config = CAListViewConfig(defaultActionOnClick = true)
    }
    listItem.excludedFromPagination = item.name == ".."
    listItem.actions.add(
        CAActionItem(
            name = "Click",
            icon = Icons.Rounded.Share,
            default = true,
            action = {
                action()
                true
            }
        )
    )

    if(!isDialogItem) {
        if (item.name != "..") {
            listItem.actions.add(
                CAActionItem(
                    name = stringResource(R.string.data_copy_shar),
                    icon = Icons.Rounded.Share,
                    visible = { item.sharedFromMe != null && item.sharedFromMe?.url != null },
                    action = {
                        val url = item.sharedFromMe!!.url

                        copyStringToClipBoard(url)
                        Toast
                            .makeText(context, msg, Toast.LENGTH_LONG)
                            .show()
                        true
                    }
                )
            )
            listItem.actions.add(
                CAActionItem(
                    name = stringResource(R.string.data_shared),
                    icon = Icons.Rounded.Share,
                    visible = { item.sharedWithMe != null && item.sharedWithMe?.url != null },
                    action = {
                        if (share != null) {
                            if (item.sharedFromMe != null) {
                                if (item.sharedWithMe!!.url != "") {
                                    val url = item.sharedFromMe!!.url

                                    copyStringToClipBoard(url)
                                    Toast
                                        .makeText(context, msg, Toast.LENGTH_LONG)
                                        .show()
                                }
                            }
                        } else {
                            showPublicShareDialog.value = true
                        }
                        true
                    }
                )
            )
            listItem.actions.add(
                CAActionItem(
                    name = stringResource(R.string.data_share),
                    icon = Icons.Rounded.Share,
                    visible = { item.canShare },
                    action = {
                        share = item.sharedFromMe
                        showShareDialog.value = true
                        true
                    }
                )
            )
            listItem.actions.add(
                CAActionItem(
                    name = stringResource(R.string.data_copy),
                    painter = painterResource(R.drawable.outline_content_copy_24),
                    visible = { item.sharedWithMe == null },
                    action = {
                        onSetCopyOrMove(true, item)
                        true
                    }
                )
            )
            listItem.actions.add(
                CAActionItem(
                    name = stringResource(R.string.data_cut),
                    painter = painterResource(R.drawable.baseline_content_cut_24),
                    visible = { item.sharedWithMe == null && item.canMove },
                    action = {
                        onSetCopyOrMove(false, item)
                        true
                    }
                )
            )
            listItem.actions.add(
                CAActionItem(
                    name = stringResource(R.string.data_folder_rename),
                    icon = Icons.Default.Edit,
                    visible = {
                        item.directory && item.canUpdate && (item.sharedWithMe == null || item.sharedWithMe?.canUpdate() == true)
                    },
                    action = {
                        onShowFolderDialog(item)
                        true
                    }
                )
            )
            listItem.actions.add(
                CAActionItem(
                    name = stringResource(R.string.data_file_update),
                    icon = Icons.Default.Edit,
                    visible = {
                        !item.directory && item.canUpdate && (item.type == "text/markdown" || item.type == "text/plain" || item.type == "text/html")
                    },
                    action = {
                        onShowFileDialog(item)
                        true
                    }
                )
            )
            listItem.actions.add(
                CAActionItem(
                    name = stringResource(R.string.data_delete),
                    icon = Icons.Rounded.Delete,
                    visible = { canDelete && (item.sharedWithMe == null || (item.sharedWithMe!!.canDelete())) && item.canDelete },
                    action = {
                        showDeleteDialog.value = true
                        true
                    }
                )
            )
        }
    }
    return listItem
}

@Composable
fun ShowDirectory(colorForeground: Color, item: Item) {
    Column(
        modifier = Modifier.padding(5.dp)
    ) {
        Row {
            Text(
                text = item.name,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                color = colorForeground
            )
        }
        HorizontalDivider(
            thickness = 1.dp,
            color = colorForeground
        )
        Row {
            Text(
                text = item.path,
                fontWeight = FontWeight.Normal,
                fontSize = 12.sp,
                color = colorForeground,
                modifier = Modifier.basicMarquee()
            )
        }
        HorizontalDivider(
            thickness = 1.dp,
            color = colorForeground
        )
        if(item.canRead) {
            Row {
                Text(text = "- " + stringResource(R.string.data_permission_read), color = colorForeground)
            }
        }
        if(item.canCreate) {
            Row {
                Text(text = "- " + stringResource(R.string.data_permission_create), color = colorForeground)
            }
        }
        if(item.canUpdate) {
            Row {
                Text(text = "- " + stringResource(R.string.data_permission_update), color = colorForeground)
            }
        }
        if(item.canDelete) {
            Row {
                Text(text = "- " + stringResource(R.string.data_permission_delete), color = colorForeground)
            }
        }
        if(item.canShare) {
            Row {
                Text(text = "- " + stringResource(R.string.data_permission_share), color = colorForeground)
            }
        }
        if(item.sharedFromMe != null) {
            HorizontalDivider(
                thickness = 1.dp,
                color = colorForeground
            )
            Row {
                Text(text = stringResource(R.string.data_download_shared_from_me, item.sharedFromMe?.share_with!!))
            }
        }
        if(item.sharedWithMe != null) {
            HorizontalDivider(
                thickness = 1.dp,
                color = colorForeground
            )
            Row {
                Text(text = stringResource(R.string.data_download_shared_with_me, item.sharedWithMe?.displayname_owner!!))
            }
        }
    }
}

@Composable
fun ShowFile(colorForeground: Color, colorBackground: Color, item: Item, loadUnknownFile: (String) -> Unit, openElement: (Item, (String) -> Unit) -> Unit, getSetting: suspend (Preferences.Key<Boolean>, Boolean) -> Boolean) {
    val loading = remember { mutableStateOf(true) }
    val path = remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        openElement(item) { p ->
            path.value = p
            loading.value = false
        }
    }


    if(!loading.value) {
        val file = File(path.value)
        val pdf by produceState(initialValue = true) {
            this.value = getSetting(Settings.dataShowPdfInInternalViewer, true)
        }
        val img by produceState(initialValue = true) {
            this.value = getSetting(Settings.dataShowImageInInternalViewer, true)
        }
        val txt by produceState(initialValue = true) {
            this.value = getSetting(Settings.dataShowTextInInternalViewer, true)
        }
        val md by produceState(initialValue = true) {
            this.value = getSetting(Settings.dataShowMarkDownInInternalViewer, true)
        }
        val all by produceState(initialValue = true) {
            this.value = getSetting(Settings.dataShowInInternalViewer, true)
        }

        when(file.extension.lowercase()) {
            "pdf" -> {
                if(pdf && all) {
                    PDFViewer(
                        path = path.value,
                        colorForeground = colorForeground,
                        colorBackground = colorBackground
                    )
                } else {
                    loadUnknownFile(path.value)
                }
            }
            "png", "jpg", "jpeg", "gif", "svg" -> {
                if(img && all) {
                    ImageViewer(path = path.value)
                } else {
                    loadUnknownFile(path.value)
                }
            }
            "txt", "csv", "rtf", "xml" -> {
                if(txt && all) {
                    FileViewer(path = path.value)
                } else {
                    loadUnknownFile(path.value)
                }
            }
            "md" -> {
                if(md && all) {
                    MarkDownViewer(
                        path = path.value,
                        colorForeground = colorForeground,
                        colorBackground = colorBackground
                    )
                } else {
                    loadUnknownFile(path.value)
                }
            }
            "mp4" -> {
                VideoViewer(path = path.value)
            }
            else -> loadUnknownFile(path.value)
        }
    }
}