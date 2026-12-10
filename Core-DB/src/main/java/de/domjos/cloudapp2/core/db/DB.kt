/*
 * Copyright (c) 2024 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.db

import android.content.Context
import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.DeleteTable
import androidx.room.DeleteColumn
import androidx.room.RenameColumn
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.AutoMigrationSpec
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import de.domjos.cloudapp2.core.db.converters.AddressTypeConverter
import de.domjos.cloudapp2.core.db.converters.DateConverter
import de.domjos.cloudapp2.core.db.converters.ListConverter
import de.domjos.cloudapp2.core.db.converters.PhoneTypeConverter
import de.domjos.cloudapp2.core.db.converters.ToDoStatusConverter
import de.domjos.cloudapp2.core.db.dao.AuthenticationDAO
import de.domjos.cloudapp2.core.db.dao.BookmarkDAO
import de.domjos.cloudapp2.core.db.dao.CalendarEventDAO
import de.domjos.cloudapp2.core.db.dao.ContactDAO
import de.domjos.cloudapp2.core.db.dao.DataDao
import de.domjos.cloudapp2.core.db.dao.GroupDAO
import de.domjos.cloudapp2.core.db.dao.LogDAO
import de.domjos.cloudapp2.core.db.dao.NoteDAO
import de.domjos.cloudapp2.core.db.dao.NotificationDao
import de.domjos.cloudapp2.core.db.dao.ToDoItemDAO
import de.domjos.cloudapp2.core.db.migrations.MigrateEntitiesToGroup
import de.domjos.cloudapp2.core.db.migrations.MigrateStringToDate
import de.domjos.cloudapp2.core.db.migrations.ResetDB
import de.domjos.cloudapp2.core.db.model.Authentication
import de.domjos.cloudapp2.core.db.model.Group
import de.domjos.cloudapp2.core.db.model.Log
import de.domjos.cloudapp2.core.db.model.bookmark.Bookmark
import de.domjos.cloudapp2.core.db.model.bookmark.Folder
import de.domjos.cloudapp2.core.db.model.bookmark.FolderBookmark
import de.domjos.cloudapp2.core.db.model.calendar.CalendarEvent
import de.domjos.cloudapp2.core.db.model.contacts.Address
import de.domjos.cloudapp2.core.db.model.contacts.Contact
import de.domjos.cloudapp2.core.db.model.contacts.Email
import de.domjos.cloudapp2.core.db.model.contacts.Phone
import de.domjos.cloudapp2.core.db.model.data.Item
import de.domjos.cloudapp2.core.db.model.notes.Note
import de.domjos.cloudapp2.core.db.model.notifications.Action
import de.domjos.cloudapp2.core.db.model.notifications.Notification
import de.domjos.cloudapp2.core.db.model.todo.ToDoItem

@Database(
    entities = [
        Authentication::class, CalendarEvent::class,
        Contact::class, Address::class, Phone::class, Email::class,
        ToDoItem::class, Log::class, Group::class, Note::class,
        Notification::class, Action::class, Item::class,
        Bookmark::class, Folder::class, FolderBookmark::class
   ],
    version = 59,
    autoMigrations = [
        AutoMigration(1, 2),
        AutoMigration(2, 3),
        AutoMigration(3, 4),
        AutoMigration(4, 5),
        AutoMigration(5, 6),
        AutoMigration(6, 7),
        AutoMigration(7, 8),
        AutoMigration(8, 9),
        AutoMigration(9, 10),
        AutoMigration(10, 11),
        AutoMigration(11, 12),
        AutoMigration(12, 13, DeleteDataItem::class),
        AutoMigration(13, 14),
        AutoMigration(14, 15),
        AutoMigration(15, 16),
        AutoMigration(16, 17),
        AutoMigration(17, 18),
        AutoMigration(18, 19),
        AutoMigration(19, 20, DeleteEventFromTo::class),
        AutoMigration(20, 21),
        AutoMigration(21, 22),
        AutoMigration(22, 23),
        AutoMigration(23, 24),
        AutoMigration(24, 25),
        AutoMigration(25, 26),
        AutoMigration(26, 27),
        AutoMigration(27, 28),
        AutoMigration(28, 29),
        AutoMigration(29, 30, RenameDeleteAttachment::class),
        AutoMigration(31, 32),
        AutoMigration(32, 33),
        AutoMigration(33, 34),
        AutoMigration(34, 35),
        AutoMigration(35, 36),
        AutoMigration(37, 38),
        AutoMigration(38, 39),
        AutoMigration(39, 40),
        AutoMigration(40, 41),
        AutoMigration(42, 43),
        AutoMigration(43, 44),
        AutoMigration(44, 45),
        AutoMigration(45, 46),
        AutoMigration(46, 47),
        AutoMigration(49, 50),
        AutoMigration(51, 52),
        AutoMigration(52, 53, DeleteUnUsedAuthenticationColumns::class),
        AutoMigration(54, 55),
        AutoMigration(55, 56),
        AutoMigration(56, 57),
        AutoMigration(58, 59),
    ]
)
@TypeConverters(
    DateConverter::class,
    AddressTypeConverter::class,
    PhoneTypeConverter::class,
    ToDoStatusConverter::class,
    ListConverter::class
)
abstract class DB : RoomDatabase() {
    abstract fun authenticationDao(): AuthenticationDAO
    abstract fun calendarEventDao(): CalendarEventDAO
    abstract fun contactDao(): ContactDAO
    abstract fun todoItemDao(): ToDoItemDAO
    abstract fun groupDao(): GroupDAO
    abstract fun logDao(): LogDAO
    abstract fun noteDao(): NoteDAO
    abstract fun notificationDao(): NotificationDao
    abstract fun dataDao(): DataDao
    abstract fun bookmarkDao(): BookmarkDAO


    companion object {
        fun newInstance(context: Context): DB {
            val migration3031 = object : MigrateEntitiesToGroup(30, 31) {}
            val migration3637 = object : MigrateStringToDate(36, 37) {}
            val migration4142 = object : ResetDB(41, 42) {}

            return Room.databaseBuilder(
                context,
                DB::class.java,
                "CloudApp"
            ).allowMainThreadQueries()
                .addMigrations(
                    migration3031,
                    migration3637,
                    migration4142,
                    DeleteEvents(),
                    DeleteEventsAndDate(),
                    DeleteAllSyncData(),
                    DeleteSyncData(53),
                    DeleteSyncData(57)
                )
                .build()
        }
    }
}

@DeleteTable("dataItems")
class DeleteDataItem : AutoMigrationSpec

@DeleteColumn("calendarEvents", "from")
@DeleteColumn("calendarEvents", "to")
class DeleteEventFromTo : AutoMigrationSpec

@RenameColumn("calendarEvents", "attachment_path", "attachment_path_server")
@DeleteColumn("calendarEvents", "attachment_data")
class RenameDeleteAttachment : AutoMigrationSpec

@DeleteColumn("authentications", "spreed")
@DeleteColumn("authentications", "notes")
@DeleteColumn("authentications", "type")
class DeleteUnUsedAuthenticationColumns : AutoMigrationSpec

class DeleteEvents : Migration(47, 48) {

    override fun migrate(db: SupportSQLiteDatabase) {
        db.truncateEvents()
        db.execSQL("ALTER TABLE `calendarEvents` DROP COLUMN `recurrenceId`")
        db.execSQL("ALTER TABLE `calendarEvents` ADD COLUMN `recurrenceId` TEXT NOT NULL DEFAULT ''")
    }
}

class DeleteEventsAndDate : Migration(48, 49) {

    override fun migrate(db: SupportSQLiteDatabase) {
        db.truncateEvents()
        db.execSQL("ALTER TABLE `calendarEvents` DROP COLUMN `recurrenceId`")
        db.execSQL("ALTER TABLE `calendarEvents` ADD COLUMN `recurrenceId` INTEGER DEFAULT null")
    }
}

class DeleteAllSyncData : Migration(50, 51) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.truncateContacts()
        db.truncateEvents()
        db.truncateTasks()
        db.execSQL("ALTER TABLE groups ADD COLUMN deleted INT NOT NULL DEFAULT 0")
    }
}

class DeleteSyncData(old: Int) : Migration(old, old + 1) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.truncateContacts()
        db.truncateEvents()
        db.truncateTasks()
    }
}

fun SupportSQLiteDatabase.truncateContacts() {
    this.execSQL("DELETE FROM addresses")
    this.execSQL("DELETE FROM emails")
    this.execSQL("DELETE FROM phones")
    this.execSQL("DELETE FROM contacts")
}

fun SupportSQLiteDatabase.truncateEvents() {
    this.execSQL("DELETE FROM `calendarEvents`")
}

fun SupportSQLiteDatabase.truncateTasks() {
    this.execSQL("DELETE FROM todoItems")
}