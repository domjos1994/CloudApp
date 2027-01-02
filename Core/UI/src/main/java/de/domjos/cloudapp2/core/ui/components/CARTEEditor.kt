/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MenuItemColors
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.ToggleButtonSize
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.mohamedrejeb.richeditor.annotation.ExperimentalRichTextApi
import com.mohamedrejeb.richeditor.model.HeadingStyle
import com.mohamedrejeb.richeditor.model.rememberRichTextState
import com.mohamedrejeb.richeditor.ui.material3.RichText
import com.mohamedrejeb.richeditor.ui.material3.RichTextEditor
import com.mohamedrejeb.richeditor.ui.material3.RichTextEditorDefaults
import de.domjos.cloudapp2.core.ui.R
import de.domjos.cloudapp2.core.ui.ui.theme.CloudAppTheme
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

@OptIn(ExperimentalRichTextApi::class)
@Composable
fun CARTEEditor(
    value: String,
    onValueChange: (String) -> Unit,
    isReadOnly: Boolean,
    colorForeground: Color,
    colorBackground: Color,
    modifier: Modifier = Modifier,
    format: Format = Format.Markdown
) {
    var editorContent by remember(value) { mutableStateOf(value) }
    var editor by remember { mutableStateOf(!isReadOnly) }
    val state = rememberRichTextState()

    val togglePainterButton: @Composable (Boolean, Painter, String, (Boolean) -> Unit) -> Unit = { value, painter, text, onValueChange ->
        ToggleButton(
            checked = value,
            onCheckedChange = onValueChange,
            colors = ToggleButtonDefaults.colors(
                containerColor = colorBackground,
                contentColor = colorForeground,
                checkedContainerColor = colorForeground,
                checkedContentColor = colorBackground
            ),
            buttonSize = ToggleButtonSize.Small,
            contentPadding = PaddingValues(end = 1.dp)
        ) {
            Icon(
                painter = painter,
                contentDescription = text
            )
        }
    }
    val toggleVectorButton: @Composable (Boolean, ImageVector, String, (Boolean) -> Unit) -> Unit = { value, imageVector, text, onValueChange ->
        ToggleButton(
            checked = value,
            onCheckedChange = onValueChange,
            colors = ToggleButtonDefaults.colors(
                containerColor = colorBackground,
                contentColor = colorForeground,
                checkedContainerColor = colorForeground,
                checkedContentColor = colorBackground
            ),
            buttonSize = ToggleButtonSize.Small,
            contentPadding = PaddingValues(end = 1.dp)
        ) {
            Icon(
                imageVector = imageVector,
                contentDescription = text
            )
        }
    }
    val headingMenu: @Composable (String, HeadingStyle) -> Unit = { text, headingStyle ->
        DropdownMenuItem(
            text = { Text(text) },
            onClick = { state.setHeadingStyle(headingStyle) },
            colors = MenuItemColors(
                textColor = if(state.currentHeadingStyle == headingStyle) colorBackground else colorForeground,
                containerColor = if(state.currentHeadingStyle == headingStyle) colorForeground else colorBackground,
                leadingIconColor = colorForeground,
                trailingIconColor = colorForeground,
                disabledTextColor = colorForeground,
                disabledContainerColor = colorBackground,
                disabledLeadingIconColor = colorForeground,
                disabledTrailingIconColor = colorForeground
            ),
            modifier = Modifier.background(if(state.currentHeadingStyle == headingStyle) colorForeground else colorBackground)
        )
    }

    LaunchedEffect(editorContent, format) {
        val currentFormatted = when (format) {
            Format.Markdown -> state.toMarkdown()
            Format.Text -> state.toText()
            Format.Html -> state.toHtml()
        }
        if (currentFormatted != editorContent) {
            when (format) {
                Format.Markdown -> state.setMarkdown(editorContent)
                Format.Text -> state.setText(editorContent)
                Format.Html -> state.setHtml(editorContent)
            }
        }
    }

    LaunchedEffect(state, format) {
        snapshotFlow {
            // Diese Snapshot-States triggern jede Änderung (Tippen, Löschen, Formatieren)
            val text = state.annotatedString
            val spanStyle = state.currentSpanStyle
            val heading = state.currentHeadingStyle
            Triple(text, spanStyle, heading)
        }
            .map {
                when (format) {
                    Format.Markdown -> state.toMarkdown()
                    Format.Text -> state.toText()
                    Format.Html -> state.toHtml()
                }
            }
            .distinctUntilChanged()
            .collect { formatted ->
                // Falls alles gelöscht wurde, sicherstellen, dass auch "" sauber gemeldet wird
                val cleanValue =
                    if (state.annotatedString.text.isEmpty() && format == Format.Text) {
                        ""
                    } else {
                        formatted
                    }

                if (cleanValue != editorContent) {
                    editorContent = cleanValue
                    onValueChange(cleanValue)
                }
            }
    }


    Column(
        modifier = if(!isReadOnly) modifier else Modifier
    ) {
        if(!isReadOnly) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                toggleVectorButton(editor, Icons.Default.Edit, "Edit") {
                    editor = true
                }
                togglePainterButton(!editor, painterResource(R.drawable.ic_eye), "View") {
                    editor = false
                }
            }
        }

        if(editor) {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.Start
            ) {
                var headerDropDown by remember { mutableStateOf(false) }

                DropdownMenu(
                    expanded = headerDropDown,
                    onDismissRequest = { headerDropDown = false }
                ) {
                    headingMenu("Normal", HeadingStyle.Normal)
                    headingMenu("H1", HeadingStyle.H1)
                    headingMenu("H2", HeadingStyle.H2)
                    headingMenu("H3", HeadingStyle.H3)
                    headingMenu("H4", HeadingStyle.H4)
                    headingMenu("H5", HeadingStyle.H5)
                }

                togglePainterButton(
                    headerDropDown,
                    painterResource(R.drawable.rte_headings),
                    "Header"
                ) {
                    headerDropDown = true
                }
                VerticalDivider(color = colorForeground)
                togglePainterButton(
                    state.currentSpanStyle.fontWeight == FontWeight.Bold,
                    painterResource(R.drawable.rte_bold),
                    "Bold"
                ) {
                    state.toggleSpanStyle(SpanStyle(fontWeight = FontWeight.Bold))
                }
                togglePainterButton(
                    state.currentSpanStyle.fontStyle == FontStyle.Italic,
                    painterResource(R.drawable.rte_italic),
                    "Italic"
                ) {
                    state.toggleSpanStyle(SpanStyle(fontStyle = FontStyle.Italic))
                }
                togglePainterButton(
                    state.currentSpanStyle.textDecoration == TextDecoration.Underline,
                    painterResource(R.drawable.rte_underlined),
                    "Underline"
                ) {
                    state.toggleSpanStyle(SpanStyle(textDecoration = TextDecoration.Underline))
                }
                togglePainterButton(
                    state.currentSpanStyle.textDecoration == TextDecoration.LineThrough,
                    painterResource(R.drawable.rte_strike),
                    "LineThrough"
                ) {
                    state.toggleSpanStyle(SpanStyle(textDecoration = TextDecoration.LineThrough))
                }
                VerticalDivider(color = colorForeground)
                togglePainterButton(
                    state.isUnorderedList,
                    painterResource(R.drawable.rte_unordered_list),
                    "Unordered List"
                ) {
                    state.toggleUnorderedList()
                }
                togglePainterButton(
                    state.isOrderedList,
                    painterResource(R.drawable.rte_ordered_list),
                    "Ordered List"
                ) {
                    state.toggleOrderedList()
                }
                togglePainterButton(
                    state.isCodeSpan,
                    painterResource(R.drawable.rte_code),
                    "Code"
                ) {
                    state.toggleCodeSpan()
                }
            }

            Row {
                RichTextEditor(
                    state = state,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(250.dp)
                        .verticalScroll(rememberScrollState())
                )
            }
        }
        if(!editor) {
            if(!isReadOnly) {
                HorizontalDivider(color = colorForeground)
            }
            Row {
                RichText(
                    state = state,
                    modifier = if(!isReadOnly) {
                        Modifier
                            .fillMaxWidth()
                            .height(250.dp)
                            .verticalScroll(rememberScrollState())
                    } else { modifier },
                    color = colorForeground
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CARTEChatBox(
    value: String,
    onSend: (String) -> Unit,
    onLess: () -> Unit,
    colorForeground: Color,
    colorBackground: Color
) {
    var editorContent by remember(value) { mutableStateOf(value) }
    val state = rememberRichTextState()

    val togglePainterButton: @Composable (Boolean, Painter, String, (Boolean) -> Unit) -> Unit = { value, painter, text, onValueChange ->
        ToggleButton(
            checked = value,
            onCheckedChange = onValueChange,
            colors = ToggleButtonDefaults.colors(
                containerColor = colorBackground,
                contentColor = colorForeground,
                checkedContainerColor = colorForeground,
                checkedContentColor = colorBackground
            ),
            buttonSize = ToggleButtonSize.Small,
            contentPadding = PaddingValues(end = 1.dp)
        ) {
            Icon(
                painter = painter,
                contentDescription = text
            )
        }
    }
    val headingMenu: @Composable (String, HeadingStyle) -> Unit = { text, headingStyle ->
        DropdownMenuItem(
            text = { Text(text) },
            onClick = { state.setHeadingStyle(headingStyle) },
            colors = MenuItemColors(
                textColor = if(state.currentHeadingStyle == headingStyle) colorBackground else colorForeground,
                containerColor = if(state.currentHeadingStyle == headingStyle) colorForeground else colorBackground,
                leadingIconColor = colorForeground,
                trailingIconColor = colorForeground,
                disabledTextColor = colorForeground,
                disabledContainerColor = colorBackground,
                disabledLeadingIconColor = colorForeground,
                disabledTrailingIconColor = colorForeground
            ),
            modifier = Modifier.background(if(state.currentHeadingStyle == headingStyle) colorForeground else colorBackground)
        )
    }

    LaunchedEffect(editorContent) {
        state.setMarkdown(editorContent)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(2.dp)
            .height(300.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.Start
        ) {
            var headerDropDown by remember { mutableStateOf(false) }

            DropdownMenu(
                expanded = headerDropDown,
                onDismissRequest = { headerDropDown = false }
            ) {
                headingMenu("Normal", HeadingStyle.Normal)
                headingMenu("H1", HeadingStyle.H1)
                headingMenu("H2", HeadingStyle.H2)
                headingMenu("H3", HeadingStyle.H3)
                headingMenu("H4", HeadingStyle.H4)
                headingMenu("H5", HeadingStyle.H5)
            }

            togglePainterButton(
                headerDropDown,
                painterResource(R.drawable.rte_headings),
                "Header"
            ) {
                headerDropDown = true
            }
            VerticalDivider(color = colorForeground)
            togglePainterButton(
                state.currentSpanStyle.fontWeight == FontWeight.Bold,
                painterResource(R.drawable.rte_bold),
                "Bold"
            ) {
                state.toggleSpanStyle(SpanStyle(fontWeight = FontWeight.Bold))
            }
            togglePainterButton(
                state.currentSpanStyle.fontStyle == FontStyle.Italic,
                painterResource(R.drawable.rte_italic),
                "Italic"
            ) {
                state.toggleSpanStyle(SpanStyle(fontStyle = FontStyle.Italic))
            }
            togglePainterButton(
                state.currentSpanStyle.textDecoration == TextDecoration.Underline,
                painterResource(R.drawable.rte_underlined),
                "Underline"
            ) {
                state.toggleSpanStyle(SpanStyle(textDecoration = TextDecoration.Underline))
            }
            togglePainterButton(
                state.currentSpanStyle.textDecoration == TextDecoration.LineThrough,
                painterResource(R.drawable.rte_strike),
                "LineThrough"
            ) {
                state.toggleSpanStyle(SpanStyle(textDecoration = TextDecoration.LineThrough))
            }
            VerticalDivider(color = colorForeground)
            togglePainterButton(
                state.isUnorderedList,
                painterResource(R.drawable.rte_unordered_list),
                "Unordered List"
            ) {
                state.toggleUnorderedList()
            }
            togglePainterButton(
                state.isOrderedList,
                painterResource(R.drawable.rte_ordered_list),
                "Ordered List"
            ) {
                state.toggleOrderedList()
            }
            togglePainterButton(
                state.isCodeSpan,
                painterResource(R.drawable.rte_code),
                "Code"
            ) {
                state.toggleCodeSpan()
            }
        }

        Row {
            RichTextEditor(
                state = state,
                colors = RichTextEditorDefaults.richTextEditorColors(
                    textColor = colorForeground,
                    containerColor = colorBackground
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(250.dp)
                    .border(1.dp, colorForeground, RoundedCornerShape(5.dp))
                    .verticalScroll(rememberScrollState()),
                leadingIcon = {
                    IconButton(
                        onClick = {
                            onLess()
                        },
                        colors = IconButtonDefaults.iconButtonColors(
                            containerColor = colorBackground,
                            contentColor = colorForeground
                        )
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.chat_less),
                            contentDescription = "Save"
                        )
                    }
                },
                trailingIcon = {
                    IconButton(
                        onClick = {
                            onSend(state.toMarkdown())
                            state.setMarkdown("")
                            onLess()
                        },
                        colors = IconButtonDefaults.iconButtonColors(
                            containerColor = colorBackground,
                            contentColor = colorForeground
                        )
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = "Send"
                        )
                    }
                }
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
fun ChatBoxPreview() {
    CloudAppTheme {
        Column(
            Modifier
                .fillMaxWidth()
                .background(Color.Blue)
        ) {
            CARTEChatBox(
                value = "",
                onSend = {},
                onLess = {},
                colorBackground = Color.Blue,
                colorForeground = Color.White
            )
        }
    }
}

enum class Format {
    Markdown,
    Text,
    Html
}