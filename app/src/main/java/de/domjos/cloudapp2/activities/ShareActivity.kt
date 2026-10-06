/*
 * Copyright (c) 2024 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.activities

import android.annotation.SuppressLint
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.Button
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.compose.ui.unit.sp
import androidx.constraintlayout.compose.ConstraintLayout
import androidx.constraintlayout.compose.Dimension
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.AndroidEntryPoint
import de.domjos.cloudapp2.R
import de.domjos.cloudapp2.core.ui.views.CAColoredItem
import de.domjos.cloudapp2.core.ui.helper.ConnectivityViewModel
import de.domjos.cloudapp2.core.ui.ui.theme.CloudAppTheme
import de.domjos.cloudapp2.core.data.model.bookmarks.Folder
import de.domjos.cloudapp2.core.db.model.Authentication
import de.domjos.cloudapp2.core.dav.model.web.Item
import de.domjos.cloudapp2.core.ui.extensions.convertImageToByte
import de.domjos.cloudapp2.core.ui.extensions.isValidWebUrl
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@AndroidEntryPoint
class ShareActivity : ComponentActivity() {
    private val calMimeType = "text/calendar"
    private val conMimeType = "text/x-vcard"
    private val bmMimeType = "text/bookmark"

    @SuppressLint("UnusedMaterial3ScaffoldPaddingParameter")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {

            // fetch intent-data
            val intent = this.intent
            val action = intent.action
            val clipData = intent.clipData
            val files = mutableListOf<FileObject>()

            val url = intent.getStringExtra(Intent.EXTRA_TEXT)
            val isBookmark = url.isValidWebUrl()

            // data for files, contacts and calendar
            if(!isBookmark) {
                if(clipData != null) {
                    for(i in 0..<clipData.itemCount) {
                        val obj = this.getFileMetaData(clipData.getItemAt(i).uri)
                        if(obj != null) {
                            files.add(obj)
                        }
                    }
                }
            }

            // intent could be a bookmark
            if(files.isEmpty()) {
                val context = LocalContext.current
                val url = intent.getStringExtra(Intent.EXTRA_TEXT)
                val subject = intent.getStringExtra(Intent.EXTRA_SUBJECT)
                val title = intent.getStringExtra(Intent.EXTRA_TITLE)
                val data = if(clipData?.itemCount != 0) {
                    context.convertImageToByte(clipData?.getItemAt(0)?.uri)
                } else { null }

                files.add(
                    FileObject(
                        name = title ?: "",
                        size = 0L,
                        mimeType = bmMimeType,
                        path = url ?: "",
                        description = subject,
                        data = data
                    )
                )
            }

            if(action == Intent.ACTION_SEND || action == Intent.ACTION_SEND_MULTIPLE) {
                Content(
                    files = files
                )
            }
        }
    }

    @Composable
    fun Content(
        viewModel: ShareActivityViewModel = hiltViewModel(),
        files: List<FileObject>) {

        ConnectivityViewModel.Init(viewModel)

        val contactLists by viewModel.contactLists.collectAsStateWithLifecycle()
        val calendars by viewModel.calendars.collectAsStateWithLifecycle()
        val items by viewModel.dataItems.collectAsStateWithLifecycle()
        val folders by viewModel.folders.collectAsStateWithLifecycle()
        val accounts by viewModel.accounts.collectAsStateWithLifecycle()
        val selectedAccounts by viewModel.selectedAccount.collectAsStateWithLifecycle()
        val colorForeground by viewModel.colorForeground.collectAsStateWithLifecycle()
        val colorBackground by viewModel.colorBackground.collectAsStateWithLifecycle()

        Content(
            files = files,
            accounts = accounts,
            selectedAccount = selectedAccounts,
            contactLists = contactLists,
            calendars = calendars,
            folders = folders,
            items = items,
            initCalendars = {viewModel.initCalendars()},
            initContacts = {viewModel.initContacts()},
            initFiles = {viewModel.initDataItems()},
            initFolders = {folder -> viewModel.loadBookmarkFolders(folder)},
            loadFiles = {item: Item -> viewModel.loadData(item)},
            onSelect = {account: Authentication? -> viewModel.select(account)},
            saveCalendars = {calendar: String, files: List<FileObject>, success: String -> viewModel.saveCalendar(calendar, files, success)},
            saveContact = {contactList: String, files: List<FileObject>, success: String -> viewModel.saveContact(contactList, files, success)},
            saveFiles = {item: Item, files: List<FileObject>, success: String -> viewModel.saveData(item, files, success)},
            saveBookmark = {folder: Folder?, files: List<FileObject>, success: String -> viewModel.saveBookmark(folder, files, success)},
            colorBackground = colorBackground,
            colorForeground = colorForeground
        )
    }

    @Composable
    private fun Content(
        files: List<FileObject>,
        accounts: List<Authentication>,
        selectedAccount: Authentication?,
        contactLists: List<String>,
        calendars: List<String>,
        items: List<Item>,
        folders: List<Folder>,
        initContacts: () -> Unit,
        initCalendars: () -> Unit,
        initFiles: () -> Unit,
        initFolders: (Folder?) -> Unit,
        loadFiles: (Item) -> Unit,
        onSelect: (Authentication?) -> Unit,
        saveContact: (String, List<FileObject>, String) -> Unit,
        saveCalendars: (String, List<FileObject>, String) -> Unit,
        saveFiles: (Item, List<FileObject>, String) -> Unit,
        saveBookmark: (Folder?, List<FileObject>, String) -> Unit,
        colorForeground: Color,
        colorBackground: Color
    ) {
        CloudAppTheme {
            val state = rememberDrawerState(DrawerValue.Closed)
            val coroutineScope = rememberCoroutineScope()

            ModalNavigationDrawer(
                drawerState = state,
                drawerContent = {
                    Column(
                        Modifier
                            .background(colorBackground)
                            .fillMaxHeight()
                            .fillMaxWidth(0.5f)
                            .padding(WindowInsets.navigationBars.asPaddingValues())
                    ) {
                        Row {
                            Text(
                                text = stringResource(de.domjos.cloudapp2.core.ui.R.string.login_authentications),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = colorForeground,
                                modifier = Modifier.clickable {
                                    coroutineScope.launch {
                                        withContext(Dispatchers.Main) {
                                            state.close()
                                        }
                                    }
                                }.padding(start = 5.dp, end = 5.dp, bottom = 5.dp, top = 30.dp)
                            )
                        }
                        HorizontalDivider(Modifier.background(colorForeground), 1.dp)

                        accounts.forEach { account ->
                            CAColoredItem(
                                text = account.title,
                                color = null,
                                selected = account.title == selectedAccount?.title,
                                colorForeground = colorForeground,
                                colorBackground = colorBackground,
                                onLongCLick = null,
                                onClick = {
                                    onSelect(account)
                                }
                            )
                        }
                    }
                }
            ) {
                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    topBar = {
                        TopAppBar(
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = colorBackground,
                                titleContentColor = colorForeground,
                            ),
                            title = {
                                Row(Modifier.height(30.dp)) {
                                    Column(Modifier.height(30.dp)) {
                                        IconButton(
                                            onClick = {
                                                coroutineScope.launch {
                                                    withContext(Dispatchers.Main) {
                                                        state.open()
                                                    }
                                                }
                                            }
                                        ) {
                                            Icon(
                                                painter = painterResource(R.drawable.baseline_density_medium_24),
                                                contentDescription = "",
                                                tint = colorForeground
                                            )
                                        }
                                    }

                                    Column(Modifier.height(50.dp),
                                        verticalArrangement = Arrangement.Center) {
                                        Text(stringResource(R.string.share_activity))
                                    }
                                }
                            }
                        )
                    }
                ) { padding ->

                    Column(
                        modifier = Modifier.padding(padding)
                    ) {
                        val calFiltered = files.filter { it.mimeType == calMimeType }
                        val conFiltered = files.filter { it.mimeType == conMimeType }
                        val bmFiltered = files.filter { it.mimeType == bmMimeType }

                        val type = if(calFiltered.size + conFiltered.size + bmFiltered.size != files.size) {
                            0
                        } else if(calFiltered.isNotEmpty() && conFiltered.isNotEmpty() && bmFiltered.isNotEmpty()) {
                            0
                        } else if(calFiltered.isNotEmpty()) {
                            1
                        } else if(conFiltered.isNotEmpty()) {
                            2
                        } else if(bmFiltered.isNotEmpty()) {
                            3
                        } else {
                            -1
                        }

                        when(type) {
                            0 -> DataShareView(
                                items = items,
                                files = files,
                                init = initFiles,
                                save = saveFiles,
                                load = loadFiles,
                                selectedAccount = selectedAccount
                            )
                            1 ->
                                CalendarShareView(
                                    calendars = calendars,
                                    files = files,
                                    init = initCalendars,
                                    save = saveCalendars,
                                    selectedAccount = selectedAccount
                                )
                            2 ->
                                ContactShareView(
                                    contactLists = contactLists,
                                    files = files,
                                    color = colorForeground,
                                    init = initContacts,
                                    save = saveContact,
                                    selectedAccount = selectedAccount
                                )
                            3 ->
                                BookmarkShareView(
                                    folders = folders,
                                    files = files,
                                    init = initFolders,
                                    save = saveBookmark,
                                    selectedAccount = selectedAccount
                                )
                            else ->
                                NoShareView()
                        }
                    }

                }
            }
        }
    }

    @Composable
    fun NoShareView() {
        Column(
            Modifier.fillMaxSize()
            .padding(5.dp)) {
            Row(
                Modifier
                    .fillMaxSize()
                    .padding(5.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.share_not_sharable),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }

    @Composable
    fun BookmarkShareView(
        selectedAccount: Authentication?,
        folders: List<Folder>,
        files: List<FileObject>,
        init: (Folder?) -> Unit,
        save: (Folder?, List<FileObject>, String) -> Unit
    ) {
        val success = stringResource(R.string.share_save_success)
        val p = remember { mutableStateOf<Folder?>(null) }

        LaunchedEffect(selectedAccount) {
            init(null)
        }

        ConstraintLayout(
            Modifier.fillMaxSize()
                .padding(5.dp)
        ) {
            val (rFolders, rSave) = createRefs()

            Row(
                Modifier
                    .constrainAs(rFolders) {
                        top.linkTo(parent.top)
                        start.linkTo(parent.start)
                        end.linkTo(parent.end)
                        bottom.linkTo(rSave.top)
                        width = Dimension.fillToConstraints
                        height = Dimension.fillToConstraints
                    }
                    .verticalScroll(rememberScrollState())
            ) {
                Column {
                    folders.forEach { folder ->
                        Row(Modifier
                            .padding(5.dp)
                            .clickable {
                                p.value = folder
                                init(folder)
                            }
                        ) {
                            Column(Modifier.weight(9f)) {
                                Text(
                                    folder.title,
                                    fontSize = 28.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                        HorizontalDivider()
                    }
                }
            }

            Row(
                Modifier.constrainAs(rSave) {
                    bottom.linkTo(parent.bottom)
                    start.linkTo(parent.start)
                    end.linkTo(parent.end)
                    width = Dimension.fillToConstraints
                    height = Dimension.wrapContent
                }
            ) {
                Row(Modifier.padding(5.dp)) {
                    Button(onClick = {save(p.value, files, success)}) {
                        Row(horizontalArrangement = Arrangement.Center) {
                            Column(Modifier.weight(1f)) {
                                Icon(
                                    painter = painterResource(R.drawable.baseline_save_24),
                                    contentDescription = stringResource(R.string.share_save)
                                )
                            }
                            Column(Modifier.weight(9f)) {
                                Text(stringResource(R.string.share_save))
                            }
                        }
                    }
                }
            }
        }
    }

    @Composable
    fun ContactShareView(
        selectedAccount: Authentication?,
        contactLists: List<String>,
        files: List<FileObject>,
        color: Color,
        init: () -> Unit,
        save: (String, List<FileObject>, String) -> Unit) {
        val success = stringResource(R.string.share_save_success)

        LaunchedEffect(selectedAccount) {
            init()
        }

        var contactList by remember { mutableStateOf(TextFieldValue("")) }
        var showDropDown by remember { mutableStateOf(false) }

        Column(Modifier.padding(5.dp)) {
            Row(Modifier.padding(5.dp)) {
                OutlinedTextField(
                    value = contactList,
                    onValueChange = {contactList = it},
                    label = {Text(stringResource(R.string.share_contact_list))},
                    trailingIcon = {
                        IconButton(onClick = {
                            showDropDown = !showDropDown
                        }) {
                            Icon(
                                Icons.Default.ArrowDropDown,
                                stringResource(R.string.share_contact_list)
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                DropdownMenu(showDropDown, {showDropDown = false}) {
                    contactLists.forEach { item ->
                        DropdownMenuItem(
                            text = {Text(item)},
                            onClick = {
                                contactList = TextFieldValue(item)
                                showDropDown = false
                            }
                        )
                    }
                }
            }
            Row(Modifier.padding(5.dp)) {
                Button(onClick = {save(contactList.text, files, success)}) {
                    Row(horizontalArrangement = Arrangement.Center) {
                        Column(Modifier.weight(1f)) {
                            Icon(
                                painter = painterResource(R.drawable.baseline_save_24),
                                contentDescription = stringResource(R.string.share_save),
                                tint = color
                            )
                        }
                        Column(Modifier.weight(9f)) {
                            Text(stringResource(R.string.share_save))
                        }
                    }
                }
            }
        }
    }

    @Composable
    fun CalendarShareView(
        selectedAccount: Authentication?,
        files: List<FileObject>,
        calendars: List<String>,
        init: () -> Unit,
        save: (String, List<FileObject>, String) -> Unit) {
        val success = stringResource(R.string.share_save_success)

        LaunchedEffect(selectedAccount) {
            init()
        }

        var calendar by remember { mutableStateOf(TextFieldValue("")) }
        var showDropDown by remember { mutableStateOf(false) }

        Column(Modifier.padding(5.dp)) {
            Row(Modifier.padding(5.dp)) {
                OutlinedTextField(
                    value = calendar,
                    onValueChange = {calendar = it},
                    label = {Text(stringResource(R.string.share_calendars))},
                    trailingIcon = {
                        IconButton(onClick = {
                            showDropDown = !showDropDown
                        }) {
                            Icon(
                                Icons.Default.ArrowDropDown,
                                stringResource(R.string.share_calendars)
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                DropdownMenu(showDropDown, {showDropDown = false}) {
                    calendars.forEach { item ->
                        DropdownMenuItem(
                            text = {Text(item)},
                            onClick = {
                                calendar = TextFieldValue(item)
                                showDropDown = false
                            }
                        )
                    }
                }
            }
            Row(Modifier.padding(5.dp)) {
                Button(onClick = {save(calendar.text, files, success)}) {
                    Row(horizontalArrangement = Arrangement.Center) {
                        Column(Modifier.weight(1f)) {
                            Icon(
                                painter = painterResource(R.drawable.baseline_save_24),
                                contentDescription = stringResource(R.string.share_save)
                            )
                        }
                        Column(Modifier.weight(9f)) {
                            Text(stringResource(R.string.share_save))
                        }
                    }
                }
            }
        }
    }

    @Composable
    fun DataShareView(
        selectedAccount: Authentication?,
        files: List<FileObject>,
        items: List<Item>,
        init: () -> Unit,
        load: (Item) -> Unit,
        save: (Item, List<FileObject>, String) -> Unit) {
        val success = stringResource(R.string.share_save_success)

        LaunchedEffect(selectedAccount) {
            init()
        }

        Column(Modifier
            .padding(5.dp)
            .verticalScroll(rememberScrollState())) {

            items.filter { it.directory }.forEach { item ->
                Row(Modifier.padding(5.dp).clickable { load(item) }) {
                    Column(Modifier.weight(9f)) {
                        Text(
                            item.name,
                            fontSize = 28.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                    if(item.name != "..") {
                        Column(Modifier.weight(1f)) {
                            IconButton({save(item, files, success)}) {
                                Icon(
                                    painter = painterResource(R.drawable.baseline_save_24),
                                    contentDescription = stringResource(R.string.share_save)
                                )
                            }
                        }
                    }
                }
                HorizontalDivider()
            }
        }
    }

    private fun getFileMetaData(uri: Uri): FileObject? {
        var fileName: String? = null
        var fileSize = 0L

        // 1. Versuche allgemeine Metadaten (Name & Größe) über den Cursor zu lesen
        try {
            contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    // OpenableColumns ist der Standard für Share-Intents & SAF
                    val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE)

                    if (nameIndex != -1) {
                        fileName = cursor.getString(nameIndex)
                    }
                    if (sizeIndex != -1) {
                        fileSize = cursor.getLong(sizeIndex)
                    }
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }

        // Fallback für den Dateinamen, falls der Cursor nichts geliefert hat
        if (fileName.isNullOrEmpty()) {
            fileName = uri.lastPathSegment ?: "shared_file"
        }

        // 2. MIME-Type ermitteln (Zuerst ContentResolver, dann Fallback)
        val mimeType = contentResolver.getType(uri) ?: "application/octet-stream"

        // 3. Pfad ermitteln (Für content:// URIs gibt es oft keinen physischen Pfad)
        val path = if (uri.scheme == "file") {
            uri.path ?: ""
        } else {
            uri.toString() // Nutze die URI-Zeichenkette als Referenz-Pfad
        }

        // 4. Daten-Stream einlesen
        return try {
            val byteArray = contentResolver.openInputStream(uri)?.use { stream ->
                stream.readBytes()
            } ?: return null

            FileObject(
                name = fileName,
                size = if (fileSize > 0) fileSize else byteArray.size.toLong(),
                mimeType = mimeType,
                path = path,
                data = byteArray
            )
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }


    @Preview(showBackground = true)
    @Composable
    private fun ScreenPreview() {
        CloudAppTheme {
            Content(
                files = listOf(),
                calendars = listOf(),
                contactLists = listOf(),
                items = listOf(),
                folders = listOf(),
                accounts = listOf(),
                selectedAccount = null,
                initCalendars = {},
                initContacts = {},
                initFiles = {},
                initFolders = {_->},
                saveFiles = {_,_,_->},
                saveContact = {_,_,_->},
                saveCalendars = {_,_,_->},
                saveBookmark = {_,_,_->},
                onSelect = {_->},
                loadFiles = {},
                colorForeground = Color.White,
                colorBackground = Color.Blue
            )
        }
    }

    @Preview(showBackground = true)
    @Composable
    private fun ShareDataPreview() {
        CloudAppTheme {
            DataShareView(
                selectedAccount = null,
                files = listOf(),
                items = listOf(
                    Item("Test1", true, "", ""),
                    Item("Test2", true, "", ""),
                    Item("Test3", true, "", ""),
                ),
                init = {},
                save = {_,_,_->},
                load = {_->}
            )
        }
    }

    @Preview(showBackground = true)
    @Composable
    private fun ShareContactPreview() {
        CloudAppTheme {
            ContactShareView(
                selectedAccount = null,
                files = listOf(),
                contactLists = listOf("Test 1", "Test 2", "Test 3"),
                init = {},
                save = {_,_,_->},
                color = Color.White
            )
        }
    }

    @Preview(showBackground = true)
    @Composable
    private fun ShareCalendarPreview() {
        CloudAppTheme {
            CalendarShareView(
                selectedAccount = null,
                files = listOf(),
                calendars = listOf("Test 1", "Test 2", "Test 3"),
                init = {},
                save = {_,_,_->}
            )
        }
    }

    @Preview(showBackground = true)
    @Composable
    private fun ShareBookmarkPreview() {
        CloudAppTheme {
            BookmarkShareView(
                selectedAccount = null,
                files = listOf(),
                folders = listOf(
                    Folder(title = "Test 1"),
                    Folder(title = "Test 2"),
                    Folder(title = "Test 3")
                ),
                init = {},
                save = {_,_,_->}
            )
        }
    }

    @Preview(showBackground = true)
    @Composable
    private fun ShareNoPreview() {
        CloudAppTheme {
            NoShareView()
        }
    }
}

data class FileObject(val name: String, val size: Long, val mimeType: String, val path: String, val data: ByteArray? = null, val description: String? = null) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false

        other as FileObject

        if (name != other.name) return false
        if (size != other.size) return false
        if (mimeType != other.mimeType) return false
        if (path != other.path) return false
        if (!data.contentEquals(other.data)) return false

        return true
    }

    override fun hashCode(): Int {
        var result = name.hashCode()
        result = 31 * result + size.hashCode()
        result = 31 * result + mimeType.hashCode()
        result = 31 * result + path.hashCode()
        result = 31 * result + data.contentHashCode()
        return result
    }
}
