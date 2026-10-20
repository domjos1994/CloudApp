/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.dojodev.cloudapp2.feature.administration.sheets

import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.domjos.cloudapp2.core.data.model.provisioning.UserDetails
import de.domjos.cloudapp2.core.ui.R
import de.domjos.cloudapp2.core.ui.extensions.bytesToHumanReadableSize
import de.domjos.cloudapp2.core.ui.extensions.frontend
import de.domjos.cloudapp2.core.ui.extensions.openEmail
import de.domjos.cloudapp2.core.ui.extensions.openPhone
import de.domjos.cloudapp2.core.ui.extensions.openUrl
import java.util.Date

@Composable
fun UserListDetails(
    details: UserDetails?,
    sendWelcome: (UserDetails) -> Unit,
    colorForeground: Color,
    colorBackground: Color
) {
    details ?: return

    val context = LocalContext.current

    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .padding(5.dp)
                .background(colorBackground)
                .verticalScroll(rememberScrollState())
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(2.dp),
            horizontalArrangement = Arrangement.Center
        ) {
            Text(
                text = details.id,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = colorForeground,
                maxLines = 1,
                modifier = Modifier
                    .basicMarquee()
            )
        }
        if(details.displayname.isNotBlank()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(2.dp),
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    text = details.id,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = colorForeground,
                    maxLines = 1,
                    modifier = Modifier
                        .basicMarquee()
                )
            }
        }
        HorizontalDivider(color = colorForeground)
        RowItem(
            label = stringResource(R.string.administration_groups),
            value = details.groups.joinToString(", "),
            colorForeground = colorForeground
        )
        RowItem(
            label = stringResource(R.string.administration_subAdmin),
            value = details.subadmin.joinToString(", "),
            colorForeground = colorForeground
        )
        HorizontalDivider(color = colorForeground)

        RowItem(
            label = stringResource(R.string.administration_email),
            value = details.email,
            colorForeground = colorForeground,
            onClick = { context.openEmail(it) }
        )
        if(details.email.isNotBlank()) {
            Row {
                Button(
                    onClick = {
                        sendWelcome(details)
                    }
                ) {
                    Text(
                        text = stringResource(R.string.administration_send_welcome),
                        color = colorForeground
                    )
                }
            }
        }
        RowItem(
            label = stringResource(R.string.administration_phone),
            value = details.phone,
            colorForeground = colorForeground,
            onClick = { context.openPhone(it) }
        )
        RowItem(
            label = stringResource(R.string.administration_address),
            value = details.address,
            colorForeground = colorForeground
        )
        if(
            details.email.isNotBlank() ||
            details.phone.isNotBlank() ||
            details.address.isNotBlank())
            HorizontalDivider(color = colorForeground)

        RowItem(
            label = stringResource(R.string.administration_website),
            value = details.website,
            colorForeground = colorForeground,
            onClick = { context.openUrl(it) }
        )
        RowItem(
            label = stringResource(R.string.administration_twitter),
            value = details.twitter,
            colorForeground = colorForeground,
            onClick = { context.openUrl("https://x.com/$it") }
        )
        RowItem(
            label = stringResource(R.string.administration_fediverse),
            value = details.fediverse,
            colorForeground = colorForeground
        )
        if(
            details.website.isNotBlank() ||
            details.twitter.isNotBlank() ||
            details.fediverse.isNotBlank())
            HorizontalDivider(color = colorForeground)

        RowItem(
            label = stringResource(R.string.administration_organisation),
            value = details.organisation,
            colorForeground = colorForeground
        )
        RowItem(
            label = stringResource(R.string.administration_role),
            value = details.role,
            colorForeground = colorForeground
        )
        if(details.organisation.isNotBlank() || details.role.isNotBlank())
            HorizontalDivider(color = colorForeground)

        RowItem(
            label = stringResource(R.string.administration_storageLocation),
            value = details.storageLocation,
            colorForeground = colorForeground
        )
        RowItem(
            label = stringResource(R.string.administration_lastLogin),
            value = if(details.lastLogin > 0) Date(details.lastLogin).frontend(context, false) else null,
            colorForeground = colorForeground
        )
        RowItem(
            label = stringResource(R.string.administration_quota),
            value = if(details.quota > 0) details.quota.toLong().bytesToHumanReadableSize() else null,
            colorForeground = colorForeground
        )
        if(details.storageLocation.isNotBlank() || details.lastLogin > 0 || details.quota > 0)
            HorizontalDivider(color = colorForeground)
        RowItem(
            label = stringResource(R.string.administration_manager),
            value = details.manager,
            colorForeground = colorForeground
        )
        RowItem(
            label = stringResource(R.string.administration_backend),
            value = details.backend,
            colorForeground = colorForeground
        )
        RowItem(
            label = stringResource(R.string.administration_headline),
            value = details.headline,
            colorForeground = colorForeground
        )
        RowItem(
            label = stringResource(R.string.administration_biography),
            value = details.biography,
            colorForeground = colorForeground
        )
        RowItem(
            label = stringResource(R.string.administration_language),
            value = details.language,
            colorForeground = colorForeground
        )
    }
}

@Composable
fun RowItem(
    label: String,
    value: String?,
    colorForeground: Color,
    onClick: ((String) -> Unit)? = null
) {
    if(!value.isNullOrBlank()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(2.dp)
        ) {
            Column(
                modifier = Modifier
                    .weight(4f)
            ) {
                Text(
                    text = label,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = colorForeground,
                    maxLines = 1,
                    modifier = Modifier
                        .basicMarquee()
                )
            }
            Column(
                modifier = Modifier
                    .weight(6f)
            ) {
                var modifier = Modifier.basicMarquee()
                if(onClick != null) {
                    modifier = modifier.clickable {
                        onClick(value)
                    }
                }

                Text(
                    text = value,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Normal,
                    color = colorForeground,
                    maxLines = 1,
                    modifier = modifier
                )
            }
        }
    }
}