/*
 * Copyright (c) 2025 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.dialogs

import android.annotation.SuppressLint
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.tooling.preview.PreviewScreenSizes
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberPermissionState
import de.domjos.cloudapp2.core.ui.Faker
import de.domjos.cloudapp2.background.deleteSyncAccount
import de.domjos.cloudapp2.background.getOrCreateSyncAccount
import de.domjos.cloudapp2.core.data.QRCode
import de.domjos.cloudapp2.core.ui.R
import de.domjos.cloudapp2.core.ui.dialogs.CADialogWrapper
import de.domjos.cloudapp2.core.ui.ui.theme.CloudAppTheme
import de.domjos.cloudapp2.core.db.model.Authentication
import de.domjos.cloudapp2.core.ui.dialogs.CAAuthenticationDeleteDialog
import de.domjos.cloudapp2.core.ui.components.CAPasswordBox
import de.domjos.cloudapp2.core.ui.components.CATextBox
import de.domjos.cloudapp2.core.ui.model.CAValidation
import de.domjos.cloudapp2.screens.AuthenticationUiState
import de.domjos.cloudapp2.screens.AuthenticationViewModel
import de.domjos.cloudapp2.screens.CameraScreen

@OptIn(ExperimentalPermissionsApi::class)
@Composable
fun AuthenticationDialog(
    viewModel: AuthenticationViewModel = hiltViewModel(),
    onSelectedChange: (Authentication) -> Unit,
    authentication: Authentication?,
    setShowDialog: (Boolean) -> Unit,
    canCancel: Boolean,
    colorForeground: Color,
    colorBackground: Color) {

    var showPreview by remember { mutableStateOf(false) }
    val showPermission = remember { mutableStateOf(false) }
    val currentItem by remember { mutableStateOf(authentication?.copy()) }

    val lifecycle = LocalLifecycleOwner.current.lifecycle

    val authentications by produceState<AuthenticationUiState>(
        initialValue = AuthenticationUiState.Loading,
        key1 = lifecycle,
        key2 = viewModel
    ) {
        lifecycle.repeatOnLifecycle(state = Lifecycle.State.STARTED) {
            viewModel.uiState.collect { value = it }
        }
    }
    if(authentications is AuthenticationUiState.Error) {
        return
    }

    val cameraState = rememberPermissionState(android.Manifest.permission.CAMERA)
    if(showPermission.value) {
        SideEffect {
            cameraState.run {
                launchPermissionRequest().run {
                    showPreview = true
                }
            }
        }
    }



    if(authentications is AuthenticationUiState.Success) {
        val items = (authentications as AuthenticationUiState.Success).data
        AuthenticationDialog(
            authentications = items,
            onDelete = {viewModel.deleteAuthentication(it)},
            onDeleteFiles = {viewModel.deleteLocalData(it)},
            onUpdate = {a,b ->viewModel.updateAuthentication(a,b)},
            onInsert = {a,b,c -> viewModel.insertAuthentication(a,b,c)},
            onCheckAuthentications = {viewModel.checkAuthentications(it) {} },
            onCheckConnection = {a,b -> viewModel.checkConnection(a, b)},
            onClickPreview = {
                if(cameraState.status.isGranted) {
                    showPreview = !showPreview
                } else {
                    showPermission.value = true
                }
            },
            preview = {
                if(showPreview) {
                    CameraScreen(
                        modifier = Modifier.fillMaxWidth().height(300.dp),
                        onSuccess = {code ->
                            showPreview = false
                            it(code)
                        }
                    )
                }
            },
            onSelectedChange = onSelectedChange,
            authentication = currentItem,
            setShowDialog = setShowDialog,
            canCancel = canCancel,
            colorForeground = colorForeground,
            colorBackground = colorBackground
        )
    }
}

@SuppressLint("LocalContextGetResourceValueCall")
@Composable
private fun AuthenticationDialog(
    authentications: List<Authentication>,
    onDelete: (Authentication) -> Unit,
    onDeleteFiles: (Authentication) -> Unit,
    onUpdate: (Authentication, String) -> Unit,
    onInsert: (Authentication, String, ((Long) -> Unit)) -> Unit,
    onCheckAuthentications: (Authentication) -> Unit,
    onCheckConnection: (Authentication, onSuccess: (Boolean, Any) -> Unit) -> Unit,
    onSelectedChange: (Authentication) -> Unit,
    onClickPreview: () -> Unit,
    preview: @Composable (((String)->Unit)) -> Unit,
    authentication: Authentication?,
    setShowDialog: (Boolean) -> Unit,
    canCancel: Boolean,
    colorForeground: Color,
    colorBackground: Color) {

    // init values and set item if authentication exists
    val prefix = "https://"

    var error by remember { mutableStateOf<String?>(null) }
    val id by remember(authentication) {
        mutableLongStateOf(
            authentication?.id ?: 0L
        )
    }
    var title by remember(authentication) {
        mutableStateOf(
            TextFieldValue(
                authentication?.title ?: ""
            )
        )
    }
    var url by remember(authentication) {
        mutableStateOf(
            TextFieldValue(
                authentication?.url?.replace(prefix, "") ?: ""
            )
        )
    }
    var user by remember(authentication) {
        mutableStateOf(
            TextFieldValue(
                authentication?.userName ?: ""
            )
        )
    }
    var pwd by remember(authentication) {
        mutableStateOf(
            TextFieldValue(
                authentication?.password ?: ""
            )
        )
    }
    var localSync by remember { mutableStateOf(authentication?.localSync != 0) }
    var syncContact by remember { mutableStateOf(authentication?.localSync == 1 || authentication?.localSync == 2) }
    var syncCalendar by remember { mutableStateOf(authentication?.localSync == 1 || authentication?.localSync == 3) }

    var description by remember(authentication) {
        mutableStateOf(
            TextFieldValue(
                authentication?.description ?: ""
            )
        )
    }

    // init validation
    var isValidTitle by remember(authentication) {
        mutableStateOf(authentication?.title?.isNotEmpty() == true)
    }
    var isValidUrl by remember(authentication) {
        mutableStateOf(authentication?.url?.isNotEmpty() == true)
    }
    val isValidUser = remember(authentication) {
        mutableStateOf((authentication?.userName?.length ?: 0) <= 255)
    }
    val isValidPassword = remember(authentication) {
        mutableStateOf((authentication?.password?.length ?: 0) <= 255)
    }
    var isConnectionValid by remember(authentication) {
        mutableStateOf(false)
    }
    var isValidDescription by remember(authentication) {
        mutableStateOf(true)
    }

    // init base values
    val deleteDialog = remember { mutableStateOf(false) }
    val context = LocalContext.current

    // maybe later
    val nc = stringResource(R.string.auth_nextcloud)
    val oc = stringResource(R.string.auth_owncloud)
    val type by remember(authentication) {
        mutableStateOf(
            if(authentication?.type== Authentication.NEXTCLOUD) nc else oc
        )
    }
    val dialogTitle = if(authentication==null) {
        stringResource(R.string.auth_title_new)
    } else {
        stringResource(R.string.auth_title_edit)
    }

    if(deleteDialog.value) {
        CAAuthenticationDeleteDialog(
            onShowDialog = {deleteDialog.value = it},
            deleteAction = { localFiles ->
                if(authentication != null) {
                    if(localFiles) onDeleteFiles(authentication)
                    deleteSyncAccount(context, authentication)
                    onDelete(authentication)
                    setShowDialog(false)
                }
            },
            foregroundColor = colorForeground,
            backgroundColor = colorBackground
        )
    }

    val msg = stringResource(id = R.string.validate_auth)
    val checkConnection: ((()->Unit)?)->Unit = { success ->
        var link = url.text
        link = if(link.endsWith("/")) link.substring(0, link.length - 1) else link

        val auth = Authentication(
            authentication?.id ?: 0L, title.text, link, user.text,
            pwd.text, false, "", null
        )

        onCheckConnection(auth) { state: Boolean, data: Any ->
            isConnectionValid =
                state && isValidTitle && isValidUrl && isValidDescription

            if(data is Exception) {
                error = ""
            }
            if(data is Int) {
                error = context.getString(data)
            }
            if(state) {
                error = null
            }

            if(isConnectionValid && success != null) {
                success()
            }
        }
    }


    val save = {
        var link = url.text
        link = if(link.endsWith("/")) link.substring(0, link.length - 1) else link

        val tmp = if(localSync && syncCalendar && syncContact) {
            1
        } else if(syncCalendar) {
            3
        } else if(syncContact) {
            2
        } else { 0 }

        val auth = Authentication(
            id,
            title.text,
            link,
            user.text,
            pwd.text,
            false,
            description.text,
            null,
            localSync = tmp
        )

        if (auth.id == 0L) {
            onInsert(auth, msg) {
                if (authentications.isEmpty()) {
                    auth.id = it
                    onCheckAuthentications(auth)
                    onSelectedChange(auth)
                    getOrCreateSyncAccount(context, auth)
                }
            }
        } else {
            onUpdate(auth, msg)
        }
        setShowDialog(false)
    }

    CADialogWrapper(
        title = dialogTitle,
        onShowDialog = setShowDialog,
        onSave = {
            checkConnection {
                save()
            }
        },
        colorBackground = colorBackground,
        colorForeground = colorForeground,
        enabled = isValidUrl && isValidTitle && isValidDescription &&
                isValidUser.value && isValidPassword.value,
        canCancel = canCancel,
        message = {
            if(error != null) {
                Row {
                    Text(
                        text = (error as String).ifEmpty { stringResource(R.string.auth_wrong) },
                        modifier = Modifier.fillMaxWidth().padding(2.dp).basicMarquee(),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.Red
                    )
                }
            }
        },
        buttons = { scheme ->
            IconButton(
                onClick = {
                    deleteDialog.value = true
                },
                enabled = authentication?.id != null,
                colors = scheme
            ) {
                Icon(
                    Icons.Default.Delete,
                    stringResource(R.string.login_delete),
                    Modifier
                        .height(50.dp)
                        .width(50.dp)
                )
            }
        }
    ) { _ ->
        if (type.isEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    type,
                    fontSize = 16.sp,
                    fontStyle = FontStyle.Normal,
                    fontWeight = FontWeight.Bold,
                    color = colorForeground
                )
            }
        }
        Row {
            preview { code ->
                val code = QRCode(code)

                title = TextFieldValue(code.name)
                isValidTitle = code.isValidUrl
                url = TextFieldValue(code.url)
                isValidUrl = code.isValidUrl
                user = TextFieldValue(code.user)
                pwd = TextFieldValue(code.pwd)

                checkConnection {
                    save()
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = {
                    onClickPreview()
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = colorForeground,
                    contentColor = colorBackground
                )
            ) {
                Text(
                    stringResource(R.string.auth_scan),
                    fontSize = 12.sp,
                    fontStyle = FontStyle.Normal,
                    fontWeight = FontWeight.Bold
                )
                Icon(
                    painter = painterResource(de.domjos.cloudapp2.R.drawable.baseline_qr_code_24),
                    contentDescription = stringResource(R.string.auth_scan)
                )
            }
        }
        Row {
            CATextBox(
                value = title,
                onValueChange = {
                    title = it
                },
                label = stringResource(id = R.string.login_title),
                info = stringResource(R.string.auth_title_descr),
                singleLine = true,
                validation =
                    CAValidation(required = true, min = 3, max = 255, onError = {
                        isValidTitle = !it
                    }),
                colorBackground = colorBackground,
                colorForeground = colorForeground,
                modifier = Modifier.fillMaxWidth()
            )
        }
        Row {
            CATextBox(
                value = url,
                onValueChange = {
                    url = it
                },
                label = stringResource(id = R.string.login_url),
                info = stringResource(R.string.auth_url_descr),
                singleLine = true,
                leadingIcon = {
                    Text(prefix, Modifier.padding(start = 4.dp))
                },
                validation =
                    CAValidation(
                        required = true, min = 3, max = 500,
                        onError = {
                            isValidUrl = !it
                            isConnectionValid = false
                        },
                        custom = {
                            it.matches(Regex("^[-a-zA-Z0-9+&@#/%?=~_|!:,.;]*[-a-zA-Z0-9+&@#/%=~_|]"))
                        }
                    ),
                colorBackground = colorBackground,
                colorForeground = colorForeground,
                modifier = Modifier.fillMaxWidth()
            )
        }
        Row {
            CATextBox(
                value = user,
                onValueChange = {
                    user = it
                    isConnectionValid = false
                },
                label = stringResource(id = R.string.login_user),
                info = stringResource(R.string.auth_user_descr),
                singleLine = true,
                validation = CAValidation(max = 255, onError = { isValidUser.value = !it }),
                colorBackground = colorBackground,
                colorForeground = colorForeground,
                modifier = Modifier.fillMaxWidth()
            )
        }
        Row {
            CAPasswordBox(
                value = pwd,
                onValueChange = {
                    pwd = it
                },
                label = stringResource(R.string.login_pwd),
                info = stringResource(R.string.auth_pwd_descr),
                singleLine = true,
                validation = CAValidation(max = 255, onError = { isValidPassword.value = !it }),
                colorBackground = colorBackground,
                colorForeground = colorForeground,
                modifier = Modifier.fillMaxWidth()
            )
        }
        Row(
            modifier = Modifier.height(30.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Checkbox(
                    checked = localSync,
                    onCheckedChange = { localSync = it }
                )
            }
            Column(
                modifier = Modifier.weight(9f),
                verticalArrangement = Arrangement.Center
            ) {
                Text(stringResource(R.string.auth_local_sync), color = colorForeground)
            }
        }
        Row(
            modifier = Modifier.height(30.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Checkbox(
                    checked = syncContact,
                    onCheckedChange = { syncContact = it },
                    enabled = localSync
                )
            }
            Column(
                modifier = Modifier.weight(4f),
                verticalArrangement = Arrangement.Center
            ) {
                Text(stringResource(R.string.contacts), color = colorForeground)
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Checkbox(
                    checked = syncCalendar,
                    onCheckedChange = { syncCalendar = it },
                    enabled = localSync
                )
            }
            Column(
                modifier = Modifier.weight(4f),
                verticalArrangement = Arrangement.Center
            ) {
                Text(stringResource(R.string.calendars), color = colorForeground)
            }
        }
        Row {
            CATextBox(
                value = description,
                onValueChange = {
                    description = it
                },
                label = stringResource(id = R.string.login_description),
                info = stringResource(R.string.auth_descr_descr),
                singleLine = true,
                validation = CAValidation(max = 255, onError = { isValidDescription = !it }),
                colorBackground = colorBackground,
                colorForeground = colorForeground,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@PreviewScreenSizes
@Composable
private fun AuthDialogPreview() {
    CloudAppTheme {
        AuthenticationDialog(
            authentications = listOf(fake(), fake(), fake()),
            onDelete = {},
            onDeleteFiles = {},
            onUpdate = {_,_->},
            onInsert = {_,_,_ ->},
            onCheckConnection = {_,_->},
            onSelectedChange = {_ ->},
            onCheckAuthentications = {},
            onClickPreview = {},
            preview = {},
            authentication = fake(),
            setShowDialog = {},
            canCancel = false,
            colorForeground = Color.White,
            colorBackground = Color.Blue
        )
    }
}

private fun fake(): Authentication {
    return Authentication(
        Faker.rndLong(),
        Faker.fake(5),
        "example.com",
        Faker.fake(1),
        Faker.fake(1),
        false,
        Faker.fake(20),
        null,
    )
}