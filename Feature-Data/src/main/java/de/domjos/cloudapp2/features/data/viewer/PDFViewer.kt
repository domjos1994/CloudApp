/*
 * Copyright (c) 2025 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.features.data.viewer

import android.content.res.Configuration.UI_MODE_NIGHT_YES
import android.graphics.Bitmap
import android.graphics.Matrix
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import android.util.Log
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.constraintlayout.compose.ConstraintLayout
import androidx.constraintlayout.compose.Dimension
import androidx.core.graphics.createBitmap
import de.domjos.cloudapp2.core.ui.ui.theme.CloudAppTheme
import de.domjos.cloudapp2.features.data.R
import java.io.File

@Composable
fun PDFViewer(path: String, colorForeground: Color, colorBackground: Color) {
    if(!LocalInspectionMode.current) {

        // initial values
        var currentPage by remember { mutableIntStateOf(0) }
        var maxPage by remember { mutableIntStateOf(0) }
        var renderer by remember { mutableStateOf<PdfRenderer?>(null) }
        var zoomFactor by remember { mutableIntStateOf(100) }



        try {
            if(path.isNotEmpty()) {
                val descriptor = ParcelFileDescriptor.open(
                    File(path),
                    ParcelFileDescriptor.MODE_READ_ONLY
                )
                renderer = PdfRenderer(descriptor)
                maxPage = renderer!!.pageCount
            }
        } catch (ex: Exception) {
            Toast.makeText(LocalContext.current, ex.message, Toast.LENGTH_LONG).show()
        }

        Column(modifier = Modifier.background(colorBackground)) {
            ConstraintLayout(modifier = Modifier.padding(5.dp)) {
                val (paging, document, zooming) = createRefs()

                Row(
                    modifier = Modifier.constrainAs(paging) {
                        top.linkTo(parent.top)
                        start.linkTo(parent.start)
                        end.linkTo(parent.end)
                        bottom.linkTo(document.top)
                    }
                    .height(50.dp)
                ) {
                    Column(
                        Modifier
                            .weight(4f)
                            .height(50.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center) {
                        IconButton(onClick = {
                            if(currentPage - 1 != -1) {
                                currentPage -= 1
                            }
                        }) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = (currentPage - 1).toString(),
                                tint = colorForeground
                            )
                        }
                    }
                    Column(
                        Modifier
                            .weight(4f)
                            .height(50.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center) {
                        Text("${currentPage + 1} / $maxPage", color = colorForeground)
                    }
                    Column(
                        Modifier
                            .weight(4f)
                            .height(50.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center) {
                        IconButton(onClick = {
                            if(currentPage != maxPage - 1) {
                                currentPage += 1
                            }
                        }) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = (currentPage + 1).toString(),
                                tint = colorForeground
                            )
                        }
                    }
                }
                Row(
                    Modifier
                        .constrainAs(document) {
                            start.linkTo(parent.start)
                            end.linkTo(parent.end)
                            top.linkTo(paging.bottom)
                            bottom.linkTo(zooming.top)
                            width = Dimension.fillToConstraints
                        }
                        .verticalScroll(rememberScrollState())) {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .wrapContentHeight(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center) {
                        PDFPage(currentPage, zoomFactor, renderer)
                    }
                }
                Row(
                    modifier = Modifier.constrainAs(zooming) {
                        top.linkTo(document.bottom)
                        bottom.linkTo(parent.bottom)
                        start.linkTo(parent.start)
                        end.linkTo(parent.end)
                    }
                    .height(50.dp)
                ) {
                    Column(
                        Modifier
                            .weight(4f)
                            .height(50.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center) {
                        IconButton(onClick = {
                            if(zoomFactor - 10 != 0) {
                                zoomFactor -= 10
                            }
                        }) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, (currentPage - 1).toString(),
                                tint = colorForeground)
                        }
                    }
                    Column(
                        Modifier
                            .weight(4f)
                            .height(50.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center) {
                        Text("$zoomFactor %", Modifier.clickable { zoomFactor = 100 }, color = colorForeground)
                    }
                    Column(
                        Modifier
                            .weight(4f)
                            .height(50.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center) {
                        IconButton(onClick = {
                            if(zoomFactor != 500) {
                                zoomFactor += 10
                            }
                        }) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowForward, (currentPage + 1).toString(),
                                tint = colorForeground)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PDFPage(currentPage: Int, zoom: Int, renderer: PdfRenderer?) {
    val bitmap = buildPage(currentPage, zoom, renderer)
    Image(bitmap.asImageBitmap(), "Page $currentPage")
}

private var page: PdfRenderer.Page? = null

private fun buildPage(currentPage: Int, zoom: Int, renderer: PdfRenderer?): Bitmap {
    return try {
        page = try {
            // open new page
            renderer!!.openPage(currentPage)
        } catch (_: Exception) {
            if(page != null) {
                page!!.close()
            }
            renderer!!.openPage(currentPage)
        }

        val zoomFactor = zoom / 100.0f
        val scaledWidth = (page!!.width * zoomFactor).toInt()
        val scaledHeight = (page!!.height * zoomFactor).toInt()
        val bitmap = createBitmap(scaledWidth, scaledHeight, Bitmap.Config.ARGB_8888)

        val matrix = Matrix()
        matrix.postScale(zoomFactor, zoomFactor)

        page!!.render(bitmap, null, matrix, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)

        bitmap
    } catch (_: Exception) {
        createBitmap(1920, 1080)
    }
}

@Preview(showBackground = true)
@Composable
private fun PDFViewerPreview() {
    CloudAppTheme {
        PDFViewer(readRaw(R.raw.test_pdf), Color.White, Color.Blue)
    }
}

@Preview(showBackground = true, uiMode = UI_MODE_NIGHT_YES)
@Composable
private fun PDFViewerPreviewDark() {
    CloudAppTheme {
        PDFViewer(readRaw(R.raw.test_pdf), Color.White, Color.Blue)
    }
}