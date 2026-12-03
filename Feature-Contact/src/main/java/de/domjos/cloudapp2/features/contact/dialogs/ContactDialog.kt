/*
 * Copyright (c) 2025 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.features.contact.dialogs

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldColors
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.domjos.cloudapp2.core.ui.R
import de.domjos.cloudapp2.core.ui.components.CADatePickerDocked
import de.domjos.cloudapp2.core.ui.dialogs.CADialogWrapper
import de.domjos.cloudapp2.core.ui.components.CAImagePicker
import de.domjos.cloudapp2.core.ui.helper.Validator
import de.domjos.cloudapp2.core.ui.ui.theme.CloudAppTheme
import de.domjos.cloudapp2.core.db.model.Group
import de.domjos.cloudapp2.core.db.model.contacts.Address
import de.domjos.cloudapp2.core.db.model.contacts.AddressType
import de.domjos.cloudapp2.core.db.model.contacts.Contact
import de.domjos.cloudapp2.core.db.model.contacts.Email
import de.domjos.cloudapp2.core.db.model.contacts.Phone
import de.domjos.cloudapp2.core.db.model.contacts.PhoneType
import de.domjos.cloudapp2.core.ui.components.CAChipList
import java.util.Calendar
import java.util.Date
import java.util.LinkedList

@Composable
fun ContactDialog(
    contact: Contact?,
    setShowDialog: (Boolean) -> Unit,
    onSave: (Contact) -> Unit,
    onDelete: (Contact) -> Unit,
    colorBackground: Color,
    colorForeground: Color,
    groups: List<Group>,
    lists: List<String>,
    currentGroup: Group?
) {

    val all = stringResource(R.string.contacts_all)

    val uid by remember { mutableStateOf(contact?.uid ?: "") }
    var suffix by remember { mutableStateOf(TextFieldValue(contact?.suffix ?: "")) }
    var prefix by remember { mutableStateOf(TextFieldValue(contact?.prefix ?: "")) }

    var firstName by remember { mutableStateOf(TextFieldValue(contact?.givenName ?: "")) }
    var isFirstNameValid by remember { mutableStateOf(contact?.givenName?.isNotEmpty() == true) }

    var lastName by remember { mutableStateOf(TextFieldValue(contact?.familyName ?: "")) }
    var isLastNameValid by remember { mutableStateOf(true) }

    var categories by remember { mutableStateOf(TextFieldValue(contact?.categories?.joinToString(", ") ?: "")) }

    var additional by remember { mutableStateOf(TextFieldValue(contact?.additional ?: "")) }
    var birthDate by remember { mutableStateOf(contact?.birthDay) }
    var organization by remember { mutableStateOf(TextFieldValue(contact?.organization ?: "")) }
    var phones = remember { contact?.phoneNumbers ?: listOf(Phone(0L, "", 0L, "", LinkedList())) }
    var mails = remember { contact?.emailAddresses ?: listOf(Email(0L, "", 0L, "")) }
    var addresses = remember { contact?.addresses ?: listOf(Address(0L, "", 0L, LinkedList(), "", "", "", "", "", "", "")) }

    var addressBook by remember {
        mutableStateOf(
            TextFieldValue(
                if(contact?.groupId != 0L) {
                    groups.find { it.id == contact?.groupId }?.label ?: (currentGroup?.label ?: "")
                } else {
                    currentGroup?.label ?: ""
                }
            )
        )
    }
    var showAddressBookDropDown by remember { mutableStateOf(false) }
    var showCategoriesDropDown by remember { mutableStateOf(false) }
    val showAddressBookSelection = (currentGroup?.label ?: all) == all
    var isAddressBookValid by remember { mutableStateOf(!showAddressBookSelection || addressBook.text.isNotEmpty()) }

    val img = remember { mutableStateOf(contact?.photo) }

    CADialogWrapper(
        title = stringResource(R.string.contacts),
        onShowDialog = setShowDialog,
        onSave = {
            val suf = suffix.text
            val pre = prefix.text
            val first = firstName.text
            val last = lastName.text
            val add = additional.text
            val bd = birthDate
            val org = organization.text
            val photo = img.value
            val book = groups.find { it.label == addressBook.text }?.id ?: 0
            val id = contact?.id ?: 0L
            val path = contact?.path ?: ""
            val serverUpdate = contact?.lastUpdatedContactServer ?: -1L
            val phoneUpdate = Date().time
            val contactId = contact?.contactId ?: ""
            val auth = contact?.authId ?: 0L

            val new = Contact(
                id = id,
                uid = uid,
                path = path,
                suffix = suf,
                prefix = pre,
                familyName = last,
                givenName = first,
                additional = add,
                birthDay = bd,
                organization = org,
                photo = photo,
                groupId = book,
                contactId = contactId,
                lastUpdatedContactPhone = phoneUpdate,
                lastUpdatedContactServer = serverUpdate,
                categories = categories.text.split(", "),
                authId = auth
            )
            new.addresses = addresses
            new.emailAddresses = mails
            new.phoneNumbers = phones

            onSave(new)
            setShowDialog(false)
        },
        colorBackground = colorBackground,
        colorForeground = colorForeground,
        enabled = isFirstNameValid && isLastNameValid && isAddressBookValid,
        buttons = { scheme ->
            IconButton(
                onClick = {
                    onDelete(contact!!)
                    setShowDialog(false)
                },
                enabled = contact != null,
                colors = scheme
            ) {
                Icon(Icons.Default.Delete, "Delete Contact", tint = colorForeground)
            }
        }
    ) { scheme ->
        Row {
            Column(
                Modifier
                    .weight(1f)
                    .wrapContentHeight()) {
                OutlinedTextField(
                    value = firstName,
                    onValueChange = {
                        firstName = it
                        isFirstNameValid = Validator.check(false, 2, 255, it.text)
                    },
                    label = { Text(stringResource(R.string.contact_given)) },
                    modifier = Modifier.padding(2.dp),
                    isError = !isFirstNameValid,
                    colors = scheme
                )
            }
            Column(
                Modifier
                    .weight(1f)
                    .wrapContentHeight()) {
                OutlinedTextField(
                    value = lastName,
                    onValueChange = {
                        lastName = it
                        isLastNameValid = Validator.check(true, 0, 255, it.text)
                    },
                    label = { Text(stringResource(R.string.contact_family)) },
                    modifier = Modifier.padding(2.dp),
                    isError = !isLastNameValid,
                    colors = scheme
                )
            }
        }
        if(showAddressBookSelection) {
            Row {
                OutlinedTextField(
                    value = addressBook,
                    trailingIcon = {
                        IconButton(onClick = { showAddressBookDropDown = !showAddressBookDropDown }) {
                            Icon(Icons.Default.ArrowDropDown,
                                contentDescription = stringResource(R.string.calendars)
                            )
                        }
                    },
                    onValueChange = {
                        addressBook = it
                        isAddressBookValid = it.text.isNotEmpty()
                    },
                    label = {Text(stringResource(R.string.contacts_book))},
                    isError = !isAddressBookValid,
                    modifier = Modifier.fillMaxWidth(),
                    colors = scheme
                )
                DropdownMenu(showAddressBookDropDown, {showAddressBookDropDown = false}) {
                    groups
                        .filter { it.label.isNotEmpty() && it.writeContent==1 }
                        .map { it.label }.toSet().forEach { value ->
                            DropdownMenuItem(
                                text = { Text(text = value) },
                                onClick = {
                                    addressBook = TextFieldValue(value)
                                    isAddressBookValid = addressBook.text.isNotEmpty()
                                    showAddressBookDropDown = false
                                }
                            )
                        }
                }
            }
        }
        Row {
            OutlinedTextField(
                value = categories,
                onValueChange = {
                    categories = it
                },
                label = {
                    Text(
                        text = stringResource(R.string.contacts_group)
                    )
                },
                modifier = Modifier
                    .padding(2.dp)
                    .fillMaxWidth(),
                colors = scheme,
                trailingIcon = {
                    IconButton(
                        onClick = {
                            showCategoriesDropDown = true
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Default.ArrowDropDown,
                            contentDescription = stringResource(R.string.contacts_group)
                        )
                    }
                }
            )
            DropdownMenu(
                expanded = showCategoriesDropDown,
                onDismissRequest = { showCategoriesDropDown = false }
            ) {
                val hasItem: (String) -> Boolean = { item ->
                    val text = categories.text
                    text == item || text.endsWith(item) || text.contains("$item, ")
                }

                lists.forEach { list ->
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = list,
                                fontWeight = if(hasItem(list)) FontWeight.Bold else FontWeight.Normal
                            )
                        },
                        onClick = {
                            categories = if(hasItem(list)) {
                                if(categories.text.contains(", ")) {
                                    TextFieldValue(categories.text.replace("$list, ", ""))
                                } else {
                                    TextFieldValue()
                                }
                            } else {
                                if(categories.text.isEmpty()) {
                                    TextFieldValue(list)
                                } else {
                                    TextFieldValue(categories.text + ", " + list)
                                }
                            }
                            showCategoriesDropDown = false
                        }
                    )
                }
            }

        }
        HorizontalDivider(thickness = 1.dp, color = colorForeground, modifier = Modifier.padding(top = 2.dp, bottom = 2.dp))
        TabControl(
            phones = phones,
            onPhonesChange = { phones = it },
            mails = mails,
            onMailsChange = { mails = it },
            addresses = addresses,
            onAddressesChange = { addresses = it },
            additional = {
                CAImagePicker(
                    img.value,
                    firstName.text,
                    R.drawable.baseline_person_24,
                    colorForeground) { a, _,_->
                    img.value = a
                }
                Row {
                    Column(
                        Modifier
                            .weight(1f)
                            .wrapContentHeight()) {
                        OutlinedTextField(
                            value = suffix,
                            onValueChange = {
                                suffix = it
                            },
                            label = { Text(stringResource(R.string.contact_suffix)) },
                            modifier = Modifier.padding(2.dp),
                            colors = scheme
                        )
                    }
                    Column(
                        Modifier
                            .weight(1f)
                            .wrapContentHeight()) {
                        OutlinedTextField(
                            value = prefix,
                            onValueChange = {
                                prefix = it
                            },
                            label = { Text(stringResource(R.string.contact_prefix)) },
                            modifier = Modifier.padding(2.dp),
                            colors = scheme
                        )
                    }
                }
                Row {
                    CADatePickerDocked(
                        date = birthDate,
                        onValueChange = {
                            birthDate = it!!
                        },
                        label = { Text(stringResource(R.string.contact_birthDate)) },
                        showTime = false,
                        modifier = Modifier
                            .padding(2.dp)
                            .fillMaxWidth(),
                        colors = scheme
                    )
                }
                Row {
                    OutlinedTextField(
                        value = organization,
                        onValueChange = {
                            organization = it
                        },
                        label = { Text(stringResource(R.string.contact_org)) },
                        modifier = Modifier
                            .padding(2.dp)
                            .fillMaxWidth(),
                        colors = scheme
                    )
                }
                Row {
                    OutlinedTextField(
                        value = additional,
                        onValueChange = {
                            additional = it
                        },
                        label = { Text(stringResource(R.string.contact_additional)) },
                        modifier = Modifier
                            .padding(2.dp)
                            .fillMaxWidth(),
                        colors = scheme
                    )
                }
            },
            uid = uid,
            colorBackground = colorBackground,
            colorForeground = colorForeground,
            scheme = scheme
        )
    }
}

@Composable
fun TabControl(
    phones: List<Phone>,
    onPhonesChange: (List<Phone>) -> Unit,
    mails: List<Email>,
    onMailsChange: (List<Email>) -> Unit,
    addresses: List<Address>,
    onAddressesChange: (List<Address>) -> Unit,
    additional: @Composable () -> Unit,
    uid: String,
    colorBackground: Color,
    colorForeground: Color,
    scheme: TextFieldColors
) {
    var phoneList by remember { mutableStateOf(phones) }
    var mailList by remember { mutableStateOf(mails) }
    var addressList by remember { mutableStateOf(addresses) }

    var state by remember { mutableIntStateOf(0) }
    val titles = listOf(
        stringResource(R.string.contact_additionals),
        stringResource(R.string.contact_phones),
        stringResource(R.string.contact_mails),
        stringResource(R.string.contact_addresses)
    )

    val icons = listOf(
        Icons.Default.Person,
        Icons.Default.Phone,
        Icons.Default.Email,
        Icons.Default.LocationOn
    )

    Row {
        Column {
            SecondaryTabRow(
                selectedTabIndex = state,
                containerColor = colorBackground,
                contentColor = colorForeground,
                divider = { HorizontalDivider(thickness = 1.dp, color = colorForeground) }) {
                icons.forEachIndexed { index, icon ->
                    Tab(
                        selected = state == index,
                        onClick = { state = index},
                        icon = {
                            Icon(
                                imageVector = icon,
                                contentDescription = titles[index]
                            )
                        }
                    )
                }
            }

            when(state) {
                0 -> {
                    additional()
                }
                1 -> {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .padding(5.dp)
                    ) {
                        IconButton(
                            onClick = {
                                val tmp = phoneList.toMutableList()
                                tmp.add(Phone(0L, uid, 0L, "", LinkedList()))
                                phoneList = tmp
                                onPhonesChange(phoneList)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(30.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = "Add",
                                tint = colorForeground
                            )
                        }
                    }

                    // phones
                    HorizontalDivider(thickness = 1.dp, color = colorForeground)

                    phoneList.forEach { phone ->
                        PhoneItem(
                            phone = phone,
                            colorForeground = colorForeground,
                            colorBackground = colorBackground,
                            onDelete = {
                                val tmp = phoneList.toMutableList()
                                tmp.remove(phone)
                                phoneList = tmp
                                onPhonesChange(phoneList)
                            },
                            scheme = scheme
                        )
                    }
                }
                2 -> {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .padding(5.dp)
                    ) {
                        IconButton(
                            onClick = {
                                val tmp = mailList.toMutableList()
                                tmp.add(Email(0L, uid, 0L, ""))
                                mailList = tmp
                                onMailsChange(mailList)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(30.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = "Add",
                                tint = colorForeground
                            )
                        }
                    }

                    // email
                    HorizontalDivider(thickness = 1.dp, color = colorForeground)

                    mailList.forEach { email ->
                        MailItem(
                            email = email,
                            colorForeground = colorForeground,
                            onDelete = {
                                val tmp = mailList.toMutableList()
                                tmp.remove(email)
                                mailList = tmp
                                onMailsChange(mailList)
                            },
                            scheme = scheme
                        )
                    }
                }
                3 -> {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .padding(5.dp)
                    ) {
                        IconButton(
                            onClick = {
                                val tmp = addressList.toMutableList()
                                tmp.add(Address(0L, uid, 0L, LinkedList(), "", "", "", "", "", "", ""))
                                addressList = tmp
                                onAddressesChange(addressList)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(30.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = "Add",
                                tint = colorForeground
                            )
                        }
                    }

                    // address
                    HorizontalDivider(thickness = 1.dp, color = colorForeground)

                    addressList.forEach { address ->
                        AddressItem(
                            address = address,
                            colorForeground = colorForeground,
                            colorBackground = colorBackground,
                            onDelete = {
                                val tmp = addressList.toMutableList()
                                tmp.remove(it)
                                addressList = tmp
                                onAddressesChange(addressList)
                            },
                            scheme = scheme
                        )
                    }
                }
            }
            HorizontalDivider(thickness = 1.dp, color = colorForeground, modifier = Modifier.padding(top = 2.dp, bottom = 2.dp))
        }
    }
}

@Composable
fun PhoneItem(
    phone: Phone,
    onDelete: (Phone) -> Unit,
    colorForeground: Color,
    colorBackground: Color,
    scheme: TextFieldColors) {

    var number by remember { mutableStateOf(phone.value) }
    val context = LocalContext.current

    Column(
        Modifier
            .fillMaxWidth()
            .background(colorBackground)
    ) {
        Row(Modifier
            .padding(start = 5.dp, end = 5.dp, top = 1.dp, bottom = 1.dp)
            .horizontalScroll(rememberScrollState())) {
            var items by remember { mutableStateOf(PhoneType.entries.map { it.name }) }
            var selectedItems by remember { mutableStateOf(phone.types.map { it.name }) }

            CAChipList(
                items = items,
                selectedItems = selectedItems,
                onSelectionChange = {
                    selectedItems = it
                    phone.types = selectedItems.map { t -> PhoneType.valueOf(t) }.toMutableList()
                },
                getLabel = { PhoneType.valueOf(it).getLabel(context) },
                colorForeground = colorForeground
            )
        }
        Row(Modifier.padding(start = 5.dp, end = 5.dp, top = 1.dp, bottom = 1.dp)) {
            Column {
                OutlinedTextField(
                    value = number,
                    onValueChange = {
                        number = it
                        phone.value = number
                    },
                    label = {
                        Text(stringResource(R.string.contact_phone))
                    },
                    colors = scheme,
                    trailingIcon = {
                        IconButton(onClick = { onDelete(phone) }) {
                            Icon(Icons.Filled.Delete, phone.value, tint=colorForeground)
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
fun MailItem(
    email: Email,
    onDelete: (Email) -> Unit,
    colorForeground: Color,
    scheme: TextFieldColors) {

    var mail by remember { mutableStateOf(email.value) }

    Column(
        Modifier
            .fillMaxWidth()
    ) {
        Row(Modifier.padding(start = 5.dp, end = 5.dp, top = 1.dp, bottom = 1.dp)) {
            OutlinedTextField(
                value = mail,
                onValueChange = {
                    mail = it
                    email.value = mail
                },
                label = {
                    Text(stringResource(R.string.contact_mail))
                },
                colors = scheme,
                trailingIcon = {
                    IconButton(onClick = { onDelete(email) }) {
                        Icon(Icons.Filled.Delete, email.value, tint = colorForeground)
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
fun AddressItem(
    address: Address,
    onDelete: (Address) -> Unit,
    colorForeground: Color,
    colorBackground: Color,
    scheme: TextFieldColors
) {

    var poAddress by remember { mutableStateOf(address.postOfficeAddress ?: "") }
    var street by remember { mutableStateOf(address.street) }
    var postal by remember { mutableStateOf(address.postalCode ?: "") }
    var locality by remember { mutableStateOf(address.locality ?: "") }
    var region by remember { mutableStateOf(address.region ?: "") }
    var ext by remember { mutableStateOf(address.extendedAddress ?: "") }
    var country by remember { mutableStateOf(address.country ?: "") }

    var expanded by remember { mutableStateOf(false) }
    val context = LocalContext.current

    Column(
        Modifier
            .fillMaxWidth()
            .background(colorBackground)
    ) {
        Row(Modifier
            .padding(start = 5.dp, end = 5.dp, top = 1.dp, bottom = 1.dp)
            .horizontalScroll(rememberScrollState())) {
            var items by remember { mutableStateOf(AddressType.entries.map { it.name }) }
            var selectedItems by remember { mutableStateOf(address.types.map { it.name }) }

            CAChipList(
                items = items,
                selectedItems = selectedItems,
                onSelectionChange = {
                    selectedItems = it
                    address.types = selectedItems.map { t -> AddressType.valueOf(t) }.toMutableList()
                },
                getLabel = { AddressType.valueOf(it).getLabel(context) },
                colorForeground = colorForeground
            )
        }
        Row(Modifier.padding(start = 5.dp, end = 5.dp, top = 1.dp, bottom = 1.dp)) {
            OutlinedTextField(
                value = street,
                onValueChange = {
                    street = it
                    address.street = street
                },
                label = {
                    Text(stringResource(R.string.contact_addresses_street), fontSize=13.sp)
                },
                colors = scheme,
                trailingIcon = {
                    IconButton(onClick = { onDelete(address) }) {
                        Icon(Icons.Filled.Delete, address.postOfficeAddress, tint = colorForeground)
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )
        }
        Row(Modifier.padding(start = 5.dp, end = 5.dp, top = 1.dp, bottom = 1.dp)) {
            Column(Modifier.weight(4f).padding(end = 5.dp)) {
                OutlinedTextField(
                    value = postal,
                    onValueChange = {
                        postal = it
                        address.postalCode = postal
                    },
                    label = {
                        Text(stringResource(R.string.contact_addresses_postal), fontSize=13.sp)
                    },
                    colors = scheme,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            Column(Modifier.weight(6f)) {
                OutlinedTextField(
                    value = locality,
                    onValueChange = {
                        locality = it
                        address.locality = locality
                    },
                    label = {
                        Text(stringResource(R.string.contact_addresses_locality), fontSize=13.sp)
                    },
                    colors = scheme,
                    trailingIcon = {
                        IconButton(
                            onClick = { expanded = !expanded }
                        ) {
                            Icon(
                                imageVector = if(expanded) Icons.Default.ArrowDropDown else Icons.Default.ArrowDropDown,
                                contentDescription = "Extended",
                                tint = colorForeground
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
        if(expanded) {
            Row(Modifier.padding(start = 5.dp, end = 5.dp, top = 1.dp, bottom = 1.dp)) {
                OutlinedTextField(
                    value = region,
                    onValueChange = {
                        region = it
                        address.region = region
                    },
                    label = {
                        Text(stringResource(R.string.contact_addresses_region), fontSize=13.sp)
                    },
                    colors = scheme,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            Row(Modifier.padding(start = 5.dp, end = 5.dp, top = 1.dp, bottom = 1.dp)) {
                OutlinedTextField(
                    value = country,
                    onValueChange = {
                        country = it
                        address.country = country
                    },
                    label = {
                        Text(stringResource(R.string.contact_addresses_country), fontSize=13.sp)
                    },
                    colors = scheme,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            Row(Modifier.padding(start = 5.dp, end = 5.dp, top = 1.dp, bottom = 1.dp)) {
                OutlinedTextField(
                    value = poAddress,
                    onValueChange = {
                        poAddress = it
                        address.postOfficeAddress = poAddress
                    },
                    label = {
                        Text(stringResource(R.string.contact_addresses_postOfficeAddress), fontSize=13.sp)
                    },
                    colors = scheme,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            Row(Modifier.padding(start = 5.dp, end = 5.dp, top = 1.dp, bottom = 1.dp)) {
                OutlinedTextField(
                    value = ext,
                    onValueChange = {
                        ext = it
                        address.extendedAddress = ext
                    },
                    label = {
                        Text(stringResource(R.string.contact_addresses_extended), fontSize=13.sp)
                    },
                    colors = scheme,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Preview(showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun AddressPreview() {
    CloudAppTheme {
        AddressItem(
            address = Address(
                id = 0L,
                uid = "",
                contactId = 0L,
                street = "Test-Street",
                types = mutableListOf(AddressType.postal, AddressType.home)
            ),
            onDelete = {},
            colorForeground = Color.White,
            colorBackground = Color.Blue,
            scheme = TextFieldDefaults.colors()
        )
    }
}

@Preview(showBackground = true)
@Preview(showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun PhoneNumberPreview() {
    CloudAppTheme {
        PhoneItem(
            phone = Phone(id = 0L, uid = "", contactId = 0L, value = "01234 5678",
                types = mutableListOf(PhoneType.CELL, PhoneType.FAX)
            ),
            onDelete = {},
            colorForeground = Color.White,
            colorBackground = Color.Blue,
            scheme = TextFieldDefaults.colors()
        )
    }
}

@Preview(showBackground = true)
@Preview(showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun EditDialogPreview() {
    CloudAppTheme {
        val book1 = Group(0, stringResource(R.string.contacts_all), stringResource(R.string.contacts_all), "")
        val book2 = Group(0, "test1", "Test 1", "").apply { writeContent = 1 }
        val book3 = Group(0, "test2", "", "").apply { writeContent = 0 }

        ContactDialog(contact = fakeContact(1), {}, {}, {}, Color.Blue, Color.White, listOf(book1, book2, book3), listOf(), book1)
    }
}


@Preview(showBackground = true)
@Preview(showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
fun TabControlPreview() {
    CloudAppTheme {
        TabControl(
            LinkedList(), {},
            LinkedList(), {},
            LinkedList(), {},
            {}, "",
            Color.Blue, Color.White,
            scheme = TextFieldDefaults.colors()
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