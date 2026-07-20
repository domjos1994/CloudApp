/*
 * Copyright (c) 2025 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.db.migrations

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

open class MigrateEntitiesToGroup(start: Int, end: Int) : Migration(start, end) {


    override fun migrate(db: SupportSQLiteDatabase) {

        // create group table
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS groups(" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL," +
                    "name TEXT NOT NULL NULL," +
                    "label TEXT NOT NULL DEFAULT ''," +
                    "color TEXT NOT NULL DEFAULT ''," +
                    "writeContent Integer NOT NULL DEFAULT 0" +
                ")"
        )

        /************************************/
        /* CalendarEvents                   */
        /************************************/

        // create new table for calendar events
        db.execSQL(
            "CREATE TABLE calendarEventsNew(" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL," +
                "uid TEXT NOT NULL DEFAULT ''," +
                "stringFrom TEXT NOT NULL DEFAULT ''," +
                "stringTo TEXT NOT NULL DEFAULT ''," +
                "title TEXT NOT NULL," +
                "location TEXT NOT NULL DEFAULT ''," +
                "description TEXT NOT NULL DEFAULT ''," +
                "confirmation TEXT NOT NULL DEFAULT ''," +
                "categories TEXT NOT NULL DEFAULT ''," +
                "recurrence TEXT NOT NULL DEFAULT ''," +
                "attachmentPathServer TEXT DEFAULT ''," +
                "attachmentPathLocal TEXT DEFAULT ''," +
                "path TEXT NOT NULL DEFAULT ''," +
                "deleted INTEGER NOT NULL DEFAULT 0," +
                "eventId TEXT NOT NULL DEFAULT ''," +
                "lastUpdatedEventPhone INTEGER NOT NULL DEFAULT -1," +
                "lastUpdatedEventServer INTEGER NOT NULL DEFAULT -1," +
                "lastUpdatedEventApp INTEGER DEFAULT -1," +
                "authId INTEGER NOT NULL DEFAULT 0," +
                "groupId INTEGER NOT NULL DEFAULT 0," +
                "FOREIGN KEY (authId) REFERENCES authentications(id)," +
                "FOREIGN KEY (groupId) REFERENCES groups(id)" +
            ")"
        )

        // fill group table and add data to map
        var oldCursor = db.query("SELECT DISTINCT calendar FROM calendarEvents WHERE calendar IS NOT NULL")
        var oldToGroupIdMap = mutableMapOf<String, Long>()
        oldCursor.use { cursor ->
            while (cursor.moveToNext()) {
                val calendarName = cursor.getString(cursor.getColumnIndexOrThrow("calendar"))

                // Check if group already exists
                val groupIdCursor = db.query("SELECT `id` FROM `groups` WHERE `name`=?", arrayOf(calendarName))
                var groupId: Long = -1

                if (groupIdCursor.moveToFirst()) {
                    groupId = groupIdCursor.getLong(groupIdCursor.getColumnIndexOrThrow("id"))
                } else {
                    // Group doesn't exist, insert it
                    db.execSQL("INSERT INTO `groups`(`name`) VALUES(?)", arrayOf(calendarName))
                    val lastInsertIdCursor = db.query("SELECT last_insert_rowid()")
                    lastInsertIdCursor.use { idCursor ->
                        if (idCursor.moveToFirst()) {
                            groupId = idCursor.getLong(0)
                        }
                    }
                }
                groupIdCursor.close() // Close cursor after use

                oldToGroupIdMap[calendarName] = groupId
            }
        }

        // fill old data to new table
        oldCursor = db.query("SELECT * FROM calendarEvents WHERE authId!=0 AND calendar IS NOT NULL")
        oldCursor.use { cursor ->

            while(cursor.moveToNext()) {
                // load old data
                val id = cursor.getInt(cursor.getColumnIndexOrThrow("id"))
                val uid = cursor.getString(cursor.getColumnIndexOrThrow("uid"))
                val stringFrom = cursor.getString(cursor.getColumnIndexOrThrow("string_from"))
                val stringTo = cursor.getString(cursor.getColumnIndexOrThrow("string_to"))
                val title = cursor.getString(cursor.getColumnIndexOrThrow("title"))
                val location = cursor.getString(cursor.getColumnIndexOrThrow("location"))
                val description = cursor.getString(cursor.getColumnIndexOrThrow("description"))
                val confirmation = cursor.getString(cursor.getColumnIndexOrThrow("confirmation"))
                val categories = cursor.getString(cursor.getColumnIndexOrThrow("categories"))
                val recurrence = cursor.getString(cursor.getColumnIndexOrThrow("recurrence"))
                val attachmentPathServer = cursor.getString(cursor.getColumnIndexOrThrow("attachment_path_server"))
                val attachmentPathLocal = cursor.getString(cursor.getColumnIndexOrThrow("attachment_path_local"))
                val path = cursor.getString(cursor.getColumnIndexOrThrow("path"))
                val deleted = cursor.getString(cursor.getColumnIndexOrThrow("deleted"))
                val eventId = cursor.getString(cursor.getColumnIndexOrThrow("eventId"))
                val lastUpdatedEventPhone = cursor.getInt(cursor.getColumnIndexOrThrow("lastUpdatedEventPhone"))
                val lastUpdatedEventServer = cursor.getInt(cursor.getColumnIndexOrThrow("lastUpdatedEventServer"))
                val lastUpdatedEventApp = cursor.getInt(cursor.getColumnIndexOrThrow("lastUpdatedEventApp"))
                val authId = cursor.getInt(cursor.getColumnIndexOrThrow("authId"))
                val calendar = cursor.getString(cursor.getColumnIndexOrThrow("calendar"))
                val groupId = oldToGroupIdMap[calendar]


                db.execSQL(
                    "INSERT INTO calendarEventsNew(id, uid, stringFrom, stringTo, title, location," +
                            "description, confirmation, categories, recurrence, attachmentPathServer, " +
                            "attachmentPathLocal, path, deleted, eventId, " +
                            "lastUpdatedEventPhone, lastUpdatedEventServer, lastUpdatedEventApp, authId, groupId" +
                            ") VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)",
                    arrayOf<Any?>(
                        id, uid, stringFrom, stringTo, title, location, description, confirmation,
                        categories, recurrence, attachmentPathServer, attachmentPathLocal, path,
                        deleted, eventId, lastUpdatedEventPhone, lastUpdatedEventServer,
                        lastUpdatedEventApp, authId, groupId
                    )
                )
            }
        }

        // replace old table with new one
        db.execSQL("DROP TABLE calendarEvents")
        db.execSQL("ALTER TABLE calendarEventsNew RENAME TO calendarEvents")

        /************************************/
        /* Contacts                         */
        /************************************/

        // create new table for contacts
        db.execSQL(
            "CREATE TABLE contactsNew(" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL," +
                "uid TEXT DEFAULT ''," +
                "suffix TEXT DEFAULT ''," +
                "prefix TEXT DEFAULT ''," +
                "givenName TEXT NOT NULL," +
                "familyName TEXT DEFAULT ''," +
                "additional TEXT DEFAULT ''," +
                "birthDay INTEGER DEFAULT null," +
                "organization TEXT DEFAULT ''," +
                "photo BLOB DEFAULT null," +
                "path TEXT DEFAULT ''," +
                "deleted INTEGER NOT NULL DEFAULT 0," +
                "contactId TEXT DEFAULT ''," +
                "lastUpdatedContactPhone INTEGER DEFAULT -1," +
                "lastUpdatedContactServer INTEGER DEFAULT -1," +
                "lastUpdatedContactApp INTEGER DEFAULT -1," +
                "authId INTEGER NOT NULL DEFAULT 0," +
                "groupId INTEGER NOT NULL DEFAULT 0," +
                "FOREIGN KEY (authId) REFERENCES authentications(id)," +
                "FOREIGN KEY (groupId) REFERENCES groups(id)" +
            ")"
        )

        // fill group table and add data to map
        oldCursor = db.query("SELECT DISTINCT addressBook FROM contacts WHERE addressBook IS NOT NULL")
        oldToGroupIdMap = mutableMapOf()
        oldCursor.use { cursor ->
            while (cursor.moveToNext()) {
                val addressBookName = cursor.getString(cursor.getColumnIndexOrThrow("addressBook"))

                // Check if group already exists
                val groupIdCursor = db.query("SELECT `id` FROM `groups` WHERE `name`=?", arrayOf(addressBookName))
                var groupId: Long = -1

                if (groupIdCursor.moveToFirst()) {
                    groupId = groupIdCursor.getLong(groupIdCursor.getColumnIndexOrThrow("id"))
                } else {
                    // Group doesn't exist, insert it
                    db.execSQL("INSERT INTO `groups`(`name`) VALUES(?)", arrayOf(addressBookName))
                    val lastInsertIdCursor = db.query("SELECT last_insert_rowid()")
                    lastInsertIdCursor.use { idCursor ->
                        if (idCursor.moveToFirst()) {
                            groupId = idCursor.getLong(0)
                        }
                    }
                }
                groupIdCursor.close() // Close cursor after use

                oldToGroupIdMap[addressBookName] = groupId
            }
        }

        // fill old data to new table
        oldCursor = db.query("SELECT * FROM contacts WHERE authId!=0 AND addressBook IS NOT NULL")
        oldCursor.use { cursor ->

            while(cursor.moveToNext()) {
                // load old data
                val id = cursor.getInt(cursor.getColumnIndexOrThrow("id"))
                val uid = cursor.getString(cursor.getColumnIndexOrThrow("uid"))
                val prefix = cursor.getString(cursor.getColumnIndexOrThrow("prefix"))
                val suffix = cursor.getString(cursor.getColumnIndexOrThrow("suffix"))
                val givenName = cursor.getString(cursor.getColumnIndexOrThrow("givenName"))
                val familyName = cursor.getString(cursor.getColumnIndexOrThrow("familyName"))
                val additional = cursor.getString(cursor.getColumnIndexOrThrow("additional"))
                val birthDay= cursor.getString(cursor.getColumnIndexOrThrow("birthDay"))
                val organization = cursor.getString(cursor.getColumnIndexOrThrow("organization"))
                val photo = cursor.getBlob(cursor.getColumnIndexOrThrow("photo"))
                val path = cursor.getString(cursor.getColumnIndexOrThrow("path"))
                val deleted = cursor.getString(cursor.getColumnIndexOrThrow("deleted"))
                val contactId = cursor.getString(cursor.getColumnIndexOrThrow("contactId"))
                val lastUpdatedContactPhone = cursor.getInt(cursor.getColumnIndexOrThrow("lastUpdatedContactPhone"))
                val lastUpdatedContactServer = cursor.getInt(cursor.getColumnIndexOrThrow("lastUpdatedContactServer"))
                val lastUpdatedContactApp = cursor.getInt(cursor.getColumnIndexOrThrow("lastUpdatedContactApp"))
                val authId = cursor.getInt(cursor.getColumnIndexOrThrow("authId"))
                val addressBook = cursor.getString(cursor.getColumnIndexOrThrow("addressBook"))
                val groupId = oldToGroupIdMap[addressBook]


                db.execSQL(
                    "INSERT INTO contactsNew(id, uid, prefix, suffix, familyName, givenName," +
                            "additional, birthDay, organization, photo, path, deleted, " +
                            "contactId, lastUpdatedContactPhone, lastUpdatedContactServer, " +
                            "lastUpdatedContactApp, authId, groupId" +
                            ") VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)",
                    arrayOf(
                        id, uid, prefix, suffix, familyName, givenName, additional, birthDay,
                        organization, photo, path,
                        deleted, contactId, lastUpdatedContactPhone, lastUpdatedContactServer,
                        lastUpdatedContactApp, authId, groupId
                    )
                )
            }
        }

        // fill group table and add data to map
        oldCursor = db.query("SELECT DISTINCT uid, id FROM contacts WHERE uid IS NOT NULL")
        oldToGroupIdMap = mutableMapOf()
        oldCursor.use { cursor ->
            while (cursor.moveToNext()) {
                val uid = cursor.getString(cursor.getColumnIndexOrThrow("uid"))
                val id = cursor.getLong(cursor.getColumnIndexOrThrow("id"))

                oldToGroupIdMap[uid] = id
            }
        }

        // phones
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS phonesNew(" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL," +
                "uid TEXT NOT NULL DEFAULT ''," +
                "contactId INTEGER NOT NULL," +
                "value TEXT NOT NULL," +
                "types TEXT NOT NULL DEFAULT ''" +
            ")"
        )

        // fill old data to new table
        oldCursor = db.query("SELECT * FROM phones WHERE value IS NOT NULL")
        oldCursor.use { cursor ->
            while (cursor.moveToNext()) {
                val contactId = cursor.getString(cursor.getColumnIndexOrThrow("contactId"))
                val value = cursor.getString(cursor.getColumnIndexOrThrow("value"))
                val types = cursor.getString(cursor.getColumnIndexOrThrow("types"))

                db.execSQL(
                    "INSERT INTO phonesNew(uid, contactId, value, types) VALUES(?,?,?,?)",
                    arrayOf<Any?>(contactId, oldToGroupIdMap[contactId], value, types)
                )
            }
        }

        // replace old table with new one
        db.execSQL("DROP TABLE phones")
        db.execSQL("ALTER TABLE phonesNew RENAME TO phones")


        // emails
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS emailsNew(" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL," +
                "uid TEXT NOT NULL DEFAULT ''," +
                "contactId INTEGER NOT NULL," +
                "value TEXT NOT NULL" +
            ")"
        )

        // fill old data to new table
        oldCursor = db.query("SELECT * FROM emails WHERE value IS NOT NULL")
        oldCursor.use { cursor ->
            while (cursor.moveToNext()) {
                val contactId = cursor.getString(cursor.getColumnIndexOrThrow("contactId"))
                val value = cursor.getString(cursor.getColumnIndexOrThrow("value"))

                db.execSQL(
                    "INSERT INTO emailsNew(uid, contactId, value) VALUES(?,?,?)",
                    arrayOf<Any?>(contactId, oldToGroupIdMap[contactId], value)
                )
            }
        }

        // replace old table with new one
        db.execSQL("DROP TABLE emails")
        db.execSQL("ALTER TABLE emailsNew RENAME TO emails")


        // addresses
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS addressesNew(" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL," +
                "uid TEXT NOT NULL," +
                "contactId INTEGER NOT NULL," +
                "types TEXT NOT NULL," +
                "postOfficeAddress TEXT DEFAULT ''," +
                "extendedAddress TEXT DEFAULT ''," +
                "street TEXT NOT NULL," +
                "locality TEXT DEFAULT ''," +
                "region TEXT," +
                "postalCode TEXT DEFAULT ''," +
                "country TEXT" +
            ")"
        )

        // fill old data to new table
        oldCursor = db.query("SELECT * FROM addresses WHERE street IS NOT NULL")
        oldCursor.use { cursor ->
            while (cursor.moveToNext()) {
                val contactId = cursor.getString(cursor.getColumnIndexOrThrow("contactId"))
                val types = cursor.getString(cursor.getColumnIndexOrThrow("types"))
                val postOfficeAddress = cursor.getString(cursor.getColumnIndexOrThrow("postOfficeAddress"))
                val extendedAddress = cursor.getString(cursor.getColumnIndexOrThrow("extendedAddress"))
                val street = cursor.getString(cursor.getColumnIndexOrThrow("street"))
                val locality = cursor.getString(cursor.getColumnIndexOrThrow("locality"))
                val region = cursor.getString(cursor.getColumnIndexOrThrow("region"))
                val postalCode = cursor.getString(cursor.getColumnIndexOrThrow("postalCode"))
                val country = cursor.getString(cursor.getColumnIndexOrThrow("country"))

                db.execSQL(
                    "INSERT INTO addressesNew(uid, contactId, types, postOfficeAddress, extendedAddress, street, locality, region, postalCode, country) " +
                        "VALUES(?,?,?,?,?,?,?,?,?,?)",
                    arrayOf<Any?>(contactId, oldToGroupIdMap[contactId], types, postOfficeAddress, extendedAddress, street, locality, region, postalCode, country)
                )
            }
        }

        // replace old table with new one
        db.execSQL("DROP TABLE addresses")
        db.execSQL("ALTER TABLE addressesNew RENAME TO addresses")

        // replace old table with new one
        db.execSQL("DROP TABLE contacts")
        db.execSQL("ALTER TABLE contactsNew RENAME TO contacts")


        /************************************/
        /* ToDoItems                        */
        /************************************/

        // create new table for contacts
        db.execSQL(
            "CREATE TABLE todoItemsNew(" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL," +
                "uid TEXT NOT NULL DEFAULT ''," +
                "summary TEXT NOT NULL DEFAULT ''," +
                "start INTEGER DEFAULT null," +
                "end INTEGER DEFAULT null," +
                "status TEXT NOT NULL DEFAULT 'IN-PROCESS'," +
                "completed INTEGER NOT NULL DEFAULT 0," +
                "priority INTEGER NOT NULL DEFAULT 4," +
                "location TEXT DEFAULT ''," +
                "url TEXT DEFAULT ''," +
                "categories TEXT DEFAULT ''," +
                "checked INTEGER NOT NULL DEFAULT false," +
                "path TEXT DEFAULT ''," +
                "deleted INTEGER NOT NULL DEFAULT 0," +
                "lastUpdatedEventPhone INTEGER NOT NULL DEFAULT -1," +
                "lastUpdatedEventServer INTEGER NOT NULL DEFAULT -1," +
                "lastUpdatedEventApp INTEGER NOT NULL DEFAULT -1," +
                "authId INTEGER NOT NULL DEFAULT 0," +
                "groupId INTEGER NOT NULL DEFAULT 0," +
                "FOREIGN KEY (authId) REFERENCES authentications(id)," +
                "FOREIGN KEY (groupId) REFERENCES groups(id)" +
            ")"
        )

        // fill group table and add data to map
        oldCursor = db.query("SELECT DISTINCT list_uid, list_name, list_color FROM todoItems WHERE list_name IS NOT NULL")
        oldToGroupIdMap = mutableMapOf()
        oldCursor.use { cursor ->
            while (cursor.moveToNext()) {
                val listUid = cursor.getString(cursor.getColumnIndexOrThrow("list_uid"))
                val listName = cursor.getString(cursor.getColumnIndexOrThrow("list_name"))
                val listColor = cursor.getString(cursor.getColumnIndexOrThrow("list_color"))

                // Check if group already exists
                val groupIdCursor = db.query("SELECT `id` FROM `groups` WHERE `name`=?", arrayOf(listUid))
                var groupId: Long = -1

                if (groupIdCursor.moveToFirst()) {
                    groupId = groupIdCursor.getLong(groupIdCursor.getColumnIndexOrThrow("id"))
                } else {
                    // Group doesn't exist, insert it
                    db.execSQL("INSERT INTO `groups`(`name`, label, color) VALUES(?,?,?)", arrayOf(listUid, listName, listColor))
                    val lastInsertIdCursor = db.query("SELECT last_insert_rowid()")
                    lastInsertIdCursor.use { idCursor ->
                        if (idCursor.moveToFirst()) {
                            groupId = idCursor.getLong(0)
                        }
                    }
                }
                groupIdCursor.close() // Close cursor after use

                oldToGroupIdMap[listName] = groupId
            }
        }

        // fill old data to new table
        oldCursor = db.query("SELECT * FROM todoItems WHERE authId!=0 AND list_uid IS NOT NULL")
        oldCursor.use { cursor ->

            while(cursor.moveToNext()) {
                // load old data
                val id = cursor.getInt(cursor.getColumnIndexOrThrow("id"))
                val uid = cursor.getString(cursor.getColumnIndexOrThrow("uid"))
                val summary = cursor.getString(cursor.getColumnIndexOrThrow("summary"))
                val start = cursor.getString(cursor.getColumnIndexOrThrow("start"))
                val end = cursor.getString(cursor.getColumnIndexOrThrow("end"))
                val status = cursor.getString(cursor.getColumnIndexOrThrow("status"))
                val completed = cursor.getInt(cursor.getColumnIndexOrThrow("completed"))
                val priority = cursor.getInt(cursor.getColumnIndexOrThrow("priority"))
                val location = cursor.getString(cursor.getColumnIndexOrThrow("location"))
                val url = cursor.getString(cursor.getColumnIndexOrThrow("url"))
                val categories = cursor.getString(cursor.getColumnIndexOrThrow("categories"))
                val checked = cursor.getInt(cursor.getColumnIndexOrThrow("checked"))
                val path = cursor.getString(cursor.getColumnIndexOrThrow("path"))
                val deleted = cursor.getInt(cursor.getColumnIndexOrThrow("deleted"))
                val lastUpdatedEventPhone = cursor.getInt(cursor.getColumnIndexOrThrow("lastUpdatedEventPhone"))
                val lastUpdatedEventServer = cursor.getInt(cursor.getColumnIndexOrThrow("lastUpdatedEventServer"))
                val lastUpdatedEventApp = cursor.getInt(cursor.getColumnIndexOrThrow("lastUpdatedEventApp"))
                val authId = cursor.getInt(cursor.getColumnIndexOrThrow("authId"))
                val listUid = cursor.getString(cursor.getColumnIndexOrThrow("list_name"))
                val groupId = oldToGroupIdMap[listUid]


                db.execSQL(
                    "INSERT INTO todoItemsNew(id, uid, summary, start, end, status," +
                            "completed, priority, location, url, categories, checked, path, deleted, " +
                            "lastUpdatedEventPhone, lastUpdatedEventServer, " +
                            "lastUpdatedEventApp, authId, groupId" +
                            ") VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)",
                    arrayOf<Any?>(
                        id, uid, summary, start, end, status, completed, priority,
                        location, url, categories, checked,
                        path, deleted, lastUpdatedEventPhone, lastUpdatedEventServer,
                        lastUpdatedEventApp, authId, groupId
                    )
                )
            }
        }

        // replace old table with new one
        db.execSQL("DROP TABLE todoItems")
        db.execSQL("ALTER TABLE todoItemsNew RENAME TO todoItems")
    }
}