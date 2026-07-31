/*
 * Copyright (c) 2024 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.dav.model

data class Group(var name: String, var label: String, var path: String = "", var pathContacts: String = "", var color: String = "") {
    var write = false
    var writeContent = false
    var isToDo = false
    var isEvent = false
    var isContact = false
    var isDeleted = false
}