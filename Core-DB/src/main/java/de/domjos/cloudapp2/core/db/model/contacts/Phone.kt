/*
 * Copyright (c) 2024 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.db.model.contacts

import android.content.Context
import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Relation
import de.domjos.cloudapp2.core.db.R

@Entity(
    tableName = "phones"
)
data class Phone(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo("id")
    var id: Long = 0L,
    var uid: String = "",
    @ColumnInfo("contactId", defaultValue = "")
    var contactId: Long,
    var value: String,
    var types: MutableList<PhoneType> = mutableListOf()
) {
    override fun toString(): String {
        return this.value
    }
}

enum class PhoneType {
    PREF,
    WORK,
    HOME,
    VOICE,
    FAX,
    MSG,
    CELL;

    override fun toString(): String {
        return this.name
    }

    fun getLabel(context: Context): String {
        return context.getString(when (this) {
            WORK -> R.string.phone_work
            HOME -> R.string.phone_home
            VOICE -> R.string.phone_voice
            FAX -> R.string.phone_fax
            MSG-> R.string.phone_msg
            CELL -> R.string.phone_cell
            else -> R.string.phone_pref
        })
    }
}

data class ContactWithPhones(
    @Embedded val contact: Contact,
    @Relation(
        parentColumn = "id",
        entityColumn = "contactId"
    ) val phones: List<Phone>
)