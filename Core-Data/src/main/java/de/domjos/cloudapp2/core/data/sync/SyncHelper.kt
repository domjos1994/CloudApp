/*
 * Copyright (c) 2025 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.data.sync

import de.domjos.cloudapp2.core.db.dao.GroupDAO
import de.domjos.cloudapp2.core.db.model.Group
import de.domjos.cloudapp2.core.dav.model.Group as DavGroup

fun addOrUpdateGroup(group: DavGroup, dbGroups: List<Group>, groupDAO: GroupDAO, replace: (oldId: Long, newId: Long) -> Unit, type: String, authId: Long): List<Group> {
    var newGroups = mutableListOf<Group>()

    var dbGroup = dbGroups.find { it.name == group.name }
    if(dbGroup != null) {
        dbGroup.color = group.color
        dbGroup.label = group.label
        dbGroup.writeContent = if(group.writeContent) 1 else 0

        if(dbGroup.type.isEmpty()) {
            val oldId = dbGroup.id
            dbGroup.id = 0
            dbGroup.type = type
            dbGroup.id = groupDAO.insert(dbGroup)
            replace(oldId, dbGroup.id)
        } else {
            dbGroup.type = type
            groupDAO.update(dbGroup)
        }
        newGroups = dbGroups.map {
            if(it.name == dbGroup.name) {
                dbGroup
            } else {
                it
            }
        }.toMutableList()
    } else {
        dbGroup = Group(
            0,
            group.name,
            group.label,
            group.color,
            if(group.writeContent) 1 else 0,
            path = group.path,
            authId = authId,
            type = type
        )
        dbGroup.id = groupDAO.insert(dbGroup)
        newGroups.addAll(dbGroups)
        newGroups.add(dbGroup)
    }

    return newGroups
}