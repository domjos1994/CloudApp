/*
 * Copyright (c) 2025 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSliderState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.domjos.cloudapp2.core.ui.R
import de.domjos.cloudapp2.background.CalDavCalendarService
import de.domjos.cloudapp2.background.CalDavToDoService
import de.domjos.cloudapp2.background.CarDavService
import de.domjos.cloudapp2.background.RESTNoteService
import java.text.SimpleDateFormat
import java.util.Locale
import kotlin.math.roundToInt
import androidx.compose.ui.platform.LocalLocale

@Composable
fun ServiceScreen(
    colorBackground: Color,
    colorForeground: Color,
    viewModel: ServiceScreenViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    var time by remember { mutableFloatStateOf(viewModel.getServerSyncTime(context)) }

    LaunchedEffect(Unit) {
        // bind services
        viewModel.bindServices(context)
    }

    DisposableEffect(Unit) {
        // unbind services
        onDispose {
            viewModel.unbindServices(context)
        }
    }

    Column(Modifier
        .fillMaxSize()
        .padding(5.dp)
        .verticalScroll(rememberScrollState())) {

        Row(Modifier.background(colorBackground).fillMaxWidth()) {
            Column(Modifier.padding(5.dp)) {
                Row {
                    Text(
                        text = stringResource(R.string.settings_regularity_header),
                        color = colorForeground,
                        fontWeight = FontWeight.Bold
                    )
                }
                Row(Modifier.padding(1.dp).height(50.dp)) {
                    Column(Modifier.padding(start = 3.dp).weight(7f).height(50.dp)) {
                        Slider(
                            state =
                                rememberSliderState(
                                    value = time,
                                    steps = 46,
                                    trackRange = 5f..240f
                                ),
                            onValueChange = {
                                time = it
                                viewModel.setServerSyncTime(time, context)
                            },
                            modifier = Modifier,
                            enabled = true,
                            onValueChangeFinished = null,
                            colors = SliderDefaults.colors(),
                            interactionSource = remember { MutableInteractionSource() }
                        )
                    }
                    Column(
                        modifier = Modifier.weight(2f).height(50.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        val rounded = time.roundToInt()
                        Text("$rounded min", color = colorForeground)
                    }
                }
                Row(Modifier.padding(1.dp)) {
                    Button(
                        onClick = {
                            viewModel.resetDb(context)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = colorForeground),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = stringResource(R.string.services_reset_db),
                            color = colorBackground,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )
                    }
                }
            }
        }
        HorizontalDivider(thickness = 5.dp, color = colorForeground)

        ServiceItem(
            icon = Icons.Default.DateRange,
            title = stringResource(R.string.services_caldav_calendars_title),
            model = viewModel.calDavCalendarService,
            colorForeground = colorForeground,
            colorBackground = colorBackground,
            isAutomatically = viewModel.isAutomatically(CalDavCalendarService::class, context),
            onStart = { viewModel.startTask(CalDavCalendarService::class) },
            onStop = { viewModel.stopTask(CalDavCalendarService::class) },
            onAutomaticallyChange = {viewModel.setAutomatically(CalDavCalendarService::class, it, context) }
        )
        ServiceItem(
            icon = Icons.Default.Check,
            title = stringResource(R.string.services_caldav_todos_title),
            model = viewModel.calDavToDoService,
            colorForeground = colorForeground,
            colorBackground = colorBackground,
            isAutomatically = viewModel.isAutomatically(CalDavToDoService::class, context),
            onStart = { viewModel.startTask(CalDavToDoService::class) },
            onStop = { viewModel.stopTask(CalDavToDoService::class) },
            onAutomaticallyChange = { viewModel.setAutomatically(CalDavToDoService::class, it, context) }
        )
        ServiceItem(
            icon = Icons.Default.Person,
            title = stringResource(R.string.services_cardav_title),
            model = viewModel.carDavService,
            colorForeground = colorForeground,
            colorBackground = colorBackground,
            isAutomatically = viewModel.isAutomatically(CarDavService::class, context),
            onStart = { viewModel.startTask(CarDavService::class) },
            onStop = { viewModel.stopTask(CarDavService::class) },
            onAutomaticallyChange = { viewModel.setAutomatically(CarDavService::class, it, context) }
        )
        ServiceItem(
            icon = Icons.Default.Person,
            title = stringResource(R.string.services_rest_notes_title),
            model = viewModel.restNoteService,
            colorForeground = colorForeground,
            colorBackground = colorBackground,
            isAutomatically = viewModel.isAutomatically(RESTNoteService::class, context),
            onStart = { viewModel.startTask(RESTNoteService::class) },
            onStop = { viewModel.stopTask(RESTNoteService::class) },
            onAutomaticallyChange = { viewModel.setAutomatically(RESTNoteService::class, it, context) }
        )
    }
}

@Composable
private fun ServiceItem(
    icon: ImageVector,
    title: String,
    model: ServiceScreenModel,
    colorForeground: Color,
    colorBackground: Color,
    isAutomatically: Boolean,
    onStart: () -> Unit,
    onStop: () -> Unit,
    onAutomaticallyChange: (Boolean) -> Unit) {

    val busy by model.isBusy.collectAsStateWithLifecycle()
    val progress by model.progress.collectAsStateWithLifecycle()
    val message by model.message.collectAsStateWithLifecycle()
    val start by model.start.collectAsStateWithLifecycle()
    val end by model.end.collectAsStateWithLifecycle()
    var automatically by remember { mutableStateOf(isAutomatically) }

    Row(Modifier.background(colorBackground).fillMaxWidth()) {
        Column(Modifier.padding(5.dp)) {
            Row {
                Text(title, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = colorForeground)
            }

            Row {
                Column(
                    modifier = Modifier.weight(1.0f).padding(top = 5.dp, end = 5.dp)) {
                    Icon(
                        icon, title,
                        tint = colorForeground
                    )
                }
                Column(
                    modifier = Modifier.weight(1.0f).padding(top = 5.dp, end = 5.dp)) {
                    if(busy) {
                        Icon(
                            painter = painterResource(de.domjos.cloudapp2.R.drawable.baseline_stop_24),
                            contentDescription = "Stop Calendar",
                            tint = colorForeground,
                            modifier = Modifier.clickable { onStop() }
                        )
                    } else {
                        Icon(
                            Icons.Default.PlayArrow,
                            contentDescription = "Start Calendar",
                            tint = colorForeground,
                            modifier = Modifier.clickable { onStart() }
                        )
                    }
                }
                Column(Modifier.weight(9.0f).padding(top = 10.dp, end = 5.dp)) {
                    LinearProgressIndicator(
                        progress = {progress/100.0f},
                        color = colorForeground,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Column {
                    if(automatically) {
                        Icon(
                            painter = painterResource(R.drawable.baseline_sync_24),
                            contentDescription = "Automatically",
                            tint = colorForeground,
                            modifier = Modifier.clickable {
                                automatically = false
                                onAutomaticallyChange(false)
                            }
                        )
                    } else {
                        Icon(
                            painter = painterResource(de.domjos.cloudapp2.R.drawable.baseline_sync_disabled_24),
                            contentDescription = "Not Automatically",
                            tint = colorForeground,
                            modifier = Modifier.clickable {
                                automatically = false
                                onAutomaticallyChange(false)
                            }
                        )
                    }
                }
            }

            Row {
                val format: String = stringResource(R.string.sys_format)
                val locale: Locale = LocalLocale.current.platformLocale
                val sdf = SimpleDateFormat(format, locale)

                if(start != null) {
                    Column(Modifier
                        .weight(1.0f)
                        .padding(1.dp)) {
                        Text(
                            text = sdf.format(start!!),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = colorForeground,
                            modifier = Modifier.basicMarquee())
                    }
                }
                if(end != null && !busy) {
                    Column(Modifier
                        .weight(1.0f)
                        .padding(1.dp)) {
                        Text(
                            text = sdf.format(end!!),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = colorForeground,
                            modifier = Modifier.basicMarquee()

                        )
                    }
                }
            }
            if(message.isNotEmpty()) {
                Row(Modifier.padding(1.dp)) {
                    Text(
                        text = message,
                        fontSize = 12.sp,
                        color = colorForeground,
                        modifier = Modifier.basicMarquee()
                    )
                }
            }
        }
    }
    HorizontalDivider(thickness = 1.dp, color = colorForeground)
}