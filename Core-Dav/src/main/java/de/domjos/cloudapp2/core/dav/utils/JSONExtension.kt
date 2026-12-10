/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.dav.utils

import kotlinx.serialization.json.Json

inline fun <reified T> Json.toStringOrDefault(data: T, default: String): String {
    return try {
        this.encodeToString(data)
    } catch (_: Exception) {default}
}

inline fun <reified T> Json.toObjectOrDefault(data: String, default: T): T {
    return try {
        this.decodeFromString<T>(data)
    } catch (_: Exception) {default}
}