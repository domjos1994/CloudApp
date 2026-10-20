/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import de.domjos.cloudapp2.core.ui.R
import de.domjos.cloudapp2.core.ui.ui.theme.CloudAppTheme

@Composable
fun CAAccordion(
    selected: String? = null,
    items: Map<String, @Composable () -> Unit>,
    colorBackground: Color,
    colorForeground: Color
) {
    var selectedItem by remember { mutableStateOf(selected ?: items.keys.firstOrNull()) }

    Column(modifier = Modifier.fillMaxWidth()) {
        items.forEach { (title, content) ->
            val degrees by animateFloatAsState(if (selectedItem == title) -90f else 90f)
            Column(modifier = Modifier
                .background(if(selectedItem == title) colorBackground else colorForeground)
            ) {
                Row(modifier = Modifier
                    .clickable { selectedItem = title }
                    .fillMaxWidth()
                    .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = title,
                        color = if(selectedItem == title) colorForeground else colorBackground
                    )
                    Image(
                        painter = painterResource(R.drawable.baseline_chevron_right_24),
                        contentDescription = null,
                        modifier = Modifier.rotate(degrees),
                        colorFilter = ColorFilter.tint(if(selectedItem == title) colorForeground else colorBackground)
                    )
                }
                AnimatedVisibility(
                    visible = selectedItem == title,
                    enter = expandVertically(
                        spring(
                            stiffness = Spring.StiffnessMediumLow,
                            visibilityThreshold = IntSize.VisibilityThreshold
                        )
                    ),
                    exit = shrinkVertically()
                ) {
                    Box(Modifier.fillMaxWidth().padding(16.dp)) {
                        content()
                    }
                }
                Box(Modifier.fillMaxWidth().height(1.dp).background(Color.Gray))
            }
        }
    }
}

@Composable
@Preview(showBackground = true)
private fun CAAccordionPreview() {
    CloudAppTheme {
        CAAccordion(
            selected = "Test 3",
            items = mapOf(
                "Test 1" to {Text("Test 1 Content")},
                "Test 2" to {Text("Test 2 Content")},
                "Test 3" to {Text("Test 3 Content")}
            ),
            colorForeground = Color.White,
            colorBackground = Color.Blue
        )
    }
}