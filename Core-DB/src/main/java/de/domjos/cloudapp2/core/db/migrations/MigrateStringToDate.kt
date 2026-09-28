/*
 * Copyright (c) 2025 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.db.migrations

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import java.text.SimpleDateFormat
import java.util.Locale

open class MigrateStringToDate(start: Int, end: Int) : Migration(start, end) {


    override fun migrate(db: SupportSQLiteDatabase) {
        /************************************/
        /* CalendarEvents                   */
        /************************************/

        // create new table for calendar events
        db.execSQL(
            "CREATE TABLE calendarEventsNew(" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL," +
                "uid TEXT NOT NULL DEFAULT ''," +
                "`from` INTEGER NOT NULL," +
                "`to` INTEGER NOT NULL," +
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

        val sdf = SimpleDateFormat("yyyyMMdd", Locale.getDefault())

        // fill old data to new table
        val oldCursor = db.query("SELECT * FROM calendarEvents WHERE authId!=0 and groupId!=0")
        oldCursor.use { cursor ->

            while(cursor.moveToNext()) {
                // load old data
                val id = cursor.getInt(cursor.getColumnIndexOrThrow("id"))
                val uid = cursor.getString(cursor.getColumnIndexOrThrow("uid"))
                val stringFrom = cursor.getString(cursor.getColumnIndexOrThrow("stringFrom"))
                val stringTo = cursor.getString(cursor.getColumnIndexOrThrow("stringTo"))
                val title = cursor.getString(cursor.getColumnIndexOrThrow("title"))
                val location = cursor.getString(cursor.getColumnIndexOrThrow("location"))
                val description = cursor.getString(cursor.getColumnIndexOrThrow("description"))
                val confirmation = cursor.getString(cursor.getColumnIndexOrThrow("confirmation"))
                val categories = cursor.getString(cursor.getColumnIndexOrThrow("categories"))
                val recurrence = cursor.getString(cursor.getColumnIndexOrThrow("recurrence"))
                val attachmentPathServer = cursor.getString(cursor.getColumnIndexOrThrow("attachmentPathServer"))
                val attachmentPathLocal = cursor.getString(cursor.getColumnIndexOrThrow("attachmentPathLocal"))
                val path = cursor.getString(cursor.getColumnIndexOrThrow("path"))
                val deleted = cursor.getString(cursor.getColumnIndexOrThrow("deleted"))
                val eventId = cursor.getString(cursor.getColumnIndexOrThrow("eventId"))
                val lastUpdatedEventPhone = cursor.getInt(cursor.getColumnIndexOrThrow("lastUpdatedEventPhone"))
                val lastUpdatedEventServer = cursor.getInt(cursor.getColumnIndexOrThrow("lastUpdatedEventServer"))
                val lastUpdatedEventApp = cursor.getInt(cursor.getColumnIndexOrThrow("lastUpdatedEventApp"))
                val authId = cursor.getInt(cursor.getColumnIndexOrThrow("authId"))
                val groupId = cursor.getString(cursor.getColumnIndexOrThrow("groupId"))


                db.execSQL(
                    "INSERT INTO calendarEventsNew(id, uid, `from`, `to`, title, location," +
                            "description, confirmation, categories, recurrence, attachmentPathServer, " +
                            "attachmentPathLocal, path, deleted, eventId, " +
                            "lastUpdatedEventPhone, lastUpdatedEventServer, lastUpdatedEventApp, authId, groupId" +
                            ") VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)",
                    arrayOf<Any?>(
                        id, uid, sdf.parse(stringFrom), sdf.parse(stringTo), title,
                        location, description, confirmation,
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
    }
}