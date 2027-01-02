/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.features.data.viewer

import android.graphics.Bitmap
import android.graphics.Matrix
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.core.graphics.createBitmap
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import de.domjos.cloudapp2.core.ui.helper.LogViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.io.File
import javax.inject.Inject

@HiltViewModel
class PDFViewerViewModel @Inject constructor() : LogViewModel() {
    val currentPage: StateFlow<Bitmap?>
        field = MutableStateFlow(null)
    val renderer: StateFlow<PdfRenderer?>
        field = MutableStateFlow(null)
    val maxPage: StateFlow<Int>
        field = MutableStateFlow(0)
    val countPage: StateFlow<Int>
        field  = MutableStateFlow(1)
    val page: StateFlow<PdfRenderer.Page?>
        field = MutableStateFlow(null)


    fun init(path: String) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                if(path.isNotEmpty()) {
                    val descriptor = ParcelFileDescriptor.open(
                        File(path),
                        ParcelFileDescriptor.MODE_READ_ONLY
                    )
                    renderer.value = PdfRenderer(descriptor)
                    maxPage.value = renderer.value?.pageCount ?: 0
                    countPage.value = 1
                    page.value = null
                    currentPage.value = createBitmap(1920, 1080)

                    loadDocument(1, 100)
                }
            } catch (ex: Exception) {
                super.printException(ex, page)
            }
        }
    }

    fun buildPage(current: Int, zoom: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            loadDocument(current, zoom)
        }
    }

    private fun loadDocument(current: Int, zoom: Int) {
        try {
            page.value = try {
                renderer.value?.openPage(current - 1)
            } catch (_: Exception) {
                if(page.value != null) {
                    try { page.value?.close() } catch (_: Exception) {}
                }
                renderer.value?.openPage(current - 1)
            }

            val pdfPage = page.value
            if (pdfPage != null) {
                val qualityFactor = 1.5f
                val zoomFactor = (zoom / 100.0f) * qualityFactor

                val scaledWidth = (pdfPage.width * zoomFactor).toInt()
                val scaledHeight = (pdfPage.height * zoomFactor).toInt()

                val bitmap = createBitmap(
                    maxOf(scaledWidth, 1),
                    maxOf(scaledHeight, 1),
                    Bitmap.Config.ARGB_8888
                )

                val matrix = Matrix()
                matrix.postScale(zoomFactor, zoomFactor)

                pdfPage.render(bitmap, null, matrix, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                countPage.value = pdfPage.index + 1
                currentPage.value = bitmap
            }
        } catch (ex: Exception) {
            super.printException(ex, page)
            currentPage.value = createBitmap(1920, 1080)
        }
    }
}