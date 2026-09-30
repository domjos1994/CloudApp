/*
 * Copyright (c) 2024 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.db.model

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Ignore
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "authentications",
    indices = [
        Index(value = ["title"], orders = [Index.Order.ASC], name = "title_index", unique = true)
    ]
)
data class Authentication(
    @PrimaryKey(autoGenerate = true)
    var id: Long,
    var title: String,
    var url: String,
    var userName: String,
    var password: String,
    var selected: Boolean,
    var description: String?,
    var thumbNail: ByteArray?,
    @ColumnInfo("colorForeground", defaultValue = "")
    var colorForeground: String? = "",
    @ColumnInfo("colorBackground", defaultValue = "")
    var colorBackground: String? = "",
    @ColumnInfo("serverVersion", defaultValue = "")
    var serverVersion: String? = "",
    @ColumnInfo("slogan", defaultValue = "")
    var slogan: String? = "",
    @ColumnInfo("spreed", defaultValue = "")
    var spreed: String? = "",
    @ColumnInfo("notes", defaultValue = "true")
    var notes: String? = "true",
    @ColumnInfo("thUrl", defaultValue = "")
    var thUrl: String? = "",
    @ColumnInfo("type", defaultValue = "NC")
    var type: String = NEXTCLOUD,
    @ColumnInfo("apps", defaultValue = "")
    var apps: String? = "",
    @ColumnInfo("deleted", defaultValue = "0")
    var deleted: Int = 0,
    @ColumnInfo("local_syn", defaultValue = "1")
    var localSync: Int = 1
) {

    @Ignore
    var loading: Boolean = false
    @Ignore
    var canConnect: Boolean = true

    companion object {
        const val NEXTCLOUD: String = "NC"
    }

    override fun toString(): String {
        return "$title($userName)"
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false

        other as Authentication

        if (id != other.id) return false
        if (title != other.title) return false
        if (url != other.url) return false
        if (userName != other.userName) return false
        if (password != other.password) return false
        if(selected != other.selected) return false
        if (description != other.description) return false
        if (!thumbNail.contentEquals(other.thumbNail)) return false
        if (colorForeground != other.colorForeground) return false
        if (colorBackground != other.colorBackground) return false
        if (slogan != other.slogan) return false
        if (spreed != other.spreed) return false
        if (notes != other.notes) return false
        if (thUrl != other.thUrl) return false
        if(type != other.type) return false
        if(apps != other.apps) return false
        if(deleted != other.deleted) return false
        if(localSync != other.localSync) return false

        return true
    }

    override fun hashCode(): Int {
        var result = id.toInt()
        result = 31 * result + title.hashCode()
        result = 31 * result + url.hashCode()
        result = 31 * result + userName.hashCode()
        result = 31 * result + password.hashCode()
        result = 31 * result + description.hashCode()
        result = 31 * result + thumbNail.contentHashCode()
        result = 31 * result + colorForeground.hashCode()
        result = 31 * result + colorBackground.hashCode()
        result = 31 * result + slogan.hashCode()
        result = 31 * result + spreed.hashCode()
        result = 31 * result + notes.hashCode()
        result = 31 * result + thUrl.hashCode()
        result = 31 * result + type.hashCode()
        result = 31 * result + apps.hashCode()
        result = 31 * result + deleted.hashCode()
        result = 31 * result + localSync.hashCode()

        return result
    }
}