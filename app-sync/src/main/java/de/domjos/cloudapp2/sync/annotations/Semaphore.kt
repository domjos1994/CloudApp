/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.sync.annotations

import jakarta.inject.Qualifier

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class CalDavSemaphore

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class CarDavSemaphore

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class NoteSemaphore

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class NotificationsSemaphore

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class ChatSemaphore

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class LocalSemaphore