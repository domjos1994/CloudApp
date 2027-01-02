/*
 * Copyright (c) 2025 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.ui.extensions

import androidx.compose.foundation.ScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp

@Composable
fun ScrollState.AnimateScrollToDp(initial: Int) {
    val density = LocalDensity.current

    LaunchedEffect(Unit) {
        val initial = with(density) {initial.dp.toPx()}
        animateScrollTo(initial.toInt())
    }
}