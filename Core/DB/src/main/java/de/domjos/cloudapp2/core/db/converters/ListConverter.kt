/*
 * Copyright (c) 2024 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.db.converters

import android.util.Log
import androidx.room.TypeConverter

class ListConverter {
    @TypeConverter
    fun fromString(value: String): List<String> {
        val lst = mutableListOf<String>()
        try {
            value.split(",").forEach { type ->
                if(type.isNotEmpty()) lst.add(type)
            }
        } catch (ex:Exception) {
            Log.e("Error", ex.message, ex)
        }

        return lst
    }

    @TypeConverter
    fun fromList(lst: List<String>): String {
        return lst.joinToString(",")
    }
}