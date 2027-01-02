/*
 * Copyright (c) 2025 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.features.contact.sheets

import android.content.res.Configuration
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsIgnoringVisibility
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.domjos.cloudapp2.core.ui.R
import de.domjos.cloudapp2.core.ui.extensions.openContact
import de.domjos.cloudapp2.core.ui.helper.ImageHelper
import de.domjos.cloudapp2.core.ui.ui.theme.CloudAppTheme
import de.domjos.cloudapp2.core.db.model.contacts.Contact
import de.domjos.cloudapp2.features.contact.dialogs.fakeContact
import de.domjos.cloudapp2.features.contact.screens.getAddressTypeLabel
import de.domjos.cloudapp2.features.contact.screens.getPhoneTypeLabel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import androidx.compose.ui.platform.LocalLocale

@Composable
fun ContactSheet(
    contact: Contact,
    locale: Locale,
    openPhone: (String) -> Unit,
    openEmail: (String) -> Unit,
    openNavigation: (String) -> Unit,
    hasPhone: (String) -> Boolean,
    hasEmail: (String) -> Boolean,
    hasNavigation: (String) -> Boolean,
    colorForeground: Color,
    colorBackground: Color
) {

    val name = contact.toString()

    val context = LocalContext.current
    val sdf = SimpleDateFormat("dd.MM.yyyy", locale)
    val dt = sdf.format(contact.birthDay ?: Date())
    val scrollable = rememberScrollState()

    Column(
        modifier = Modifier
            .background(colorBackground)
            .padding(4.dp)
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .wrapContentHeight()
                .padding(5.dp)
                .verticalScroll(scrollable),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically) {
            if(contact.photo != null) {
                val data = ImageHelper.convertImageByteArrayToBitmap(contact.photo!!)
                if(data != null) {
                    Image(
                        data.asImageBitmap(),
                        contentDescription = name,
                        Modifier
                            .width(100.dp)
                            .height(100.dp)
                            .clip(RoundedCornerShape(10.dp))
                    )
                } else {
                    Image(
                        painterResource(id = R.drawable.baseline_person_24),
                        contentDescription = name,
                        colorFilter = ColorFilter.tint(colorForeground),
                        modifier = Modifier
                            .width(100.dp)
                            .height(100.dp)
                            .clip(RoundedCornerShape(10.dp))
                    )
                }
            } else {
                Image(
                    painterResource(id = R.drawable.baseline_person_24),
                    contentDescription = name,
                    colorFilter = ColorFilter.tint(colorForeground),
                    modifier = Modifier
                        .width(100.dp)
                        .height(100.dp)
                        .clip(RoundedCornerShape(10.dp))
                )
            }
        }
        Row(
            Modifier
                .fillMaxWidth()
                .wrapContentHeight()
                .padding(2.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically) {
            Text(
                name,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                modifier = Modifier.basicMarquee(),
                color = colorForeground
            )
        }
        HorizontalDivider(thickness = 1.dp, color = colorForeground)
        if(contact.birthDay != null) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .wrapContentHeight()
                    .padding(2.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically) {
                Column(
                    Modifier
                        .weight(1f)
                        .padding(2.dp),
                    horizontalAlignment = Alignment.End) {
                    Text(
                        stringResource(id = R.string.contact_birthDate),
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = colorForeground
                    )
                }
                Column(
                    Modifier
                        .weight(1f)
                        .padding(2.dp),
                    horizontalAlignment = Alignment.Start) {
                    Text(
                        dt,
                        fontWeight = FontWeight.Normal,
                        fontSize = 18.sp,
                        color = colorForeground
                    )
                }
            }
        }
        if(contact.organization != "") {
            Row(
                Modifier
                    .fillMaxWidth()
                    .wrapContentHeight()
                    .padding(2.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically) {
                Column(
                    Modifier
                        .weight(1f)
                        .padding(2.dp),
                    horizontalAlignment = Alignment.End) {
                    Text(
                        stringResource(id = R.string.contact_org),
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = colorForeground
                    )
                }
                Column(
                    Modifier
                        .weight(1f)
                        .padding(2.dp),
                    horizontalAlignment = Alignment.Start) {
                    Text(
                        contact.organization!!,
                        fontWeight = FontWeight.Normal,
                        fontSize = 18.sp,
                        color = colorForeground
                    )
                }
            }
        }
        if(contact.categories.isNotEmpty()) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .wrapContentHeight()
                    .padding(2.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically) {
                Column(
                    Modifier
                        .weight(1f)
                        .padding(2.dp),
                    horizontalAlignment = Alignment.End) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Default.List,
                        contentDescription = "Lists",
                        tint = colorForeground
                    )
                }
                Column(
                    Modifier
                        .weight(1f)
                        .padding(2.dp),
                    horizontalAlignment = Alignment.Start) {
                    Text(
                        contact.categories.joinToString(", "),
                        fontWeight = FontWeight.Normal,
                        fontSize = 18.sp,
                        color = colorForeground
                    )
                }
            }
        }
        if(contact.additional != "") {
            Row(
                Modifier
                    .fillMaxWidth()
                    .wrapContentHeight()
                    .padding(2.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically) {
                Column(
                    Modifier
                        .weight(1f)
                        .padding(2.dp),
                    horizontalAlignment = Alignment.End) {
                    Text(
                        stringResource(id = R.string.contact_additional),
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = colorForeground
                    )
                }
                Column(
                    Modifier
                        .weight(1f)
                        .padding(2.dp),
                    horizontalAlignment = Alignment.Start) {
                    Text(
                        contact.additional!!,
                        fontWeight = FontWeight.Normal,
                        fontSize = 18.sp,
                        color = colorForeground
                    )
                }
            }
        }
        HorizontalDivider(thickness = 1.dp, color = colorForeground)
        contact.phoneNumbers
            .filter { it.value.isNotBlank() }
            .forEach { number ->

            Row(
                Modifier
                    .fillMaxWidth()
                    .wrapContentHeight()
                    .padding(1.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically) {
                Column(
                    Modifier
                        .weight(1f)
                        .padding(1.dp)) {
                    OutlinedIconButton(
                        onClick = { openPhone(number.value) },
                        enabled = hasPhone(number.value),
                        colors = IconButtonDefaults.outlinedIconButtonColors(
                            contentColor = colorForeground,
                            containerColor = colorBackground
                        ),
                        border = BorderStroke(1.dp, colorForeground),
                        modifier = Modifier.padding(2.dp)
                    ) {
                        Icon(Icons.Filled.Phone, number.value)
                    }
                }
                Column(
                    Modifier
                        .weight(5f)
                        .padding(1.dp),
                    horizontalAlignment = Alignment.Start) {
                    Text(
                        number.value,
                        fontWeight = FontWeight.Normal,
                        fontSize = 18.sp,
                        color = colorForeground
                    )
                }
                Column(
                    Modifier
                        .weight(4f)
                        .padding(1.dp),
                    horizontalAlignment = Alignment.End) {
                    FlowRow {
                        number.types.forEach { type ->
                            Tag(getPhoneTypeLabel(type), colorForeground, colorBackground)
                        }
                    }
                }
            }
        }
        if(contact.phoneNumbers.any { it.value.isNotBlank() }) {
            HorizontalDivider(thickness = 1.dp, color = colorForeground)
        }
        contact.emailAddresses
            .filter { it.value.isNotBlank() }
            .forEach { email ->

            Row(
                Modifier
                    .fillMaxWidth()
                    .wrapContentHeight()
                    .padding(1.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically) {
                Column(
                    Modifier
                        .weight(2f)
                        .padding(1.dp)) {
                    OutlinedIconButton(
                        onClick = { openEmail(email.value) },
                        enabled = hasEmail(email.value),
                        colors = IconButtonDefaults.outlinedIconButtonColors(
                            contentColor = colorForeground,
                            containerColor = colorBackground
                        ),
                        border = BorderStroke(1.dp, colorForeground),
                        modifier = Modifier.padding(2.dp)
                    ) {
                        Icon(Icons.Filled.Email, email.value)
                    }
                }
                Column(
                    Modifier
                        .weight(18f)
                        .padding(1.dp),
                    horizontalAlignment = Alignment.Start) {
                    Text(
                        email.value,
                        fontWeight = FontWeight.Normal,
                        fontSize = 18.sp,
                        color = colorForeground
                    )
                }
            }
        }
        if(contact.emailAddresses.any { it.value.isNotBlank() }) {
            HorizontalDivider(thickness = 1.dp, color = colorForeground)
        }

        contact.addresses.forEach { address ->
            Row {
                Column(
                    modifier = Modifier
                        .weight(1f),
                    verticalArrangement = Arrangement.Center
                ) {
                    val navAddress = "${address.street}, ${address.postalCode} ${address.locality}, ${address.country}"

                    OutlinedIconButton(
                        onClick = { openNavigation(navAddress) },
                        enabled = hasNavigation(navAddress),
                        colors = IconButtonDefaults.outlinedIconButtonColors(
                            contentColor = colorForeground,
                            containerColor = colorBackground
                        ),
                        border = BorderStroke(1.dp, colorForeground),
                        modifier = Modifier.padding(2.dp)
                    ) {
                        Icon(Icons.Filled.LocationOn, navAddress)
                    }
                }
                Column(
                    modifier = Modifier.weight(9f)
                ) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .wrapContentHeight()
                            .padding(1.dp),
                        horizontalArrangement = Arrangement.Start,
                        verticalAlignment = Alignment.CenterVertically) {
                        FlowRow {
                            address.types.forEach { type ->
                                Tag(getAddressTypeLabel(type), colorForeground, colorBackground)
                            }
                        }
                    }
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .wrapContentHeight()
                            .padding(1.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically) {
                        if(address.postOfficeAddress?.isNotBlank() == true) {
                            Column(
                                Modifier
                                    .weight(1f)
                                    .padding(1.dp),
                                horizontalAlignment = Alignment.Start) {
                                Text(
                                    stringResource(R.string.contact_addresses_postOfficeAddress),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 18.sp,
                                    color = colorForeground,
                                    modifier = Modifier.basicMarquee()
                                )
                            }
                            Column(
                                Modifier
                                    .weight(1f)
                                    .padding(1.dp),
                                horizontalAlignment = Alignment.Start) {
                                Text(
                                    address.postOfficeAddress!!,
                                    fontWeight = FontWeight.Normal,
                                    fontSize = 18.sp,
                                    color = colorForeground,
                                    modifier = Modifier.basicMarquee()
                                )
                            }
                        }
                    }
                    if(address.street.isNotBlank()) {
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .wrapContentHeight()
                                .padding(1.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically) {
                            Column(
                                Modifier
                                    .weight(1f)
                                    .padding(1.dp),
                                horizontalAlignment = Alignment.Start) {
                                Text(
                                    stringResource(id = R.string.contact_addresses_street),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 18.sp,
                                    color = colorForeground,
                                    modifier = Modifier.basicMarquee()
                                )
                            }
                            Column(
                                Modifier
                                    .weight(1f)
                                    .padding(1.dp),
                                horizontalAlignment = Alignment.Start) {
                                Text(
                                    address.street,
                                    fontWeight = FontWeight.Normal,
                                    fontSize = 18.sp,
                                    color = colorForeground,
                                    modifier = Modifier.basicMarquee()
                                )
                            }
                        }
                    }
                    if(address.locality?.isNotBlank() == true) {
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .wrapContentHeight()
                                .padding(1.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically) {
                            Column(
                                Modifier
                                    .weight(1f)
                                    .padding(1.dp),
                                horizontalAlignment = Alignment.Start) {
                                Text(
                                    stringResource(id = R.string.contact_addresses_locality),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 18.sp,
                                    color = colorForeground,
                                    modifier = Modifier.basicMarquee()
                                )
                            }
                            Column(
                                Modifier
                                    .weight(1f)
                                    .padding(1.dp),
                                horizontalAlignment = Alignment.Start) {
                                Text(
                                    "${address.postalCode} ${address.locality}",
                                    fontWeight = FontWeight.Normal,
                                    fontSize = 18.sp,
                                    color = colorForeground,
                                    modifier = Modifier.basicMarquee()
                                )
                            }
                        }
                    }
                    if(address.region?.isNotBlank() == true) {
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .wrapContentHeight()
                                .padding(1.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically) {
                            Column(
                                Modifier
                                    .weight(1f)
                                    .padding(1.dp),
                                horizontalAlignment = Alignment.Start) {
                                Text(
                                    stringResource(id = R.string.contact_addresses_region),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 18.sp,
                                    color = colorForeground,
                                    modifier = Modifier.basicMarquee()
                                )
                            }
                            Column(
                                Modifier
                                    .weight(1f)
                                    .padding(1.dp),
                                horizontalAlignment = Alignment.Start) {
                                Text(
                                    address.region!!,
                                    fontWeight = FontWeight.Normal,
                                    fontSize = 18.sp,
                                    color = colorForeground,
                                    modifier = Modifier.basicMarquee()
                                )
                            }
                        }
                    }
                    if(address.country?.isNotBlank() == true) {
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .wrapContentHeight()
                                .padding(1.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically) {
                            Column(
                                Modifier
                                    .weight(1f)
                                    .padding(1.dp),
                                horizontalAlignment = Alignment.Start) {
                                Text(
                                    stringResource(id = R.string.contact_addresses_country),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 18.sp,
                                    color = colorForeground,
                                    modifier = Modifier.basicMarquee()
                                )
                            }
                            Column(
                                Modifier
                                    .weight(1f)
                                    .padding(1.dp),
                                horizontalAlignment = Alignment.Start) {
                                Text(
                                    address.country!!,
                                    fontWeight = FontWeight.Normal,
                                    fontSize = 18.sp,
                                    color = colorForeground,
                                    modifier = Modifier.basicMarquee()
                                )
                            }
                        }
                    }
                    if(address.extendedAddress?.isNotBlank() == true) {
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .wrapContentHeight()
                                .padding(top = 1.dp, start = 1.dp, end = 1.dp, bottom = 3.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically) {
                            Column(
                                Modifier
                                    .weight(1f)
                                    .padding(1.dp),
                                horizontalAlignment = Alignment.Start) {
                                Text(
                                    stringResource(id = R.string.contact_addresses_extended),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 18.sp,
                                    color = colorForeground,
                                    modifier = Modifier.basicMarquee()
                                )
                            }
                            Column(
                                Modifier
                                    .weight(1f)
                                    .padding(1.dp),
                                horizontalAlignment = Alignment.Start) {
                                Text(
                                    address.extendedAddress!!,
                                    fontWeight = FontWeight.Normal,
                                    fontSize = 18.sp,
                                    color = colorForeground,
                                    modifier = Modifier.basicMarquee()
                                )
                            }
                        }
                    }
                }
            }
            HorizontalDivider(modifier = Modifier.padding(bottom = 5.dp))
        }

        if(contact.contactId?.isNotBlank() == true) {
            HorizontalDivider(thickness = 1.dp, color = colorForeground)
            Row(
                Modifier
                    .fillMaxWidth()
                    .wrapContentHeight()
                    .padding(5.dp),
                horizontalArrangement = Arrangement.Center) {
                Button(onClick = { context.openContact(contact.contactId!!) }, Modifier.height(50.dp)) {
                    Text(
                        stringResource(R.string.contact_open),
                        color = colorForeground
                    )
                }
            }
        }
        Spacer(
            Modifier.windowInsetsBottomHeight(
                WindowInsets.navigationBarsIgnoringVisibility
            )
        )
    }
}

@Composable
private fun Tag(item: String, colorBackground: Color, colorForeground: Color) {
    Column(Modifier.padding(1.dp)) {
        Row(Modifier.background(color = colorBackground, shape = RoundedCornerShape(3.dp))) {
            Column(Modifier.padding(start = 3.dp, end = 2.dp)) {
                Icon(Icons.Default.Star, contentDescription = item, tint = colorForeground)
            }
            Column(Modifier.padding(end = 3.dp)) {
                Text(item, color = colorForeground, fontSize = 10.sp)
            }
        }
    }
}

@Preview(showBackground = true)
@Preview(uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun BottomSheetPreview() {
    CloudAppTheme {
        ContactSheet(
            contact = fakeContact(0),
            locale = LocalLocale.current.platformLocale,
            openPhone = {},
            openEmail = {},
            openNavigation = {},
            hasPhone = {true},
            hasEmail = {true},
            hasNavigation = {true},
            Color.Green,
            Color.Blue
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun TagPreview() {
    CloudAppTheme {
        Tag("Test", Color.Blue, Color.White)
    }
}