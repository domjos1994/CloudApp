/*
 * Copyright (c) 2024 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.rest.model.shares

import android.content.Context
import de.domjos.cloudapp2.core.ui.R
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class Share(
    var id: Long,
    @SerialName("share_type")
    val shareType: Int,
    @SerialName("uid_owner")
    var uidOwner: String,
    @SerialName("displayname_owner")
    var displaynameOwner: String,
    var permissions: Int,
    @SerialName("can_edit")
    var canEdit: Boolean,
    @SerialName("can_delete")
    var canDelete: Boolean,
    var stime: Long,
    var expiration: String?,
    var token: String?,
    @SerialName("share_with")
    val shareWith: String? = "",
    var path: String,
    @SerialName("item_type")
    var itemType: String,
    @SerialName("file_target")
    var fileTarget: String,
    var url: String? = null,
    var password: String? = null,
    var note: String
) {
    override fun toString(): String {
        return fileTarget
    }
}

@Serializable
data class InsertShare(
    var path: String,
    var shareType: Int,
    var shareWith: String,
    var password: String?,
    var permissions: Int,
    var expireDate: String,
    var note: String
) {
    override fun toString(): String {
        return path
    }
}

@Serializable
data class UpdateShare(
    var permissions: Int,
    var password: String?,
    var expireDate: String,
    var note: String
)

enum class Types(val value: Int) {
    User(0),
    Group(1),
    Public(3),
    Conversation(10);

    companion object {
        fun fromInt(value: Int): Types = try {
            entries.first { it.value == value }
        } catch (_: Exception) {
            User
        }
        fun toInt(value: Types): Int = try {
            entries.first { it == value }.value
        } catch (_: Exception) {
            0
        }

        fun fromString(value: String, context: Context): Types = try {
            when(value) {
                context.getString(R.string.data_share_group) -> Group
                context.getString(R.string.data_share_pub) -> Public
                context.getString(R.string.data_share_conv) -> Conversation
                else -> User
            }
        } catch (_: Exception) {
            User
        }
        fun toString(value: Types, context: Context): String = try {
            when(value) {
                Group -> context.getString(R.string.data_share_group)
                Public -> context.getString(R.string.data_share_pub)
                Conversation -> context.getString(R.string.data_share_conv)
                else -> context.getString(R.string.data_share_user)
            }
        } catch (_: Exception) {
            context.getString(R.string.data_share_user)
        }
        fun getLabels(context: Context): List<String> {
            return listOf(
                context.getString(R.string.data_share_group),
                context.getString(R.string.data_share_user),
                context.getString(R.string.data_share_pub),
                context.getString(R.string.data_share_conv)
            )
        }
    }
}

enum class Permissions(val value: Int) {
    Read(1),
    Update(2),
    Create(4),
    Delete(8),
    Share(16),
    All(31);

    companion object {
        fun toInt(value: Permissions): Int = try {
            entries.first { it == value }.value
        } catch (_: Exception) {
            1
        }
        fun getItemsByInt(value: Int): List<Permissions> = try {
            val items = mutableListOf<Permissions>()

            var current = value
            if((value - All.value) >= 0) {
                items.add(All)
            } else {
                if((current - Share.value) >= 0) {
                    current -= Share.value
                    items.add(Share)
                }
                if((current - Delete.value) >= 0) {
                    current -= Delete.value
                    items.add(Delete)
                }
                if((current - Create.value) >= 0) {
                    current -= Create.value
                    items.add(Create)
                }
                if((current - Update.value) >= 0) {
                    current -= Update.value
                    items.add(Update)
                }
                if((current - Read.value) >= 0) {
                    items.add(Read)
                }
            }


            items
        } catch(_: Exception) {
            listOf()
        }
        fun getItemsToInt(value: List<Permissions>): Int = try {
            var number = 0
            if(value.contains(All)) {
                return 31
            }
            number += if(value.contains(Share)) 16 else 0
            number += if(value.contains(Delete)) 8 else 0
            number += if(value.contains(Create)) 4 else 0
            number += if(value.contains(Update)) 2 else 0
            number += if(value.contains(Read)) 1 else 0
            number
        } catch(_: Exception) {
            1
        }

        fun fromString(value: String, context: Context): Permissions = try {
            when(value) {
                context.getString(R.string.data_permission_update) -> Update
                context.getString(R.string.data_permission_create) -> Create
                context.getString(R.string.data_permission_delete) -> Delete
                context.getString(R.string.data_permission_share) -> Share
                context.getString(R.string.data_permission_all) -> All
                else -> Read
            }
        } catch (_: Exception) {
            Read
        }
        fun toString(value: Permissions, context: Context): String = try {
            when(value) {
                Update -> context.getString(R.string.data_permission_update)
                Create -> context.getString(R.string.data_permission_create)
                Delete -> context.getString(R.string.data_permission_delete)
                Share -> context.getString(R.string.data_permission_share)
                All -> context.getString(R.string.data_permission_all)
                else -> context.getString(R.string.data_permission_read)
            }
        } catch (_: Exception) {
            context.getString(R.string.data_share_user)
        }
        fun getLabels(context: Context): List<String> {
            return listOf(
                context.getString(R.string.data_permission_read),
                context.getString(R.string.data_permission_update),
                context.getString(R.string.data_permission_create),
                context.getString(R.string.data_permission_delete),
                context.getString(R.string.data_permission_share),
                context.getString(R.string.data_permission_all)
            )
        }
    }
}
