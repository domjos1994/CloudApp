/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.ui.dialogs

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonColors
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewScreenSizes
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import de.domjos.cloudapp2.core.ui.helper.txtDefaults
import de.domjos.cloudapp2.core.ui.helper.verticalColumnScrollbar
import de.domjos.cloudapp2.core.ui.ui.theme.CloudAppTheme

@Composable
fun CADialogWrapper(
    title: String,
    onShowDialog: (Boolean) -> Unit,
    onSave: () -> Unit = {},
    onCancel: () -> Unit = {onShowDialog(false)},
    colorBackground: Color,
    colorForeground: Color,
    enabled: Boolean = true,
    canCancel: Boolean = true,
    canSave: Boolean = true,
    scrollable: Boolean = true,
    buttons: @Composable (IconButtonColors) -> Unit = {},
    message: (@Composable () -> Unit)? = null,
    content: @Composable (TextFieldColors) -> Unit
) {

    Dialog(
        onDismissRequest = { onShowDialog(false) },
        DialogProperties(
            dismissOnBackPress = false,
            dismissOnClickOutside = false,
        )
    ) {
        DialogContent(
            title = title,
            onSave = onSave,
            onCancel = onCancel,
            colorBackground = colorBackground,
            colorForeground = colorForeground,
            enabled = enabled,
            canCancel = canCancel,
            canSave = canSave,
            scrollable = scrollable,
            buttons = buttons,
            content = content,
            message = message
        )
    }
}

@Composable
private fun DialogContent(
    title: String,
    onSave: () -> Unit = {},
    onCancel: () -> Unit = {},
    colorBackground: Color,
    colorForeground: Color,
    enabled: Boolean = true,
    canCancel: Boolean = true,
    canSave: Boolean = true,
    scrollable: Boolean = true,
    buttons: @Composable (IconButtonColors) -> Unit = {},
    content: @Composable (TextFieldColors) -> Unit,
    message: (@Composable () -> Unit)? = null
) {

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .wrapContentHeight()
            .border(1.dp, colorForeground, RoundedCornerShape(5.dp)),
        contentColor = colorBackground) {
        Column(modifier =
            Modifier
                .background(colorBackground)) {
            if(title.isNotEmpty()) {
                Row(Modifier.padding(5.dp)) {
                    Text(
                        title,
                        color = colorForeground,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                }
                HorizontalDivider(thickness = 1.dp, color = colorForeground)
            }
            Row {
                val modifier = if(scrollable) {
                    val scrolling = rememberScrollState()
                    Modifier
                        .heightIn(50.dp, 500.dp)
                        .padding(end = 2.dp)
                        .verticalColumnScrollbar(
                            scrolling,
                            4.dp,
                            scrollBarColor = colorForeground
                        )
                        .verticalScroll(scrolling)
                } else {
                    Modifier
                        .height(500.dp)
                        .padding(end = 2.dp)
                }

                Column(modifier = modifier) {
                    Column(
                        Modifier
                            .padding(start = 5.dp, top = 5.dp, bottom = 5.dp, end = 12.dp)
                    ) {
                        val scheme =
                            txtDefaults(
                                colorForeground
                            )
                        content(scheme)
                    }
                }
            }
            HorizontalDivider(thickness = 1.dp, color = colorForeground)
            Row(modifier = Modifier.height(40.dp)) {
                val buttonScheme = IconButtonDefaults.iconButtonColors(
                    contentColor = colorForeground
                )
                buttons(buttonScheme)
                Column(
                    Modifier.weight(18f).height(40.dp),
                    verticalArrangement = Arrangement.Center
                ) {
                    if(message != null) {
                        message()
                    }
                }
                if(canCancel) {
                    IconButton(
                        onClick = onCancel,
                        colors = buttonScheme
                    ) {
                        Icon(
                            Icons.Default.Clear,
                            contentDescription = "$title - cancel"
                        )
                    }
                }
                if(canSave) {
                    IconButton(
                        onClick = onSave,
                        enabled = enabled,
                        colors = buttonScheme
                    ) {
                        Icon(
                            Icons.Default.CheckCircle,
                            contentDescription = "$title - cancel"
                        )
                    }
                }
            }
        }
    }
}

@PreviewScreenSizes
@PreviewFontScale
@Composable
private fun DialogWrapperPreview() {
    CloudAppTheme {
        DialogContent(
            title = "Test-Dialog",
            onSave = {},
            onCancel = {},
            colorBackground = Color.Blue,
            colorForeground = Color.White,
            canSave = true,
            canCancel = true,
            message = null,
            content = {
                Row(Modifier.padding(bottom = 5.dp)) {
                    OutlinedTextField("", {}, modifier = Modifier.fillMaxWidth())
                }
                Row(Modifier.padding(bottom = 5.dp)) {
                    OutlinedTextField("", {}, modifier = Modifier.fillMaxWidth())
                }
                Row(Modifier.padding(bottom = 5.dp)) {
                    OutlinedTextField("", {}, modifier = Modifier.fillMaxWidth())
                }
                Row(Modifier.padding(bottom = 5.dp)) {
                    OutlinedTextField("", {}, modifier = Modifier.fillMaxWidth())
                }
                Row(Modifier.padding(bottom = 5.dp)) {
                    OutlinedTextField("", {}, modifier = Modifier.fillMaxWidth())
                }
                Row(Modifier.padding(bottom = 5.dp)) {
                    OutlinedTextField("", {}, modifier = Modifier.fillMaxWidth())
                }
            }
        )
    }
}