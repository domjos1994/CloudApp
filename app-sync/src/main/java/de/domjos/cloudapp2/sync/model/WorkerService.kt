/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.sync.model

data class WorkerService(
    val name: String,
    val label: String,
    var message: String,
    var progress: Int,
    var isFinished: Boolean,
    var lastRun: Long = -1,
    var lastRunEnd: Long = -1
)
