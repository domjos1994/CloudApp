/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.dojodev.cloudapp2.feature.administration.dialogs

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import de.domjos.cloudapp2.core.data.model.provisioning.UserDetails

@Composable
fun UserDialog(
    userDetails: UserDetails?,
    onDismiss: (Boolean) -> Unit,
    colorForeground: Color,
    colorBackground: Color
) {

}