/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.features.calendar.model

import de.domjos.cloudapp2.core.ui.R

enum class STATUS(val resId: Int) {
    TENTATIVE(R.string.calendar_status_tentative),
    CONFIRMED(R.string.calendar_status_confirmed),
    CANCELLED(R.string.calendar_status_cancelled);

    companion object {
        fun getValue(value: String): STATUS {
            try {
                return STATUS.valueOf(value)
            } catch (_: Exception) {}
            return TENTATIVE
        }
    }
}