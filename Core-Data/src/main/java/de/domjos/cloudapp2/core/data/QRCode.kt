/*
 * Copyright (c) 2025 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.data

class QRCode(code: String) {
    var name: String = ""
    var url: String = ""
    var user: String = ""
    var pwd: String = ""
    var isValidTitle = false
    var isValidUrl = false

    init {
        val regex = "nc://login/user:(?<user>\\w*)&password:(?<password>.*)&server:(?<server>.*)".toRegex()
        if(regex.matches(code)) {
            val match = regex.find(code)
            name = ""
            isValidTitle = false
            url = match!!.groups["server"]!!.value
            isValidUrl = true
            user = match.groups["user"]!!.value
            pwd = match.groups["password"]!!.value
        } else {
            val items = code.split(";")
            if (items.size == 4) {
                name = items[0].trim()
                isValidTitle = true
                url = items[0].trim()
                isValidUrl = true
                user = items[0].trim()
                pwd = items[0].trim()
            }
        }
    }

}