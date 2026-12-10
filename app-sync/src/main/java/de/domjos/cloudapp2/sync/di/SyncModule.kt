/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.sync.di

import android.content.Context
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import de.domjos.cloudapp2.core.db.dao.AuthenticationDAO
import de.domjos.cloudapp2.core.db.dao.CalendarEventDAO
import de.domjos.cloudapp2.core.db.dao.ContactDAO
import de.domjos.cloudapp2.core.db.dao.GroupDAO
import de.domjos.cloudapp2.core.db.dao.ToDoItemDAO
import de.domjos.cloudapp2.sync.repositories.AlarmManagerRepository
import de.domjos.cloudapp2.sync.repositories.LocalAccountRepository
import de.domjos.cloudapp2.sync.repositories.LocalCalendarRepository
import de.domjos.cloudapp2.sync.repositories.LocalContactsRepository
import de.domjos.cloudapp2.sync.repositories.WorkManagerRepository

@Module
@InstallIn(SingletonComponent::class)
class SyncModule {

    @Provides
    fun provideWorkManagerRepository(
        @ApplicationContext context: Context
    ): WorkManagerRepository {
        return WorkManagerRepository(context)
    }

    @Provides
    fun provideAlarmManagerRepository(
        @ApplicationContext context: Context,
        authenticationDAO: AuthenticationDAO,
        calendarEventDAO: CalendarEventDAO,
        toDoItemDAO: ToDoItemDAO
    ): AlarmManagerRepository {
        return AlarmManagerRepository(context, authenticationDAO, calendarEventDAO, toDoItemDAO)
    }

    @Provides
    fun provideLocalAccountRepository(
        @ApplicationContext context: Context,
        authenticationDAO: AuthenticationDAO
    ): LocalAccountRepository {
        return LocalAccountRepository(context, authenticationDAO)
    }

    @Provides
    fun provideLocalCalendarRepository(
        @ApplicationContext context: Context,
        authenticationDAO: AuthenticationDAO,
        groupDAO: GroupDAO,
        calendarEventDAO: CalendarEventDAO
    ): LocalCalendarRepository {
        return LocalCalendarRepository(context, authenticationDAO, groupDAO, calendarEventDAO)
    }

    @Provides
    fun provideLocalContactsRepository(
        @ApplicationContext context: Context,
        authenticationDAO: AuthenticationDAO,
        groupDAO: GroupDAO,
        contactDAO: ContactDAO
    ): LocalContactsRepository {
        return LocalContactsRepository(context, authenticationDAO, groupDAO, contactDAO)
    }
}