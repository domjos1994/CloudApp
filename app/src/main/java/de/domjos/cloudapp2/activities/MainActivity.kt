package de.domjos.cloudapp2.activities

import de.domjos.cloudapp2.R as AppR
import de.domjos.cloudapp2.core.ui.R
import android.annotation.SuppressLint
import android.os.Bundle
import androidx.compose.animation.core.*
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Menu
import de.domjos.cloudapp2.components.navigationSuiteItems
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffold
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffoldValue
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteType
import androidx.compose.material3.adaptive.navigationsuite.rememberNavigationSuiteScaffoldState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation.compose.rememberNavController
import de.domjos.cloudapp2.core.ui.ui.theme.CloudAppTheme
import dagger.hilt.android.AndroidEntryPoint
import de.domjos.cloudapp2.core.ui.helper.ConnectionState
import de.domjos.cloudapp2.core.ui.helper.ConnectionType
import de.domjos.cloudapp2.core.ui.helper.connectivityState
import de.domjos.cloudapp2.core.ui.helper.connectivityType
import de.domjos.cloudapp2.dialogs.AuthenticationDialog
import kotlinx.coroutines.ExperimentalCoroutinesApi
import de.domjos.cloudapp2.widgets.CalendarWidget
import de.domjos.cloudapp2.widgets.ContactsWidget
import de.domjos.cloudapp2.widgets.NewsWidget
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.core.graphics.toColorInt
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.currentBackStackEntryAsState
import de.domjos.cloudapp2.components.AppForegroundState
import de.domjos.cloudapp2.components.CloudAppMenu
import de.domjos.cloudapp2.components.CloudAppNavHost
import de.domjos.cloudapp2.components.Screen
import de.domjos.cloudapp2.components.toPermissions
import de.domjos.cloudapp2.core.ui.helper.ConnectivityViewModel
import de.domjos.cloudapp2.dialogs.SearchDialog
import de.domjos.cloudapp2.toast
import kotlin.reflect.KClass

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @OptIn(ExperimentalCoroutinesApi::class)
    @SuppressLint("UnusedMaterial3ScaffoldPaddingParameter")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // create splash-Screen
        installSplashScreen()
        AppForegroundState.init()

        setContent {
            // initialize viewmodel
            val viewModel: MainActivityViewModel = hiltViewModel()
            val visibility by viewModel.visibilities.collectAsStateWithLifecycle()
            val firstStart by viewModel.firstStart.collectAsStateWithLifecycle()
            val theme by viewModel.theme.collectAsStateWithLifecycle()
            val themeMobile by viewModel.themeMobile.collectAsStateWithLifecycle()
            val authentication by viewModel.authentication.collectAsStateWithLifecycle()
            val isEmulator by viewModel.isEmulator.collectAsStateWithLifecycle()
            val canShowAdministration by viewModel.canShowAdministration.collectAsStateWithLifecycle()

            ConnectivityViewModel.Init(viewModel)

            // creating our navController
            val navController = rememberNavController()

            // create params
            val screens = Screen.screens
            var header by rememberSaveable { mutableStateOf("") }
            var refreshVisible by rememberSaveable { mutableStateOf(false) }
            var progress by remember { mutableStateOf<String?>(null) }
            val context = LocalContext.current
            val import = String.format(stringResource(R.string.import_loading), "").trim()
            val tmpBackground = MaterialTheme.colorScheme.primaryContainer
            val tmpForeground = MaterialTheme.colorScheme.primary
            var colorBackground by remember { mutableStateOf(tmpBackground) }
            var colorForeground by remember { mutableStateOf(tmpForeground) }
            var icon by remember { mutableStateOf<ByteArray?>(null) }
            var isRotating by remember { mutableStateOf(false) }

            // the content of the search
            var showSearchDialog by remember { mutableStateOf(false) }
            var searchClass by remember { mutableStateOf<KClass<*>?>(null) }
            var chatToken by remember { mutableStateOf<String?>(null) }

            // items of connections
            // get current connection
            val connection by connectivityState()
            val connectionType by connectivityType()
            // is connected
            var isConnected = connection === ConnectionState.Available
            // is in Wi-Fi
            val isWifi = connectionType === ConnectionType.Wifi

            // items of account
            // the title of the selected account
            var authTitle by remember { mutableStateOf("") }
            // check if app has accounts
            var hasAuthentications by remember { mutableStateOf(viewModel.hasAuthentications()) }
            var showDialog by remember { mutableStateOf(true) }

            // the observer for the toast-message
            viewModel.message.observe(LocalLifecycleOwner.current) { msg ->
                msg?.let {
                    context.toast(msg)
                    viewModel.message.value = null
                }
            }

            var onSyncFinish by remember { mutableStateOf({}) }
            LaunchedEffect(true) {
                viewModel.insertIfExists {
                    viewModel.changeConnection()
                    hasAuthentications = viewModel.hasAuthentications()
                    viewModel.init()
                }
                viewModel.initWorkers(context)
                viewModel.initAlarmManager()
                hasAuthentications = viewModel.hasAuthentications()
            }

            val owner = LocalLifecycleOwner.current
            LaunchedEffect(progress, isRotating) {
                viewModel.checkWorking(
                    name = progress,
                    owner = owner,
                    onWorking = {
                        isRotating = true
                    },
                    onFinish = {
                        isRotating = false
                        onSyncFinish()
                    }
                )
            }

            if(!hasAuthentications && showDialog && !isEmulator) {
                AuthenticationDialog(
                    onSelectedChange = {
                        viewModel.changeConnection()
                        hasAuthentications = viewModel.hasAuthentications()
                        viewModel.init()
                    },
                    authentication = null,
                    setShowDialog = {
                        hasAuthentications = viewModel.hasAuthentications()
                        showDialog = false
                    },
                    canCancel = false,
                    colorForeground = colorForeground,
                    colorBackground = colorBackground
                )
            }

            if(showSearchDialog && searchClass != null) {
                SearchDialog(
                    onDismiss = { showSearchDialog = false },
                    nacController = navController,
                    cls = searchClass,
                    colorForeground = colorForeground,
                    colorBackground = colorBackground,
                    id = chatToken
                )
            }

            val updateWidgets: () -> Unit = {
                try {
                    // updates the widgets
                    viewModel.updateWidget(NewsWidget(), context)
                    viewModel.updateWidget(CalendarWidget(), context)
                    viewModel.updateWidget(ContactsWidget(), context)
                } catch (ex: Exception) {
                    viewModel.message.postValue(ex.message)
                }
            }


            LaunchedEffect(true) {
                viewModel.changeConnection()
                viewModel.createAccountsIfNotExists()
                viewModel.getSettings()
            }

            LaunchedEffect(connection) {
                isConnected = connection === ConnectionState.Available
            }

            LaunchedEffect(isConnected) {
                viewModel.init()
                updateWidgets()
            }

            LaunchedEffect(firstStart) {
                if(firstStart) {
                    navController.toPermissions()
                }
            }

            LaunchedEffect(theme, themeMobile, authentication) {
                if(theme && themeMobile || (theme && isWifi)) {
                    if(authentication != null) {
                        val cBack = authentication?.colorBackground
                            ?.ifBlank { null }?.toColorInt()
                        val cFore = authentication?.colorForeground
                            ?.ifBlank { null }?.toColorInt()

                        colorBackground = if(cBack != null) Color(cBack) else tmpBackground
                        colorForeground = if(cFore != null) Color(cFore) else tmpForeground
                        authTitle = authentication?.title ?: ""
                    } else {
                        colorBackground = tmpBackground
                        colorForeground = tmpForeground
                        authTitle = ""
                    }
                } else {
                    colorBackground = tmpBackground
                    colorForeground = tmpForeground
                    authTitle = ""
                }
            }

            val coroutineScope = rememberCoroutineScope()
            var breadcrumb by remember { mutableStateOf("") }

            CloudAppTheme {
                val suiteScaffoldState = rememberNavigationSuiteScaffoldState(NavigationSuiteScaffoldValue.Hidden)
                // A surface container using the 'background' color from the theme
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    Scaffold(
                        bottomBar = {},
                        topBar = {
                            Column {
                                TopAppBar(
                                    windowInsets = WindowInsets(0.dp),
                                    colors = TopAppBarDefaults.topAppBarColors(
                                        containerColor = colorBackground,
                                        titleContentColor = colorForeground,
                                    ),
                                    title = {
                                        Row {
                                            Column(Modifier.height(30.dp)) {
                                                IconButton(
                                                    onClick = {
                                                        coroutineScope.launch {
                                                            withContext(Dispatchers.Main) {
                                                                suiteScaffoldState.toggle()
                                                            }
                                                        }
                                                    }
                                                ) {
                                                    val hidden = suiteScaffoldState.currentValue == NavigationSuiteScaffoldValue.Hidden
                                                    AnimatedContent(
                                                        targetState = !hidden,
                                                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                                                        label = "DrawerIconAnimation"
                                                    ) { targetIsOpen ->
                                                        if (targetIsOpen) {
                                                            Icon(
                                                                imageVector = Icons.Default.Close,
                                                                contentDescription = "Close Sidebar",
                                                                tint = colorForeground
                                                            )
                                                        } else {
                                                            Icon(
                                                                imageVector = Icons.Default.Menu,
                                                                contentDescription = "Open Sidebar",
                                                                tint = colorForeground
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                            Column(
                                                Modifier.height(30.dp),
                                                verticalArrangement = Arrangement.Center
                                            ) {
                                                Text(header)
                                            }
                                            if(breadcrumb.isNotEmpty()) {
                                                Column(
                                                    Modifier.height(30.dp),
                                                    verticalArrangement = Arrangement.Bottom
                                                ) {
                                                    Text(
                                                        text = "($breadcrumb)",
                                                        fontWeight = FontWeight.Thin,
                                                        fontSize = 10.sp,
                                                        fontStyle = FontStyle.Italic,
                                                        modifier = Modifier.basicMarquee()
                                                    )
                                                }
                                            }
                                        }
                                    },
                                    actions = {
                                        val rotation = remember { Animatable(0f) }

                                        LaunchedEffect(isRotating) {
                                            if (isRotating) {
                                                while (isRotating) {
                                                    rotation.animateTo(
                                                        targetValue = rotation.value + 360f,
                                                        animationSpec = tween(
                                                            durationMillis = 1000,
                                                            easing = LinearEasing
                                                        )
                                                    )
                                                }
                                            } else {
                                                rotation.snapTo(0f) // optional: zurücksetzen
                                            }
                                        }

                                        if (searchClass != null) {
                                            IconButton(onClick = {
                                                showSearchDialog = true
                                            }) {
                                                Icon(
                                                    imageVector = Icons.Outlined.Search,
                                                    contentDescription = "Search",
                                                    tint = colorForeground
                                                )
                                            }
                                        }

                                        if (refreshVisible && isConnected && hasAuthentications) {
                                            IconButton(
                                                onClick = {
                                                    viewModel.startWorker(progress)
                                                    isRotating = true
                                                },
                                                enabled = !isRotating,
                                                colors = IconButtonDefaults.iconButtonColors(
                                                    contentColor = colorForeground
                                                )
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.Refresh,
                                                    contentDescription = import,
                                                    modifier = Modifier.rotate(rotation.value)
                                                )
                                            }
                                        } else if (refreshVisible && hasAuthentications) {
                                            Icon(
                                                painter = painterResource(AppR.drawable.baseline_cloud_off_24),
                                                contentDescription = import,
                                                tint = colorForeground
                                            )
                                        }

                                        var menuExpanded by remember {
                                            mutableStateOf(
                                                false
                                            )
                                        }
                                        IconButton(onClick = {
                                            menuExpanded = !menuExpanded
                                        }) {
                                            Icon(
                                                imageVector = Icons.Filled.MoreVert,
                                                contentDescription = "More",
                                                tint = colorForeground
                                            )
                                        }

                                        CloudAppMenu(
                                            navHostController = navController,
                                            updateTheme = {viewModel.getSettings()},
                                            updateNavBar = { viewModel.init() },
                                            colorForeground = colorForeground,
                                            colorBackground = colorBackground,
                                            icon = icon,
                                            auth = authTitle,
                                            expanded = menuExpanded,
                                            canShowAdministration = canShowAdministration,
                                            onDismissRequest = { menuExpanded = false }
                                        )
                                    }
                                )
                                HorizontalDivider(color = colorForeground)
                            }
                        }
                    ) { paddingValues ->

                        // This block is the NavigationSuiteScope
                        val navBackStackEntry by navController.currentBackStackEntryAsState()
                        val currentDestination = navBackStackEntry?.destination

                        LaunchedEffect(Unit) {
                            viewModel.init()
                        }

                        NavigationSuiteScaffold(
                            navigationSuiteItems = navigationSuiteItems(
                                currentDestination = currentDestination,
                                screens = screens,
                                visibility = visibility,
                                navHost = navController,
                                updateNavBar = {viewModel.init()},
                                close = {
                                    coroutineScope.launch {
                                        withContext(Dispatchers.Main) {
                                            suiteScaffoldState.toggle()
                                        }
                                    }
                                }
                            ),
                            layoutType = NavigationSuiteType.NavigationRail,
                            state = suiteScaffoldState,
                            modifier = Modifier.padding(paddingValues)
                        ) {

                            CloudAppNavHost(
                                navHostController = navController,
                                breadCrumbChange = { breadcrumb = it },
                                headerChange = { header = stringResource(it) },
                                refreshVisibleChange = { refreshVisible = it },
                                progressChange = {
                                    progress = it
                                },
                                onSyncFinish = { onSyncFinish = it },
                                updateTheme = {
                                    viewModel.changeConnection()
                                    viewModel.getSettings()
                                },
                                colorForeground = colorForeground,
                                colorBackground = colorBackground,
                                searchAllow = { cls, token ->
                                    searchClass = cls
                                    chatToken = token
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}