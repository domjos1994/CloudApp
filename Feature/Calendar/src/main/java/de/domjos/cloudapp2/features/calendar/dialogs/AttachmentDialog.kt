/*
 * Copyright (c) 2025 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.features.calendar.dialogs

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import de.domjos.cloudapp2.core.db.model.calendar.CalendarEvent
import de.domjos.cloudapp2.core.ui.R
import de.domjos.cloudapp2.core.ui.dialogs.CADialogWrapper
import de.domjos.cloudapp2.core.ui.extensions.selectFile

@Composable
fun AttachmentDialog(
    viewModel: AttachmentDialogViewModel = hiltViewModel(),
    calendarEvent: CalendarEvent,
    onShowDialog: (Boolean) -> Unit,
    colorForeground: Color,
    colorBackground: Color
) {

    val title = stringResource(R.string.calendar_menu_attachments)
    var path by remember { mutableStateOf(calendarEvent.attachmentPathLocal) }
    val context = LocalContext.current
    val launcher = context.selectFile {
        path = it
    }

    CADialogWrapper(
        title = title,
        onShowDialog = onShowDialog,
        onSave = {
            if(path != null) {
                viewModel.save(path!!, calendarEvent)
            }
            onShowDialog(false)
        },
        colorForeground = colorForeground,
        colorBackground = colorBackground
    ) {
        Column {
            Row(Modifier.fillMaxWidth()) {
                if(path != null) {
                    if(path!!.endsWith(".png") || path!!.endsWith(".jpg") || path!!.endsWith(".jpeg")) {
                        val img = BitmapFactory.decodeFile(path).asImageBitmap()
                        Image(
                            bitmap = img,
                            contentDescription = path!!
                        )
                    } else {
                        Text(path!!)
                    }
                }
            }
            Row(Modifier.fillMaxWidth()) {
                IconButton(
                    onClick = {
                        launcher.launch(arrayOf("*/*"))
                    }
                ) {
                    Icon(
                        painterResource(R.drawable.outline_attach_file_24),
                        title,
                        tint = colorForeground
                    )
                }
            }
        }
    }
}