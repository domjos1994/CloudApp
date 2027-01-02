package de.domjos.cloudapp2.features.calendar.screens

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.constraintlayout.compose.ConstraintLayout
import androidx.constraintlayout.compose.Dimension
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.domjos.cloudapp2.core.ui.R
import de.domjos.cloudapp2.core.ui.views.CANoAuthenticationItem
import de.domjos.cloudapp2.core.ui.dialogs.CADeleteDialog
import de.domjos.cloudapp2.core.ui.helper.LogViewModel
import de.domjos.cloudapp2.core.ui.extensions.frontend
import de.domjos.cloudapp2.core.ui.extensions.openEvent
import de.domjos.cloudapp2.core.ui.ui.theme.CloudAppTheme
import de.domjos.cloudapp2.core.db.model.Group
import de.domjos.cloudapp2.core.db.model.calendar.CalendarEvent
import de.domjos.cloudapp2.features.calendar.dialogs.AttachmentDialog
import de.domjos.cloudapp2.features.calendar.dialogs.EditDialog
import java.text.SimpleDateFormat
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.TextStyle
import java.time.temporal.WeekFields
import java.util.Calendar
import java.util.Date
import java.util.LinkedList
import java.util.Locale
import androidx.compose.ui.platform.LocalLocale
import androidx.core.graphics.toColorInt
import de.domjos.cloudapp2.core.ui.model.CAActionItem
import de.domjos.cloudapp2.core.ui.components.CAFilterElement
import de.domjos.cloudapp2.core.ui.model.CAListItem
import de.domjos.cloudapp2.core.ui.components.CAListView
import de.domjos.cloudapp2.core.ui.dialogs.CACalendarEventDeleteDialog
import de.domjos.cloudapp2.core.ui.dialogs.CACalendarEventUpdateDialog
import de.domjos.cloudapp2.core.ui.model.CAListViewConfig
import de.domjos.cloudapp2.core.ui.extensions.ReadFile
import de.domjos.cloudapp2.core.ui.extensions.frontendTimespan
import de.domjos.cloudapp2.core.ui.extensions.toCalendar
import de.domjos.cloudapp2.core.ui.extensions.toColor
import de.domjos.cloudapp2.core.ui.extensions.toHumanAlarmText
import de.domjos.cloudapp2.features.calendar.components.CAAttachmentItem
import de.domjos.cloudapp2.features.calendar.model.Alarm
import de.domjos.cloudapp2.features.calendar.model.AlarmType
import de.domjos.cloudapp2.features.calendar.toLabel
import kotlinx.serialization.json.Json
import kotlin.collections.set

@Composable
fun CalendarScreen(
    viewModel: CalendarViewModel = hiltViewModel(),
    colorBackground: Color,
    colorForeground: Color,
    onSyncFinished: (() -> Unit) -> Unit,
    toAuths: () -> Unit,
    exportToIcs: () -> Unit,
    toGroups: () -> Unit,
    id: Int
) {
    
    // get data from viewmodel
    val events by viewModel.events.collectAsStateWithLifecycle()
    val groups by viewModel.groups.collectAsStateWithLifecycle()
    val filter by viewModel.groupMap.collectAsStateWithLifecycle()
    val days by viewModel.days.collectAsStateWithLifecycle()
    val date by viewModel.date.collectAsStateWithLifecycle()
    val loading by viewModel.loading.collectAsStateWithLifecycle()
    val hasNotificationPermission by viewModel.hasNotificationPermission.collectAsStateWithLifecycle()

    // create init date

    // convert calendars to millis
    var start by remember { mutableLongStateOf(0L) }
    var end by remember { mutableLongStateOf(0L) }

    // the current calendar
    var selectedCalendar by remember { mutableStateOf<Group?>(null) }
    var format by remember { mutableStateOf(if(Locale.getDefault() == Locale.GERMANY) "dd.MM.yyyy" else "yyyy-MM-dd") }

    // initialize the data
    LogViewModel.Init(viewModel)

    // on change function
    val onChange: (Int, Calendar, Int) -> String = { mode, calendar, id ->
        // create calendars of time span
        val calStart = updateTime(0, 0, 0, calendar.clone() as Calendar)
        val calEnd = updateTime(23, 59, 59, calendar.clone() as Calendar)

        // mode is month than start is the first of date and end is the maximum
        if(mode==Calendar.MONTH) {
            calStart.set(Calendar.DAY_OF_MONTH, 1)
            calEnd.set(Calendar.DAY_OF_MONTH, calEnd.getActualMaximum(Calendar.DAY_OF_MONTH))
        }

        // convert them to millis
        start = calStart.time.time
        end = calEnd.time.time

        // reload
        viewModel.load(selectedCalendar, start, end)

        if(id <= 0) {
            if (Locale.getDefault() == Locale.GERMANY) {
                if (mode == Calendar.MONTH) {
                    "MM.yyyy"
                } else {
                    "dd.MM.yyyy"

                }
            } else {
                if (mode == Calendar.MONTH) {
                    "yyyy-MM"
                } else {
                    "yyyy-MM-dd"
                }
            }
        } else {
            viewModel.load(id.toLong())
            "MM.yyyy"
        }
    }

    // create a file for attachment
    val onCreateFile: (CalendarEvent) -> String = { event ->
        var result: String? = null

        // return if server attachment is null
        if(event.attachmentPathServer == null) {
            result = ""
        }
        // or empty
        if(event.attachmentPathServer?.isEmpty() == true) {
            result = ""
        }

        // or data is null
        if(event.data == null) {
            result = ""
        }

        // create the attachment on local drive
        result ?: viewModel.createAttachment(event.attachmentPathServer!!, event.data!!)
    }

    LaunchedEffect(id) {
        format = onChange(Calendar.DAY_OF_MONTH, Calendar.getInstance(), id)
    }

    LaunchedEffect(Unit, selectedCalendar, start, end) {
        viewModel.load(selectedCalendar, start, end)
        onSyncFinished {
            viewModel.load(selectedCalendar, start, end)
        }
    }

    CalendarScreen(
        calendarEvents = events,
        filter = filter,
        currentDate = date,
        groups = groups,
        onGroupSelected = {selected: Group? -> selectedCalendar = selected},
        countDays = days,
        colorBackground = colorBackground,
        colorForeground = colorForeground,
        hasAuths = viewModel.hasAuthentications(),
        toAuths = toAuths,
        onChange = onChange,
        onSave = { item, all -> viewModel.insertCalendar(item, all) },
        onCopy = viewModel::copyCalendar,
        onDelete = { item, all -> viewModel.deleteCalendar(item, all)},
        onCreateFile = onCreateFile,
        id = id,
        loading = loading,
        hasNotificationPermission = hasNotificationPermission,
        toGroups = toGroups,
        exportToIcs = exportToIcs,
        format = format
    )
}

@Composable
fun CalendarScreen(
    calendarEvents: List<CalendarEvent>,
    filter: Map<String, Int>,
    colorBackground: Color,
    colorForeground: Color,
    currentDate: Date,
    groups: List<Group>,
    onGroupSelected: (Group?) -> Unit,
    countDays: Map<String, Set<Int>>,
    hasAuths: Boolean,
    toAuths: () -> Unit,
    onChange: (Int, Calendar, Int) -> String,
    onSave: (CalendarEvent, Boolean) -> Unit,
    onCopy: (CalendarEvent) -> CalendarEvent,
    onDelete: (CalendarEvent, Boolean) -> Unit,
    onCreateFile: (CalendarEvent) -> String,
    id: Int,
    loading: Boolean,
    hasNotificationPermission: Boolean,
    toGroups: () -> Unit,
    exportToIcs: () -> Unit,
    format: String
) {
    // init dialog parameters
    var searchId by remember { mutableIntStateOf(id) }
    var showDialog by remember { mutableStateOf(id == 0) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showUpdateDialog by remember { mutableStateOf(false) }

    // init variables
    var group by remember { mutableStateOf<Group?>(null) }
    var event by remember { mutableStateOf<CalendarEvent?>(null) }

    // check config
    val config = LocalConfiguration.current
    val isLandScape by remember { mutableStateOf(config.orientation == Configuration.ORIENTATION_LANDSCAPE) }

    if(showDialog) {
        EditDialog(
            onShowDialog = {showDialog = it},
            event = event,
            groups = groups,
            onSave = {
                val oldEventRec = event?.recurrence?.isNotBlank() == true

                if(it.id != 0L && oldEventRec && (it.recurrence.isNotBlank() || it.recurrenceId != null)) {
                    event = it
                    showUpdateDialog = true
                } else {
                    onSave(it, false)
                }
                showDialog = false
             },
            onDelete = {
                 event = it
                 showDeleteDialog = true
                 showDialog = false
            },
            onCreateFile = onCreateFile,
            date = currentDate,
            group = group,
            colorForeground = colorForeground,
            colorBackground = colorBackground,
            canSelectCalendar = group?.label?.isEmpty() != false
        )
    }

    if(showUpdateDialog) {
        CACalendarEventUpdateDialog(
            onShowDialog = { showUpdateDialog = it },
            updateAction = { onSave(event!!, it) },
            foregroundColor = colorForeground,
            backgroundColor = colorBackground
        )
    }

    if(showDeleteDialog) {
        if(event?.recurrence?.isNotBlank() == true || event?.recurrenceId != null) {
            CACalendarEventDeleteDialog(
                onShowDialog = {showDeleteDialog = it},
                deleteAction = {onDelete(event!!, it)},
                foregroundColor = colorForeground,
                backgroundColor = colorBackground
            )
        } else {
            CADeleteDialog(
                onShowDialog = {showDeleteDialog = it},
                deleteAction = {onDelete(event!!, false)},
                foregroundColor = colorForeground,
                backgroundColor = colorBackground
            )
        }
    }

    // view for landscape and portrait
    if(!isLandScape) {
        PortraitScreen(
            calendarEvents = calendarEvents,
            filter = filter,
            groups = groups,
            countDays = countDays,
            currentDate = currentDate,
            toAuths = toAuths,
            hasAuths = hasAuths,
            onChange = onChange,
            onEdit = {
                searchId = 0
                event = it
                showDialog = true
            },
            onDelete = {
                searchId = 0
                event = it
                showDeleteDialog = true
            },
            colorForeground = colorForeground,
            colorBackground = colorBackground,
            loading = loading,
            hasNotificationPermission = hasNotificationPermission,
            onGroupSelected = {
                group = it
                onGroupSelected(it)
            },
            toGroups = toGroups,
            format = format,
            id = searchId,
            toExport = exportToIcs,
            onCopy = onCopy
        )
    } else {
        LandScapeScreen(
            calendarEvents = calendarEvents,
            filter = filter,
            groups = groups,
            countDays = countDays,
            currentDate = currentDate,
            toAuths = toAuths,
            hasAuths = hasAuths,
            onChange = onChange,
            onEdit = {
                searchId = 0
                event = it
                showDialog = true
            },
            onDelete = {
                searchId = 0
                event = it
                showDeleteDialog = true
            },
            colorForeground = colorForeground,
            colorBackground = colorBackground,
            loading = loading,
            hasNotificationPermission = hasNotificationPermission,
            onGroupSelected = {
                group = it
                onGroupSelected(it)
            },
            toGroups = toGroups,
            format = format,
            id = searchId,
            toExport = exportToIcs,
            onCopy = onCopy
        )
    }
}

@Composable
fun PortraitScreen(
    calendarEvents: List<CalendarEvent>,
    filter: Map<String, Int>,
    groups: List<Group>,
    countDays: Map<String, Set<Int>>,
    currentDate: Date,
    toAuths: () -> Unit,
    hasAuths: Boolean,
    onChange: (Int, Calendar, Int) -> String,
    onEdit: (CalendarEvent?) -> Unit,
    onCopy: (CalendarEvent) -> CalendarEvent,
    onDelete: (CalendarEvent) -> Unit,
    onGroupSelected: (Group?) -> Unit,
    colorForeground: Color,
    colorBackground: Color,
    loading: Boolean,
    hasNotificationPermission: Boolean,
    toGroups: () -> Unit,
    toExport: () -> Unit,
    format: String,
    id: Int
) {
    var dt by remember(format) { mutableStateOf(currentDate) }
    var viewMode by remember(format) { mutableIntStateOf(1) }
    val selectedGroup = remember(format) { mutableStateOf("") }
    var format by remember(format) { mutableStateOf(format) }

    LaunchedEffect(selectedGroup.value) {
        if(selectedGroup.value.isEmpty()) {
            onGroupSelected(null)
        } else {
            onGroupSelected(groups.find { it.label == selectedGroup.value })
        }
    }

    val filters = mutableMapOf<String, @Composable ((Boolean) -> Unit, (String) -> Unit) -> Unit>()
    filter.forEach { (title, count) ->
        filters[title] = { isFiltered, updateFilter ->
            CAFilterElement(
                selectedFilter = selectedGroup.value,
                title = title,
                count = count,
                colorForeground = colorForeground,
                isFiltered = isFiltered,
                updateFilter = {
                    selectedGroup.value = it
                    updateFilter(it)
                }
            )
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
        val (dropdown, list) = createRefs()

        Column(Modifier.constrainAs(list) {
            top.linkTo(dropdown.bottom)
            start.linkTo(parent.start)
            end.linkTo(parent.end)
            bottom.linkTo(parent.bottom)
            height = Dimension.fillToConstraints
            width = Dimension.fillToConstraints
        }) {
            Row {
                DateHeader(
                    date = dt,
                    format = format,
                    mode = viewMode,
                    onModeChange = { mode -> viewMode = mode},
                    onChange = onChange,
                    colorForeground = colorForeground,
                    colorBackground = colorBackground,
                    onAdd = {onEdit(null)},
                    onExport = toExport
                )
            }
            if(viewMode == 1) {
                Row {
                    Calendar(
                        colorBackground,
                        colorForeground,
                        dt,
                        onFormatChange = { f, d ->
                            dt = d
                            format = f
                        },
                        onChange = onChange,
                        countDays = countDays,
                        onClick = { onEdit(null) }
                    )
                }
                Row {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .wrapContentHeight()
                    ) {
                        if (hasAuths) {
                            CAListView(
                                items = calendarEvents.map {
                                    eventItem(
                                        event = it,
                                        onEdit = onEdit,
                                        onCopy = onCopy,
                                        onDelete = onDelete,
                                        hasNotificationPermission = hasNotificationPermission,
                                        colorForeground = colorForeground,
                                        colorBackground = colorBackground
                                    )
                                },
                                selectedId = if(id > 0) "${id.toLong()}" else "-1",
                                loading = loading,
                                onLoadDetails = { element ->
                                    calendarEvents.find { it.id == element.id.toLong() }
                                },
                                onLoadList = {},
                                detailsPane = { event -> DetailsPane(event, groups, colorForeground) },
                                config = CAListViewConfig(customFilter = true),
                                colorBackground = colorBackground,
                                colorForeground = colorForeground,
                                filters = filters
                            )
                        } else {
                            CANoAuthenticationItem(colorForeground, colorBackground, toAuths)
                        }
                    }
                }
            } else {
                DayScreen(
                    dt = dt,
                    colorForeground = colorForeground,
                    colorBackground = colorBackground
                )
            }
        }
    }
}

@Composable
fun LandScapeScreen(
    calendarEvents: List<CalendarEvent>,
    filter: Map<String, Int>,
    groups: List<Group>,
    countDays: Map<String, Set<Int>>,
    currentDate: Date,
    toAuths: () -> Unit,
    hasAuths: Boolean,
    onChange: (Int, Calendar, Int) -> String,
    onEdit: (CalendarEvent?) -> Unit,
    onCopy: (CalendarEvent) -> CalendarEvent,
    onDelete: (CalendarEvent) -> Unit,
    onGroupSelected: (Group?) -> Unit,
    colorForeground: Color,
    colorBackground: Color,
    loading: Boolean,
    hasNotificationPermission: Boolean,
    toGroups: () -> Unit,
    toExport: () -> Unit,
    format: String,
    id: Int
) {
    var dt by remember(format) { mutableStateOf(currentDate) }
    var viewMode by remember(format) { mutableIntStateOf(1) }
    val selectedGroup = remember(format) { mutableStateOf("") }
    var format by remember(format) { mutableStateOf(format) }

    LaunchedEffect(selectedGroup.value) {
        if(selectedGroup.value.isEmpty()) {
            onGroupSelected(null)
        } else {
            onGroupSelected(groups.find { it.label == selectedGroup.value })
        }
    }

    val filters = mutableMapOf<String, @Composable ((Boolean) -> Unit, (String) -> Unit) -> Unit>()
    filter.forEach { (title, count) ->
        filters[title] = { isFiltered, updateFilter ->
            CAFilterElement(
                selectedFilter = selectedGroup.value,
                title = title,
                count = count,
                colorForeground = colorForeground,
                isFiltered = isFiltered,
                updateFilter = {
                    selectedGroup.value = it
                    updateFilter(it)
                }
            )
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
        val (dropdown, list) = createRefs()

        Column(
            Modifier
                .constrainAs(dropdown) {
                    top.linkTo(parent.top)
                    start.linkTo(parent.start)
                    bottom.linkTo(parent.bottom)
                    height = Dimension.fillToConstraints
                    width = Dimension.percent(0.5f)
                }
                .verticalScroll(rememberScrollState())) {
            Row {
                DateHeader(
                    date = dt,
                    format = format,
                    mode = viewMode,
                    onModeChange = { mode -> viewMode = mode},
                    onChange = onChange,
                    colorForeground = colorForeground,
                    colorBackground = colorBackground,
                    onAdd = {onEdit(null)},
                    onExport = toExport
                )
            }
            if(viewMode == 1) {
                Row {
                    Calendar(
                        colorBackground,
                        colorForeground,
                        dt,
                        onFormatChange = { f, d ->
                            format = f
                            dt = d
                        },
                        onChange = onChange,
                        countDays = countDays,
                        onClick = { onEdit(null) }
                    )
                }
            }
        }

        Column(Modifier.constrainAs(list) {
            top.linkTo(parent.top)
            start.linkTo(dropdown.end)
            end.linkTo(parent.end)
            bottom.linkTo(parent.bottom)
            height = Dimension.fillToConstraints
            width = Dimension.percent(0.5f)
        }) {
            if(viewMode == 1) {
                Row {
                    Column(
                        Modifier
                            .fillMaxSize()
                    ) {
                        if (hasAuths) {
                            CAListView(
                                items = calendarEvents.map {
                                    eventItem(
                                        event = it,
                                        onEdit = onEdit,
                                        onCopy = onCopy,
                                        onDelete = onDelete,
                                        hasNotificationPermission = hasNotificationPermission,
                                        colorForeground = colorForeground,
                                        colorBackground = colorBackground
                                    )
                                },
                                selectedId = if(id > 0) "${id.toLong()}" else "-1",
                                onLoadDetails = { element ->
                                    calendarEvents.find { it.id == element.id.toLong() }!!
                                },
                                loading = loading,
                                onLoadList = {},
                                detailsPane = { event -> DetailsPane(event, groups, colorForeground) },
                                config = CAListViewConfig(customFilter = true),
                                colorBackground = colorBackground,
                                colorForeground = colorForeground,
                                filters = filters
                            )
                        } else {
                            CANoAuthenticationItem(colorForeground, colorBackground, toAuths)
                        }
                    }
                }
            } else {
                DayScreen(
                    dt = dt,
                    colorForeground = colorForeground,
                    colorBackground = colorBackground
                )
            }
        }
    }
}

@Composable
fun DetailsPane(
    event: CalendarEvent,
    groups: List<Group>,
    colorForeground: Color
) {


    val groupColor = try {
        val find = groups.find { it.id == event.groupId }
        if(find == null) {
            colorForeground
        } else {
            Color(find.color.toColorInt())
        }
    } catch (_: Exception) {
        colorForeground
    }

    Column(
        modifier = Modifier.verticalScroll(rememberScrollState())
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .wrapContentHeight()
                .padding(5.dp)) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center) {
                CAAttachmentItem(
                    event = event,
                    onChange = {_,_->},
                    colorForeground = colorForeground,
                    readOnly = true
                )
            }
        }
        Row(
            Modifier
                .fillMaxWidth()
                .wrapContentHeight()
                .padding(5.dp)) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center) {
                Text(
                    text = event.title,
                    fontSize = 16.sp,
                    fontStyle = FontStyle.Italic,
                    fontWeight = FontWeight.Bold,
                    color = colorForeground
                )
            }
        }
        Row(
            Modifier
                .fillMaxWidth()
                .wrapContentHeight()
                .padding(5.dp)) {
            val start = event.from.frontend(false)
            val end = event.to.frontend(false)
            if(start == end) {
                Column(
                    modifier = Modifier.weight(9f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = start,
                        fontSize = 14.sp,
                        fontStyle = FontStyle.Normal,
                        fontWeight = FontWeight.Normal,
                        color = colorForeground
                    )
                }
            } else {
                Column(
                    modifier = Modifier.weight(4f),
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = start,
                        fontSize = 14.sp,
                        fontStyle = FontStyle.Normal,
                        fontWeight = FontWeight.Normal,
                        color = colorForeground
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "-",
                        fontSize = 14.sp,
                        fontStyle = FontStyle.Normal,
                        fontWeight = FontWeight.Normal,
                        color = colorForeground
                    )
                }
                Column(
                    modifier = Modifier.weight(4f),
                    horizontalAlignment = Alignment.Start,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = end,
                        fontSize = 14.sp,
                        fontStyle = FontStyle.Normal,
                        fontWeight = FontWeight.Normal,
                        color = colorForeground
                    )
                }
            }
        }
        if(event.recurrence.isNotBlank()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .wrapContentHeight()
                    .basicMarquee()
                    .padding(5.dp),
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    text = toLabel(event.recurrence, LocalContext.current),
                    color = colorForeground
                )
            }
        }
        HorizontalDivider()
        if(event.alarms.isNotEmpty()) {
            val list = json.decodeFromString<List<Alarm>>(event.alarms)
            list.forEach { a ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .wrapContentHeight()
                        .basicMarquee()
                        .padding(5.dp),
                    horizontalArrangement = Arrangement.Center
                ) {
                    val date = a.timestamp?.let { ts -> Date(ts).frontend() }
                    val humanReadable = a.duration?.toHumanAlarmText()
                    val text = date ?: humanReadable

                    val icon = when(a.type) {
                        AlarmType.DISPLAY -> "\uD83D\uDD14 "
                        AlarmType.EMAIL -> "\u2709 "
                        AlarmType.AUDIO -> "\uD83D\uDD0A "
                    }

                    Text("$icon$text: ${a.description}", color = colorForeground)
                }
            }
            HorizontalDivider()
        }
        if(event.location != "") {
            Row(
                Modifier
                    .fillMaxWidth()
                    .wrapContentHeight()
                    .padding(5.dp)) {
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.Center) {
                    Icon(
                        imageVector = Icons.Filled.LocationOn,
                        contentDescription = event.location,
                        tint = colorForeground
                    )
                }
                Column(
                    modifier = Modifier.weight(9f),
                    horizontalAlignment = Alignment.Start,
                    verticalArrangement = Arrangement.Center) {
                    Text(
                        text = event.location,
                        fontSize = 14.sp,
                        fontStyle = FontStyle.Normal,
                        fontWeight = FontWeight.Normal,
                        color = colorForeground
                    )
                }
            }
        }
        if(event.groupId != 0L) {
            val found = groups.find {it.id == event.groupId}
            Row(
                Modifier
                    .fillMaxWidth()
                    .wrapContentHeight()
                    .padding(5.dp)) {
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.Center) {
                    Icon(
                        imageVector = Icons.Filled.DateRange,
                        contentDescription = found?.label ?: "",
                        tint = groupColor
                    )
                }
                Column(
                    modifier = Modifier.weight(9f),
                    horizontalAlignment = Alignment.Start,
                    verticalArrangement = Arrangement.Center) {
                    Text(
                        text = found?.label ?: "",
                        fontSize = 14.sp,
                        fontStyle = FontStyle.Normal,
                        fontWeight = FontWeight.Normal,
                        color = groupColor
                    )
                }
            }
        }
        if(event.categories != "") {
            Row(
                Modifier
                    .fillMaxWidth()
                    .wrapContentHeight()
                    .padding(5.dp)) {
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.Center) {
                    Icon(
                        imageVector = Icons.Filled.Info,
                        contentDescription = event.categories,
                        tint = colorForeground
                    )
                }
                Column(
                    modifier = Modifier.weight(9f),
                    horizontalAlignment = Alignment.Start,
                    verticalArrangement = Arrangement.Center) {
                    Text(
                        text = event.categories,
                        fontSize = 14.sp,
                        fontStyle = FontStyle.Normal,
                        fontWeight = FontWeight.Normal,
                        color = colorForeground
                    )
                }
            }
        }
        HorizontalDivider()
        if(event.description != "") {
            Row(
                Modifier
                    .fillMaxWidth()
                    .wrapContentHeight()
                    .padding(5.dp)) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center) {
                    Text(
                        text = event.description,
                        fontSize = 14.sp,
                        fontStyle = FontStyle.Normal,
                        fontWeight = FontWeight.Normal,
                        color = colorForeground
                    )
                }
            }
        }
        HorizontalDivider()
        if(event.eventId != "") {
            val context = LocalContext.current
            Row(
                Modifier
                    .fillMaxWidth()
                    .wrapContentHeight()
                    .padding(5.dp)) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Button(onClick = {context.openEvent(event.eventId)}) {
                        Text(
                            stringResource(R.string.calendar_open),
                            color = colorForeground
                        )
                    }
                }
            }
        }
        Row(
            Modifier
                .fillMaxWidth()
                .height(10.dp)
                .padding(5.dp)) {}
    }
}

@Composable
fun Calendar(
    colorBackground: Color,
    colorForeground: Color,
    currentDate: Date,
    onFormatChange: (String, Date) -> Unit,
    calendar: Calendar = Calendar.getInstance(Locale.getDefault()),
    onChange: (Int, Calendar, Int) -> String,
    countDays: Map<String, Set<Int>>,
    onClick: (Date) -> Unit) {

    var dt by remember { mutableStateOf(calendar) }
    val next = dt.clone() as Calendar
    val previous = dt.clone() as Calendar
    next.add(Calendar.MONTH, 1)
    previous.add(Calendar.MONTH, -1)

    var swipeDetected by remember { mutableStateOf(false) }
    Column(
        modifier = Modifier.pointerInput(Unit) {
            detectHorizontalDragGestures(
                onDragEnd = { swipeDetected = false }
            ) { _, dragAmount ->
                if(!swipeDetected) {
                    when {
                        dragAmount > 50 -> {
                            val cal = Calendar.getInstance()
                            cal.set(dt.get(Calendar.YEAR), dt.get(Calendar.MONTH), dt.get(Calendar.DAY_OF_MONTH))
                            cal.add(Calendar.MONTH, -1)
                            dt = cal
                            onFormatChange(onChange(Calendar.MONTH, dt, 0), dt.time)
                            swipeDetected = true
                        }
                        dragAmount < -50 -> {
                            val cal = Calendar.getInstance()
                            cal.set(dt.get(Calendar.YEAR), dt.get(Calendar.MONTH), dt.get(Calendar.DAY_OF_MONTH))
                            cal.add(Calendar.MONTH, 1)
                            dt = cal
                            onFormatChange(onChange(Calendar.MONTH, dt, 0), dt.time)
                            swipeDetected = true
                        }
                    }
                }
            }
        }
    ) {
        val locale = LocalLocale.current.platformLocale

        Row(
            Modifier
                .wrapContentHeight()
                .fillMaxWidth()) {
            val firstDayOfWeek = WeekFields.of(locale).firstDayOfWeek
            val days = LinkedList<DayOfWeek>()
            for(i in 0L..6L) {
                days.add(firstDayOfWeek.plus(i))
            }

            days.forEach { day ->
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    val label = try {
                        day.getDisplayName(TextStyle.SHORT, locale).substring(0, 2)
                    } catch (_: Exception) {""}
                    Text(label, fontWeight = FontWeight.Bold)
                }
            }
        }
        Row(
            Modifier
                .height(1.dp)
                .fillMaxWidth()
                .background(color = Color.Black)) {}
        for(row in 0..5) {
            Row(
                Modifier
                    .wrapContentHeight()
                    .fillMaxWidth()) {
                for (col in 0..6) {
                    Column(
                        Modifier
                            .weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {

                        Day(
                            row = row,
                            col = col,
                            currentDate = currentDate,
                            cal = dt,
                            colorBackground = colorBackground,
                            colorForeground = colorForeground,
                            onSelected = {selected ->
                                onChange(Calendar.DAY_OF_MONTH, selected, 0)
                                onFormatChange(if(Locale.getDefault() == Locale.GERMANY) "dd.MM.yyyy" else "yyyy-MM-dd", selected.time)
                            },
                            countDays = countDays,
                            onClick = onClick
                        )
                    }
                }
            }
        }
        Row(
            Modifier
                .height(1.dp)
                .fillMaxWidth()
                .background(color = Color.Black)) {}
    }
}

@Composable
fun DateHeader(
    date: Date,
    format: String,
    mode: Int = 1,
    onModeChange: (Int) -> Unit,
    onChange: (Int, Calendar, Int) -> String,
    onAdd: () -> Unit,
    onExport: () -> Unit,
    colorForeground: Color,
    colorBackground: Color
) {
    val locale = LocalLocale.current.platformLocale
    var formatter = SimpleDateFormat(format, locale)
    var viewMode by remember { mutableIntStateOf(mode) }

    Row(modifier = Modifier.padding(5.dp).fillMaxWidth()) {
        Column(Modifier.weight(1f)) {
            IconButton(
                onClick = {
                    onAdd()
                }
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Add",
                    tint = colorBackground
                )
            }
        }
        Column(Modifier.weight(1f)) {
            IconButton(
                onClick = {
                    onExport()
                }
            ) {
                Icon(
                    painter = painterResource(R.drawable.baseline_import_export_24),
                    contentDescription = stringResource(R.string.calendar_export_ics),
                    tint = colorBackground
                )
            }
        }
        Column(
            modifier = Modifier.weight(8f),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Button(
                onClick = {
                    val cal = Calendar.getInstance()
                    val format = onChange(Calendar.MONTH, cal, 0)
                    formatter = SimpleDateFormat(format, Locale.getDefault())
                },
                colors = ButtonDefaults.buttonColors(
                    contentColor = colorForeground,
                    containerColor = colorBackground
                )
            ) {
                Text(formatter.format(date), fontWeight = FontWeight.Bold)
            }
        }
        Column(Modifier.weight(1f)) {
            IconButton(
                onClick = {
                    viewMode = 1
                    onModeChange(viewMode)
                },
                colors = IconButtonDefaults.iconButtonColors(
                    contentColor = if(viewMode == 1) colorForeground else colorBackground,
                    containerColor = if(viewMode == 1) colorBackground else colorForeground
                )
            ) {
                Icon(
                    painter = painterResource(de.domjos.cloudapp2.features.calendarfeature.R.drawable.outline_calendar_view_month_24),
                    contentDescription = "Month"
                )
            }
        }
        Column(Modifier.weight(1f)) {
            IconButton(
                onClick = {
                    viewMode = 2
                    onModeChange(viewMode)
                },
                colors = IconButtonDefaults.iconButtonColors(
                    contentColor = if(viewMode == 2) colorForeground else colorBackground,
                    containerColor = if(viewMode == 2) colorBackground else colorForeground
                ),
                enabled = format.contains("dd")
            ) {
                Icon(
                    painter = painterResource(de.domjos.cloudapp2.features.calendarfeature.R.drawable.outline_calendar_view_day_24),
                    contentDescription = "Month"
                )
            }
        }
    }
    HorizontalDivider(thickness = 1.dp, color = colorForeground)
}

@Composable
fun Day(row: Int, col: Int, currentDate: Date, cal: Calendar, colorBackground: Color, colorForeground: Color, onSelected: (Calendar) -> Unit, countDays: Map<String, Set<Int>>, onClick: (Date) -> Unit) {
    // get first day
    val locale = LocalLocale.current.platformLocale
    val firstDayCal = LocalDate.of(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1, 1)
    val firstDayOfWeek = WeekFields.of(locale).firstDayOfWeek.value
    val firstDay = firstDayCal.dayOfWeek.value - (firstDayOfWeek % 7)

    val previous = cal.clone() as Calendar
    previous.add(Calendar.MONTH, -1)
    val lastDayOfLastMonth = previous.getActualMaximum(Calendar.DAY_OF_MONTH)
    val lastDayOfMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    val today = Calendar.getInstance()

    var style = FontStyle.Normal
    var color = MaterialTheme.colorScheme.primary
    var day = (row * 7) + (col - firstDay + 1)
    var bgColor = Color.Transparent
    var weight = FontWeight.Normal
    var decoration = TextDecoration.None
    var borderWidth = 0.dp
    var borderColor = Color.Transparent
    var colors = listOf<String>()

    if(day <= 0) {
        day += lastDayOfLastMonth
        style = FontStyle.Italic
        color = MaterialTheme.colorScheme.secondary
    }else if(lastDayOfMonth < day) {
        day -= lastDayOfMonth
        style = FontStyle.Italic
        color = MaterialTheme.colorScheme.secondary
    } else {
        val temp = cal.clone() as Calendar
        temp.set(Calendar.DAY_OF_MONTH, day)
        if(countDays.any { it.value.contains(day) }) {
            colors = countDays.filter { it.value.contains(day) }.keys.toList()
            weight = FontWeight.Bold
            decoration = TextDecoration.Underline
        }

        if(
            cal.get(Calendar.YEAR)==today.get(Calendar.YEAR) &&
            cal.get(Calendar.MONTH)==today.get(Calendar.MONTH) &&
            day==today.get(Calendar.DAY_OF_MONTH)) {

            bgColor = colorBackground
            color = colorForeground
        }
        val currentCal = currentDate.toCalendar()
        if(
            day==currentCal.get(Calendar.DAY_OF_MONTH)
        ) {
            borderWidth = 1.dp
            borderColor = colorBackground
        } else {
            borderWidth = 0.dp
            borderColor = Color.Transparent
        }
    }

    Column(
        Modifier
            .padding(1.dp)
            .background(bgColor)
            .width(55.dp)
            .border(borderWidth, borderColor)
            .combinedClickable(
                onClick = {
                    if (style != FontStyle.Italic) {
                        val tmp = cal.clone() as Calendar
                        tmp.set(Calendar.DAY_OF_MONTH, day)
                        onSelected(tmp)
                    }
                },
                onLongClick = {
                    val tmp = cal.clone() as Calendar
                    tmp.set(Calendar.DAY_OF_MONTH, day)
                    onClick(tmp.time)
                }
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center) {
        Row {
            Text(
                "$day",
                fontStyle = style,
                fontWeight = weight,
                color = color,
                textDecoration = decoration,
                modifier = Modifier
                    .padding(5.dp)
                    .semantics { contentDescription = cal.time.toString() }
            )
        }
        Row(modifier = Modifier.padding(5.dp).basicMarquee()) {
            colors.forEach { color ->
                Column(
                    modifier = Modifier
                        .height(5.dp)
                        .width(5.dp)
                        .padding(start = 1.dp)
                        .background(
                            color = color.toColor(),
                            shape = RoundedCornerShape(3.dp)
                        )
                ) { }
            }
        }
    }
}

private val json = Json { ignoreUnknownKeys = true }

@Composable
fun eventItem(
    event: CalendarEvent,
    onEdit: (CalendarEvent?) -> Unit,
    onDelete: (CalendarEvent) -> Unit,
    onCopy: (CalendarEvent) -> CalendarEvent,
    hasNotificationPermission: Boolean,
    colorBackground: Color,
    colorForeground: Color
): CAListItem {

    val showAttachments = remember { mutableStateOf(false) }

    if(showAttachments.value) {
        AttachmentDialog(
            calendarEvent = event,
            onShowDialog = { showAttachments.value = it },
            colorForeground = colorForeground,
            colorBackground = colorBackground
        )
    }

    val resAttachment = stringResource(R.string.calendar_menu_attachments)
    val painterAttachment = painterResource(R.drawable.outline_attach_file_24)
    val resCopy = stringResource(R.string.sys_list_copy)
    val painterCopy = painterResource(R.drawable.outline_content_copy_24)
    val resEdit = stringResource(R.string.calendar_menu_edit)
    val resDelete = stringResource(R.string.calendar_menu_delete)

    val icons = try {
        val alarms = json.decodeFromString<List<Alarm>>(event.alarms)
        if(alarms.isNotEmpty()) {
            listOf(
                @Composable {
                    Icon(
                        imageVector = Icons.Default.Notifications,
                        contentDescription = stringResource(R.string.calendar_alarm),
                        tint = if(hasNotificationPermission) colorForeground else Color.Gray
                    )
                }
            )
        } else {
            listOf()
        }
    } catch (_: Exception) {listOf()}


    val context = LocalContext.current
    return remember(event) {
        val content = event.from.frontendTimespan(context, event.to)

        val tmp = CAListItem(
            id = event.id.toString(),
            title = event.title,
            description = content,
            icons = icons,
            composeIcon = {
                val path = event.attachmentPathLocal
                if (path != null) {
                    path.ReadFile(
                        colorForeground,
                        event.title,
                        painterResource(R.drawable.baseline_calendar_month_24)
                    )
                } else {
                    Icon(
                        painter = painterResource(R.drawable.baseline_calendar_month_24),
                        contentDescription = event.title,
                        tint = colorForeground
                    )
                }
            }
        )
        tmp.actions.add(
            CAActionItem(
                name = resAttachment,
                painter = painterAttachment,
                action = { _ ->
                    showAttachments.value = true
                    true
                }
            )
        )
        tmp.actions.add(
            CAActionItem(
                name = resEdit,
                icon = Icons.Default.Edit,
                action = { _ ->
                    onEdit(event)
                    true
                }
            )
        )
        tmp.actions.add(
            CAActionItem(
                name = resCopy,
                painter = painterCopy,
                action = { _ ->
                    onEdit(onCopy(event))
                    true
                }
            )
        )
        tmp.actions.add(
            CAActionItem(
                name = resDelete,
                icon = Icons.Default.Delete,
                action = { _ ->
                    onDelete(event)
                    true
                }
            )
        )
        tmp
    }
}

private fun updateTime(hour: Int, minute: Int, seconds: Int, cal: Calendar) : Calendar {
    cal.set(Calendar.HOUR_OF_DAY, hour)
    cal.set(Calendar.MINUTE, minute)
    cal.set(Calendar.SECOND, seconds)
    return cal
}

@Preview(showBackground = true)
@Composable
private fun CalendarPreview() {
    CloudAppTheme {
        Calendar(
            onChange = {_,_,_->""},
            onFormatChange = {_,_->},
            colorBackground = Color.Blue,
            colorForeground = Color.White,
            countDays = mapOf("#708090" to setOf(1, 8, 12), "#000000" to setOf(5, 8, 12)),
            onClick = {},
            currentDate = Date()
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun ScreenPreview() {
    val lst = mutableListOf(fakeEvent(1), fakeEvent(2), fakeEvent(3))
    CalendarScreen(
        calendarEvents = lst,
        filter = mapOf(),
        colorBackground = Color.Blue,
        colorForeground = Color.White,
        currentDate = Date(),
        countDays = mapOf(),
        groups = listOf(),
        hasAuths = true,
        toAuths = {},
        onChange = { _,_,_ -> ""},
        onGroupSelected = {},
        onDelete = {_,_->},
        onSave = {_,_->},
        onCopy = {it},
        onCreateFile = { _: CalendarEvent -> "" },
        id = 0,
        loading = false,
        hasNotificationPermission = false,
        toGroups = {},
        format = "yyyy-MM",
        exportToIcs = {}
    )
}

@Preview(showBackground = true, heightDp = 360, widthDp = 800)
@Composable
private fun LandscapeScreenPreview() {
    CloudAppTheme {
        val lst = mutableListOf(fakeEvent(1), fakeEvent(2), fakeEvent(3))
        LandScapeScreen(
            id = 0,
            calendarEvents = lst,
            filter = mapOf(),
            groups = listOf(),
            countDays = mapOf(),
            currentDate = Date(),
            toAuths = {},
            hasAuths = true,
            onChange = {_,_,_->""},
            onEdit = {},
            onDelete = {},
            onCopy = {it},
            colorForeground = Color.White,
            colorBackground = Color.Blue,
            loading = false,
            hasNotificationPermission = false,
            onGroupSelected = {},
            toGroups = {},
            format = "yyyy-MM",
            toExport = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun PortraitScreenPreview() {
    CloudAppTheme {
        val lst = mutableListOf(fakeEvent(1), fakeEvent(2), fakeEvent(3))
        PortraitScreen(
            id = 0,
            calendarEvents = lst,
            filter = mapOf(),
            groups = listOf(),
            countDays = mapOf(),
            currentDate = Date(),
            toAuths = {},
            hasAuths = true,
            onChange = {_,_,_->""},
            onEdit = {},
            onDelete = {},
            onCopy = {it},
            colorForeground = Color.White,
            colorBackground = Color.Blue,
            loading = false,
            hasNotificationPermission = false,
            onGroupSelected = {},
            toGroups = {},
            format = "yyyy-MM",
            toExport = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun DateHeaderPreview() {
    CloudAppTheme {
        DateHeader(Date(), "MM.yyyy", 1, {_->}, {_,_,_->""}, {}, {}, Color.White, Color.Blue)
    }
}

fun fakeEvent(id: Long, hours: Int = 25):CalendarEvent {
    val start = Calendar.getInstance()
    val end = start.clone() as Calendar
    end.add(Calendar.HOUR, hours)

    return CalendarEvent(
        id = id,
        uid = "$id",
        from = start.time,
        to = end.time,
        title = "Test $id",
        description = "New York! $id",
        location = "This is a Test! $id",
        confirmation = "Test $id",
        categories = "tag 1, tags 2",
        recurrence = "",
        attachmentPathServer = "",
        attachmentPathLocal = "",
        path = "$id",
        deleted = 0,
        lastUpdatedEventServer = id,
        lastUpdatedEventPhone = id,
        lastUpdatedEventApp = id,
        eventId = "$id",
        authId = 0L,
        groupId = 0L
    )
}