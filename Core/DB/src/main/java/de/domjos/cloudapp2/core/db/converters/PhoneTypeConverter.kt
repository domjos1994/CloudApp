/*
 * Copyright (c) 2024 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.db.converters

import android.util.Log
import androidx.room.TypeConverter
import de.domjos.cloudapp2.core.db.model.contacts.PhoneType
import java.util.LinkedList

class PhoneTypeConverter {
    @TypeConverter
    fun fromString(value: String): MutableList<PhoneType> {
        val lst = mutableListOf<PhoneType>()
        try {
            if(value.isNotBlank()) {
                value.split(",").forEach { type ->
                    lst.add(PhoneType.valueOf(type))
                }
            }
        } catch (ex: Exception) {
            Log.e("Error", ex.message, ex)
        }

        return lst
    }

    @TypeConverter
    fun phoneTypeToString(types: List<PhoneType>): String {
        val lst = LinkedList<String>()
        return try {
            types.forEach { type ->
                lst.add(type.name)
            }
            lst.joinToString(",")
        } catch (_: Exception) {
            ""
        }
    }
}