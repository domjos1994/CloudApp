/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.features.calendar.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import de.domjos.cloudapp2.core.db.model.calendar.CalendarEvent
import de.domjos.cloudapp2.core.ui.R
import de.domjos.cloudapp2.core.ui.components.CAImagePicker
import java.io.File

@Composable
fun CAAttachmentItem(event: CalendarEvent?, onChange: (ByteArray?, String?) -> Unit, colorForeground: Color, readOnly: Boolean = false) {
    var attachmentData by remember { mutableStateOf(
        try {
            if(event?.data != null) {
                event.data
            } else {
                if (event?.attachmentPathLocal != null) {
                    if (event.attachmentPathLocal?.isNotEmpty() == true) {
                        File(event.attachmentPathLocal!!).readBytes()
                    } else {
                        null
                    }
                } else {
                    null
                }
            }
        } catch(_: Exception) {null}
    ) }
    var attachmentPath by remember { mutableStateOf(event?.attachmentPathLocal) }

    LaunchedEffect(true) {
        onChange(attachmentData, attachmentPath)
    }

    CAImagePicker(
        initial = attachmentData,
        label = stringResource(R.string.calendars),
        drawableId = R.drawable.baseline_calendar_month_24,
        colorForeground = colorForeground,
        readonly = readOnly
    ) { img,path,_ ->
        if(img != null) {
            attachmentData = img
        }
        attachmentPath = path
        onChange(attachmentData, attachmentPath)
    }
}