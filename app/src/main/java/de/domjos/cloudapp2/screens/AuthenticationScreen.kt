package de.domjos.cloudapp2.screens

import android.widget.Toast
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBox
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingToolbarDefaults.ScreenOffset
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewScreenSizes
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.repeatOnLifecycle
import de.domjos.cloudapp2.background.deleteSyncAccount
import de.domjos.cloudapp2.components.Screen
import de.domjos.cloudapp2.core.db.model.Authentication
import de.domjos.cloudapp2.core.ui.R
import de.domjos.cloudapp2.core.ui.components.CALoadingIcon
import de.domjos.cloudapp2.core.ui.model.CAToolbarItem
import de.domjos.cloudapp2.core.ui.views.CANoEntryItem
import de.domjos.cloudapp2.core.ui.views.CANoInternetItem
import de.domjos.cloudapp2.core.ui.components.CAToolbar
import de.domjos.cloudapp2.core.ui.dialogs.CAAuthenticationDeleteDialog
import de.domjos.cloudapp2.core.ui.helper.ConnectionState
import de.domjos.cloudapp2.core.ui.helper.ConnectivityViewModel
import de.domjos.cloudapp2.core.ui.helper.connectivityState
import de.domjos.cloudapp2.core.ui.ui.theme.CloudAppTheme
import de.domjos.cloudapp2.dialogs.AuthenticationDialog
import kotlinx.coroutines.ExperimentalCoroutinesApi

@Composable
fun AuthenticationScreen(
    viewModel: AuthenticationViewModel = hiltViewModel(),
    colorBackground: Color,
    colorForeground: Color,
    onSelectedChange: (Authentication) -> Unit,
    toAdministration: (id: String) -> Unit
) {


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
        val error = authentications as AuthenticationUiState.Error
        Row {
            Column(
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally) {
                Text(error.throwable.message!!, color = colorForeground)
            }
        }
    }

    ConnectivityViewModel.Init(viewModel)

    LaunchedEffect(Unit) {
        viewModel.accountSwitched.collect { auth ->
            onSelectedChange(auth)
        }
    }

    val context = LocalContext.current

    if(!viewModel.message.hasObservers()) {
        viewModel.message.observe(LocalLifecycleOwner.current) { msg ->
            msg?.let {
                Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                viewModel.message.value = null
            }
        }
    }
    if(!viewModel.resId.hasObservers()) {
        viewModel.resId.observe(LocalLifecycleOwner.current) { msg ->
            msg?.let {
                Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                viewModel.resId.value = null
            }
        }
    }


    if (
        authentications is AuthenticationUiState.Success) {
        val auths = (authentications as AuthenticationUiState.Success).data

        AuthenticationScreen(
            onSelectedChange = onSelectedChange,
            select = viewModel::checkAuthentications,
            authentications = auths,
            colorBackground = colorBackground,
            colorForeground = colorForeground,
            checkConnection = { auth, onFinish ->
                viewModel.checkConnection(authentication = auth, onSuccess = { state, _ -> onFinish(state) })
            },
            onDelete = { authentication ->
                viewModel.deleteAuthentication(authentication)
            },
            onDeleteFiles = { authentication ->
                viewModel.deleteLocalData(authentication)
            },
            toAdministration = toAdministration
        )
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
@Composable
fun AuthenticationScreen(
    onSelectedChange: (Authentication) -> Unit,
    select: (Authentication, () -> Unit) -> Unit,
    onDelete: (Authentication) -> Unit,
    onDeleteFiles: (Authentication) -> Unit,
    authentications: List<Authentication>,
    colorBackground: Color,
    colorForeground: Color,
    checkConnection: (Authentication, (Boolean) -> Unit) -> Unit,
    toAdministration: (id: String) -> Unit
) {

    val connection by connectivityState()
    val isConnected = connection === ConnectionState.Available

    val showDialog = remember { mutableStateOf(false) }
    val selectedItem = remember { mutableStateOf<Authentication?>(null) }

    if(showDialog.value) {
        AuthenticationDialog(
            authentication = selectedItem.value,
            setShowDialog = {
                showDialog.value = it
            },
            onSelectedChange = onSelectedChange,
            canCancel = true,
            colorForeground = colorForeground,
            colorBackground = colorBackground
        )
    }

    Box(modifier = Modifier.fillMaxSize().background(colorBackground)) {

        Column(
            modifier = Modifier
                .padding(5.dp)
                .verticalScroll(rememberScrollState())) {
            AuthenticationList(
                authentications = authentications,
                isConnected = isConnected,
                edit = {
                    selectedItem.value = it
                    showDialog.value = true
                },
                select = select,
                colorBackground = colorBackground,
                colorForeground = colorForeground,
                checkConnection = checkConnection,
                onDeleteFiles = onDeleteFiles,
                onDelete = onDelete,
                toAdministration = toAdministration
            )
        }
        if(isConnected) {
            CAToolbar(
                expanded = false,
                item = null,
                actions = listOf(
                    CAToolbarItem(
                        name = stringResource(R.string.login_add),
                        icon = Icons.Default.Add,
                        action = {
                            selectedItem.value = null
                            showDialog.value = true
                            true
                        },
                        default = true
                    )
                ),
                colorForeground = colorForeground,
                colorBackground = colorBackground,
                modifier = Modifier.align(Alignment.BottomCenter).offset(y = -ScreenOffset).zIndex(1f)
            )
        }
    }
}

@Composable
fun AuthenticationList(
    authentications: List<Authentication>,
    isConnected: Boolean,
    edit: (Authentication) -> Unit,
    select: (Authentication, () -> Unit) -> Unit,
    onDelete: (Authentication) -> Unit,
    onDeleteFiles: (Authentication) -> Unit,
    colorBackground: Color,
    colorForeground: Color,
    checkConnection: (Authentication, (Boolean) -> Unit) -> Unit,
    toAdministration: (id: String) -> Unit
) {

    if(isConnected) {
        if(authentications.isEmpty()) {
            Column {
                CANoEntryItem(colorForeground, colorBackground)
            }
        } else {
            authentications.forEach { item ->
                AuthenticationItem(
                    authentication = item,
                    edit = edit,
                    select = select,
                    colorBackground = colorBackground,
                    colorForeground = colorForeground,
                    checkConnection = checkConnection,
                    onDelete = onDelete,
                    onDeleteFiles = onDeleteFiles,
                    toAdministration = toAdministration
                )
            }
        }
    } else {
        Column {
            CANoInternetItem(colorForeground, colorBackground)
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AuthenticationItem(
    authentication: Authentication,
    colorBackground: Color,
    colorForeground: Color,
    select: (Authentication, () -> Unit) -> Unit,
    edit: (Authentication) -> Unit,
    onDelete: (Authentication) -> Unit,
    onDeleteFiles: (Authentication) -> Unit,
    checkConnection: (Authentication, (Boolean) -> Unit) -> Unit,
    toAdministration: (id: String) -> Unit
) {
    var canConnect by remember { mutableStateOf(authentication.canConnect) }
    var showBottomSheet by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(1.dp)
            .height(70.dp)
            .background(color = colorBackground)
    ) {


        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(69.dp)
        ) {

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {

                if(loading) {
                    CALoadingIcon(colorForeground)
                } else {
                    if(canConnect) {
                        if(authentication.selected) {
                            Icon(
                                Icons.Filled.CheckCircle,
                                "${authentication.title} ${authentication.selected}",
                                tint = colorForeground
                            )
                        } else {
                            Icon(
                                painter = painterResource(de.domjos.cloudapp2.R.drawable.baseline_circle_24),
                                "${authentication.title} ${authentication.selected}",
                                tint = colorForeground
                            )
                        }
                    } else {
                        Icon(
                            Icons.Filled.Warning,
                            "No Connection",
                            tint = colorForeground
                        )
                    }
                }
            }
            Column(
                modifier = Modifier
                    .weight(7f)
                    .fillMaxHeight()
            ) {

                Row(modifier =
                    Modifier
                        .wrapContentHeight()
                        .padding(all = 5.dp),
                    horizontalArrangement = Arrangement.Center
                ) {

                    Text(
                        text = authentication.title,
                        modifier = Modifier
                            .padding(start = 5.dp, bottom = 2.dp)
                            .fillMaxWidth(),
                        fontWeight =  FontWeight.Bold,
                        color = colorForeground
                    )
                }
                Row(
                    modifier = Modifier
                        .wrapContentHeight()
                        .padding(all = 5.dp)
                ) {

                    Column(
                        modifier = Modifier
                            .wrapContentWidth()
                    ) {
                        Text(
                            text = authentication.url,
                            modifier = Modifier
                                .padding(start = 5.dp)
                                .wrapContentWidth(),
                            fontWeight =  FontWeight.Normal,
                            color = colorForeground
                        )
                    }
                    Column(
                        modifier = Modifier
                            .wrapContentWidth()
                            .padding(start = 5.dp)
                    ) {
                        Text(
                            text = "@${authentication.userName}",
                            modifier = Modifier.fillMaxWidth(),
                            fontWeight =  FontWeight.Normal,
                            color = colorForeground
                        )
                    }
                }
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                var dropDown by remember { mutableStateOf(false) }

                IconButton(
                    onClick = {
                        dropDown = !dropDown
                    }
                ) {
                    Icon(
                        imageVector = Icons.Default.MoreVert,
                        contentDescription = stringResource(R.string.sys_dropdown_open),
                        tint = colorForeground
                    )
                }

                var deleteDialog by remember { mutableStateOf(false) }
                val context = LocalContext.current

                if(deleteDialog) {
                    CAAuthenticationDeleteDialog(
                        onShowDialog = { deleteDialog = it },
                        deleteAction = { localFiles ->
                            if(localFiles) onDeleteFiles(authentication)
                            deleteSyncAccount(context, authentication)
                            onDelete(authentication)
                            deleteDialog = false
                        },
                        foregroundColor = colorForeground,
                        backgroundColor = colorBackground
                    )
                }

                DropdownMenu(
                    expanded = dropDown,
                    onDismissRequest = {
                        dropDown = false
                    },
                    modifier = Modifier.background(colorForeground)
                ) {
                    DropdownMenuItem(
                        text = {
                            Text(stringResource(R.string.auth_select), color = colorBackground)
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = stringResource(R.string.auth_select),
                                tint = colorBackground
                            )
                        },
                        onClick = {
                            loading = true
                            dropDown = false
                            select(authentication) {
                                loading = false
                            }
                        }
                    )
                    DropdownMenuItem(
                        text = {
                            Text(stringResource(R.string.auth_recheck), color = colorBackground)
                        },
                        leadingIcon = {
                            Icon(
                                painter = painterResource(R.drawable.baseline_sync_24),
                                contentDescription = stringResource(R.string.auth_recheck),
                                tint = colorBackground
                            )
                        },
                        onClick = {
                            loading = true
                            dropDown = false
                            checkConnection(authentication) { state ->
                                canConnect = state
                                loading = false
                            }
                        }
                    )
                    HorizontalDivider(thickness = 1.dp, color = colorBackground)
                    DropdownMenuItem(
                        text = {
                            Text(stringResource(R.string.administration_show_user), color = colorBackground)
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.AccountBox,
                                contentDescription = stringResource(R.string.administration_show_user),
                                tint = colorBackground
                            )
                        },
                        onClick = {
                            toAdministration(authentication.userName)
                        }
                    )
                    HorizontalDivider(thickness = 1.dp, color = colorBackground)
                    DropdownMenuItem(
                        text = {
                            Text(stringResource(R.string.sys_list_show), color = colorBackground)
                        },
                        leadingIcon = {
                            Icon(
                                painter = painterResource(R.drawable.ic_eye),
                                contentDescription = stringResource(R.string.sys_list_show),
                                tint = colorBackground
                            )
                        },
                        onClick = {
                            showBottomSheet = true
                            dropDown = false
                        }
                    )
                    DropdownMenuItem(
                        text = {
                            Text(stringResource(R.string.sys_list_edit), color = colorBackground)
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = stringResource(R.string.sys_list_edit),
                                tint = colorBackground
                            )
                        },
                        onClick = {
                            edit(authentication)
                            dropDown = false
                        }
                    )
                    DropdownMenuItem(
                        text = {
                            Text(stringResource(R.string.sys_list_delete), color = colorBackground)
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = stringResource(R.string.sys_list_delete),
                                tint = colorBackground
                            )
                        },
                        onClick = {
                            deleteDialog = true
                            dropDown = false
                        }
                    )
                }
            }
        }
        HorizontalDivider(thickness = 1.dp, color = colorForeground)
    }

    if(showBottomSheet) {
        BottomSheet(
            onDismissRequest = { showBottomSheet = false },
            authentication = authentication
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BottomSheet(
    onDismissRequest: () -> Unit,
    authentication: Authentication,
) {
    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        modifier = Modifier.padding(5.dp)
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    text = authentication.title,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            if(authentication.serverVersion != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "Nextcloud ${authentication.serverVersion ?: ""}",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Normal
                    )
                }
            }
            if(authentication.slogan != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = authentication.slogan ?: "",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Normal
                    )
                }
            }
            val apps = authentication.apps?.split(";") ?: listOf()

            Screen.screens
                .filter { apps.contains(it.id) }
                .forEach { screen ->
                    Row {
                        Column(
                            modifier = Modifier.weight(1f)
                        ) {
                            if(screen.unselectedIcon != null) {
                                Icon(
                                    imageVector = screen.unselectedIcon,
                                    contentDescription = stringResource(screen.header ?: screen.title)
                                )
                            }
                            if(screen.unselectedPainter != null) {
                                Image(
                                    painter = painterResource(screen.unselectedPainter),
                                    contentDescription = stringResource(screen.header ?: screen.title)
                                )
                            }
                        }
                        Column(
                            modifier = Modifier.weight(9f)
                        ) {
                            Text(
                                text = stringResource(screen.header ?: screen.title)
                            )
                        }
                    }
                }
        }
    }
}

private fun fake(no: Long): Authentication {
    return Authentication(no, "Test$no", "https://test.de", "test$no", "", false, "", null)
}

@Preview(showBackground = true)
@Composable
private fun AuthenticationItemPreview() {
    CloudAppTheme {
        AuthenticationItem(
            authentication = fake(1L),
            edit = {},
            colorBackground = Color.Red,
            colorForeground = Color.Green,
            select = {_,_->},
            onDelete = {},
            onDeleteFiles = {},
            checkConnection = {_,_->},
            toAdministration = {}
        )
    }
}

@PreviewScreenSizes
@Composable
private fun AuthenticationItemSelectedPreview() {
    CloudAppTheme {
        val fake = fake(1L)
        fake.selected = true
        AuthenticationItem(
            authentication = fake,
            edit = {},
            colorBackground = Color.Red,
            colorForeground = Color.Green,
            select = {_,_->},
            onDelete = {},
            onDeleteFiles = {},
            checkConnection = {_,_->},
            toAdministration = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun AuthenticationScreenPreview() {
    CloudAppTheme {
        AuthenticationScreen(
            onSelectedChange = {},
            select = {_,_->},
            authentications = listOf(fake(1L), fake(2L)),
            checkConnection = {_,_->},
            colorForeground = Color.Red,
            colorBackground = Color.Green,
            onDelete = {},
            onDeleteFiles = {},
            toAdministration = {},
        )
    }
}
