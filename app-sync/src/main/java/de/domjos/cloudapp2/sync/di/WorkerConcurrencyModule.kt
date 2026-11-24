/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.sync.di

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import de.domjos.cloudapp2.sync.annotations.SyncSemaphore
import jakarta.inject.Singleton
import kotlinx.coroutines.sync.Semaphore

@Module
@InstallIn(SingletonComponent::class)
object WorkerConcurrencyModule {

    @Provides
    @Singleton
    @SyncSemaphore
    fun provideSyncSemaphore(): Semaphore = Semaphore(permits = 1)
}