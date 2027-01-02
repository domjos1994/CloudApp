/*
 * Copyright (c) 2025 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.data.sync

interface ASyncRepository {
    suspend fun loadDatabase(onStart: suspend () -> Unit, onEnd: suspend () -> Unit, onError: suspend (Exception) -> Unit)
    suspend fun loadServer(onStart: suspend () -> Unit, onEnd: suspend () -> Unit, onUpdate: suspend (Int, Int, String) -> Unit, onError: suspend (Exception) -> Unit)

    suspend fun sync(onStart: suspend () -> Unit, onEnd: suspend () -> Unit, onState: suspend (SyncState, StateSyncItem, Long) -> Unit, onError: suspend (Exception) -> Unit)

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