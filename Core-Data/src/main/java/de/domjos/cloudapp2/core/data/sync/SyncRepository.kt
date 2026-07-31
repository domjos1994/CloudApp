/*
 * Copyright (c) 2025 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.data.sync

interface SyncRepository {

    fun getId(): Int
    fun loadDatabase(onStart: () -> Unit, onEnd: () -> Unit, onError: (Exception) -> Unit)
    fun loadServer(onStart: () -> Unit, onEnd: () -> Unit, onUpdate: (Int, Int, String) -> Unit, onError: (Exception) -> Unit)

    fun sync(onStart: () -> Unit, onEnd: () -> Unit, onState: (SyncState, StateSyncItem, Long) -> Unit, onError: (Exception) -> Unit, onCancel: () -> Boolean)

    enum class SyncState {
        NothingToChange,
        UpdateOnPhone,
        UpdateOnServer,
        InsertOnPhone,
        InsertOnServer,
        DeleteOnPhone,
        DeleteOnServer
    }

    data class SyncItem<T, V>(var database: T? = null, var server: V? = null)
    data class StateSyncItem(var database: String = "", var server: String = "")
}