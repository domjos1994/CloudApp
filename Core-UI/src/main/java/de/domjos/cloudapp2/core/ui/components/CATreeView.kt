/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import de.domjos.cloudapp2.core.ui.R
import de.domjos.cloudapp2.core.ui.effects.rememberCAShimmerBrush
import de.domjos.cloudapp2.core.ui.model.CATreeViewItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.datasource.LoremIpsum
import androidx.compose.ui.unit.sp
import de.domjos.cloudapp2.core.ui.ui.theme.CloudAppTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.random.Random
import kotlin.time.Duration.Companion.seconds

@Composable
fun CATreeView(
    rootItems: List<CATreeViewItem>,
    rootLoading: Boolean,
    onLoadSubItems: (CATreeViewItem, (List<CATreeViewItem>) -> Unit) -> Unit,
    colorForeground: Color,
    colorBackground: Color,
) {

    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .background(colorBackground)
                .padding(5.dp)) {
        if (rootLoading) {
            LazyColumn {
                items(10) {
                    Box(
                        modifier = Modifier.fillMaxWidth().height(50.dp).padding(2.dp)
                            .background(rememberCAShimmerBrush(), RoundedCornerShape(5.dp))
                    )
                }
            }
        } else {
            CATreeViewList(
                items = rootItems,
                onLoadSubItems = onLoadSubItems,
                colorForeground = colorForeground
            )
        }
    }
}

@Composable
private fun CATreeViewList(
    items: List<CATreeViewItem>,
    onLoadSubItems: (CATreeViewItem, (List<CATreeViewItem>) -> Unit) -> Unit,
    colorForeground: Color,
    isSubItem: Boolean = false
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = if(!isSubItem) {
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(10.dp)
            } else {
                Modifier
                    .wrapContentHeight()
                    .fillMaxWidth()
                    .padding(10.dp)
            }
        ) {
            items.forEach { item ->
                CATreeViewListItem(
                    item = item,
                    onLoadSubItems = onLoadSubItems,
                    colorForeground = colorForeground
                )
            }
        }
    }
}

@Composable
private fun CATreeViewListItem(
    item: CATreeViewItem,
    onLoadSubItems: (CATreeViewItem, (List<CATreeViewItem>) -> Unit) -> Unit,
    colorForeground: Color
) {
    var loading by remember { mutableStateOf(false) }
    var subItems by remember { mutableStateOf(listOf<CATreeViewItem>()) }

    var modifier = Modifier
        .padding(start = 2.dp)
        .height(60.dp)
    if(!item.file && item.count != 0) {
        modifier = modifier.clickable {
            loading = true
            onLoadSubItems(item) {
                subItems = it
                loading = false
            }
        }
    }

    Row(
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .height(60.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if(loading) {
                CALoadingIcon(colorForeground)
            } else {
                if(item.file) {
                    Icon(
                        painter = painterResource(R.drawable.outline_attach_file_24),
                        contentDescription = item.title,
                        tint = colorForeground
                    )
                } else {
                    if(item.count == 0) {
                        Icon(
                            painter = painterResource(R.drawable.outline_folder_off_24),
                            contentDescription = item.title,
                            tint = colorForeground
                        )
                    } else {
                        Icon(
                            painter = painterResource(R.drawable.outline_folder_24),
                            contentDescription = item.title,
                            tint = colorForeground
                        )
                    }
                }
            }
        }
        Column(
            modifier = Modifier
                .weight(9f)
                .height(60.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = item.title,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                color = colorForeground,
                modifier = Modifier.basicMarquee()
            )
        }
    }
    HorizontalDivider(thickness = 1.dp, color = colorForeground)
    if(subItems.isNotEmpty()) {
        CATreeViewList(
            items = subItems,
            isSubItem = true,
            onLoadSubItems = onLoadSubItems,
            colorForeground = colorForeground
        )
        HorizontalDivider(thickness = 1.dp, color = colorForeground)
    }
}

@Preview
@Composable
private fun CATreeViewPreview(
    @PreviewParameter(LoremIpsum::class) text: String
) {
    val scope = rememberCoroutineScope()

    var loading by remember { mutableStateOf(false) }
    val rootItems = remember { mutableListOf<CATreeViewItem>() }
    val onLoading: () -> Unit = {
        scope.launch {
            loading = true
            delay(5.seconds)
            for(i in 1..Random.nextInt(40)) {
                val isFile = i % 5 == 0
                val subs = Random.nextInt(40)
                rootItems.add(CATreeViewItem(i.toLong(), text, isFile, subs))
            }
            loading = false
        }
    }

    CloudAppTheme {
        LaunchedEffect(Unit) {
            onLoading()
        }

        CATreeView(
            rootItems = rootItems,
            rootLoading = loading,
            onLoadSubItems = { subitem, onFinish ->
                val items = mutableListOf<CATreeViewItem>()
                scope.launch {
                    delay(5.seconds)
                    for(i in 1..subitem.count) {
                        val isFile = i % 5 == 0
                        val subs = Random.nextBits(40)
                        items.add(CATreeViewItem(i.toLong(), text, isFile, subs))
                    }
                    onFinish(items)
                }
            },
            colorForeground = Color.White,
            colorBackground = Color.Blue
        )
    }
}