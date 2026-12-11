/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.sync.model

import kotlinx.coroutines.sync.Mutex

object SyncLocks {
    val carDav = Mutex()
    val calDav = Mutex()
    val alarm = Mutex()
    val local = Mutex()
    val notifications = Mutex()
    val notes = Mutex()
    val chats = Mutex()
}