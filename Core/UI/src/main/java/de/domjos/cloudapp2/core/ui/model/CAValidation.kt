/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.ui.model

data class CAValidation(var required: Boolean = false, var min: Int = -1, var max: Int = Int.MAX_VALUE, var onError: (Boolean) -> Unit = {}, var custom: ((String) -> Boolean)? = null)