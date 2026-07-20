/*
 * Copyright (c) 2025 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.features.calendar.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.constraintlayout.compose.ConstraintLayout
import androidx.constraintlayout.compose.Dimension
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.domjos.cloudapp2.core.db.model.calendar.CalendarEvent
import de.domjos.cloudapp2.core.ui.R
import de.domjos.cloudapp2.core.ui.components.CADropDown
import de.domjos.cloudapp2.core.ui.extensions.AnimateScrollToDp
import de.domjos.cloudapp2.core.ui.extensions.printTime
import de.domjos.cloudapp2.core.ui.ui.theme.CloudAppTheme
import java.util.Calendar
import java.util.Date
import kotlin.collections.mutableListOf

@Composable
fun DayScreen(
    dt: Date = Date(),
    colorForeground: Color,
    colorBackground: Color,
    viewModel: DayScreenViewModel = hiltViewModel()
) {
    val groupMap by viewModel.groupMap.collectAsStateWithLifecycle()
    val locationMap by viewModel.locationMap.collectAsStateWithLifecycle()
    val categoryMap by viewModel.categoryMap.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.load(dt)
    }

    DayScreen(
        colorForeground = colorForeground,
        colorBackground = colorBackground,
        groupMap = groupMap,
        locationMap = locationMap,
        categoryMap = categoryMap
    )
}

@Composable
fun DayScreen(
    colorForeground: Color,
    colorBackground: Color,
    groupMap: Map<String, List<CalendarEvent>>,
    locationMap: Map<String, List<CalendarEvent>>,
    categoryMap: Map<String, List<CalendarEvent>>,
) {
    val calendars = stringResource(R.string.calendar_day_calendars)
    val locations = stringResource(R.string.calendar_day_locations)
    val categories = stringResource(R.string.calendar_day_categories)

    var selected by remember { mutableStateOf(calendars) }

    val selectedMap: (String) -> Map<String, List<CalendarEvent>> = {
        when(it) {
            calendars -> groupMap
            locations -> locationMap
            categories -> categoryMap
            else -> groupMap
        }
    }

    ConstraintLayout(
        modifier = Modifier
            .background(colorBackground)
            .padding(5.dp)
            .fillMaxSize()
    ) {

        val (header, content) = createRefs()

       Column(
           modifier = Modifier.constrainAs(header) {
               top.linkTo(parent.top)
               start.linkTo(parent.start)
               end.linkTo(parent.end)
           }
       ) {
           CADropDown(
               items = listOf(calendars, locations, categories),
               initial = selected,
               onSelected = {item -> selected = item},
               label = stringResource(R.string.calendar_day_overview),
               colorBackground = colorBackground,
               colorForeground = colorForeground
           )
       }

        ConstraintLayout(
            modifier = Modifier.constrainAs(content) {
                top.linkTo(header.bottom)
                start.linkTo(parent.start)
                end.linkTo(parent.end)
                bottom.linkTo(parent.bottom)
                height = Dimension.fillToConstraints
            }
        ) {
            val hourCal = Calendar.getInstance()
            val hour = hourCal.get(Calendar.HOUR_OF_DAY)

            val (colHeaders, colContent) = createRefs()
            val hScrollState = rememberScrollState()
            val vScrollState = rememberScrollState()
            vScrollState.AnimateScrollToDp(hour * 60)

            Column(
                modifier = Modifier.constrainAs(colHeaders) {
                    top.linkTo(parent.top)
                    start.linkTo(parent.start)
                    end.linkTo(parent.end)
                    height = Dimension.wrapContent
                }
            ) {
                Row(Modifier.horizontalScroll(hScrollState)) {
                    Column(
                        modifier = Modifier.width(100.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            stringResource(R.string.calendar_day_time),
                            color = colorForeground,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    selectedMap(selected).keys.forEach { key ->
                        Column(
                            modifier = Modifier.width(100.dp).basicMarquee(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                key,
                                color = colorForeground,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                HorizontalDivider(
                    thickness = 3.dp,
                    color = colorForeground
                )
            }

            Row(
                modifier = Modifier.constrainAs(colContent) {
                    top.linkTo(colHeaders.bottom)
                    start.linkTo(parent.start)
                    end.linkTo(parent.end)
                    bottom.linkTo(parent.bottom)
                    height = Dimension.fillToConstraints
                    width = Dimension.fillToConstraints
                }.horizontalScroll(hScrollState)
            ) {
                Column(
                    modifier = Modifier.width(100.dp).verticalScroll(vScrollState),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    (1..24).forEach { hour ->
                        Row(
                            modifier = Modifier.height(60.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                           Text("$hour", color = colorForeground)
                        }
                        HorizontalDivider(
                            thickness = 1.dp,
                            color = colorForeground
                        )
                    }
                }

                var containedElements by remember { mutableStateOf<List<CalendarEvent>>(listOf()) }
                var showBottomSheet by remember { mutableStateOf(false) }

                if(showBottomSheet) {
                    EventsBottomSheet(
                        onDismiss = { showBottomSheet = false },
                        events = containedElements,
                        colorForeground = colorForeground,
                        colorBackground = colorBackground
                    )
                }

                selectedMap(selected).values.forEach { events ->
                    Column(
                        modifier = Modifier.width(100.dp).verticalScroll(vScrollState),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {

                        val filteredItems: (Int) -> MutableList<CalendarEvent> = { hour ->
                            val filtered = mutableListOf<CalendarEvent>()
                            var minHour = 24
                            var maxHour = 0
                            events.forEach {
                                val start = Calendar.getInstance()
                                start.time = it.from
                                val end = Calendar.getInstance()
                                end.time = it.to

                                if(minHour > start.get(Calendar.HOUR_OF_DAY)) {
                                    minHour = start.get(Calendar.HOUR_OF_DAY)
                                    if(filtered.count { current -> it.id == current.id } == 0) {
                                        filtered.add(it)
                                    }
                                }
                                if(maxHour < end.get(Calendar.HOUR_OF_DAY)) {
                                    maxHour = end.get(Calendar.HOUR_OF_DAY)
                                    if(filtered.count { current -> it.id == current.id } == 0) {
                                        filtered.add(it)
                                    }
                                }
                            }
                            filtered
                        }

                        var minHour = 24
                        var minMinute = 59
                        var maxHour = 0
                        var maxMinute = 59
                        events.forEach {
                            val start = Calendar.getInstance()
                            start.time = it.from
                            val end = Calendar.getInstance()
                            end.time = it.to

                            if(minHour > start.get(Calendar.HOUR_OF_DAY)) {
                                minHour = start.get(Calendar.HOUR_OF_DAY)
                                minMinute = start.get(Calendar.MINUTE)
                            }
                            if(maxHour < end.get(Calendar.HOUR_OF_DAY)) {
                                maxHour = end.get(Calendar.HOUR_OF_DAY)
                                maxMinute = end.get(Calendar.MINUTE)
                            }
                        }

                        (1..24).forEach { hour ->
                            Row(
                                modifier = Modifier.height(60.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if((hour > minHour && hour < maxHour) || (minMinute == 0 && maxMinute == 0 && (hour == minHour + 1 || hour == maxHour))) {
                                    Column(modifier = Modifier.fillMaxSize().background(colorForeground).clickable {
                                        containedElements = filteredItems(hour)
                                        showBottomSheet = true
                                    }) {  }
                                } else if(hour == minHour + 1 && minMinute != 0) {
                                    val before = 60 - minMinute
                                    Column(modifier = Modifier.fillMaxSize().clickable {
                                        containedElements = filteredItems(hour)
                                        showBottomSheet = true
                                    }) {
                                        Text(text = "", modifier = Modifier.height(minMinute.dp).fillMaxWidth().background(colorBackground))
                                        Text(text = "", modifier = Modifier.height(before.dp).fillMaxWidth().background(colorForeground))
                                    }
                                } else if(hour == maxHour + 1 && maxMinute != 0) {
                                    val after = 60 - maxMinute
                                    Column(modifier = Modifier.fillMaxSize().clickable {
                                        containedElements = filteredItems(hour)
                                        showBottomSheet = true
                                    }) {
                                        Text(text = "", modifier = Modifier.height(maxMinute.dp).fillMaxWidth().background(colorForeground))
                                        Text(text = "", modifier = Modifier.height(after.dp).fillMaxWidth().background(colorBackground))
                                    }
                                } else {
                                    Column(modifier = Modifier.fillMaxSize().background(colorBackground)) {  }
                                }
                            }
                            HorizontalDivider(
                                thickness = 1.dp,
                                color = colorForeground
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EventsBottomSheet(onDismiss: () -> Unit, colorBackground: Color, colorForeground: Color, events: List<CalendarEvent>) {
    ModalBottomSheet(
        onDismissRequest = onDismiss) {

        Column(Modifier.background(colorBackground).padding(5.dp).border(1.dp, colorForeground)) {
            events.forEach { event ->
                Row(Modifier.fillMaxWidth()) {
                    Column(Modifier.weight(8f)) {
                        Text(event.title, fontWeight = FontWeight.Bold, color = colorForeground)
                    }
                    Column(Modifier.weight(2f)) {
                        val start = Calendar.getInstance()
                        start.time = event.from
                        Text(start.printTime(), fontWeight = FontWeight.Normal, color = colorForeground)
                    }
                    Column(Modifier.weight(2f)) {
                        val start = Calendar.getInstance()
                        start.time = event.to

                        Text(start.printTime(), fontWeight = FontWeight.Normal, color = colorForeground)
                    }
                }
            }
        }
    }
}



@Preview(showBackground = true)
@Composable
private fun DayScreenPreview() {
    val event1 = createEvent(1)
    val event2 = createEvent(2)
    val event3 = createEvent(3)

    val groupMap = mapOf(
        "Group 1" to listOf(event1),
        "Group 2" to listOf(event2),
        "Group 3" to listOf(event3)
    )
    val categoryMap = mapOf(
        "Category 1" to listOf(event1),
        "Category 2" to listOf(event2),
        "Category 3" to listOf(event3)
    )
    val locationMap = mapOf(
        "Location 1" to listOf(event1),
        "Location 2" to listOf(event2),
        "Location 3" to listOf(event3)
    )

    CloudAppTheme {
        DayScreen(
            colorForeground = Color.White,
            colorBackground = Color.Blue,
            groupMap = groupMap,
            locationMap = locationMap,
            categoryMap = categoryMap
        )
    }
}

private fun createEvent(i: Int): CalendarEvent {
    val start = Calendar.getInstance()
    start.set(Calendar.HOUR_OF_DAY, i)
    start.set(Calendar.MINUTE, 10 * i)

    val end = start.clone() as Calendar
    end.add(Calendar.HOUR_OF_DAY, 1)
    end.set(Calendar.MINUTE, i)

    return CalendarEvent(
        title = "Event $i",
        location = "Location $i",
        from = start.time,
        to = end.time,
        categories = "Category $i"
    )
}