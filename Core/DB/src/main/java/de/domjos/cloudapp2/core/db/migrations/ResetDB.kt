/*
 * Copyright (c) 2025 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.db.migrations

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

open class ResetDB(start: Int, end: Int) : Migration(start, end) {

    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("DELETE FROM addresses")
        db.execSQL("DELETE FROM calendarEvents")
        db.execSQL("DELETE FROM contacts")
        db.execSQL("DELETE FROM emails")
        db.execSQL("DELETE FROM phones")
        db.execSQL("DELETE FROM todoItems")
        db.execSQL("DELETE FROM groups")
    }
}