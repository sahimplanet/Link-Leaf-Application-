package com.example.data.local

import android.content.Context
import com.example.data.FeedSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class FeedSettingsStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(readSettings())
    val settings: StateFlow<FeedSettings> = _settings.asStateFlow()

    private fun readSettings(): FeedSettings {
        val lastSynced = prefs.getLong(KEY_LAST_SYNCED, -1L)
        return FeedSettings(
            feedTitle = prefs.getString(KEY_FEED_TITLE, "My Link Feed") ?: "My Link Feed",
            feedVersion = prefs.getInt(KEY_FEED_VERSION, 1),
            avatarEmoji = prefs.getString(KEY_AVATAR_EMOJI, "🌿") ?: "🌿",
            backendBaseUrl = prefs.getString(KEY_BACKEND_URL, com.example.BuildConfig.LINKLEAF_API_BASE_URL)
                ?: com.example.BuildConfig.LINKLEAF_API_BASE_URL,
            lastSyncedEpochMillis = if (lastSynced >= 0L) lastSynced else null,
            lastSyncStatus = prefs.getString(KEY_LAST_SYNC_STATUS, null),
        )
    }

    fun updateProfile(feedTitle: String, avatarEmoji: String) {
        val cleanTitle = feedTitle.trim().ifEmpty { "My Link Feed" }
        val cleanEmoji = avatarEmoji.trim().ifEmpty { "🌿" }
        prefs.edit()
            .putString(KEY_FEED_TITLE, cleanTitle)
            .putString(KEY_AVATAR_EMOJI, cleanEmoji)
            .apply()
        _settings.value = readSettings()
    }

    fun updateBackendUrl(url: String) {
        prefs.edit()
            .putString(KEY_BACKEND_URL, url.trim())
            .apply()
        _settings.value = readSettings()
    }

    fun updateAvatarEmoji(emoji: String) {
        prefs.edit()
            .putString(KEY_AVATAR_EMOJI, emoji.trim().ifEmpty { "🌿" })
            .apply()
        _settings.value = readSettings()
    }

    fun recordSyncResult(timestampEpochMillis: Long?, status: String) {
        val editor = prefs.edit().putString(KEY_LAST_SYNC_STATUS, status)
        if (timestampEpochMillis != null) {
            editor.putLong(KEY_LAST_SYNCED, timestampEpochMillis)
        }
        editor.apply()
        _settings.value = readSettings()
    }

    companion object {
        private const val PREFS_NAME = "linkleaf_settings"
        private const val KEY_FEED_TITLE = "feed_title"
        private const val KEY_FEED_VERSION = "feed_version"
        private const val KEY_AVATAR_EMOJI = "avatar_emoji"
        private const val KEY_BACKEND_URL = "backend_base_url"
        private const val KEY_LAST_SYNCED = "last_synced_epoch"
        private const val KEY_LAST_SYNC_STATUS = "last_sync_status"
    }
}
