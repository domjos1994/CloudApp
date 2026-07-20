package de.domjos.cloudapp2.screens

import android.widget.Toast
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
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
import androidx.constraintlayout.compose.ConstraintLayout
import androidx.constraintlayout.compose.Dimension
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.repeatOnLifecycle
import de.domjos.cloudapp2.core.db.model.Authentication
import de.domjos.cloudapp2.core.ui.R
import de.domjos.cloudapp2.core.ui.custom.NoEntryItem
import de.domjos.cloudapp2.core.ui.custom.NoInternetItem
import de.domjos.cloudapp2.core.ui.helper.ConnectionState
import de.domjos.cloudapp2.core.ui.helper.connectivityState
import de.domjos.cloudapp2.core.ui.ui.theme.CloudAppTheme
import de.domjos.cloudapp2.dialogs.AuthenticationDialog
import kotlinx.coroutines.ExperimentalCoroutinesApi

@Composable
fun AuthenticationScreen(
    viewModel: AuthenticationViewModel = hiltViewModel(),
    colorBackground: Color,
    colorForeground: Color,
    onSelectedChange: (Authentication) -> Unit) {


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
            select = { auth ->
                viewModel.checkAuthentications(auth)
            },
            authentications = auths,
            colorBackground = colorBackground,
            colorForeground = colorForeground,
            checkConnection = { auth, onFinish ->
                viewModel.checkConnection(authentication = auth, onSuccess = { state, _ -> onFinish(state) }, quiet = true)
            }
        )
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
@Composable
fun AuthenticationScreen(
    onSelectedChange: (Authentication) -> Unit,
    select: (Authentication) -> Unit,
    authentications: List<Authentication>,
    colorBackground: Color,
    colorForeground: Color,
    checkConnection: (Authentication, (Boolean) -> Unit) -> Unit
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

    ConstraintLayout(modifier = Modifier.fillMaxSize()) {
        val (list, control) = createRefs()

        Column(modifier = Modifier
            .constrainAs(list) {
                top.linkTo(parent.top)
                start.linkTo(parent.start)
                end.linkTo(parent.end)
                bottom.linkTo(parent.bottom)
                height = Dimension.fillToConstraints
                width = Dimension.fillToConstraints
            }
            .padding(5.dp)
            .verticalScroll(rememberScrollState())) {
            AuthenticationList(
                authentications = authentications,
                isConnected = isConnected,
                onSelect = {
                    selectedItem.value = it
                    showDialog.value = true
                },
                select = select,
                colorBackground = colorBackground,
                colorForeground = colorForeground,
                checkConnection = checkConnection
            )
        }
        if(isConnected) {
            FloatingActionButton(
                onClick = {
                    selectedItem.value = null
                    showDialog.value = true
                },
                modifier = Modifier
                    .constrainAs(control) {
                        end.linkTo(parent.end)
                        bottom.linkTo(parent.bottom)
                        width = Dimension.fillToConstraints
                    }
                    .padding(5.dp), containerColor = colorBackground) {
                Icon(Icons.Filled.Add, stringResource(R.string.login_add), tint = colorForeground)
            }
        }
    }
}

@Composable
fun AuthenticationList(
    authentications: List<Authentication>,
    isConnected: Boolean,
    onSelect: (Authentication) -> Unit,
    select: (Authentication) -> Unit,
    colorBackground: Color,
    colorForeground: Color,
    checkConnection: (Authentication, (Boolean) -> Unit) -> Unit) {

    if(isConnected) {
        if(authentications.isEmpty()) {
            Column {
                NoEntryItem(colorForeground, colorBackground)
            }
        } else {
            authentications.forEach { item ->
                AuthenticationItem(
                    authentication = item,
                    onSelect = onSelect,
                    select = select,
                    colorBackground = colorBackground,
                    colorForeground = colorForeground,
                    checkConnection = checkConnection
                )
            }
        }
    } else {
        Column {
            NoInternetItem(colorForeground, colorBackground)
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AuthenticationItem(
    authentication: Authentication,
    onSelect: (Authentication) -> Unit,
    select: (Authentication) -> Unit,
    colorBackground: Color,
    colorForeground: Color,
    checkConnection: (Authentication, (Boolean) -> Unit) -> Unit
) {

    val loading = remember { mutableStateOf(true) }
    val canConnect = remember { mutableStateOf(authentication.canConnect) }

    LaunchedEffect(Unit) {
        checkConnection(authentication) { state ->
            canConnect.value = state
            loading.value = false
        }
    }

    Column(modifier = Modifier
        .fillMaxWidth()
        .height(70.dp)
        .background(color = colorBackground)
        .combinedClickable(
            onClick = { onSelect(authentication) },
            onLongClick = { select(authentication) }
        )) {


        Row(modifier = Modifier
            .fillMaxWidth()
            .height(69.dp)) {
            Column(modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally) {
                if(loading.value) {
                    Icon(
                        Icons.Filled.Refresh,
                        "Loading",
                        tint = colorForeground
                    )
                } else {
                    if(canConnect.value) {
                        if(authentication.selected) {
                            Icon(
                                Icons.Filled.CheckCircle,
                                "${authentication.title} selected",
                                tint = colorForeground
                            )
                        } else {
                            Icon(
                                painter = painterResource(de.domjos.cloudapp2.R.drawable.baseline_circle_24),
                                "${authentication.title} not selected",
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
            Column(modifier = Modifier
                .weight(9f)
                .fillMaxHeight()) {
                Row(modifier = Modifier
                    .wrapContentHeight()
                    .padding(all = 5.dp), Arrangement.Center) {
                    Text(text = authentication.title, modifier = Modifier
                        .padding(start = 5.dp, bottom = 2.dp)
                        .fillMaxWidth(), fontWeight =  FontWeight.Bold, color = colorForeground)
                }
                Row(modifier = Modifier
                    .wrapContentHeight()
                    .padding(all = 5.dp)) {
                    Column(modifier = Modifier.wrapContentWidth()) {
                        Text(text = authentication.url, modifier = Modifier
                            .padding(start = 5.dp)
                            .wrapContentWidth(), fontWeight =  FontWeight.Normal, color = colorForeground)
                    }
                    Column(modifier = Modifier
                        .wrapContentWidth()
                        .padding(start = 5.dp)) {
                        Text(text = "@${authentication.userName}", modifier = Modifier.fillMaxWidth(), fontWeight =  FontWeight.Normal, color = colorForeground)
                    }
                }
            }
        }
        Row(modifier = Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(colorForeground)) {}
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
            onSelect = {},
            colorBackground = Color.Red,
            colorForeground = Color.Green,
            select = {},
            checkConnection = {_,_->}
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
            onSelect = {},
            colorBackground = Color.Red,
            colorForeground = Color.Green,
            select = {},
            checkConnection = {_,_->}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun AuthenticationScreenPreview() {
    CloudAppTheme {
        AuthenticationScreen(
            onSelectedChange = {},
            select = {},
            authentications = listOf(fake(1L), fake(2L)),
            checkConnection = {_,_->},
            colorForeground = Color.Red,
            colorBackground = Color.Green
        )
    }
}
