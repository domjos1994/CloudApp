/*
 * Copyright (c) 2025 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.ui.components

import androidx.compose.animation.core.animateOffsetAsState
import androidx.compose.animation.core.animateSizeAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import com.mohamedrejeb.richeditor.annotation.ExperimentalRichTextApi
import com.mohamedrejeb.richeditor.model.rememberRichTextState
import com.mohamedrejeb.richeditor.ui.material.RichText

@OptIn(ExperimentalRichTextApi::class)
@Composable
fun CASearchableText(
    text: String,
    modifier: Modifier = Modifier,
    search: String = "",
    color: Color = Color.Unspecified,
    fontSize: TextUnit = TextUnit.Unspecified,
    fontStyle: FontStyle? = null,
    fontWeight: FontWeight? = null
) {
    var wordRectangles by remember { mutableStateOf(emptyList<Pair<String, Rect>>()) }
    var wordIndex: Int by remember { mutableIntStateOf(-1) }

    val currentRectTopLeft by animateOffsetAsState(
        targetValue = if (wordRectangles.isEmpty()) {
            Offset.Zero
        } else {
            if(wordIndex != -1) {
                wordRectangles[wordIndex].second.topLeft
            } else {
                Offset.Zero
            }
        },
        label = "currentRectTopLeft"
    )
    val currentRectSize by animateSizeAsState(
        targetValue = if (wordRectangles.isEmpty()) {
            Size.Zero
        } else {
            if(wordIndex != -1) {
                wordRectangles[wordIndex].second.size
            } else {
                Size.Zero
            }
        },
        label = "currentRectSize"
    )

    val state = rememberRichTextState()
    state.setMarkdown(text)

    RichText(
        state = state,
        modifier = modifier
            .drawBehind {
                drawRoundRect(
                    Color(0xFFffd31c),
                    currentRectTopLeft,
                    currentRectSize,
                    CornerRadius(20f, 20f)
                )
            },
        onTextLayout = { textLayoutResult ->
            wordRectangles = extractWordRectangles(state.toMarkdown(), textLayoutResult)
            wordIndex = -1
            if (search.isNotEmpty()) {
                wordRectangles.forEachIndexed { index, item ->
                    if (item.first.trim().lowercase().contains(search.trim().lowercase())) {
                        wordIndex = index
                    }
                }
            }
        },
        color = color,
        fontSize = fontSize,
        fontWeight = fontWeight,
        fontStyle = fontStyle
    )
}

private fun TextLayoutResult.getBoundingBoxForRange(range: IntRange): Rect {
    val start = range.first
    val end = range.last + 1 // Include last character
    val startBoundingBox = getBoundingBox(start)
    val endBoundingBox = getBoundingBox(end - 1)

    return Rect(
        startBoundingBox.left,
        startBoundingBox.top,
        endBoundingBox.right,
        endBoundingBox.bottom
    ).inflate(10f) // inflate the Rect to make it bigger than the word
}

private fun extractWordRectangles(text: String, layoutResult: TextLayoutResult): List<Pair<String, Rect>> {
    try {
        val words = text.split("\\s+".toRegex()) // Split text into words
        val wordRectangles = mutableListOf<Pair<String, Rect>>()
        var startIndex = 0

        for (word in words) {
            try {
                while (word.firstOrNull() != text[startIndex]) {
                    // A little bit hacky, but we need to shift the index if the first character don't match
                    // the character at given index. This ensures that the newline character is skipped
                    // and we actually calculate the word range properly.
                    startIndex++
                }
                val wordRange = startIndex until (startIndex + word.length)
                val rect = layoutResult.getBoundingBoxForRange(wordRange)
                wordRectangles.add(word to rect)
                startIndex += word.length + 1 // Move past the word and the following space
            } catch (_: Exception) {}
        }

        return wordRectangles
    } catch (_: Exception) {}
    return listOf()
}