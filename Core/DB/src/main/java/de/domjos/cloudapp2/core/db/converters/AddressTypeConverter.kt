/*
 * Copyright (c) 2024 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.db.converters

import android.util.Log
import androidx.room.TypeConverter
import de.domjos.cloudapp2.core.db.model.contacts.AddressType
import java.util.LinkedList

class AddressTypeConverter {
    @TypeConverter
    fun fromString(value: String): MutableList<AddressType> {
        val lst = mutableListOf<AddressType>()
        try {
            value.split(",").forEach { type ->
                if(AddressType.entries.map { it.name }.contains(type)) {
                    lst.add(AddressType.valueOf(type))
                }
            }
        } catch (ex:Exception) {
            Log.e("Error", ex.message, ex)
        }

        return lst
    }

    @TypeConverter
    fun addressTypeToString(types: List<AddressType>): String {
        val lst = LinkedList<String>()
        types.forEach { type ->
            lst.add(type.name)
        }
        return lst.joinToString(",")
    }
}