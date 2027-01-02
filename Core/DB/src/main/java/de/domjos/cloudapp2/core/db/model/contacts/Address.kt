/*
 * Copyright (c) 2024 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

@file:Suppress("EnumEntryName")

package de.domjos.cloudapp2.core.db.model.contacts

import android.content.Context
import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Relation
import de.domjos.cloudapp2.core.db.R
import de.domjos.cloudapp2.core.db.model.contacts.PhoneType.CELL
import de.domjos.cloudapp2.core.db.model.contacts.PhoneType.FAX
import de.domjos.cloudapp2.core.db.model.contacts.PhoneType.HOME
import de.domjos.cloudapp2.core.db.model.contacts.PhoneType.MSG
import de.domjos.cloudapp2.core.db.model.contacts.PhoneType.VOICE
import de.domjos.cloudapp2.core.db.model.contacts.PhoneType.WORK

@Entity(
    tableName = "addresses"
)
data class Address(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo("id")
    var id: Long = 0L,
    var uid: String = "",
    @ColumnInfo("contactId")
    var contactId: Long,
    var types: MutableList<AddressType> = mutableListOf(),
    @ColumnInfo("postOfficeAddress", defaultValue = "")
    var postOfficeAddress: String? = "",
    @ColumnInfo("extendedAddress", defaultValue = "")
    var extendedAddress: String? = "",
    var street: String,
    @ColumnInfo("locality", defaultValue = "")
    var locality: String? = "",
    var region: String? = "",
    @ColumnInfo("postalCode", defaultValue = "")
    var postalCode: String? = "",
    var country: String? = "")

enum class AddressType {
    domestic,
    international,
    postal,
    parcel,
    home,
    work;

    override fun toString(): String {
        return this.name
    }

    fun getLabel(context: Context): String {
        return context.getString(when (this) {
            domestic -> R.string.address_domestic
            international -> R.string.address_international
            postal -> R.string.address_postal
            parcel -> R.string.address_parcel
            home -> R.string.address_home
            else -> R.string.address_work
        })
    }
}

data class ContactWithAddresses(
    @Embedded val contact: Contact,
    @Relation(
        parentColumn = "id",
        entityColumn = "contactId"
    ) val addresses: List<Address>
)