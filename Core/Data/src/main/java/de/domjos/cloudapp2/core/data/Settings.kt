package de.domjos.cloudapp2.core.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.firstOrNull

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "user")

@Suppress("unused")
class Settings(private val context: Context) {

    companion object {
        // internal settings
        val firstStartKey = booleanPreferencesKey("first_start")

        // general settings
        val themeFromCloudKey = booleanPreferencesKey("user_theme_from_cloud")
        val themeFromCloudMobileKey = booleanPreferencesKey("user_theme_from_cloud_mobile")
        val notificationSettingsKey = stringPreferencesKey("notifications_settings")

        // notification settings
        val notificationTypeAppKey = booleanPreferencesKey("notification_type_app_key")
        val notificationTypeServerKey = booleanPreferencesKey("notification_type_server_key")
        val notificationTimeKey = floatPreferencesKey("notification_time_key")

        // calendar settings
        val calendarAttachmentPathKey = stringPreferencesKey("user_calendar_attachment_path")

        // data settings
        val dataShowInInternalViewer = booleanPreferencesKey("user_data_show_internal")
        val dataShowPdfInInternalViewer = booleanPreferencesKey("user_data_show_pdf")
        val dataShowImageInInternalViewer = booleanPreferencesKey("user_data_show_image")
        val dataShowTextInInternalViewer = booleanPreferencesKey("user_data_show_text")
        val dataShowMarkDownInInternalViewer = booleanPreferencesKey("user_data_show_markdown")

        // features
        val featureNotifications = booleanPreferencesKey("feature_notifications")
        val featureData = booleanPreferencesKey("feature_data")
        val featureNotes = booleanPreferencesKey("feature_notes")
        val featureContacts = booleanPreferencesKey("feature_contacts")
        val featureCalendars = booleanPreferencesKey("feature_calendars")
        val featureToDos = booleanPreferencesKey("feature_todos")
        val featureBookmarks = booleanPreferencesKey("feature_bookmarks")
        val featureChats = booleanPreferencesKey("feature_chats")

        val refresh = booleanPreferencesKey("refresh")

        val calDavAutomatically = booleanPreferencesKey("cal_dav_automatically")
        val todoDavAutomatically = booleanPreferencesKey("todo_dav_automatically")
        val carDavAutomatically = booleanPreferencesKey("car_dav_automatically")
        val noteAutomatically = booleanPreferencesKey("note_automatically")
        val chatAutomatically = booleanPreferencesKey("chat_automatically")
        val serverSyncTime = floatPreferencesKey("server_sync_time")
    }

    // general settings
    private var timeSpan: Float = 20.0f
    private var serverSync: Float = 5.0f
    private var themeFromCloud: Boolean = true
    private var themeFromCloudMobile: Boolean = true
    private var notificationSettings: String = "app|server"

    // calendar settings
    private var calendarAttachmentPath: String = "/Calendar"

    // notification settings
    private var notificationTypeApp: Boolean = true
    private var notificationTypeServer: Boolean = true
    private var notificationTime: Float = 7.0f

    // data settings
    private var showDataInternal: Boolean = true
    private var showPdfInternal: Boolean = true
    private var showImgInternal: Boolean = true
    private var showTxtInternal: Boolean = true
    private var showMarkDownInternal: Boolean = true

    @Suppress("UNCHECKED_CAST")
    suspend fun <T> getSetting(key: Preferences.Key<T>, default: T): T {
        val data = this.context.dataStore.data.firstOrNull()
        if(data != null) {
            val res = data[key] as T
            return res ?: default
        } else {
            return default
        }
    }

    suspend fun <T> setSetting(key: Preferences.Key<T>, value: T) {
        this.context.dataStore.edit { preferences ->
            preferences[key] = value
        }
    }

    suspend fun save() {
        this.context.dataStore.edit { preferences ->
            // general settings
            preferences[themeFromCloudKey] = themeFromCloud
            preferences[themeFromCloudMobileKey] = themeFromCloudMobile
            preferences[notificationSettingsKey] = notificationSettings

            // calendar settings
            preferences[calendarAttachmentPathKey] = calendarAttachmentPath

            // notification settings
            preferences[notificationTypeAppKey] = notificationTypeApp
            preferences[notificationTypeServerKey] = notificationTypeServer
            preferences[notificationTimeKey] = notificationTime

            // data settings
            preferences[dataShowInInternalViewer] = showDataInternal
            preferences[dataShowPdfInInternalViewer] = showPdfInternal
            preferences[dataShowImageInInternalViewer] = showImgInternal
            preferences[dataShowTextInInternalViewer] = showTxtInternal
            preferences[dataShowMarkDownInInternalViewer] = showMarkDownInternal

            // feature settings
            preferences[featureNotifications] = true
            preferences[featureData] = true
            preferences[featureNotes] = true
            preferences[featureContacts] = true
            preferences[featureCalendars] = true
            preferences[featureToDos] = true
            preferences[featureBookmarks] = true
            preferences[featureChats] = true

            preferences[refresh] = false

            preferences[calDavAutomatically] = true
            preferences[todoDavAutomatically] = true
            preferences[carDavAutomatically] = true
            preferences[noteAutomatically] = true
            preferences[chatAutomatically] = true
            preferences[serverSyncTime] = 5.0f
        }
    }

    fun getStore(): DataStore<Preferences> {
        return context.dataStore
    }
}