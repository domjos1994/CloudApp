package de.domjos.cloudapp2.activities

import de.domjos.cloudapp2.R as AppR
import de.domjos.cloudapp2.core.ui.R
import android.annotation.SuppressLint
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.ResultReceiver
import androidx.compose.animation.core.*
import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.automirrored.outlined.List
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Create
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Create
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffold
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffoldValue
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScope
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteType
import androidx.compose.material3.adaptive.navigationsuite.rememberNavigationSuiteScaffoldState
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.ColorFilter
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
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.rememberNavController
import de.domjos.cloudapp2.core.ui.ui.theme.CloudAppTheme
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import coil.compose.AsyncImage
import coil.decode.SvgDecoder
import coil.request.ImageRequest
import coil.size.Scale
import dagger.hilt.android.AndroidEntryPoint
import de.domjos.cloudapp2.features.export.screens.ExportScreen
import de.domjos.cloudapp2.core.ui.custom.TabBarItem
import de.domjos.cloudapp2.core.ui.helper.ConnectionState
import de.domjos.cloudapp2.core.ui.helper.ConnectionType
import de.domjos.cloudapp2.core.ui.helper.connectivityState
import de.domjos.cloudapp2.core.ui.helper.connectivityType
import de.domjos.cloudapp2.core.ui.extensions.openUrl
import de.domjos.cloudapp2.background.AbstractService
import de.domjos.cloudapp2.background.CalDavCalendarService
import de.domjos.cloudapp2.background.CalDavToDoService
import de.domjos.cloudapp2.background.CarDavService
import de.domjos.cloudapp2.core.db.model.Authentication
import de.domjos.cloudapp2.dialogs.AuthenticationDialog
import de.domjos.cloudapp2.screens.SettingsScreen
import de.domjos.cloudapp2.features.calendar.screens.CalendarScreen
import de.domjos.cloudapp2.features.chat.screens.ChatScreen
import de.domjos.cloudapp2.features.chat.screens.RoomScreen
import de.domjos.cloudapp2.features.contact.screens.ContactScreen
import de.domjos.cloudapp2.features.data.screens.DataScreen
import de.domjos.cloudapp2.features.note.screens.NotesScreen
import de.domjos.cloudapp2.features.notification.screens.NotificationScreen
import de.domjos.cloudapp2.features.todo.screens.ToDoScreen
import de.domjos.cloudapp2.screens.AuthenticationScreen
import de.domjos.cloudapp2.screens.LogScreen
import kotlinx.coroutines.ExperimentalCoroutinesApi
import de.domjos.cloudapp2.screens.PermissionScreen
import de.domjos.cloudapp2.screens.ServiceScreen
import de.domjos.cloudapp2.widgets.CalendarWidget
import de.domjos.cloudapp2.widgets.ContactsWidget
import de.domjos.cloudapp2.widgets.NewsWidget
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.core.graphics.toColorInt
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.navDeepLink
import de.domjos.cloudapp2.background.RESTNoteService
import de.domjos.cloudapp2.core.ui.SnackBarItem
import de.domjos.cloudapp2.features.bookmark.screens.BookmarkScreen
import de.domjos.cloudapp2.screens.GroupScreen
import de.domjos.cloudapp2.toast

@Suppress("LiftReturnOrAssignment")
@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val dlBase = "cloudapp://dojodev.de/"

    @OptIn(ExperimentalMaterial3Api::class, ExperimentalCoroutinesApi::class)
    @SuppressLint("UnusedMaterial3ScaffoldPaddingParameter")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // create splash-Screen
        installSplashScreen()

        setContent {
            // initialize viewmodel
            val viewModel: MainActivityViewModel = hiltViewModel()
            val appNotifications by viewModel.appNotifications.collectAsStateWithLifecycle()
            val appData by viewModel.appData.collectAsStateWithLifecycle()
            val appNotes by viewModel.appNotes.collectAsStateWithLifecycle()
            val appCalendars by viewModel.appCalendars.collectAsStateWithLifecycle()
            val appContacts by viewModel.appContacts.collectAsStateWithLifecycle()
            val appTodos by viewModel.appTodos.collectAsStateWithLifecycle()
            val appBookmarks by viewModel.appBookmarks.collectAsStateWithLifecycle()
            val appChats by viewModel.appChats.collectAsStateWithLifecycle()
            val snackBarState = remember { SnackbarHostState() }
            var snackBarBackgroundColor by remember { mutableStateOf(Color.Blue) }
            val snackBarPrint: ((SnackBarItem) -> Unit) = { item ->
                when(item.type) {
                    "success" -> {
                        snackBarBackgroundColor = Color.Green
                    }
                    "error" -> {
                        snackBarBackgroundColor = Color.Red
                    }
                    else -> {
                        snackBarBackgroundColor = Color.Blue
                    }
                }
                viewModel.printMessage(snackBarState, item)
            }


            // create tabs
            val notificationsTab = TabBarItem(
                id = MainActivityViewModel.NOTIFICATIONS,
                title = stringResource(id = R.string.notifications),
                selectedIcon = Icons.Filled.Notifications,
                unselectedIcon = Icons.Outlined.Notifications,
                visible = appNotifications
            )
            val dataTab = TabBarItem(
                id= MainActivityViewModel.DATA,
                title = stringResource(id = R.string.data),
                selectedIcon = Icons.AutoMirrored.Filled.List,
                unselectedIcon = Icons.AutoMirrored.Outlined.List,
                visible = appData
            )
            val notesTab = TabBarItem(
                id= MainActivityViewModel.NOTES,
                title = stringResource(id = R.string.notes),
                selectedIcon = Icons.Filled.Create,
                unselectedIcon = Icons.Outlined.Create,
                visible = appNotes
            )
            val calendarsTab = TabBarItem(
                id= MainActivityViewModel.CALENDARS,
                title = stringResource(id = R.string.calendars),
                selectedIcon = Icons.Filled.DateRange,
                unselectedIcon = Icons.Outlined.DateRange,
                visible = appCalendars
            )
            val contactsTab = TabBarItem(
                id= MainActivityViewModel.CONTACTS,
                title = stringResource(id = R.string.contacts),
                selectedIcon = Icons.Filled.Person,
                unselectedIcon = Icons.Outlined.Person,
                visible = appContacts
            )
            val todosTab = TabBarItem(
                id= MainActivityViewModel.TODOS,
                title = stringResource(R.string.todos),
                selectedIcon = Icons.Filled.Check,
                unselectedIcon = Icons.Outlined.Check,
                header = stringResource(R.string.todos),
                visible = appTodos
            )
            val bookmarkTab = TabBarItem(
                id= MainActivityViewModel.BOOKMARKS,
                title = stringResource(id = R.string.bookmarks),
                selectedPainter = painterResource(AppR.drawable.baseline_bookmark_24),
                unselectedPainter = painterResource(AppR.drawable.outline_bookmark_24),
                header = stringResource(id = R.string.bookmarks),
                visible = appBookmarks
            )
            val roomTab = TabBarItem(
                id= MainActivityViewModel.ROOMS,
                title = stringResource(id = R.string.chats_room),
                selectedPainter = painterResource(AppR.drawable.baseline_message_24),
                unselectedPainter = painterResource(AppR.drawable.outline_chat_24),
                header = stringResource(id = R.string.chats),
                visible = appChats
            )
            val chatsTab = TabBarItem(
                id= MainActivityViewModel.CHATS,
                title = stringResource(id = R.string.chats),
                selectedPainter = painterResource(AppR.drawable.baseline_message_24),
                unselectedPainter = painterResource(AppR.drawable.baseline_message_24),
                visible = appChats
            )
            val logTab = TabBarItem(
                id= MainActivityViewModel.LOGS,
                title = stringResource(id = AppR.string.log),
                selectedPainter = painterResource(AppR.drawable.baseline_sync_24),
                unselectedPainter = painterResource(AppR.drawable.baseline_sync_24)
            )
            val tasksTab = TabBarItem(
                id= MainActivityViewModel.TASKS,
                title = stringResource(id = R.string.services),
                selectedPainter = painterResource(AppR.drawable.baseline_sync_24),
                unselectedPainter = painterResource(AppR.drawable.baseline_sync_24)
            )
            val groupTab = TabBarItem(
                id = "groups",
                title = stringResource(R.string.chats_rooms_groups),
                selectedIcon = Icons.AutoMirrored.Filled.List,
                unselectedIcon = Icons.AutoMirrored.Outlined.List
            )

            // creating a list of all the tabs
            // has to be changed in key at the tabview
            val tabBarItems = listOf(notificationsTab, dataTab, notesTab, calendarsTab, contactsTab, todosTab, bookmarkTab, roomTab)
            val authentications = stringResource(id = R.string.login_authentications)
            val settings = stringResource(id = R.string.settings)
            val permissions = stringResource(R.string.permissions)
            val export = stringResource(R.string.export)

            // creating our navController
            val navController = rememberNavController()

            // create params
            var header by rememberSaveable { mutableStateOf("") }
            var refreshVisible by rememberSaveable { mutableStateOf(false) }
            var progress by remember { mutableStateOf<Intent?>(null) }
            val context = LocalContext.current
            val import = String.format(stringResource(R.string.import_loading), "").trim()
            val tmpBackground = MaterialTheme.colorScheme.primaryContainer
            val tmpForeground = MaterialTheme.colorScheme.primary
            var colorBackground by remember { mutableStateOf(tmpBackground) }
            var colorForeground by remember { mutableStateOf(tmpForeground) }
            var icon by remember { mutableStateOf<ByteArray?>(null) }

            // the content of the search
            var search by remember { mutableStateOf("") }

            // items of connections
            // get current connection
            val connection by connectivityState()
            val connectionType by connectivityType()
            // is connected
            val isConnected = connection === ConnectionState.Available
            // is in Wi-Fi
            val isWifi = connectionType === ConnectionType.Wifi

            // items of account
            // the title of the selected account
            var authTitle by remember { mutableStateOf("") }
            // check if app has accounts
            var hasAuthentications by remember { mutableStateOf(viewModel.hasAuthentications()) }
            // navigate to account-screen
            val toAuths = {navController.navigate(authentications)}
            // navigate to permissions
            val toPermissions = {
                try {
                    navController.navigate(permissions)
                } catch (_: Exception) {}
            }

            val back = {
                navController.navigate(notificationsTab.title)
            }

            // the observer for the toast-message
            viewModel.message.observe(LocalLifecycleOwner.current) { msg ->
                msg?.let {
                    context.toast(msg)
                    viewModel.message.value = null
                }
            }

            val updateNavBar: (isConnected: Boolean) -> Unit = {
                viewModel.setVisibility(isConnected)
            }

            // updates the theme if connection and so on
            val updateTheme: (Authentication?) -> Unit = {auth: Authentication? ->
                viewModel.getCloudTheme {
                    viewModel.getCloudThemeMobile { mobile ->
                        val isMobile = mobile || isWifi

                        if(isConnected && it && isMobile) {
                            viewModel.getCapabilities({ data ->
                                if(data != null) {
                                    colorBackground = Color(data.colorBackground?.toColorInt() ?: 0)
                                    colorForeground = Color(data.colorForeground?.toColorInt() ?: 0)
                                    icon = data.thumbNail
                                    authTitle = "${data.thUrl}"
                                    hasAuthentications = viewModel.hasAuthentications()

                                    viewModel.setVisibility(true)
                                }
                            }, auth)

                            updateNavBar(true)
                            viewModel.changeConnection()
                        } else {
                            colorBackground = tmpBackground
                            colorForeground = tmpForeground
                            icon = null
                            authTitle = ""
                        }
                    }
                }
            }

            if(!hasAuthentications) {
                AuthenticationDialog(
                    onSelectedChange = {updateTheme(it)},
                    authentication = null,
                    setShowDialog = {
                        hasAuthentications = viewModel.hasAuthentications()
                    },
                    canCancel = false,
                    colorForeground = colorForeground,
                    colorBackground = colorBackground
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

            val toGroups: () -> Unit = {
                navController.navigate(groupTab.id)
            }

            LaunchedEffect(isConnected) {
                updateTheme(null)
                updateNavBar(isConnected)
                updateWidgets()
                if(viewModel.getFirstStart()) {
                    toPermissions()
                }
            }
            LaunchedEffect(true) {
                viewModel.initAlarmManager(context)
            }
            val coroutineScope = rememberCoroutineScope()

            var onSyncFinish by remember { mutableStateOf({}) }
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
                        snackbarHost = {
                            SnackbarHost(
                                snackBarState,
                                modifier = Modifier.background(snackBarBackgroundColor)
                            )
                        },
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
                                                    Icon(
                                                        painter = painterResource(AppR.drawable.baseline_density_medium_24),
                                                        contentDescription = "",
                                                        tint = colorForeground
                                                    )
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
                                        var isRotating by remember {
                                            mutableStateOf(
                                                false
                                            )
                                        }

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

                                        val receiver = object :
                                            ResultReceiver(Handler(Looper.getMainLooper())) {
                                            override fun onReceiveResult(
                                                resultCode: Int,
                                                resultData: Bundle?
                                            ) {
                                                isRotating = false
                                                onSyncFinish()
                                            }
                                        }

                                        if (refreshVisible && isConnected && hasAuthentications) {
                                            IconButton(onClick = {
                                                if (progress != null) {
                                                    progress?.putExtra(
                                                        "receiver",
                                                        receiver
                                                    )
                                                    context.startService(progress!!)
                                                    isRotating = true
                                                }
                                            }) {
                                                Icon(
                                                    imageVector = Icons.Outlined.Refresh,
                                                    contentDescription = import,
                                                    tint = colorForeground,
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
                                        if (menuExpanded) {
                                            Menu(
                                                colorForeground = colorForeground,
                                                colorBackground = colorBackground,
                                                icon = icon,
                                                auth = authTitle,
                                                onExpanded = { menuExpanded = it },
                                                updateTheme = {
                                                    updateTheme(it)
                                                    viewModel.initAlarmManager(context)
                                                },
                                                updateNavBar = { updateNavBar(isConnected) },
                                                onGroup = toGroups,
                                                onAuthentication = { navController.navigate(authentications) },
                                                onExport = { navController.navigate(export) },
                                                onSettings = { navController.navigate(settings) },
                                                onPermissions = { navController.navigate(permissions) },
                                                onLog = { navController.navigate(MainActivityViewModel.LOGS) },
                                                onServices = { navController.navigate(MainActivityViewModel.TASKS) }
                                            )
                                        }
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
                            updateNavBar(isConnected)
                        }

                        NavigationSuiteScaffold(
                            navigationSuiteItems = navigationSuiteItems(
                                currentDestination = currentDestination,
                                tabBarItems = tabBarItems,
                                navHost = navController,
                                updateNavBar = {updateNavBar(isConnected)},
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
                            NavHost(
                                navController = navController,
                                startDestination = notificationsTab.title
                            ) {
                                breadcrumb = ""

                                composable(groupTab.id) {
                                    GroupScreen(
                                        colorBackground = colorBackground,
                                        colorForeground = colorForeground,
                                    )
                                    breadcrumb = ""
                                    header = groupTab.title
                                    refreshVisible = false
                                }

                                composable(authentications) {
                                    val context = LocalActivity.current
                                    AuthenticationScreen(
                                        colorForeground = colorForeground,
                                        colorBackground = colorBackground,
                                        onSelectedChange = { auth ->
                                            updateTheme(auth)
                                            context?.recreate()
                                        }
                                    )
                                    breadcrumb = ""
                                    header = authentications
                                    refreshVisible = false
                                }
                                composable(notificationsTab.title) {
                                    NotificationScreen(
                                        toAuths = toAuths,
                                        colorBackground = colorBackground,
                                        colorForeground = colorForeground,
                                        onChatScreen = { x, y ->
                                            navController.chat(x, y)
                                        }
                                    )
                                    breadcrumb = ""
                                    header = notificationsTab.title
                                    refreshVisible = false
                                }
                                composable(dataTab.title) {
                                    DataScreen(
                                        toAuths = toAuths,
                                        colorBackground = colorBackground,
                                        colorForeground = colorForeground,
                                        onBreadCrumbChange = {
                                            breadcrumb = it
                                        }
                                    )
                                    header = dataTab.title
                                    refreshVisible = false
                                }
                                composable(
                                    "${notesTab.title}?id={id}",
                                    arguments = listOf(
                                        navArgument("id") {
                                            type = NavType.IntType
                                            defaultValue = -1
                                        }
                                    ),
                                    deepLinks = listOf(
                                        navDeepLink {
                                            uriPattern =
                                                "${dlBase}${MainActivityViewModel.NOTES}/{id}"
                                        }
                                    )
                                ) { stack ->
                                    val id = stack.arguments?.getInt("id", -1) ?: -1

                                    NotesScreen(
                                        colorBackground = colorBackground,
                                        colorForeground = colorForeground,
                                        id = id
                                    )
                                    header = notesTab.title
                                    breadcrumb = ""
                                    refreshVisible = true
                                    val intent =
                                        Intent(context, RESTNoteService::class.java)
                                    intent.putExtra(AbstractService.START_TASK, true)
                                    progress = intent
                                }
                                composable(
                                    "${calendarsTab.title}?id={id}",
                                    arguments = listOf(
                                        navArgument("id") {
                                            type = NavType.IntType
                                            defaultValue = -1
                                        }
                                    ),
                                    deepLinks = listOf(
                                        navDeepLink {
                                            uriPattern =
                                                "${dlBase}${MainActivityViewModel.CALENDARS}/{id}"
                                        }
                                    )
                                ) { stack ->
                                    val id = stack.arguments?.getInt("id", -1) ?: -1

                                    CalendarScreen(
                                        toAuths = toAuths,
                                        colorBackground = colorBackground,
                                        colorForeground = colorForeground,
                                        onSyncFinished = { action ->
                                            onSyncFinish = action
                                        },
                                        toGroups = toGroups,
                                        id = id
                                    )
                                    breadcrumb = ""
                                    header = calendarsTab.title
                                    refreshVisible = true
                                    val intent =
                                        Intent(context, CalDavCalendarService::class.java)
                                    intent.putExtra(AbstractService.START_TASK, true)
                                    progress = intent
                                }
                                composable(contactsTab.title) {
                                    ContactScreen(
                                        toAuths = toAuths,
                                        toPermissions = toPermissions,
                                        toChat = { m -> navController.chat(0, m) },
                                        colorBackground = colorBackground,
                                        colorForeground = colorForeground,
                                        onSyncFinished = { action ->
                                            onSyncFinish = action
                                        },
                                        toGroups = toGroups
                                    )
                                    breadcrumb = ""
                                    header = contactsTab.title
                                    refreshVisible = true
                                    val intent = Intent(context, CarDavService::class.java)
                                    intent.putExtra(AbstractService.START_TASK, true)
                                    progress = intent
                                }
                                composable(todosTab.title) {
                                    ToDoScreen(
                                        toAuths = toAuths,
                                        colorBackground = colorBackground,
                                        colorForeground = colorForeground,
                                        onSyncFinished = { action ->
                                            onSyncFinish = action
                                        },
                                        toGroups = toGroups
                                    )
                                    breadcrumb = ""
                                    header = todosTab.title
                                    refreshVisible = true
                                    val intent =
                                        Intent(context, CalDavToDoService::class.java)
                                    intent.putExtra(AbstractService.START_TASK, true)
                                    progress = intent
                                }
                                composable(bookmarkTab.title) {
                                    BookmarkScreen(
                                        toAuths = toAuths,
                                        onBreadCrumbChange = { breadcrumb = it },
                                        colorBackground = colorBackground,
                                        colorForeground = colorForeground,
                                        printMessage = snackBarPrint
                                    )
                                    breadcrumb = ""
                                    header = bookmarkTab.title
                                    refreshVisible = false
                                }
                                composable(roomTab.title) {
                                    RoomScreen(
                                        onChatScreen = { x, y ->
                                            navController.chat(x, y)
                                        },
                                        toAuths = toAuths,
                                        colorBackground = colorBackground,
                                        colorForeground = colorForeground
                                    )
                                    breadcrumb = ""
                                    header = roomTab.title
                                    refreshVisible = false
                                }
                                composable(
                                    "chats/{lookIntoFuture}/{token}",
                                    arguments = listOf(
                                        navArgument("lookIntoFuture") {
                                            type = NavType.IntType
                                        },
                                        navArgument("token") { type = NavType.StringType }
                                    ),
                                    deepLinks = listOf(
                                        navDeepLink {
                                            uriPattern =
                                                "${dlBase}chat/{lookIntoFuture}/{token}"
                                        }
                                    )
                                ) { stack ->
                                    val x = stack.arguments?.getInt("lookIntoFuture")!!
                                    val y = stack.arguments?.getString("token")!!
                                    ChatScreen(
                                        lookIntoFuture = x,
                                        token = y,
                                        search = search,
                                        colorBackground = colorBackground,
                                        colorForeground = colorForeground
                                    )
                                    breadcrumb = ""
                                    header = chatsTab.title
                                }
                                composable(settings) {
                                    header = settings
                                    SettingsScreen(
                                        colorBackground = colorBackground,
                                        colorForeground = colorForeground
                                    )
                                    breadcrumb = ""
                                }
                                composable(permissions) {
                                    header = permissions
                                    PermissionScreen(
                                        onBack = { back() }
                                    )
                                    breadcrumb = ""
                                }
                                composable(export) {
                                    header = export
                                    ExportScreen(
                                        colorBackground = colorBackground,
                                        colorForeground = colorForeground
                                    )
                                    breadcrumb = ""
                                }
                                composable(logTab.id) {
                                    header = logTab.title
                                    LogScreen(
                                        colorBackground = colorBackground,
                                        colorForeground = colorForeground
                                    )
                                    breadcrumb = ""
                                }
                                composable(tasksTab.id) {
                                    ServiceScreen(
                                        colorBackground = colorBackground,
                                        colorForeground = colorForeground
                                    )
                                    breadcrumb = ""
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun Menu(
    colorForeground: Color, colorBackground: Color,
    icon: ByteArray?, auth: String?,
    onExpanded: (Boolean) -> Unit,
    updateTheme: (Authentication?) -> Unit,
    updateNavBar: () -> Unit,
    onGroup: () -> Unit,
    onAuthentication: () -> Unit,
    onExport: () -> Unit,
    onSettings: () -> Unit,
    onPermissions: () -> Unit,
    onLog: () -> Unit,
    onServices: () -> Unit) {

    val resAccount = stringResource(R.string.login_authentications)
    val resGroup = stringResource(R.string.chats_rooms_groups)
    val resExport = stringResource(R.string.export)
    val resSettings = stringResource(R.string.settings)
    val resPermissions = stringResource(R.string.permissions)
    val resServices = stringResource(R.string.services)
    val resLog = stringResource(AppR.string.log)
    val resDonate = stringResource(AppR.string.donate)
    val resDocs = stringResource(R.string.documentations)

    val donateUrl = "https://github.com/sponsors/domjos1994"
    val docsUrl = stringResource(R.string.sys_help_link)

    val accountIcon = @Composable {
        if(icon == null) {
            Icon(
                imageVector = Icons.Filled.Person,
                contentDescription = resAccount,
                tint = colorForeground,
                modifier = Modifier.height(25.dp).width(25.dp)
            )
        } else {
            AsyncImage(
                model =
                    ImageRequest.Builder(LocalContext.current)
                        .decoderFactory(SvgDecoder.Factory())
                        .data(icon)
                        .scale(Scale.FIT)
                        .build(),
                contentDescription = resAccount,
                colorFilter = ColorFilter.tint(colorForeground),
                modifier = Modifier.height(25.dp).width(25.dp)
            )
        }
    }


    val context = LocalContext.current
    DropdownMenu(expanded = true, onDismissRequest = { onExpanded(false) }) {
        DropdownMenuItem(
            text = {
                if(auth != null) {
                    Text(auth, color = colorForeground)
                } else {
                    Text(stringResource(R.string.login_authentications), color = colorForeground)
                }
            },
            leadingIcon = { accountIcon() },
            onClick = {
                onAuthentication()
                onExpanded(false)
            },
            modifier = Modifier.background(colorBackground)
        )
        DropdownMenuItem(
            text = { Text(resGroup) },
            leadingIcon = { Icon(Icons.AutoMirrored.Filled.List, resGroup)},
            onClick = {
                onGroup()
                onExpanded(false)
            }
        )
        DropdownMenuItem(
            text = { Text(resExport) },
            leadingIcon = {
                Icon(
                    painter = painterResource(AppR.drawable.baseline_import_export_24),
                    contentDescription = resExport
                )
            },
            onClick = {
                updateTheme(null)
                updateNavBar()
                onExport()
                onExpanded(false)
            }
        )
        DropdownMenuItem(
            text = { Text(resSettings) },
            leadingIcon = { Icon(Icons.Default.Settings, resSettings) },
            onClick = {
                updateTheme(null)
                updateNavBar()
                onSettings()
                onExpanded(false)
            }
        )
        HorizontalDivider()
        DropdownMenuItem(
            text = { Text(resPermissions) },
            leadingIcon = {
                Icon(
                    painter = painterResource(AppR.drawable.baseline_perm_device_information_24),
                    contentDescription = resPermissions
                )
            },
            onClick = {
                updateTheme(null)
                updateNavBar()
                onPermissions()
                onExpanded(false)
            }
        )
        DropdownMenuItem(
            text = { Text(resServices) },
            leadingIcon = {
                Icon(
                    painter = painterResource(AppR.drawable.baseline_electrical_services_24),
                    contentDescription = resServices
                )
            },
            onClick = {
                onServices()
                onExpanded(false)
            }
        )
        DropdownMenuItem(
            text = { Text(resLog) },
            leadingIcon = {
                Icon(
                    painter = painterResource(AppR.drawable.baseline_sync_24),
                    contentDescription = resLog
                )
            },
            onClick = {
                onLog()
            }
        )
        HorizontalDivider()
        DropdownMenuItem(
            text = { Text(resDonate) },
            leadingIcon = { Icon(Icons.Default.Star, resDonate) },
            onClick = {
                try {
                    context.openUrl(donateUrl)
                    updateNavBar()
                    onExpanded(false)
                } catch (_: Exception) {}
            }
        )
        DropdownMenuItem(
            text = { Text(resDocs) },
            leadingIcon = {
                Icon(
                    painter = painterResource(AppR.drawable.baseline_help_24),
                    contentDescription = resDocs
                )
            },
            onClick = {
                context.openUrl(docsUrl)
                updateNavBar()
                onExpanded(false)
            }
        )
    }
}

fun NavController.chat(mode: Int, id: String) {
    this.navigate("chats/${mode}/${id}")
}

@Composable
private fun navigationSuiteItems(
    currentDestination: NavDestination?,
    tabBarItems: List<TabBarItem>,
    navHost: NavHostController,
    updateNavBar: () -> Unit,
    close: () -> Unit
): NavigationSuiteScope.() -> Unit = {
    tabBarItems.forEach { tabBarItem ->
        val isSelected = currentDestination?.hierarchy?.any {
            it.route == tabBarItem.title
        } == true

        if(tabBarItem.visible) {

            item(
                selected = isSelected,
                onClick = {
                    navHost.navigate(tabBarItem.title) {
                        popUpTo(navHost.graph.findStartDestination().id) { saveState = true }
                        launchSingleTop = true
                        //restoreState = true
                    }
                    updateNavBar()
                    close()
                },
                // The magic happens here: label and icon are @Composable properties of the item
                label = { Text(tabBarItem.title) },
                icon = {
                    val icon =
                        if (isSelected) tabBarItem.selectedIcon else tabBarItem.unselectedIcon
                    icon?.let { Icon(it, contentDescription = null) }

                    if (icon == null) {
                        val painter =
                            if (isSelected) tabBarItem.selectedPainter else tabBarItem.unselectedPainter
                        painter?.let { Icon(it, contentDescription = null) }
                    }
                }
            )
        }
    }
}