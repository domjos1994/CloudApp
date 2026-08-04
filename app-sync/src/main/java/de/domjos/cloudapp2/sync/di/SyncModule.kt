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
import dagger.hilt.components.SingletonComponent
import de.domjos.cloudapp2.core.db.dao.AuthenticationDAO
import de.domjos.cloudapp2.sync.repositories.LocalAccountRepository

@Module
@InstallIn(SingletonComponent::class)
class SyncModule {

    @Provides
    fun provideLocalAccountRepository(context: Context, authenticationDAO: AuthenticationDAO): LocalAccountRepository {
        return LocalAccountRepository(context, authenticationDAO)
    }
}