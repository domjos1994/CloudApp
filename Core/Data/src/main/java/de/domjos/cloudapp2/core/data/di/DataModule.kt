@file:Suppress("unused")

package de.domjos.cloudapp2.core.data.di

import android.content.Context
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import de.domjos.cloudapp2.core.data.Settings
import de.domjos.cloudapp2.core.data.repository.AuthenticationRepository
import de.domjos.cloudapp2.core.data.repository.BookmarkRepository
import de.domjos.cloudapp2.core.data.repository.CalendarRepository
import de.domjos.cloudapp2.core.data.sync.CalendarSyncRepository
import de.domjos.cloudapp2.core.data.repository.ChatRepository
import de.domjos.cloudapp2.core.data.repository.ContactRepository
import de.domjos.cloudapp2.core.data.sync.ContactSyncRepository
import de.domjos.cloudapp2.core.data.repository.DataRepository
import de.domjos.cloudapp2.core.data.repository.DavGroupRepository
import de.domjos.cloudapp2.core.data.repository.DefaultAuthenticationRepository
import de.domjos.cloudapp2.core.data.repository.DefaultBookmarkRepository
import de.domjos.cloudapp2.core.data.repository.DefaultCalendarRepository
import de.domjos.cloudapp2.core.data.repository.DefaultChatRepository
import de.domjos.cloudapp2.core.data.repository.DefaultContactRepository
import de.domjos.cloudapp2.core.data.repository.DefaultDataRepository
import de.domjos.cloudapp2.core.data.repository.DefaultDavGroupRepository
import de.domjos.cloudapp2.core.data.repository.DefaultFileSystemRepository
import de.domjos.cloudapp2.core.data.repository.DefaultGroupRepository
import de.domjos.cloudapp2.core.data.repository.DefaultNoteRepository
import de.domjos.cloudapp2.core.data.repository.DefaultNotificationRepository
import de.domjos.cloudapp2.core.data.repository.DefaultNotificationsRepository
import de.domjos.cloudapp2.core.data.repository.DefaultRoomRepository
import de.domjos.cloudapp2.core.data.repository.DefaultSearchRepository
import de.domjos.cloudapp2.core.data.repository.DefaultToDoRepository
import de.domjos.cloudapp2.core.data.repository.DefaultUserRepository
import de.domjos.cloudapp2.core.data.repository.FileSystemRepository
import de.domjos.cloudapp2.core.data.repository.GroupRepository
import de.domjos.cloudapp2.core.data.repository.NoteRepository
import de.domjos.cloudapp2.core.data.sync.NoteSyncRepository
import de.domjos.cloudapp2.core.data.repository.NotificationRepository
import de.domjos.cloudapp2.core.data.repository.NotificationsRepository
import de.domjos.cloudapp2.core.data.repository.RoomRepository
import de.domjos.cloudapp2.core.data.repository.SearchRepository
import de.domjos.cloudapp2.core.data.repository.ToDoRepository
import de.domjos.cloudapp2.core.data.repository.UserRepository
import de.domjos.cloudapp2.core.data.sync.ASyncRepository
import de.domjos.cloudapp2.core.data.sync.NotificationSyncRepository
import de.domjos.cloudapp2.core.data.sync.ToDoSyncRepository
import javax.inject.Singleton

@Module(includes = [SettingsProvider::class])
@InstallIn(SingletonComponent::class)
interface DataModule {

    @Singleton
    @Binds
    fun bindSearchRepository(
        defaultSearchRepository: DefaultSearchRepository
    ) : SearchRepository

    @Singleton
    @Binds
    fun bindDavGroupRepository(
        defaultDavGroupRepository: DefaultDavGroupRepository
    ) : DavGroupRepository

    @Singleton
    @Binds
    fun bindNotificationRepository(
        defaultNotificationRepository: DefaultNotificationRepository
    ) : NotificationRepository

    @Singleton
    @Binds
    fun bindsAuthenticationRepository(
        authenticationRepository: DefaultAuthenticationRepository
    ): AuthenticationRepository

    @Singleton
    @Binds
    fun bindsRoomRepository(
        roomRepository: DefaultRoomRepository
    ): RoomRepository

    @Singleton
    @Binds
    fun bindsChatRepository(
        chatRepository: DefaultChatRepository
    ): ChatRepository

    @Singleton
    @Binds
    fun bindsNotificationsRepository(
        notificationsRepository: DefaultNotificationsRepository
    ): NotificationsRepository

    @Singleton
    @Binds
    fun bindsNoteRepository(
        noteRepository: DefaultNoteRepository
    ): NoteRepository

    @Singleton
    @Binds
    fun bindsDataRepository(
        dataRepository: DefaultDataRepository
    ): DataRepository

    @Singleton
    @Binds
    fun bindsFileSystemRepository(
        fileSystemRepository: DefaultFileSystemRepository
    ): FileSystemRepository

    @Singleton
    @Binds
    fun bindsCalendarRepository(
        calendarRepository: DefaultCalendarRepository
    ): CalendarRepository

    @Singleton
    @Binds
    fun bindsContactRepository(
        contactRepository: DefaultContactRepository
    ): ContactRepository

    @Singleton
    @Binds
    fun bindsToDoRepository(
        toDoRepository: DefaultToDoRepository
    ): ToDoRepository

    @Singleton
    @Binds
    fun bindsContactSyncRepository(
        contactSyncRepository: ContactSyncRepository
    ): ASyncRepository

    @Singleton
    @Binds
    fun bindsToDoSyncRepository(
        toDoSyncRepository: ToDoSyncRepository
    ): ASyncRepository

    @Singleton
    @Binds
    fun bindsCalendarSyncRepository(
        calendarSyncRepository: CalendarSyncRepository
    ): ASyncRepository

    @Singleton
    @Binds
    fun bindsNoteSyncRepository(
        noteSyncRepository: NoteSyncRepository
    ): ASyncRepository

    @Singleton
    @Binds
    fun bindsNotificationSyncRepository(
        notificationSyncRepository: NotificationSyncRepository
    ): ASyncRepository

    @Singleton
    @Binds
    fun bindsBookmarkRepository(
        bookmarkRepository: DefaultBookmarkRepository
    ) : BookmarkRepository

    @Singleton
    @Binds
    fun bindsUserRepository(
        userRepository: DefaultUserRepository
    ) : UserRepository

    @Singleton
    @Binds
    fun bindsGroupRepository(
        groupRepository: DefaultGroupRepository
    ) : GroupRepository
}

@Module
@InstallIn(SingletonComponent::class)
class SettingsProvider {
    @Provides
    @Singleton
    fun provideSettings(@ApplicationContext appContext: Context): Settings {
        return Settings(appContext)
    }
}