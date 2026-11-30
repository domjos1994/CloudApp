/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.sync.work

interface IWorker {
    @Suppress("PropertyName")
    val NAME: String
}

abstract class WorkerExt : IWorker {

    protected fun getNumber(): String = NAME.replace("de.domjos.cloudapp2.sync.", "")
}