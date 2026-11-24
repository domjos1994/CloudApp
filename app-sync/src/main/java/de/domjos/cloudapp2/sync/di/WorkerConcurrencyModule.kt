/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

@file:Suppress("unused")

package de.domjos.cloudapp2.sync.di

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import de.domjos.cloudapp2.sync.annotations.CalDavSemaphore
import de.domjos.cloudapp2.sync.annotations.CarDavSemaphore
import de.domjos.cloudapp2.sync.annotations.ChatSemaphore
import de.domjos.cloudapp2.sync.annotations.LocalSemaphore
import de.domjos.cloudapp2.sync.annotations.NoteSemaphore
import de.domjos.cloudapp2.sync.annotations.NotificationsSemaphore
import jakarta.inject.Singleton
import kotlinx.coroutines.sync.Semaphore

@Module
@InstallIn(SingletonComponent::class)
object WorkerConcurrencyModule {

    @Provides
    @Singleton
    @CalDavSemaphore
    fun provideCalDavSemaphore(): Semaphore = Semaphore(permits = 1)

    @Provides
    @Singleton
    @CarDavSemaphore
    fun provideCarDavSemaphore(): Semaphore = Semaphore(permits = 1)

    @Provides
    @Singleton
    @NoteSemaphore
    fun provideNoteSemaphore(): Semaphore = Semaphore(permits = 1)

    @Provides
    @Singleton
    @NotificationsSemaphore
    fun provideNotificationsSemaphore(): Semaphore = Semaphore(permits = 1)

    @Provides
    @Singleton
    @ChatSemaphore
    fun provideChatSemaphore(): Semaphore = Semaphore(permits = 1)

    @Provides
    @Singleton
    @LocalSemaphore
    fun provideLocalSemaphore(): Semaphore = Semaphore(permits = 1)
}