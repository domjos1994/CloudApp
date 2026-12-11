/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.sync.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Create
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ProgressIndicatorDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.domjos.cloudapp2.core.ui.effects.caTurnAround
import de.domjos.cloudapp2.core.ui.extensions.frontend
import de.domjos.cloudapp2.sync.R
import de.domjos.cloudapp2.sync.model.WorkerService
import java.util.Date
import de.domjos.cloudapp2.core.ui.extensions.frontendTimespan

@Composable
fun WorkerScreen(
    workerScreenViewModel: WorkerScreenViewModel = hiltViewModel(),
    colorForeground: Color,
    colorBackground: Color
) {
    val contactWorker by workerScreenViewModel.contactWorker.collectAsStateWithLifecycle()
    val calendarWorker by workerScreenViewModel.calendarWorker.collectAsStateWithLifecycle()
    val calDavCalendarWorker by workerScreenViewModel.caldavCalendarWorker.collectAsStateWithLifecycle()
    val calDavToDoWorker by workerScreenViewModel.caldavToDoWorker.collectAsStateWithLifecycle()
    val carDavWorker by workerScreenViewModel.carDavWorker.collectAsStateWithLifecycle()
    val noteWorker by workerScreenViewModel.noteWorker.collectAsStateWithLifecycle()
    val notificationWorker by workerScreenViewModel.notificationsWorker.collectAsStateWithLifecycle()
    val chatWorker by workerScreenViewModel.chatWorker.collectAsStateWithLifecycle()
    val alarmWorker by workerScreenViewModel.alarmWorker.collectAsStateWithLifecycle()
    val localSync by workerScreenViewModel.localSync.collectAsStateWithLifecycle()
    val owner = LocalLifecycleOwner.current
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        workerScreenViewModel.init(owner, context)
    }

    WorkerScreen(
        contactWorker = contactWorker,
        calendarWorker = calendarWorker,
        calDavCalendarWorker = calDavCalendarWorker,
        calDavToDoWorker = calDavToDoWorker,
        carDavWorker = carDavWorker,
        noteWorker = noteWorker,
        notificationWorker = notificationWorker,
        chatWorker = chatWorker,
        alarmWorker = alarmWorker,
        localSync = localSync,
        onCancel = {workerScreenViewModel.cancel(it)},
        onRestart = {
            workerScreenViewModel.restart(
                name = it.name,
                owner = owner
            )
        },
        colorForeground = colorForeground,
        colorBackground = colorBackground
    )
}

@Composable
fun WorkerScreen(
    contactWorker: WorkerService?,
    calendarWorker: WorkerService?,
    calDavCalendarWorker: WorkerService?,
    calDavToDoWorker: WorkerService?,
    carDavWorker: WorkerService?,
    noteWorker: WorkerService?,
    notificationWorker: WorkerService?,
    chatWorker: WorkerService?,
    alarmWorker: WorkerService?,
    localSync: Int,
    onCancel: (WorkerService) -> Unit,
    onRestart: (WorkerService) -> Unit,
    colorForeground: Color,
    colorBackground: Color
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colorBackground)
            .padding(2.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Row {
            Text(
                text = stringResource(R.string.cloud_sync),
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                color = colorForeground,
                modifier = Modifier.padding(top = 5.dp)
            )
        }
        HorizontalDivider(color = colorForeground, thickness = 2.dp)
        if(calDavCalendarWorker != null) {
            Row(
                modifier = Modifier
                    .padding(2.dp)
                    .height(70.dp)
            ) {
                WorkerItem(
                    workerService = calDavCalendarWorker,
                    onCancel = { onCancel(calDavCalendarWorker) },
                    onRestart = { onRestart(calDavCalendarWorker) },
                    colorForeground = colorForeground,
                    icon = Icons.Default.DateRange
                )
            }
            HorizontalDivider(color = colorForeground)
        }
        if(calDavToDoWorker != null) {
            Row(
                modifier = Modifier
                    .padding(2.dp)
                    .height(70.dp)
            ) {
                WorkerItem(
                    workerService = calDavToDoWorker,
                    onCancel = { onCancel(calDavToDoWorker) },
                    onRestart = { onRestart(calDavToDoWorker) },
                    colorForeground = colorForeground,
                    icon = Icons.Default.Check
                )
            }
            HorizontalDivider(color = colorForeground)
        }
        if(carDavWorker != null) {
            Row(
                modifier = Modifier
                    .padding(2.dp)
                    .height(70.dp)
            ) {
                WorkerItem(
                    workerService = carDavWorker,
                    onCancel = { onCancel(carDavWorker) },
                    onRestart = { onRestart(carDavWorker) },
                    colorForeground = colorForeground,
                    icon = Icons.Default.Person
                )
            }
            HorizontalDivider(color = colorForeground)
        }
        if(noteWorker != null) {
            Row(
                modifier = Modifier
                    .padding(2.dp)
                    .height(70.dp)
            ) {
                WorkerItem(
                    workerService = noteWorker,
                    onCancel = { onCancel(noteWorker) },
                    onRestart = { onRestart(noteWorker) },
                    colorForeground = colorForeground,
                    icon = Icons.Default.Create
                )
            }
            HorizontalDivider(color = colorForeground)
        }
        if(notificationWorker != null) {
            Row(
                modifier = Modifier
                    .padding(2.dp)
                    .height(70.dp)
            ) {
                WorkerItem(
                    workerService = notificationWorker,
                    onCancel = { onCancel(notificationWorker) },
                    onRestart = { onRestart(notificationWorker) },
                    colorForeground = colorForeground,
                    icon = Icons.Default.Notifications
                )
            }
            HorizontalDivider(color = colorForeground)
        }
        if(chatWorker != null) {
            Row(
                modifier = Modifier
                    .padding(2.dp)
                    .height(70.dp)
            ) {
                WorkerItem(
                    workerService = chatWorker,
                    onCancel = { onCancel(chatWorker) },
                    onRestart = { onRestart(chatWorker) },
                    colorForeground = colorForeground,
                    icon = Icons.Default.Email
                )
            }
            HorizontalDivider(color = colorForeground)
        }
        if(alarmWorker != null) {
            Row(
                modifier = Modifier
                    .padding(2.dp)
                    .height(70.dp)
            ) {
                WorkerItem(
                    workerService = alarmWorker,
                    onCancel = { onCancel(alarmWorker) },
                    onRestart = { onRestart(alarmWorker) },
                    colorForeground = colorForeground,
                    icon = Icons.Default.Notifications
                )
            }
            HorizontalDivider(color = colorForeground)
        }


        if(localSync != 0) {
            Row {
                Text(
                    text = stringResource(R.string.local_sync),
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = colorForeground,
                    modifier = Modifier.padding(top = 5.dp)
                )
            }
            HorizontalDivider(color = colorForeground, thickness = 2.dp)
            if (contactWorker != null) {
                Row(
                    modifier = Modifier
                        .padding(2.dp)
                        .height(70.dp)
                ) {
                    WorkerItem(
                        workerService = contactWorker,
                        onCancel = { onCancel(contactWorker) },
                        onRestart = { onRestart(contactWorker) },
                        colorForeground = colorForeground,
                        icon = Icons.Default.Person
                    )
                }
                HorizontalDivider(color = colorForeground)
            }
            if (calendarWorker != null) {
                Row(
                    modifier = Modifier
                        .padding(2.dp)
                        .height(70.dp)
                ) {
                    WorkerItem(
                        workerService = calendarWorker,
                        onCancel = { onCancel(calendarWorker) },
                        onRestart = { onRestart(calendarWorker) },
                        colorForeground = colorForeground,
                        icon = Icons.Default.DateRange
                    )
                }
                HorizontalDivider(color = colorForeground)
            }
        }
    }
}

@Composable
fun RowScope.WorkerItem(workerService: WorkerService, onCancel: () -> Unit, onRestart: () -> Unit, colorForeground: Color, icon: ImageVector) {
    Column(
        modifier = Modifier.weight(1f).height(66.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        if(workerService.isFinished) {
            Icon(
                imageVector = icon,
                contentDescription = workerService.name,
                tint = colorForeground
            )
        } else {
            Icon(
                imageVector = Icons.Default.Refresh,
                contentDescription = workerService.name,
                modifier = Modifier.caTurnAround(),
                tint = colorForeground
            )
        }
    }
    Column(
        modifier = Modifier.weight(8f).height(66.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Row {
            Text(
                text = workerService.label,
                maxLines = 1,
                fontWeight = FontWeight.Bold,
                color = colorForeground,
                modifier = Modifier.basicMarquee()
            )
        }
        Row(
            modifier = Modifier.height(20.dp)
        ) {
            Column(
                modifier = Modifier.weight(4f).height(20.dp)
            ) {
                val context = LocalContext.current
                val duration = if(workerService.lastRun != -1L && workerService.lastRunEnd == -1L) {
                    Date(workerService.lastRun).frontend(context, false)
                } else if(workerService.lastRun != -1L) {
                    val start = Date(workerService.lastRun)
                    val end = Date(workerService.lastRunEnd)
                    start.frontendTimespan(context, end)
                } else {
                    ""
                }

                Text(
                    text = duration,
                    fontSize = 10.sp,
                    color = colorForeground,
                    maxLines = 1,
                    modifier = Modifier.basicMarquee()
                )
            }
            Column(
                Modifier.weight(6f).height(20.dp),
                verticalArrangement = Arrangement.Center
            ) {
                if(!workerService.isFinished) {
                    LinearProgressIndicator(
                        progress = { workerService.progress / 100.0f },
                        modifier = Modifier,
                        color = colorForeground,
                        trackColor = ProgressIndicatorDefaults.linearTrackColor,
                        strokeCap = ProgressIndicatorDefaults.LinearStrokeCap,
                    )
                }
            }
        }
        Row {
            Text(workerService.message, color = colorForeground, modifier = Modifier.basicMarquee())
        }
    }
    Column(
        modifier = Modifier.weight(1f).height(66.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if(workerService.isFinished) {
            IconButton(
                onClick = {
                    onRestart()
                }
            ) {
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = "Restart",
                    tint = colorForeground
                )
            }
        } else {
            IconButton(
                onClick = {
                    onCancel()
                }
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Stop",
                    tint = colorForeground
                )
            }
        }
    }
}