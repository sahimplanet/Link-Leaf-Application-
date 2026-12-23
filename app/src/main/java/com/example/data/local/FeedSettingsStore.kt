package com.example.data.local

import android.content.Context
import com.example.BuildConfig
import com.example.data.FeedSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class FeedSettingsStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(readSettings())
    val settings: StateFlow<FeedSettings> = _settings.asStateFlow()

    private fun cleanPlaceholder(raw: String, marker: String): String {
        val trimmed = raw.trim()
        return if (trimmed.contains(marker)) "" else trimmed
    }

    private fun readSettings(): FeedSettings {
        val lastSynced = prefs.getLong(KEY_LAST_SYNCED, -1L)
        val defaultSiteUrl = BuildConfig.NEXT_PUBLIC_SITE_URL.trim()
            .takeIf { it.isNotEmpty() && it != "http://localhost:3000" }
            .orEmpty()
        val defaultSupabaseUrl = cleanPlaceholder(BuildConfig.NEXT_PUBLIC_SUPABASE_URL, "your-project-ref")
        val defaultSupabaseKey = cleanPlaceholder(BuildConfig.NEXT_PUBLIC_SUPABASE_PUBLISHABLE_KEY, "your-key-here")

        val storedBackend = prefs.getString(KEY_BACKEND_URL, null)?.takeIf { it.isNotBlank() }
        val storedSupabaseUrl = prefs.getString(KEY_SUPABASE_URL, null)?.takeIf { it.isNotBlank() }
        val storedSupabaseKey = prefs.getString(KEY_SUPABASE_KEY, null)?.takeIf { it.isNotBlank() }

        return FeedSettings(
            feedTitle = prefs.getString(KEY_FEED_TITLE, "My Link Feed") ?: "My Link Feed",
            feedVersion = prefs.getInt(KEY_FEED_VERSION, 1),
            avatarEmoji = prefs.getString(KEY_AVATAR_EMOJI, "🌿") ?: "🌿",
            backendBaseUrl = storedBackend ?: defaultSiteUrl,
            supabaseUrl = storedSupabaseUrl ?: defaultSupabaseUrl,
            supabasePublishableKey = storedSupabaseKey ?: defaultSupabaseKey,
            authUserId = prefs.getString(KEY_AUTH_USER_ID, null),
            authEmail = prefs.getString(KEY_AUTH_EMAIL, null),
            authAccessToken = prefs.getString(KEY_AUTH_ACCESS_TOKEN, null),
            authRefreshToken = prefs.getString(KEY_AUTH_REFRESH_TOKEN, null),
            username = prefs.getString(KEY_USERNAME, null),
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

    fun updateSupabaseConfig(supabaseUrl: String, publishableKey: String) {
        prefs.edit()
            .putString(KEY_SUPABASE_URL, supabaseUrl.trim())
            .putString(KEY_SUPABASE_KEY, publishableKey.trim())
            .apply()
        _settings.value = readSettings()
    }

    fun saveAuthSession(
        userId: String,
        email: String?,
        accessToken: String,
        refreshToken: String? = null,
        username: String? = null,
    ) {
        val editor = prefs.edit()
            .putString(KEY_AUTH_USER_ID, userId)
            .putString(KEY_AUTH_EMAIL, email)
            .putString(KEY_AUTH_ACCESS_TOKEN, accessToken)
        if (!refreshToken.isNullOrBlank()) {
            editor.putString(KEY_AUTH_REFRESH_TOKEN, refreshToken)
        }
        if (!username.isNullOrBlank()) {
            editor.putString(KEY_USERNAME, username)
        }
        editor.apply()
        _settings.value = readSettings()
    }

    fun savePendingPkceVerifier(verifier: String) {
        prefs.edit().putString(KEY_PKCE_VERIFIER, verifier).apply()
    }

    fun consumePendingPkceVerifier(): String? {
        val verifier = prefs.getString(KEY_PKCE_VERIFIER, null)
        prefs.edit().remove(KEY_PKCE_VERIFIER).apply()
        return verifier
    }

    fun clearAuthSession() {
        prefs.edit()
            .remove(KEY_AUTH_USER_ID)
            .remove(KEY_AUTH_EMAIL)
            .remove(KEY_AUTH_ACCESS_TOKEN)
            .remove(KEY_AUTH_REFRESH_TOKEN)
            .remove(KEY_USERNAME)
            .remove(KEY_PKCE_VERIFIER)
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
        private const val KEY_SUPABASE_URL = "supabase_url"
        private const val KEY_SUPABASE_KEY = "supabase_publishable_key"
        private const val KEY_AUTH_USER_ID = "auth_user_id"
        private const val KEY_AUTH_EMAIL = "auth_email"
        private const val KEY_AUTH_ACCESS_TOKEN = "auth_access_token"
        private const val KEY_AUTH_REFRESH_TOKEN = "auth_refresh_token"
        private const val KEY_USERNAME = "username"
        private const val KEY_PKCE_VERIFIER = "pkce_verifier"
        private const val KEY_LAST_SYNCED = "last_synced_epoch"
        private const val KEY_LAST_SYNC_STATUS = "last_sync_status"
    }
}
