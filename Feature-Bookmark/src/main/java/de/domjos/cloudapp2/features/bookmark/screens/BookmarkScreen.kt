/*
 * Copyright (c) 2025 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.features.bookmark.screens

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBox
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.Clipboard
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.datasource.LoremIpsum
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.domjos.cloudapp2.core.ui.R
import de.domjos.cloudapp2.core.ui.views.CANoAuthenticationItem
import de.domjos.cloudapp2.core.ui.ui.theme.CloudAppTheme
import de.domjos.cloudapp2.core.data.model.bookmarks.Bookmark
import de.domjos.cloudapp2.core.data.model.bookmarks.Folder
import de.domjos.cloudapp2.core.data.model.bookmarks.Share
import de.domjos.cloudapp2.core.ui.components.CAListView
import de.domjos.cloudapp2.core.ui.dialogs.CADeleteDialog
import de.domjos.cloudapp2.core.ui.effects.rememberCAShimmerBrush
import de.domjos.cloudapp2.core.ui.helper.ConnectivityViewModel
import de.domjos.cloudapp2.core.ui.model.CAActionItem
import de.domjos.cloudapp2.core.ui.model.CAListItem
import de.domjos.cloudapp2.core.ui.model.CAListViewConfig
import de.domjos.cloudapp2.core.ui.model.CAToolbarItem
import de.domjos.cloudapp2.features.bookmark.dialogs.BookmarkDialog
import de.domjos.cloudapp2.features.bookmark.dialogs.FolderDialog
import de.domjos.cloudapp2.features.bookmark.dialogs.ShareDialog

@Composable
fun BookmarkScreen(
    viewModel: BookmarkViewModel = hiltViewModel(),
    colorBackground: Color,
    colorForeground: Color,
    onBreadCrumbChange: (String) -> Unit,
    toAuths: () -> Unit,
    id: Int
) {
    // get folders from viewmodel
    val folders by viewModel.folders.collectAsStateWithLifecycle()
    val bookmarks by viewModel.bookmarks.collectAsStateWithLifecycle()
    val bookmark by viewModel.bookmark.collectAsStateWithLifecycle()
    val tags by viewModel.tags.collectAsStateWithLifecycle()
    val allTags by viewModel.allTags.collectAsStateWithLifecycle()
    val shares by viewModel.shares.collectAsStateWithLifecycle()
    val users by viewModel.users.collectAsStateWithLifecycle()
    val groups by viewModel.groups.collectAsStateWithLifecycle()
    val token by viewModel.token.collectAsStateWithLifecycle()
    val loading by viewModel.loading.collectAsStateWithLifecycle()
    val breadcrumb by viewModel.breadcrumb.collectAsStateWithLifecycle()

    // init for toast
    ConnectivityViewModel.Init(viewModel)

    LaunchedEffect(Unit) {
        viewModel.loadTags()
    }

    LaunchedEffect(breadcrumb) {
        onBreadCrumbChange(breadcrumb)
    }

    LaunchedEffect(id) {
        if(id > 0) {
            viewModel.loadBookmarksById(id.toLong())
        }
    }

    BookmarkScreen(
        folders = folders,
        bookmarks = bookmarks,
        bookmark = bookmark,
        loading = loading,
        shares = shares,
        tags = tags,
        allTags = allTags,
        users = users,
        groups = groups,
        token = token,
        onSelect = { folder: Folder?, tag ->
            viewModel.getFolders(folder, tag)
        },
        isEmpty = {viewModel.isEmpty()},
        onBack = {
            viewModel.back(it)
        },
        onSaveFolder = { folder: Folder ->
            viewModel.insertOrUpdateFolder(folder)
        },
        onDeleteFolder = { folder: Folder ->
            viewModel.deleteFolder(folder)
        },
        onSaveBookmark = { bookmark: Bookmark ->
            viewModel.insertOrUpdateBookmark(bookmark)
        },
        onClickBookmark = { uriHandler: UriHandler, bookmark: Bookmark ->
            viewModel.click(uriHandler, bookmark.url)
        },
        onDeleteBookmark = { bookmark: Bookmark ->
            viewModel.deleteBookmark(bookmark)
        },
        onLoadBookmark = {
            viewModel.findBookmark(it)
        },
        onLoadShares = {folder ->
            viewModel.getShares(folder)
        },
        onSaveShare = { share: Share, id: Int ->
            viewModel.insertOrUpdateShare(share, id)
        },
        onDeleteShare = { share: Share, id: Int  ->
            viewModel.deleteShare(share, id)
        },
        loadToken = { folder: Folder, load: Boolean ->
            viewModel.getOrCreatePublicToken(folder, load)
        },
        deleteToken = { folder: Folder ->
            viewModel.deletePublicToken(folder)
        },
        copyToken = { clipboard, context, token ->
            viewModel.copyToken(clipboard, context, token)
        },
        colorBackground = colorBackground,
        colorForeground = colorForeground,
        toAuths = toAuths,
        hasAuths = {viewModel.hasAuths()},
        id = id,
        canPaste = {
            viewModel.canPasteBookmark() || viewModel.canPasteFolder()
        },
        copyBookmark = { viewModel.copyBookmark(it) },
        copyFolder = { viewModel.copyFolder(it) },
        paste = {
            if(viewModel.canPasteBookmark()) {
                viewModel.pasteBookmark(it)
            }
            if(viewModel.canPasteFolder()) {
                viewModel.pasteFolder(it)
            }
        }
    )
}

@Composable
fun BookmarkScreen(
    folders: List<Folder>,
    bookmarks: List<Bookmark>,
    bookmark: Bookmark?,
    loading: Boolean,
    shares: List<Share>,
    tags: Map<String, Int>,
    allTags: List<String>,
    users: List<String>,
    groups: List<String>,
    onSelect: (Folder?, String) -> Unit,
    onLoadBookmark: (Int) -> Unit,
    isEmpty: () -> Boolean,
    onBack: (selectFolder: (Folder?) -> Unit) -> Unit,
    onSaveFolder: (Folder) -> Unit,
    onDeleteFolder: (Folder) -> Unit,
    onSaveBookmark: (Bookmark) -> Unit,
    onClickBookmark: (UriHandler, Bookmark) -> Unit,
    onDeleteBookmark: (Bookmark) -> Unit,
    onLoadShares: (Folder) -> Unit,
    onSaveShare: (Share, Int) -> Unit,
    onDeleteShare: (Share, Int) -> Unit,
    loadToken: (Folder, Boolean) -> Unit,
    deleteToken: (Folder) -> Unit,
    copyToken: (Clipboard, Context, String) -> Unit,
    token: String?,
    colorBackground: Color,
    colorForeground: Color,
    toAuths: () -> Unit,
    hasAuths: () -> Boolean,
    id: Int,
    canPaste: () -> Boolean,
    copyFolder: (Folder) -> Unit,
    copyBookmark: (Bookmark) -> Unit,
    paste: (Folder) -> Unit
) {

    var searchId by remember { mutableIntStateOf(id) }

    // Dialogs
    val folderDialog = remember { mutableStateOf(false) }
    val bookmarkDialog = remember { mutableStateOf(false) }
    val deleteDialog = remember { mutableStateOf(false) }

    // selected Items
    val currentFolder = remember { mutableStateOf<Folder?>(null) }
    val selectedFolder = remember { mutableStateOf<Folder?>(null) }
    val currentBookmark = remember { mutableStateOf<Bookmark?>(null) }
    val currentTag = remember { mutableStateOf("") }

    LaunchedEffect(currentFolder.value, currentTag.value) {
        onSelect(currentFolder.value, currentTag.value)
    }

    // folder dialog
    if(folderDialog.value) {
        FolderDialog(
            onShowDialog = { folderDialog.value = it },
            folder = selectedFolder.value,
            onSave = onSaveFolder,
            colorForeground = colorForeground,
            colorBackground = colorBackground
        )
    }

    // bookmark dialog
    if(bookmarkDialog.value) {
        BookmarkDialog(
            onShowDialog = { bookmarkDialog.value = it },
            bookmark = currentBookmark.value,
            folder = currentFolder.value,
            tagList = allTags,
            onSave = onSaveBookmark,
            colorForeground = colorForeground,
            colorBackground = colorBackground
        )
    }

    if(deleteDialog.value) {
        CADeleteDialog(
            onShowDialog = {
                deleteDialog.value = it
            },
            deleteAction = {
                if(currentBookmark.value != null) {
                    onDeleteBookmark(currentBookmark.value!!)
                } else {
                    onDeleteFolder(selectedFolder.value!!)
                    onBack {
                        currentFolder.value = it
                    }
                }
            },
            foregroundColor = colorForeground,
            backgroundColor = colorBackground
        )
    }

    Column(
        modifier = Modifier.fillMaxSize()
    ) {

        if(!hasAuths()) {
            CANoAuthenticationItem(
                colorForeground = colorForeground,
                colorBackground = colorBackground,
                toAuths = toAuths
            )
        } else {

            val items = mutableListOf<CAListItem>()
            if(!isEmpty()) {
                items.add(CAListItem("-1", "..", "", painter = painterResource(R.drawable.baseline_folder_24))
                    .apply {
                        actions.add(
                            CAActionItem(
                                name = stringResource(R.string.sys_select),
                                painter = painterResource(R.drawable.ic_eye),
                                action = {
                                    searchId = 0
                                    if (!isEmpty()) {
                                        onBack {
                                            currentFolder.value = it
                                        }
                                    }
                                    true
                                },
                                default = true
                            )
                        )
                        excludedFromPagination = true
                    }
                )
            }
            folders.forEach { folder ->
                items.add(
                    CAListItem(
                        id = "folder:${folder.restId}",
                        title = folder.title,
                        description = "",
                        painter = painterResource(R.drawable.baseline_folder_24),
                    ).apply {
                        actions.add(
                            CAActionItem(
                                name = stringResource(R.string.sys_select),
                                painter = painterResource(R.drawable.ic_eye),
                                action = {
                                    searchId = 0
                                    currentFolder.value = folder
                                    true
                                },
                                default = true
                            )
                        )
                        actions.add(
                            CAActionItem(
                                name = stringResource(R.string.sys_list_copy),
                                painter = painterResource(R.drawable.outline_content_copy_24),
                                action = {
                                    searchId = 0
                                    val f = folders.find { c ->
                                        c.restId == it.id.removePrefix("folder:").toInt()
                                    }
                                    if(f != null) {
                                        copyFolder(f)
                                    }
                                    true
                                }
                            )
                        )
                        actions.add(
                            CAActionItem(
                                name = stringResource(R.string.sys_list_paste),
                                painter = painterResource(R.drawable.baseline_content_paste_24),
                                visible = {canPaste()},
                                action = {
                                    searchId = 0
                                    val f = folders.find { c ->
                                        c.restId == it.id.removePrefix("folder:").toInt()
                                    }
                                    if(f != null) {
                                        paste(f)
                                    }
                                    true
                                }
                            )
                        )
                        actions.add(
                            CAActionItem(
                                name = stringResource(R.string.sys_list_edit),
                                icon = Icons.Default.Edit,
                                action = {
                                    searchId = 0
                                    selectedFolder.value = folders.find { c ->
                                        c.restId == it.id.removePrefix("folder:").toInt()
                                    }
                                    folderDialog.value = true
                                    true
                                }
                            )
                        )
                        actions.add(
                            CAActionItem(
                                name = stringResource(R.string.sys_list_delete),
                                icon = Icons.Default.Delete,
                                action = {
                                    searchId = 0
                                    selectedFolder.value = folders.find { c ->
                                        c.restId == it.id.removePrefix("folder:").toInt()
                                    }
                                    currentBookmark.value = null
                                    deleteDialog.value = true
                                    true
                                }
                            )
                        )
                    }
                )
            }
            val uriHandler = LocalUriHandler.current
            bookmarks.forEach { bookmark ->
                items.add(
                    CAListItem(
                        id = "bookmark:${bookmark.restId}",
                        title = bookmark.title.ifEmpty { bookmark.url },
                        description = bookmark.description,
                        painter = painterResource(R.drawable.baseline_bookmark_24),
                    ).apply {
                        actions.add(
                            CAActionItem(
                                name = stringResource(R.string.bookmarks_open),
                                painter = painterResource(R.drawable.baseline_bookmark_24),
                                action = {
                                    currentBookmark.value = bookmarks.find { c ->
                                        c.restId == it.id.removePrefix("bookmark:").toInt()
                                    }
                                    onClickBookmark(uriHandler, currentBookmark.value!!)
                                    true
                                },
                                default = true
                            )
                        )
                        actions.add(
                            CAActionItem(
                                name = stringResource(R.string.sys_list_copy),
                                painter = painterResource(R.drawable.outline_content_copy_24),
                                action = {
                                    searchId = 0
                                    val b = bookmarks.find { c ->
                                        c.restId == it.id.removePrefix("bookmark:").toInt()
                                    }
                                    if(b != null) {
                                        copyBookmark(b)
                                    }
                                    true
                                }
                            )
                        )
                        actions.add(
                            CAActionItem(
                                name = stringResource(R.string.sys_list_edit),
                                icon = Icons.Default.Edit,
                                action = {
                                    searchId = 0
                                    currentBookmark.value = bookmarks.find { c ->
                                        c.restId == it.id.removePrefix("bookmark:").toInt()
                                    }
                                    bookmarkDialog.value = true
                                    true
                                }
                            )
                        )
                        actions.add(
                            CAActionItem(
                                name = stringResource(R.string.sys_list_delete),
                                icon = Icons.Default.Delete,
                                action = {
                                    searchId = 0
                                    currentBookmark.value = bookmarks.find { c ->
                                        c.restId == it.id.removePrefix("bookmark:").toInt()
                                    }
                                    deleteDialog.value = true
                                    true
                                }
                            )
                        )
                    }
                )
            }

            val filters = mutableMapOf<String, @Composable ((Boolean) -> Unit, (String) -> Unit) -> Unit>()
            tags.forEach { (tag, number) ->
                filters[tag] = { isFiltered, updateData ->
                    BadgedBox(
                        badge = {Badge { Text("$number") }},
                        modifier = Modifier.padding(2.dp).fillMaxWidth().clickable {
                            if(currentTag.value == tag) {
                                currentTag.value = ""
                            } else {
                                currentTag.value = tag
                            }
                            isFiltered(currentTag.value.isNotEmpty())
                            updateData(currentTag.value)
                        }
                    ) {
                        Text(tag, color = colorForeground, fontWeight = if(currentTag.value == tag) FontWeight.Bold else FontWeight.Normal)
                    }
                }
            }

            CAListView(
                items = items,
                detailsPane = {
                    if(it.id.startsWith("folder:")) {
                        val folder = folders.find { f -> f.restId == it.id.removePrefix("folder:").toInt() }

                        if(folder != null) {
                            FolderContent(
                                folder = folder,
                                loadShares = { i ->
                                    onLoadShares(i)
                                },
                                token = token,
                                loadToken = loadToken,
                                deleteToken = deleteToken,
                                copyToken = copyToken,
                                shares = shares,
                                users = users,
                                groups = groups,
                                onSaveShare = onSaveShare,
                                onDeleteShare = onDeleteShare,
                                colorForeground = colorForeground,
                                colorBackground = colorBackground
                            )
                        }
                    }
                    if(it.id.startsWith("bookmark:")) {
                        BookmarkContent(
                            bookmark = bookmark,
                            loadDetails = {
                                onLoadBookmark(it.id.removePrefix("bookmark:").toInt())
                            },
                            clickBookmark = onClickBookmark,
                            colorForeground = colorForeground,
                            colorBackground = colorBackground
                        )
                    }
                },
                onLoadList = {},
                onLoadDetails = {it},
                selectedId = "bookmark:$searchId",
                modifier = Modifier.fillMaxSize(),
                colorBackground = colorBackground,
                colorForeground = colorForeground,
                filters = filters,
                config = CAListViewConfig(
                    detailsOnClick = false,
                    detailsOnLongClick = true,
                    defaultActionOnClick = true,
                    defaultActionOnLongClick = false,
                    customFilter = true
                ),
                toolbarMenu = listOf(
                    CAToolbarItem(
                        name = stringResource(R.string.bookmarks_folder_new),
                        painter = painterResource(R.drawable.baseline_create_new_folder_24),
                        action = {
                            searchId = 0
                            selectedFolder.value = null
                            folderDialog.value = true
                            true
                        }
                    ),
                    CAToolbarItem(
                        name = stringResource(R.string.bookmarks_folder_new),
                        painter = painterResource(R.drawable.baseline_bookmark_add_24),
                        action = {
                            searchId = 0
                            currentBookmark.value = null
                            bookmarkDialog.value = true
                            true
                        },
                        trailing = false
                    ),
                ),
                loading = loading
            )
        }
    }
}

@Composable
private fun FolderContent(
    folder: Folder,
    token: String?,
    loadShares: (Folder) -> Unit,
    loadToken: (Folder, Boolean) -> Unit,
    copyToken: (Clipboard, Context, String) -> Unit,
    deleteToken: (Folder) -> Unit,
    shares: List<Share>,
    users: List<String>,
    groups: List<String>,
    onSaveShare: (Share, Int) -> Unit,
    onDeleteShare: (Share, Int) -> Unit,
    colorBackground: Color,
    colorForeground: Color
) {
    val clipboardManager = LocalClipboard.current
    val context = LocalContext.current
    val showDialog = remember { mutableStateOf(false) }
    val shareItem = remember { mutableStateOf<Share?>(null) }

    if(showDialog.value) {
        ShareDialog(
            onShowDialog = {showDialog.value = it},
            share = shareItem.value,
            parent = folder,
            users = users,
            groups = groups,
            onSave = onSaveShare,
            onDelete = onDeleteShare,
            colorForeground = colorForeground,
            colorBackground = colorBackground
        )
    }

    LaunchedEffect(Unit) {
        loadShares(folder)
        loadToken(folder, false)
    }

    Column(
        modifier = Modifier.padding(10.dp).verticalScroll(rememberScrollState())
    ) {
        Row(
            horizontalArrangement = Arrangement.Center,
        ) {
            Column(
                modifier = Modifier.height(40.dp).weight(8f),
                verticalArrangement = Arrangement.Center) {
                Text(
                    text = folder.title,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    modifier = Modifier.basicMarquee(),
                    color = colorForeground
                )
            }
            Column(
                modifier = Modifier.height(40.dp).weight(2f),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.End
            ) {
                IconButton(
                    onClick = {
                        shareItem.value = null
                        showDialog.value = true
                    }
                ) {
                    Icon(
                        imageVector = Icons.Default.Share,
                        contentDescription = folder.title,
                        tint = colorForeground
                    )
                }
            }
        }
        HorizontalDivider(thickness = 1.dp, color = colorForeground)
        shares.forEach { share ->
            Row(
                modifier = Modifier.height(40.dp).fillMaxWidth(),
                horizontalArrangement = Arrangement.Center
            ) {
                Column(
                    modifier = Modifier.height(40.dp).weight(1f),
                    verticalArrangement = Arrangement.Center
                ) {
                    if(share.type == 0) {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = share.shareId,
                            tint = colorForeground
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.AccountBox,
                            contentDescription = share.shareId,
                            tint = colorForeground
                        )
                    }
                }
                Column(
                    modifier = Modifier.height(40.dp).weight(6f),
                    verticalArrangement = Arrangement.Center) {
                    Text(share.shareId, color = colorForeground)
                }
                Column(
                    modifier = Modifier.height(40.dp).weight(1f),
                    verticalArrangement = Arrangement.Center) {
                    if(share.canWrite) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = share.shareId,
                            tint = colorForeground
                        )
                    } else {
                        Icon(
                            painter = painterResource(R.drawable.ic_eye),
                            contentDescription = share.shareId,
                            tint = colorForeground
                        )
                    }
                }
                Column(
                    modifier = Modifier.height(40.dp).weight(1f),
                    verticalArrangement = Arrangement.Center) {
                    if (share.canShare) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = share.shareId,
                            tint = colorForeground
                        )
                    }
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.Center) {
                    IconButton(
                        onClick = {
                            shareItem.value = share
                            showDialog.value = true
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = share.shareId,
                            tint = colorForeground
                        )
                    }
                }
            }
        }
        HorizontalDivider(thickness = 1.dp, color = colorForeground)
        Row(
            horizontalArrangement = Arrangement.Center,
        ) {
            Column(
                modifier = Modifier.height(40.dp).weight(4f),
                verticalArrangement = Arrangement.Center) {
                Text(
                    text = stringResource(R.string.bookmarks_share_type_public_link) + ":",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    modifier = Modifier.basicMarquee(),
                    color = colorForeground
                )
            }
            Column(
                modifier = Modifier.height(40.dp).weight(6f),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.Start
            ) {
                Text(
                    text = token ?: stringResource(R.string.bookmarks_share_type_public_link_not_set),
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    color = colorForeground,
                    modifier = Modifier
                        .basicMarquee()
                        .combinedClickable(
                            onClick = {
                                if(token != null) {
                                    copyToken(clipboardManager, context, token)
                                } else {
                                    loadToken(folder, true)
                                }
                            },
                            onLongClick = {deleteToken(folder)}
                        )
                )
            }
        }
    }
}

@Composable
private fun BookmarkContent(
    clickBookmark: (UriHandler, Bookmark) -> Unit,
    loadDetails: () -> Unit,
    bookmark: Bookmark?,
    colorBackground: Color,
    colorForeground: Color
) {
    val uriHandler = LocalUriHandler.current

    LaunchedEffect(Unit) {
        loadDetails()
    }

    if(bookmark != null) {
        Column(
            modifier = Modifier.padding(10.dp).verticalScroll(rememberScrollState())
        ) {
            Row(
                horizontalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = bookmark.title,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    modifier = Modifier.basicMarquee(),
                    color = colorForeground
                )
            }
            Row(
                horizontalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = bookmark.url,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Thin,
                    maxLines = 1,
                    modifier = Modifier
                        .basicMarquee()
                        .clickable {
                            clickBookmark(uriHandler, bookmark)
                        },
                    color = colorForeground
                )
            }
            Row {
                bookmark.tags.split(",").forEach { tag ->
                    Column(
                        modifier = Modifier
                            .padding(end = 5.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(colorForeground)
                    ) {
                        Text(
                            text = tag,
                            fontSize = 10.sp,
                            color = colorBackground,
                            modifier = Modifier
                                .padding(start = 5.dp, end = 5.dp)
                        )
                    }
                }
            }
            Row {
                Text(
                    text = bookmark.description,
                    fontSize = 12.sp,
                    color = colorForeground
                )
            }
            Row {
                Text(
                    text = bookmark.content,
                    fontSize = 12.sp,
                    color = colorForeground
                )
            }
        }
    } else {
        Box(
            modifier = Modifier.fillMaxWidth().height(50.dp).padding(2.dp)
                .background(rememberCAShimmerBrush(), RoundedCornerShape(5.dp))
        )
    }
}

@Preview
@Composable
private fun BookmarkContentPreview(
    @PreviewParameter(LoremIpsum::class)
    text: String
) {
    CloudAppTheme {
        val tags = "test1, test2, test3, test4"

        val bookmark = Bookmark(
            id = 0L,
            title = text,
            description = text,
            url = text,
            tags = tags
        )

        BookmarkContent(
            clickBookmark = { _, _ -> },
            loadDetails = {},
            bookmark = bookmark,
            colorBackground = Color.Blue,
            colorForeground = Color.White
        )
    }
}

@Preview
@Composable
private fun FolderContentPreview() {
    CloudAppTheme {
        val folder = Folder(title = "Test")

        FolderContent(
            folder = folder,
            loadShares = {},
            shares = listOf(
                Share(id = 1, type = 0, "domjos", canWrite = false, canShare = false),
                Share(id = 2, type = 1, "group", canWrite = true, canShare = true),
                Share(id = 2, type = 1, "group", canWrite = true, canShare = false)
            ),
            users = listOf(),
            groups = listOf(),
            onSaveShare = { _, _ -> },
            onDeleteShare = {_,_->},
            loadToken = {_,_->},
            deleteToken = {},
            copyToken = { _, _, _ -> },
            token = null,
            colorBackground = Color.Blue,
            colorForeground = Color.White
        )
    }
}