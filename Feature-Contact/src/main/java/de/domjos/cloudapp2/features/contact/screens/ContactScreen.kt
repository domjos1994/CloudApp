package de.domjos.cloudapp2.features.contact.screens

import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.constraintlayout.compose.ConstraintLayout
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import coil.request.ImageRequest
import de.domjos.cloudapp2.core.ui.R
import de.domjos.cloudapp2.core.ui.views.CANoAuthenticationItem
import de.domjos.cloudapp2.core.ui.dialogs.CADeleteDialog
import de.domjos.cloudapp2.core.ui.extensions.hasEmail
import de.domjos.cloudapp2.core.ui.extensions.hasPhone
import de.domjos.cloudapp2.core.ui.helper.LogViewModel
import de.domjos.cloudapp2.core.ui.helper.stringToColor
import de.domjos.cloudapp2.core.ui.ui.theme.CloudAppTheme
import de.domjos.cloudapp2.core.db.model.Group
import de.domjos.cloudapp2.core.db.model.contacts.Address
import de.domjos.cloudapp2.core.db.model.contacts.AddressType
import de.domjos.cloudapp2.core.db.model.contacts.Contact
import de.domjos.cloudapp2.core.db.model.contacts.Email
import de.domjos.cloudapp2.core.db.model.contacts.Phone
import de.domjos.cloudapp2.core.db.model.contacts.PhoneType
import de.domjos.cloudapp2.core.ui.model.CAActionItem
import de.domjos.cloudapp2.core.ui.components.CAFilterElement
import de.domjos.cloudapp2.core.ui.model.CAListItem
import de.domjos.cloudapp2.core.ui.components.CAListView
import de.domjos.cloudapp2.core.ui.model.CAListViewConfig
import de.domjos.cloudapp2.core.ui.model.CAToolbarItem
import de.domjos.cloudapp2.features.contact.dialogs.ContactDialog
import de.domjos.cloudapp2.features.contact.sheets.ContactSheet
import java.util.Calendar
import kotlin.collections.listOf
import kotlin.collections.mutableListOf

@Composable
fun ContactScreen(
    searchId: Long,
    viewModel: ContactViewModel = hiltViewModel(),
    colorBackground: Color,
    colorForeground: Color,
    toAuths: () -> Unit,
    toPermissions: () -> Unit,
    toChat: (String) -> Unit,
    onSyncFinished: (() -> Unit) -> Unit,
    toGroups: () -> Unit) {

    val context = LocalContext.current
    val contacts by viewModel.contacts.collectAsStateWithLifecycle()
    val groups by viewModel.groups.collectAsStateWithLifecycle()
    val canInsert by viewModel.canInsert.collectAsStateWithLifecycle()
    val loading by viewModel.loading.collectAsStateWithLifecycle()
    val filter by viewModel.filter.collectAsStateWithLifecycle()

    LogViewModel.Init(viewModel)

    LaunchedEffect(true) {
        viewModel.getGroups()
        viewModel.loadAddresses()
        onSyncFinished {
            viewModel.getGroups()
            viewModel.loadAddresses()
        }
    }

    ContactScreen(
        searchId = searchId,
        contacts = contacts,
        filter = filter,
        colorBackground = colorBackground,
        colorForeground = colorForeground,
        groups = groups,
        hasAuths = viewModel.hasAuthentications(),
        toAuths = toAuths,
        canInsert = canInsert,
        onSelectedGroup = { group: Group? ->
            viewModel.selectGroup(group)
        },
        onSave = {contact: Contact ->
            viewModel.addOrUpdateAddress(contact)
            viewModel.loadAddresses()
        },
        onDelete = {contact: Contact ->
            viewModel.deleteAddress(contact)
            viewModel.loadAddresses()
        },
        openEmail = {mail: String -> viewModel.openEmail(mail, context)},
        openPhone = {phone: String -> viewModel.openPhone(phone, toPermissions, context)},
        openChat = {contact: Contact -> viewModel.openChat(contact) {token ->
            if(token.isNotEmpty()) {
                toChat(token)
            }
        }},
        hasPhone = {viewModel.hasPhoneFeature(context)},
        loading = loading,
        toGroups = toGroups
    )
}

@Composable
fun ContactScreen(
    searchId: Long,
    contacts: List<Contact>,
    filter: Map<String, Int>,
    colorBackground: Color,
    colorForeground: Color,
    groups: Map<Long, Group>,
    hasAuths: Boolean,
    toAuths: () -> Unit,
    canInsert: Boolean,
    onSelectedGroup: (Group?) -> Unit,
    onSave: (Contact) -> Unit,
    onDelete: (Contact) -> Unit,
    openEmail: (String) -> Unit,
    openPhone: (String) -> Unit,
    openChat: (Contact) -> Unit,
    hasPhone: () -> Boolean,
    loading: Boolean,
    toGroups: () -> Unit) {

    val showDialog = remember { mutableStateOf(false) }
    var contact by remember { mutableStateOf<Contact?>(null) }
    val showDeleteDialog = remember { mutableStateOf(false) }
    val currentGroup = remember { mutableStateOf<Group?>(null) }

    LaunchedEffect(currentGroup.value, canInsert) {
        onSelectedGroup(currentGroup.value)
    }

    if(showDeleteDialog.value) {
        CADeleteDialog(
            onShowDialog = { showDeleteDialog.value = it },
            deleteAction = {
                onDelete(contact!!)
                contact = null
            },
            backgroundColor = colorBackground,
            foregroundColor = colorForeground
        )
    }

    if(showDialog.value) {
        ContactDialog(
            contact = contact,
            setShowDialog = {
                showDialog.value = it
            },
            onSave = onSave,
            onDelete = {
                contact = it
                showDeleteDialog.value = true
            },
            colorForeground = colorForeground,
            colorBackground = colorBackground,
            groups = groups.values.toList(),
            currentGroup = currentGroup.value
        )
    }

    val items = remember { mutableListOf<CAListItem>() }

    LaunchedEffect(contacts) {
        items.clear()
        contacts.forEach { contact ->
            var group: Group? = null
            if(groups.containsKey(contact.groupId)) {
                group = groups[contact.groupId]
            }

            val color = if(group == null)
                colorForeground
            else
                if(group.color.isNotEmpty())
                    stringToColor(group.color)
                else
                    colorForeground

            val options = BitmapFactory.Options()
            options.outConfig = Bitmap.Config.ARGB_8888
            val by = contact.photo
            val bmp = if(by != null) {
                BitmapFactory.decodeByteArray(
                    by,
                    0,
                    by.size,
                    options
                )
            } else { null }

            val icon = if(bmp != null) {
                @Composable {
                    AsyncImage(
                        ImageRequest.Builder(LocalContext.current)
                            .data(by)
                            .build(),
                        contentDescription = contact.uid
                    )
                }
            } else {
                @Composable {
                    Icon(
                        imageVector = Icons.Default.AccountCircle,
                        contentDescription = contact.uid,
                        tint = color
                    )
                }
            }

            val listItem = CAListItem(
                contact.id.toString(),
                "${contact.givenName} ${contact.familyName}".trim(),
                group?.label ?: "",
                composeIcon = icon
            )
            items.add(listItem)
        }
    }

    val filters = mutableMapOf<String, @Composable ((Boolean) -> Unit, (String) -> Unit) -> Unit>()
    filter.forEach { (title, count) ->
        if(title.isNotEmpty()) {
            filters[title] = { isFiltered, updateFilter ->
                CAFilterElement(
                    selectedFilter = currentGroup.value?.label ?: "",
                    count = count,
                    title = title,
                    colorForeground = colorForeground,
                    isFiltered = isFiltered,
                    updateFilter = { f ->
                        if(f.isNotEmpty()) {
                            currentGroup.value = groups.values.find { it.label == f }
                        } else {
                            currentGroup.value = null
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
                    key(items, contacts, currentGroup) {
                        CAListView(
                            items = items,
                            colorBackground = colorBackground,
                            colorForeground = colorForeground,
                            onLoadList = {},
                            initialFilter = currentGroup.value?.name ?: "",
                            filters = filters,
                            config = CAListViewConfig(customFilter = true),
                            onLoadDetails = { element ->
                                contacts.find { it.id == element.id.toLong() }!!
                            },
                            selectedId = "$searchId",
                            detailsPane = {
                                val locale = LocalLocale.current.platformLocale
                                ContactSheet(
                                    it,
                                    locale,
                                    openPhone,
                                    openEmail,
                                    hasPhone,
                                    colorForeground,
                                    colorBackground
                                )
                            },
                            loading = loading,
                            toolbarMenu = listOf(
                                CAToolbarItem(
                                    name = "Add Contact",
                                    icon = Icons.Default.Add,
                                    action = {
                                        contact = null
                                        showDialog.value = true
                                        true
                                    },
                                    default = true
                                )
                            ),
                            contextMenu = listOf(
                                CAActionItem(
                                    name = stringResource(R.string.chats),
                                    painter = painterResource(R.drawable.baseline_chat_24),
                                    action = { item ->
                                        val c = contacts.find { it.id == item.id.toLong() }
                                        if (c != null) {
                                            openChat(c)
                                        }
                                        false
                                    },
                                    visible = { item ->
                                        val c = contacts.find { it.id == item.id.toLong() }
                                        c?.contactToChat == true
                                    }
                                ),
                                CAActionItem(
                                    name = stringResource(R.string.contact_open_phone),
                                    painter = painterResource(R.drawable.baseline_phone_24),
                                    action = { item ->
                                        try {
                                            val c = contacts.find { it.id == item.id.toLong() }
                                            if (c != null) {
                                                openPhone(c.phoneNumbers[0].value)
                                                return@CAActionItem true
                                            }
                                        } catch (_: Exception) {
                                        }
                                        false
                                    },
                                    visible = { item ->
                                        val c = contacts.find { it.id == item.id.toLong() }
                                        if (c != null) {
                                            if (c.phoneNumbers.isNotEmpty()) {
                                                context.hasPhone(c.phoneNumbers[0].value)
                                            } else {
                                                false
                                            }
                                        } else {
                                            false
                                        }
                                    }
                                ),
                                CAActionItem(
                                    name = stringResource(R.string.contact_open_mail),
                                    painter = painterResource(R.drawable.baseline_mail_24),
                                    action = { item ->
                                        try {
                                            val c = contacts.find { it.id == item.id.toLong() }
                                            if (c != null) {
                                                openEmail(c.emailAddresses[0].value)
                                                return@CAActionItem true
                                            }
                                        } catch (_: Exception) {
                                        }
                                        false
                                    },
                                    visible = { item ->
                                        val c = contacts.find { it.id == item.id.toLong() }
                                        if (c != null) {
                                            if (c.emailAddresses.isNotEmpty()) {
                                                context.hasEmail(c.emailAddresses[0].value)
                                            } else {
                                                false
                                            }
                                        } else {
                                            false
                                        }
                                    }
                                ),
                                CAActionItem(
                                    name = stringResource(R.string.sys_list_edit),
                                    icon = Icons.Default.Edit,
                                    action = { item ->
                                        val c = contacts.find { it.id == item.id.toLong() }
                                        if (c != null) {
                                            contact = c
                                            showDialog.value = true
                                            true
                                        } else {
                                            false
                                        }
                                    },
                                    visible = { item ->
                                        val c = contacts.find { it.id == item.id.toLong() }
                                        val book = groups.values.find { it.id == c?.groupId }
                                        book?.writeContent == 1
                                    }
                                ),
                                CAActionItem(
                                    name = stringResource(R.string.sys_list_delete),
                                    icon = Icons.Default.Delete,
                                    action = { item ->
                                        val c = contacts.find { it.id == item.id.toLong() }
                                        if (c != null) {
                                            contact = c
                                            showDeleteDialog.value = true
                                            true
                                        } else {
                                            false
                                        }
                                    },
                                    visible = { item ->
                                        val c = contacts.find { it.id == item.id.toLong() }
                                        val book = groups.values.find { it.id == c?.groupId }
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
            filter = mapOf(),
            colorForeground = Color.White,
            colorBackground = Color.Blue,
            groups = mapOf(),
            hasAuths = true,
            toAuths = {},
            searchId = -1L,
            canInsert = true,
            onSelectedGroup = {},
            onSave = {},
            onDelete = {},
            openEmail = {},
            openPhone = {},
            openChat = {},
            hasPhone = {true},
            loading = false,
            toGroups = {}
        )
    }
}

fun fakeContact(id: Int): Contact {
    val bDate = Calendar.getInstance()
    bDate.set(1960, 1, 1)
    bDate.add(Calendar.DAY_OF_MONTH, id)
    val contact =
        Contact(
            id = 0L,
            uid = "$id",
            suffix = "Suffix",
            prefix = "Prefix",
            familyName = "Doe",
            givenName = "John$id",
            additional = "Additional",
            birthDay = bDate.time,
            organization = "Organization",
            photo = null,
            path = "",
            deleted = 0,
            contactId = "",
            lastUpdatedContactApp = -1L,
            lastUpdatedContactServer = -1L,
            lastUpdatedContactPhone = -1,
            authId = 0L,
            groupId = 0L
        )
    contact.phoneNumbers = listOf(fakeNumber(0), fakeNumber(1))
    contact.emailAddresses = listOf(fakeEmail(0), fakeEmail(1))
    contact.addresses = listOf(fakeAddress(0),fakeAddress(1))
    return contact
}

fun fakeNumber(id: Long): Phone {
    return Phone(id, "$id", 0L, "01234 56789", mutableListOf(PhoneType.CELL, PhoneType.HOME))
}

fun fakeEmail(id: Long): Email {
    return Email(id, "$id", 0L, "test@test.de")
}

fun fakeAddress(id: Long): Address {
    return Address(
        id, "$id", id,
        mutableListOf(AddressType.postal, AddressType.home, AddressType.work),
        "postOfficeAddress", "extendedAddress", "Street",
        "Locality", "Region", "postalCode", "Country"
    )
}