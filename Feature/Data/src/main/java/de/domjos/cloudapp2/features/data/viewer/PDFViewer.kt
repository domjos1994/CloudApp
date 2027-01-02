/*
 * Copyright (c) 2025 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.features.data.viewer

import android.content.res.Configuration.UI_MODE_NIGHT_YES
import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.constraintlayout.compose.ConstraintLayout
import androidx.constraintlayout.compose.Dimension
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.domjos.cloudapp2.features.data.R
import de.domjos.cloudapp2.core.ui.helper.LogViewModel
import de.domjos.cloudapp2.core.ui.ui.theme.CloudAppTheme

@Composable
fun PDFViewer(
    path: String,
    colorForeground: Color,
    colorBackground: Color,
    viewModel: PDFViewerViewModel = hiltViewModel()
) {
    val page by viewModel.currentPage.collectAsStateWithLifecycle()
    val maxPage by viewModel.maxPage.collectAsStateWithLifecycle()
    val countPage by viewModel.countPage.collectAsStateWithLifecycle()
    var zoom by remember { mutableIntStateOf(100) }

    LogViewModel.Init(viewModel)

    LaunchedEffect(Unit) {
        viewModel.init(path)
    }

    PDFViewer(
        bitmap = page,
        currentPage = countPage,
        maxPages = maxPage,
        zoom = zoom,
        colorForeground = colorForeground,
        colorBackground = colorBackground,
        onUpdate = { p, z ->
            zoom = z
            viewModel.buildPage(p, z)
        }
    )
}

@Composable
private fun PDFViewer(
    bitmap: Bitmap?,
    currentPage: Int,
    maxPages: Int,
    zoom: Int,
    colorForeground: Color,
    colorBackground: Color,
    onUpdate: (Int, Int) -> Unit
) {
    ConstraintLayout(
        modifier = Modifier
            .fillMaxSize()
            .background(colorBackground)
    ) {
        val (z, content, pagination) = createRefs()

        Column(
            modifier = Modifier
                .padding(5.dp)
                .constrainAs(z) {
                top.linkTo(parent.top)
                start.linkTo(parent.start)
                end.linkTo(parent.end)
                width = Dimension.fillToConstraints
                height = Dimension.wrapContent
            }
        ) {
            Row(modifier = Modifier.height(40.dp)) {
                IconButton(
                    onClick = {
                        onUpdate(currentPage, zoom - 10)
                    },
                    modifier = Modifier.weight(1f),
                    colors = IconButtonDefaults.iconButtonColors(
                        contentColor = colorForeground
                    ),
                    enabled = zoom > 0
                ) {
                    Icon(
                        painter = painterResource(R.drawable.outline_zoom_out_24),
                        contentDescription = "Zoom out"
                    )
                }

                Column(
                    modifier = Modifier.weight(1f).height(40.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(text = "$zoom %", color = colorForeground)
                }

                IconButton(
                    onClick = {
                        onUpdate(currentPage, zoom + 10)
                    },
                    modifier = Modifier.weight(1f),
                    colors = IconButtonDefaults.iconButtonColors(
                        contentColor = colorForeground
                    )
                ) {
                    Icon(
                        painter = painterResource(R.drawable.outline_zoom_in_24),
                        contentDescription = "Zoom out"
                    )
                }
            }
            HorizontalDivider(color = colorForeground)
        }

        Box(
            modifier = Modifier
                .constrainAs(content) {
                    top.linkTo(z.bottom)
                    start.linkTo(parent.start)
                    end.linkTo(parent.end)
                    bottom.linkTo(pagination.top)
                    width = Dimension.fillToConstraints
                    height = Dimension.fillToConstraints
                }
                .verticalScroll(rememberScrollState())
                .horizontalScroll(rememberScrollState()),
            contentAlignment = Alignment.Center
        ) {
            if (bitmap != null) {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentScale = ContentScale.None,
                    contentDescription = "Preview",
                    filterQuality = FilterQuality.High,
                    modifier = Modifier
                )
            } else {
                Icon(
                    painter = painterResource(R.drawable.no_image),
                    contentDescription = "Preview",
                    tint = colorForeground,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        Column(
            modifier = Modifier
                .padding(5.dp)
                .height(51.dp)
                .constrainAs(pagination) {
                    bottom.linkTo(parent.bottom)
                    start.linkTo(parent.start)
                    end.linkTo(parent.end)
                    width = Dimension.fillToConstraints
                    height = Dimension.wrapContent
                }
        ) {
            HorizontalDivider(color = colorForeground)
            Row(modifier = Modifier.height(40.dp)) {
                IconButton(
                    onClick = {
                        onUpdate(currentPage + -1, zoom)
                    },
                    modifier = Modifier.weight(1f),
                    colors = IconButtonDefaults.iconButtonColors(
                        contentColor = colorForeground
                    ),
                    enabled = currentPage > 1
                ) {
                    Icon(
                        painter = painterResource(R.drawable.baseline_navigate_before_24),
                        contentDescription = "Previous"
                    )
                }

                Column(
                    modifier = Modifier.weight(1f).height(40.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("$currentPage / $maxPages", color = colorForeground)
                }

                IconButton(
                    onClick = {
                        onUpdate(currentPage + 1, zoom)
                    },
                    modifier = Modifier.weight(1f),
                    colors = IconButtonDefaults.iconButtonColors(
                        contentColor = colorForeground
                    ),
                    enabled = currentPage < maxPages
                ) {
                    Icon(
                        painter = painterResource(R.drawable.baseline_navigate_next_24),
                        contentDescription = "Next"
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true, uiMode = UI_MODE_NIGHT_YES)
@Preview(showBackground = true)
@Composable
private fun PDFViewerPreview() {
    CloudAppTheme {
        PDFViewer(
            bitmap = null,
            currentPage = 1,
            maxPages = 10,
            zoom = 120,
            colorBackground = Color.Blue,
            colorForeground = Color.White,
            onUpdate = {_,_->}
        )
    }
}