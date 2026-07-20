/*
 * Copyright (c) 2024 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.db.di

import android.content.Context
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import de.domjos.cloudapp2.core.db.DB
import de.domjos.cloudapp2.core.db.DB.Companion.newInstance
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
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
class DatabaseModule {

    @Provides
    @Singleton
    fun provideContext(@ApplicationContext context: Context): Context {
        return context
    }

    @Provides
    fun provideProductDao(db: DB): AuthenticationDAO {
        return db.authenticationDao()
    }

    @Provides
    fun provideCalendarEventDao(db: DB): CalendarEventDAO {
        return db.calendarEventDao()
    }

    @Provides
    fun provideContactDao(db: DB): ContactDAO {
        return db.contactDao()
    }

    @Provides
    fun provideToDoItemDao(db: DB): ToDoItemDAO {
        return db.todoItemDao()
    }

    @Provides
    fun provideGroupDao(db: DB): GroupDAO {
        return db.groupDao()
    }

    @Provides
    fun provideLogDao(db: DB): LogDAO {
        return db.logDao()
    }

    @Provides
    fun provideNoteDao(db: DB): NoteDAO {
        return db.noteDao()
    }

    @Provides
    fun provideNotificationDao(db: DB): NotificationDao {
        return db.notificationDao()
    }

    @Provides
    fun provideDataDao(db: DB): DataDao {
        return db.dataDao()
    }

    @Provides
    fun provideBookmarkDao(db: DB): BookmarkDAO {
        return db.bookmarkDao()
    }

    @Provides
    @Singleton
    fun provideAppDatabase(@ApplicationContext appContext: Context): DB {
        return newInstance(appContext)
    }
}