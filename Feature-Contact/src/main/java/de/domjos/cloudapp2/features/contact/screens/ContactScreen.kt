package de.domjos.cloudapp2.features.contact.screens

import android.content.res.Configuration
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.constraintlayout.compose.ConstraintLayout
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.constraintlayout.compose.Dimension
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.domjos.cloudapp2.core.ui.R
import de.domjos.cloudapp2.core.ui.views.CANoAuthenticationItem
import de.domjos.cloudapp2.core.ui.dialogs.CADeleteDialog
import de.domjos.cloudapp2.core.ui.extensions.hasEmail
import de.domjos.cloudapp2.core.ui.extensions.hasPhone
import de.domjos.cloudapp2.core.ui.helper.LogViewModel
import de.domjos.cloudapp2.core.ui.ui.theme.CloudAppTheme
import de.domjos.cloudapp2.core.db.model.Group
import de.domjos.cloudapp2.core.db.model.contacts.AddressType
import de.domjos.cloudapp2.core.db.model.contacts.Contact
import de.domjos.cloudapp2.core.db.model.contacts.PhoneType
import de.domjos.cloudapp2.core.ui.model.CAActionItem
import de.domjos.cloudapp2.core.ui.components.CAFilterElement
import de.domjos.cloudapp2.core.ui.model.CAListItem
import de.domjos.cloudapp2.core.ui.components.CAListView
import de.domjos.cloudapp2.core.ui.extensions.frontend
import de.domjos.cloudapp2.core.ui.model.CAListViewConfig
import de.domjos.cloudapp2.core.ui.model.CAToolbarItem
import de.domjos.cloudapp2.features.contact.dialogs.ContactDialog
import de.domjos.cloudapp2.features.contact.sheets.ContactSheet
import java.util.Calendar
import kotlin.collections.listOf

@Composable
fun ContactScreen(
    searchId: Long,
    viewModel: ContactViewModel = hiltViewModel(),
    colorBackground: Color,
    colorForeground: Color,
    toAuths: () -> Unit,
    toPermissions: () -> Unit,
    toChat: (String) -> Unit,
    toExport: ()-> Unit,
    onSyncFinished: (() -> Unit) -> Unit,
    toGroups: () -> Unit
) {

    val context = LocalContext.current
    val contacts by viewModel.contacts.collectAsStateWithLifecycle()
    val groups by viewModel.groups.collectAsStateWithLifecycle()
    val loading by viewModel.loading.collectAsStateWithLifecycle()
    val filter by viewModel.filter.collectAsStateWithLifecycle()

    LogViewModel.Init(viewModel)

    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.getGroups()
                viewModel.loadAddresses()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    onSyncFinished {
        viewModel.getGroups()
        viewModel.loadAddresses()
    }

    ContactScreen(
        searchId = searchId,
        contacts = contacts,
        filter = filter,
        reload = {
            viewModel.getGroups()
            viewModel.loadAddresses()
        },
        colorBackground = colorBackground,
        colorForeground = colorForeground,
        groups = groups,
        hasAuths = viewModel.hasAuthentications(),
        toAuths = toAuths,
        onSelectedGroup = { group: Group? ->
            viewModel.selectGroup(group)
        },
        onSave = {contact: Contact ->
            viewModel.addOrUpdateAddress(contact)
            viewModel.loadAddresses()
        },
        onCopy = viewModel::copyContact,
        onDelete = {contact: Contact ->
            viewModel.deleteAddress(contact)
            viewModel.loadAddresses()
        },
        openEmail = {mail: String -> viewModel.openEmail(mail, context)},
        openPhone = {phone: String -> viewModel.openPhone(phone, toPermissions, context)},
        openNavigation = {address -> viewModel.openNavigation(address, context)},
        openChat = {contact: Contact -> viewModel.openChat(contact) {token ->
            if(token.isNotEmpty()) {
                toChat(token)
            }
        }},
        hasPhone = {viewModel.hasPhoneFeature(context)},
        hasEmail = {viewModel.hasEmail(it, context)},
        hasNavigation = {viewModel.hasNavigation(it, context)},
        loading = loading,
        toGroups = toGroups,
        toExport = toExport
    )
}

@Composable
fun ContactScreen(
    searchId: Long,
    contacts: List<CAListItem>,
    filter: Map<String, Int>,
    reload: () -> Unit,
    colorBackground: Color,
    colorForeground: Color,
    groups: Map<Long, Group>,
    hasAuths: Boolean,
    toAuths: () -> Unit,
    onSelectedGroup: (Group?) -> Unit,
    onSave: (Contact) -> Unit,
    onCopy: (Contact) -> Contact,
    onDelete: (Contact) -> Unit,
    openEmail: (String) -> Unit,
    openPhone: (String) -> Unit,
    openNavigation: (String) -> Unit,
    openChat: (Contact) -> Unit,
    hasPhone: () -> Boolean,
    hasEmail: (String) -> Boolean,
    hasNavigation: (String) -> Boolean,
    loading: Boolean,
    toGroups: () -> Unit,
    toExport: () -> Unit
) {

    var showDialog by remember { mutableStateOf(false) }
    var contact by remember { mutableStateOf<Contact?>(null) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var currentGroup by remember { mutableStateOf<Group?>(null) }

    LaunchedEffect(currentGroup) {
        onSelectedGroup(currentGroup)
    }

    LaunchedEffect(Unit) {
        reload()
    }

    if(showDeleteDialog) {
        CADeleteDialog(
            onShowDialog = { showDeleteDialog = it },
            deleteAction = {
                onDelete(contact!!)
                contact = null
            },
            backgroundColor = colorBackground,
            foregroundColor = colorForeground
        )
    }

    if(showDialog) {
        ContactDialog(
            contact = contact,
            setShowDialog = {
                showDialog = it
            },
            onSave = onSave,
            onDelete = {
                contact = it
                showDeleteDialog = true
            },
            colorForeground = colorForeground,
            colorBackground = colorBackground,
            groups = groups.values.toList(),
            currentGroup = currentGroup
        )
    }

    val filters = mutableMapOf<String, @Composable ((Boolean) -> Unit, (String) -> Unit) -> Unit>()
    filter.forEach { (title, count) ->
        if(title.isNotEmpty()) {
            filters[title] = { isFiltered, updateFilter ->
                CAFilterElement(
                    selectedFilter = currentGroup?.label ?: "",
                    count = count,
                    title = title,
                    colorForeground = colorForeground,
                    isFiltered = isFiltered,
                    updateFilter = { f ->
                        currentGroup = if(f.isNotEmpty()) {
                            groups.values.find { it.label == f }
                        } else {
                            null
                        }
                        updateFilter(f)
                    }
                )
            }
        }
    }
    filters["toGroups"] = { _,_ ->
        Button(
            onClick = {toGroups()},
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(stringResource(R.string.sys_groups))
        }
    }

    ConstraintLayout(Modifier.fillMaxSize()) {
        val (list) = createRefs()

        Row(Modifier.constrainAs(list) {
            top.linkTo(parent.top)
            start.linkTo(parent.start)
            end.linkTo(parent.end)
            bottom.linkTo(parent.bottom)
            height = Dimension.fillToConstraints
            width = Dimension.fillToConstraints
        }) {
            Column {
                val context = LocalContext.current
                if(hasAuths) {
                    key(currentGroup) {
                        CAListView(
                            items = contacts,
                            colorBackground = colorBackground,
                            colorForeground = colorForeground,
                            onLoadList = {},
                            initialFilter = currentGroup?.name ?: "",
                            filters = filters,
                            config = CAListViewConfig(customFilter = true),
                            onLoadDetails = { element ->
                                contacts.find { it.id == element.id }!!
                            },
                            selectedId = "$searchId",
                            detailsPane = {
                                val locale = LocalLocale.current.platformLocale
                                ContactSheet(
                                    contact = it.data as Contact,
                                    locale = locale,
                                    openPhone = openPhone,
                                    openEmail = openEmail,
                                    openNavigation = openNavigation,
                                    hasPhone = hasPhone,
                                    hasEmail = hasEmail,
                                    hasNavigation = hasNavigation,
                                    colorForeground = colorForeground,
                                    colorBackground = colorBackground
                                )
                            },
                            loading = loading,
                            toolbarMenu = listOf(
                                CAToolbarItem(
                                    name = stringResource(R.string.contact_additional),
                                    icon = Icons.Default.Add,
                                    action = {
                                        contact = null
                                        showDialog = true
                                        true
                                    },
                                    default = false
                                ),
                                CAToolbarItem(
                                    name = stringResource(R.string.contact_export_vcf),
                                    painter = painterResource(R.drawable.baseline_import_export_24),
                                    action = {
                                        toExport()
                                        true
                                    },
                                    default = false,
                                    trailing = false
                                )
                            ),
                            contextMenu = listOf(
                                CAActionItem(
                                    name = stringResource(R.string.chats),
                                    painter = painterResource(R.drawable.baseline_chat_24),
                                    action = { item ->
                                        val c = contacts.find { it.id == item.id }
                                        if (c != null) {
                                            openChat(c.data as Contact)
                                        }
                                        false
                                    },
                                    visible = { item ->
                                        val c = contacts.find { it.id == item.id }
                                        c?.data != null && (c.data as Contact).contactToChat
                                    }
                                ),
                                CAActionItem(
                                    name = stringResource(R.string.contact_open_phone),
                                    painter = painterResource(R.drawable.baseline_phone_24),
                                    action = { item ->
                                        try {
                                            val c = contacts.find { it.id == item.id }
                                            if (c != null) {
                                                openPhone((c.data as Contact).phoneNumbers[0].value)
                                                return@CAActionItem true
                                            }
                                        } catch (_: Exception) {
                                        }
                                        false
                                    },
                                    visible = { item ->
                                        val c = contacts.find { it.id == item.id }
                                        c != null && (c.data as Contact).phoneNumbers.isNotEmpty() &&
                                                context.hasPhone((c.data as Contact).phoneNumbers[0].value)
                                    }
                                ),
                                CAActionItem(
                                    name = stringResource(R.string.contact_open_mail),
                                    painter = painterResource(R.drawable.baseline_mail_24),
                                    action = { item ->
                                        try {
                                            val c = contacts.find { it.id == item.id }
                                            if (c != null) {
                                                openEmail((c.data as Contact).emailAddresses[0].value)
                                                return@CAActionItem true
                                            }
                                        } catch (_: Exception) {
                                        }
                                        false
                                    },
                                    visible = { item ->
                                        val c = contacts.find { it.id == item.id }
                                        c != null && (c.data as Contact).emailAddresses.isNotEmpty() &&
                                                context.hasEmail((c.data as Contact).emailAddresses[0].value)
                                    }
                                ),
                                CAActionItem(
                                    name = stringResource(R.string.sys_list_edit),
                                    icon = Icons.Default.Edit,
                                    action = { item ->
                                        val c = contacts.find { it.id == item.id }
                                        if (c != null) {
                                            contact = (c.data as Contact)
                                            showDialog = true
                                            true
                                        } else {
                                            false
                                        }
                                    },
                                    visible = { item ->
                                        val c = contacts.find { it.id == item.id }
                                        val book = groups.values.find {
                                            return@find c?.data != null && it.id == (c.data as Contact).groupId
                                        }
                                        book?.writeContent == 1
                                    }
                                ),
                                CAActionItem(
                                    name = stringResource(R.string.sys_list_copy),
                                    painter = painterResource(R.drawable.outline_content_copy_24),
                                    action = { item ->
                                        val c = contacts.find { it.id == item.id }
                                        if (c != null) {
                                            contact = onCopy(c.data as Contact)
                                            showDialog = true
                                            true
                                        } else {
                                            false
                                        }
                                    },
                                    visible = { item ->
                                        val c = contacts.find { it.id == item.id }
                                        val book = groups.values.find {
                                            return@find c?.data != null && it.id == (c.data as Contact).groupId
                                        }
                                        book?.writeContent == 1
                                    }
                                ),
                                CAActionItem(
                                    name = stringResource(R.string.sys_list_delete),
                                    icon = Icons.Default.Delete,
                                    action = { item ->
                                        val c = contacts.find { it.id == item.id }
                                        if (c != null) {
                                            contact = c.data as Contact
                                            showDeleteDialog = true
                                            true
                                        } else {
                                            false
                                        }
                                    },
                                    visible = { item ->
                                        val c = contacts.find { it.id == item.id }
                                        val book = groups.values.find {
                                            return@find c?.data != null && it.id == (c.data as Contact).groupId
                                        }
                                        book?.writeContent == 1
                                    }
                                )
                            )
                        )
                    }
                } else {
                    CANoAuthenticationItem(
                        colorBackground = colorBackground,
                        colorForeground = colorForeground,
                        toAuths = toAuths
                    )
                }
            }
        }
    }
}

@Composable
fun getAddressTypeLabel(type: AddressType): String {
    return when(type) {
        AddressType.domestic -> stringResource(R.string.contact_addresses_type_domestic)
        AddressType.home -> stringResource(R.string.contact_addresses_type_home)
        AddressType.work -> stringResource(R.string.contact_addresses_type_work)
        AddressType.postal -> stringResource(R.string.contact_addresses_type_postal)
        AddressType.parcel -> stringResource(R.string.contact_addresses_type_parcel)
        AddressType.international -> stringResource(R.string.contact_addresses_type_international)
    }
}

@Composable
fun getPhoneTypeLabel(type: PhoneType): String {
    return when(type) {
        PhoneType.HOME -> stringResource(R.string.contact_phone_home)
        PhoneType.CELL -> stringResource(R.string.contact_phone_cell)
        PhoneType.PREF -> stringResource(R.string.contact_phone_pref)
        PhoneType.WORK -> stringResource(R.string.contact_phone_work)
        PhoneType.FAX -> stringResource(R.string.contact_phone_fax)
        PhoneType.VOICE -> stringResource(R.string.contact_phone_voice)
        else -> ""
    }
}

@Preview(showBackground = true)
@Preview(showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
fun ContactScreenPreview() {
    CloudAppTheme {
        ContactScreen(
            contacts = listOf(fakeContact(1), fakeContact(2), fakeContact(3)),
            reload = {},
            filter = mapOf(),
            colorForeground = Color.White,
            colorBackground = Color.Blue,
            groups = mapOf(),
            hasAuths = true,
            toAuths = {},
            searchId = -1L,
            onSelectedGroup = {},
            onSave = {},
            onCopy = {it},
            onDelete = {},
            openEmail = {},
            openPhone = {},
            openNavigation = {},
            openChat = {},
            hasPhone = {true},
            hasEmail = {true},
            hasNavigation = {true},
            loading = false,
            toGroups = {},
            toExport = {}
        )
    }
}

@Composable
private fun fakeContact(id: Int): CAListItem {
    val bDate = Calendar.getInstance()
    bDate.set(1960, 1, 1)
    bDate.add(Calendar.DAY_OF_MONTH, id)
    return CAListItem("$id", "John$id Doe", bDate.time.frontend(LocalContext.current))
}