/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.ui.model

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import java.util.UUID

data class CAListItem(
    var id: String, val title: String, val description: String,
    val icon: ImageVector? = null,
    @Transient
    var composeIcon: (@Composable () -> Unit)? = null,
    val painter: Painter? = null,
    val image: ImageBitmap? = null,
    var selected: Boolean = false,
    val deletable: Boolean = true,
    val icons: List<@Composable () -> Unit> = listOf()) {
    val uid: String = UUID.randomUUID().toString()
    var actions: MutableList<CAActionItem> = mutableListOf()
    val key: String = UUID.randomUUID().toString()
    var descriptionBold: Boolean = false
    val searchableItems: MutableList<String> = mutableListOf()
    var excludedFromPagination: Boolean = false
    @Transient
    var customDescription: (@Composable (String) -> Unit)? = null

    var config: CAListViewConfig? = null

    var data: Any? = null

    var imgArray: ByteArray? = null
}