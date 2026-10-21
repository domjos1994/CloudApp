/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.dojodev.cloudapp2.feature.administration.dialogs

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.domjos.cloudapp2.core.data.model.provisioning.UserDetails
import de.domjos.cloudapp2.core.ui.R
import de.domjos.cloudapp2.core.ui.components.CACheckedListBox
import de.domjos.cloudapp2.core.ui.components.CAPasswordBox
import de.domjos.cloudapp2.core.ui.components.CASwitch
import de.domjos.cloudapp2.core.ui.components.CATextBox
import de.domjos.cloudapp2.core.ui.dialogs.CADialogWrapper
import de.domjos.cloudapp2.core.ui.helper.ConnectivityViewModel
import de.domjos.cloudapp2.core.ui.model.CAValidation

@Composable
fun UserDialog(
    viewModel: UserDialogViewModel = hiltViewModel(),
    userDetails: UserDetails?,
    onDismiss: (Boolean) -> Unit,
    colorForeground: Color,
    colorBackground: Color
) {
    val groupList by viewModel.groups.collectAsStateWithLifecycle()
    val subadminList by viewModel.subadmins.collectAsStateWithLifecycle()
    val fieldList by viewModel.fields.collectAsStateWithLifecycle()

    var name by remember { mutableStateOf(TextFieldValue(userDetails?.id ?: "")) }
    val isNameReadOnly by remember { mutableStateOf(userDetails != null) }

    var enabled by remember { mutableStateOf(userDetails?.enabled ?: false) }
    var displayName by remember { mutableStateOf(TextFieldValue(userDetails?.displayname ?: "")) }
    var password by remember { mutableStateOf(TextFieldValue(userDetails?.password ?: "")) }
    var email by remember { mutableStateOf(TextFieldValue(userDetails?.email ?: "")) }
    var quota by remember { mutableIntStateOf(userDetails?.quota ?: 0) }
    var language by remember { mutableStateOf(TextFieldValue(userDetails?.language ?: "")) }
    var groups by remember { mutableStateOf(userDetails?.groups?.toList() ?: listOf()) }
    var subAdmins by remember { mutableStateOf(userDetails?.subadmin?.toList() ?: listOf()) }
    var phone by remember { mutableStateOf(TextFieldValue(userDetails?.phone ?: "")) }
    var organization by remember { mutableStateOf(TextFieldValue(userDetails?.organisation ?: "")) }
    var role by remember { mutableStateOf(TextFieldValue(userDetails?.role ?: "")) }
    var address by remember { mutableStateOf(TextFieldValue(userDetails?.address ?: "")) }
    var twitter by remember { mutableStateOf(TextFieldValue(userDetails?.twitter ?: "")) }
    var website by remember { mutableStateOf(TextFieldValue(userDetails?.website ?: "")) }
    var fediverse by remember { mutableStateOf(TextFieldValue(userDetails?.fediverse ?: "")) }
    var headLine by remember { mutableStateOf(TextFieldValue(userDetails?.headline ?: "")) }
    var about by remember { mutableStateOf(TextFieldValue(userDetails?.biography ?: "")) }

    var isNameValid by remember { mutableStateOf(isNameReadOnly || name.text.isNotEmpty()) }
    var isEmailValid by remember { mutableStateOf(userDetails != null || password.text.isNotEmpty() || (password.text.isEmpty() && email.text.isNotEmpty())) }
    var isPasswordValid by remember { mutableStateOf(userDetails != null || email.text.isNotEmpty() || (email.text.isEmpty() && password.text.isNotEmpty())) }

    ConnectivityViewModel.Init(viewModel)

    CADialogWrapper(
        title = stringResource(R.string.administration_users),
        onShowDialog = onDismiss,
        onSave = {
            val details = userDetails ?: UserDetails()
            if(!isNameReadOnly) {
                details.id = name.text
            }
            if(fieldList.contains("displayname")) {
                details.displayname = displayName.text
            }
            if(fieldList.contains("email")) {
                details.email = email.text
            }
            details.password = password.text
            if(fieldList.contains("quota")) {
                details.quota = quota
            }
            if(fieldList.contains("language") && userDetails == null) {
                details.language = language.text
            }
            if(fieldList.contains("address")) {
                details.address = address.text
            }
            if(fieldList.contains("phone")) {
                details.phone = phone.text
            }
            if(fieldList.contains("website")) {
                details.website = website.text
            }
            if(fieldList.contains("twitter")) {
                details.twitter = twitter.text
            }
            if(fieldList.contains("headline")) {
                details.headline = headLine.text
            }
            if(fieldList.contains("biography")) {
                details.biography = about.text
            }
            if(fieldList.contains("organisation")) {
                details.organisation = organization.text
            }
            if(fieldList.contains("role")) {
                details.role = role.text
            }
            if(fieldList.contains("fediverse")) {
                details.fediverse = fediverse.text
            }
            if(subadminList.isNotEmpty()) {
                details.subadmin = subAdmins.toTypedArray()
            }
            if(groupList.isNotEmpty()) {
                details.groups = groups.toTypedArray()
            }
            details.enabled = enabled
            viewModel.insertOrUpdate(details) {
                onDismiss(false)
            }
        },
        enabled = isNameValid && isEmailValid && isPasswordValid,
        colorForeground = colorForeground,
        colorBackground = colorBackground
    ) {

        val emailValidation = CAValidation(required = userDetails == null && password.text.isEmpty(), min = 0, max = 255)
        val passwordValidation = CAValidation(required = userDetails == null && email.text.isEmpty(), min = if(userDetails == null && email.text.isEmpty()) 10 else 0, max = 255)

        CASwitch(
            value = enabled,
            onValueChange = { enabled = it },
            text = stringResource(R.string.administration_profileEnabled),
            colorForeground = colorForeground,
            colorBackground = colorBackground
        )

        CATextBox(
            value = name,
            onValueChange = {
                name = it
                isNameValid = isNameReadOnly || name.text.isNotEmpty()
            },
            label = stringResource(R.string.administration_username),
            enabled = !isNameReadOnly,
            modifier = Modifier.fillMaxWidth().padding(2.dp),
            validation = CAValidation(required = !isNameReadOnly),
            colorForeground = colorForeground,
            colorBackground = colorBackground
        )
        if(fieldList.contains("displayname")) {
            CATextBox(
                value = displayName,
                onValueChange = {
                    displayName = it
                },
                label = stringResource(R.string.administration_displayname),
                modifier = Modifier.fillMaxWidth().padding(2.dp),
                colorForeground = colorForeground,
                colorBackground = colorBackground
            )
        }
        if(fieldList.contains("email")) {
            CATextBox(
                value = email,
                onValueChange = {
                    email = it
                    isEmailValid = userDetails != null || password.text.isNotEmpty() || (password.text.isEmpty() && email.text.isNotEmpty())
                    isPasswordValid = userDetails != null || email.text.isNotEmpty() || (email.text.isEmpty() && password.text.isNotEmpty())
                    emailValidation.required = userDetails == null && password.text.isEmpty()
                    passwordValidation.required = userDetails == null && email.text.isEmpty()
                    passwordValidation.min = if(userDetails == null && email.text.isEmpty()) 10 else 0
                },
                label = stringResource(R.string.administration_email),
                validation = emailValidation,
                modifier = Modifier.fillMaxWidth().padding(2.dp),
                colorForeground = colorForeground,
                colorBackground = colorBackground
            )
        }
        CAPasswordBox(
            value = password,
            onValueChange = {
                password = it
                isEmailValid = userDetails != null || password.text.isNotEmpty() || (password.text.isEmpty() && email.text.isNotEmpty())
                isPasswordValid = userDetails != null || email.text.isNotEmpty() || (email.text.isEmpty() && password.text.isNotEmpty())
                emailValidation.required = userDetails == null && password.text.isEmpty()
                passwordValidation.required = userDetails == null && email.text.isEmpty()
                passwordValidation.min = if(userDetails == null && email.text.isEmpty()) 10 else 0
            },
            label = stringResource(R.string.chats_rooms_password),
            validation = passwordValidation,
            modifier = Modifier.fillMaxWidth().padding(2.dp),
            colorForeground = colorForeground,
            colorBackground = colorBackground
        )
        if(groupList.isNotEmpty()) {
            Text(stringResource(R.string.administration_groups))
            CACheckedListBox(
                items = groupList,
                checkedItems = groups,
                onCheckedChange = { groups = it },
                colorForeground = colorForeground,
                colorBackground = colorBackground
            )
        }
        if(subadminList.isNotEmpty()) {
            Text(stringResource(R.string.administration_subAdmin))
            CACheckedListBox(
                items = subadminList,
                checkedItems = subAdmins,
                onCheckedChange = { subAdmins = it },
                colorForeground = colorForeground,
                colorBackground = colorBackground
            )
        }
        if(fieldList.contains("phone")) {
            CATextBox(
                value = phone,
                onValueChange = {
                    phone = it
                },
                label = stringResource(R.string.administration_phone),
                modifier = Modifier.fillMaxWidth().padding(2.dp),
                colorForeground = colorForeground,
                colorBackground = colorBackground
            )
        }
        if(fieldList.contains("address")) {
            CATextBox(
                value = address,
                onValueChange = {
                    address = it
                },
                label = stringResource(R.string.administration_address),
                modifier = Modifier.fillMaxWidth().padding(2.dp),
                colorForeground = colorForeground,
                colorBackground = colorBackground
            )
        }
        if(fieldList.contains("organisation")) {
            CATextBox(
                value = organization,
                onValueChange = {
                    organization = it
                },
                label = stringResource(R.string.administration_organisation),
                modifier = Modifier.fillMaxWidth().padding(2.dp),
                colorForeground = colorForeground,
                colorBackground = colorBackground
            )
        }
        if(fieldList.contains("role")) {
            CATextBox(
                value = role,
                onValueChange = {
                    role = it
                },
                label = stringResource(R.string.administration_role),
                modifier = Modifier.fillMaxWidth().padding(2.dp),
                colorForeground = colorForeground,
                colorBackground = colorBackground
            )
        }
        if(fieldList.contains("website")) {
            CATextBox(
                value = website,
                onValueChange = {
                    website = it
                },
                label = stringResource(R.string.administration_website),
                modifier = Modifier.fillMaxWidth().padding(2.dp),
                colorForeground = colorForeground,
                colorBackground = colorBackground
            )
        }
        if(fieldList.contains("twitter")) {
            CATextBox(
                value = twitter,
                onValueChange = {
                    twitter = it
                },
                label = stringResource(R.string.administration_twitter),
                modifier = Modifier.fillMaxWidth().padding(2.dp),
                colorForeground = colorForeground,
                colorBackground = colorBackground
            )
        }
        if(fieldList.contains("fediverse")) {
            CATextBox(
                value = fediverse,
                onValueChange = {
                    fediverse = it
                },
                label = stringResource(R.string.administration_fediverse),
                modifier = Modifier.fillMaxWidth().padding(2.dp),
                colorForeground = colorForeground,
                colorBackground = colorBackground
            )
        }

        if(fieldList.contains("headline")) {
            CATextBox(
                value = headLine,
                onValueChange = {
                    headLine = it
                },
                label = stringResource(R.string.administration_headline),
                modifier = Modifier.fillMaxWidth().padding(2.dp),
                colorForeground = colorForeground,
                colorBackground = colorBackground
            )
        }
        if(fieldList.contains("biography")) {
            CATextBox(
                value = about,
                onValueChange = {
                    about = it
                },
                label = stringResource(R.string.administration_biography),
                modifier = Modifier.fillMaxWidth().padding(2.dp),
                colorForeground = colorForeground,
                colorBackground = colorBackground
            )
        }
    }

}