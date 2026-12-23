package com.example.data

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import java.net.URI
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.UUID

// =============================================================================
// Exact Data Models mirrored from https://github.com/sahimplanet/Linkleaf
// (src/lib/types.ts & supabase/migrations/0001..0004)
// =============================================================================

@JsonClass(generateAdapter = true)
data class ProfileDto(
    val id: String,
    val username: String,
    @Json(name = "display_name") val displayName: String = "",
    val bio: String = "",
    @Json(name = "avatar_url") val avatarUrl: String? = null,
    val location: String = "",
    val theme: String = "minimal-sand",
    @Json(name = "button_style") val buttonStyle: String = "rounded",
    val verified: Boolean = false,
    @Json(name = "ceo_tag_enabled") val ceoTagEnabled: Boolean? = null,
    @Json(name = "ceo_title") val ceoTitle: String? = null,
    @Json(name = "ceo_relation") val ceoRelation: String? = null,
    @Json(name = "ceo_company") val ceoCompany: String? = null,
    @Json(name = "verification_requested") val verificationRequested: Boolean? = null,
    @Json(name = "verification_note") val verificationNote: String? = null,
    @Json(name = "extended_data") val extendedData: Map<String, Any>? = null,
    @Json(name = "created_at") val createdAt: String? = null,
    @Json(name = "updated_at") val updatedAt: String? = null,
)

@JsonClass(generateAdapter = true)
data class ProfileUpdateRequest(
    val username: String? = null,
    @Json(name = "display_name") val displayName: String? = null,
    val bio: String? = null,
    val location: String? = null,
    val theme: String? = null,
    @Json(name = "button_style") val buttonStyle: String? = null,
    @Json(name = "ceo_tag_enabled") val ceoTagEnabled: Boolean? = null,
    @Json(name = "ceo_title") val ceoTitle: String? = null,
    @Json(name = "ceo_relation") val ceoRelation: String? = null,
    @Json(name = "ceo_company") val ceoCompany: String? = null,
    @Json(name = "verification_requested") val verificationRequested: Boolean? = null,
    @Json(name = "verification_note") val verificationNote: String? = null,
)

/**
 * Mirrors `public.links` table in sahimplanet/Linkleaf (0001_initial_schema.sql)
 */
@JsonClass(generateAdapter = true)
data class LinkRowDto(
    val id: String,
    @Json(name = "user_id") val userId: String? = null,
    val title: String,
    val url: String,
    val description: String = "",
    val icon: String = "link",
    @Json(name = "is_active") val isActive: Boolean = true,
    val position: Int = 0,
    @Json(name = "click_count") val clickCount: Int = 0,
    @Json(name = "created_at") val createdAt: String? = null,
    @Json(name = "updated_at") val updatedAt: String? = null,
)

/**
 * Mirrors `public.social_links` table in sahimplanet/Linkleaf (0001_initial_schema.sql)
 */
@JsonClass(generateAdapter = true)
data class SocialLinkDto(
    val id: String? = null,
    @Json(name = "user_id") val userId: String,
    val platform: String,
    val url: String,
    val position: Int = 0,
    @Json(name = "created_at") val createdAt: String? = null,
)

/**
 * Mirrors `public.link_clicks` table row (`select=clicked_at`)
 */
@JsonClass(generateAdapter = true)
data class LinkClickRowDto(
    @Json(name = "clicked_at") val clickedAt: String,
)

/**
 * Mirrors RPC `public.increment_link_click(target_link_id uuid, click_referrer text)`
 */
@JsonClass(generateAdapter = true)
data class IncrementClickRpcRequest(
    @Json(name = "target_link_id") val targetLinkId: String,
    @Json(name = "click_referrer") val clickReferrer: String? = null,
)

/**
 * Mirrors `POST /api/links/[id]/click` request/response
 */
@JsonClass(generateAdapter = true)
data class ClickTrackRequest(
    val referrer: String? = null,
)

@JsonClass(generateAdapter = true)
data class ClickTrackResponse(
    val ok: Boolean = false,
    val skipped: Boolean? = null,
    val error: String? = null,
)

/**
 * Mirrors `GET /api/username/check?u=...` response
 */
@JsonClass(generateAdapter = true)
data class UsernameCheckResponse(
    val available: Boolean = false,
    val username: String = "",
    val reason: String? = null,
    val unconfigured: Boolean? = null,
)

/**
 * Mirrors `GET /api/link-preview?url=...` response (`LinkPreviewMeta`)
 */
@JsonClass(generateAdapter = true)
data class LinkPreviewMetaDto(
    val url: String,
    val domain: String,
    val title: String,
    val description: String,
    val image: String? = null,
    val favicon: String? = null,
    val fetched: Boolean = false,
)

/**
 * Mirrors Supabase Auth `/auth/v1/token?grant_type=password` & `/auth/v1/signup`
 */
@JsonClass(generateAdapter = true)
data class SupabaseAuthRequest(
    val email: String,
    val password: String,
    val data: Map<String, String>? = null,
)

@JsonClass(generateAdapter = true)
data class SupabaseUserDto(
    val id: String,
    val email: String? = null,
)

@JsonClass(generateAdapter = true)
data class SupabasePkceRequest(
    @Json(name = "auth_code") val authCode: String,
    @Json(name = "code_verifier") val codeVerifier: String,
)

@JsonClass(generateAdapter = true)
data class SupabaseRefreshRequest(
    @Json(name = "refresh_token") val refreshToken: String,
)

@JsonClass(generateAdapter = true)
data class SupabaseLinkIdentityResponse(
    val url: String? = null,
)

@JsonClass(generateAdapter = true)
data class SupabaseAuthResponse(
    @Json(name = "access_token") val accessToken: String? = null,
    @Json(name = "refresh_token") val refreshToken: String? = null,
    @Json(name = "token_type") val tokenType: String? = null,
    val user: SupabaseUserDto? = null,
    val msg: String? = null,
    @Json(name = "error_description") val errorDescription: String? = null,
)

sealed class RemoteSyncResult {
    data object Synced : RemoteSyncResult()
    data object LocalOnly : RemoteSyncResult()
    data class PartialSync(val notice: String) : RemoteSyncResult()
    data class Failed(val error: String) : RemoteSyncResult()
}

data class SessionHydrationSummary(
    val pulledLinks: Int,
    val remoteAvatarUrl: String? = null,
    val bio: String? = null,
    val location: String? = null,
    val verified: Boolean? = null,
    val ceoTagEnabled: Boolean? = null,
    val roleType: String? = null,
    val companyName: String? = null,
    val verificationRequested: Boolean? = null,
    val verificationNote: String? = null,
    val themeId: String? = null,
    val buttonShapeId: String? = null,
)

sealed class AuthUiState {
    data object Idle : AuthUiState()
    data class Loading(val label: String) : AuthUiState()
    data class Notice(val message: String) : AuthUiState()
    data class Error(val message: String) : AuthUiState()
}

sealed class SignUpOutcome {
    data class SignedIn(
        val identifier: String,
        val pulledLinks: Int,
        val hydration: SessionHydrationSummary? = null,
    ) : SignUpOutcome()
    data class ConfirmationRequired(val email: String) : SignUpOutcome()
}

/**
 * Portable JSON bundle for import/export (supports sahimplanet/Linkleaf `PublicProfileBundle`
 * as well as simple `links` JSON feeds).
 */
@JsonClass(generateAdapter = true)
data class FeedDto(
    val title: String = "My Link Feed",
    val version: Int = 1,
    val profile: ProfileDto? = null,
    val links: List<LinkDto> = emptyList(),
    val socials: List<SocialLinkDto> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class LinkDto(
    val id: String? = null,
    @Json(name = "user_id") val userId: String? = null,
    val title: String,
    val url: String,
    val description: String? = null,
    val summary: String? = null,
    val icon: String = "link",
    @Json(name = "is_active") val isActive: Boolean = true,
    val position: Int = 0,
    @Json(name = "click_count") val clickCount: Int = 0,
    val date: String? = null,
    val tags: List<String> = emptyList(),
    val via: String? = null,
    @Json(name = "created_at") val createdAt: String? = null,
    @Json(name = "updated_at") val updatedAt: String? = null,
)

/**
 * Domain model used throughout the unchanged Compose UI.
 */
data class LinkItem(
    val id: String,
    val title: String,
    val url: String,
    val timestampEpochMillis: Long,
    val summary: String?,
    val tags: List<String>,
    val viaUrl: String?,
    val userId: String? = null,
    val icon: String = "link",
    val isActive: Boolean = true,
    val position: Int = 0,
    val clickCount: Int = 0,
) {
    val domain: String
        get() = UrlHelper.extractHost(url)

    val displayDate: String
        get() {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            return sdf.format(Date(timestampEpochMillis))
        }

    val displayDateTime: String
        get() {
            val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)
            return sdf.format(Date(timestampEpochMillis))
        }

    fun toDto(): LinkDto = LinkDto(
        id = id,
        userId = userId,
        title = title,
        url = url,
        description = summary?.takeIf { it.isNotBlank() }?.take(120),
        summary = summary?.takeIf { it.isNotBlank() },
        icon = icon,
        isActive = isActive,
        position = position,
        clickCount = clickCount,
        date = displayDate,
        tags = tags,
        via = viaUrl?.takeIf { it.isNotBlank() },
        createdAt = IsoDateHelper.formatUtc(timestampEpochMillis),
        updatedAt = IsoDateHelper.formatUtc(System.currentTimeMillis()),
    )

    fun toSupabaseRow(ownerUserId: String): LinkRowDto = LinkRowDto(
        id = id,
        userId = ownerUserId,
        title = title.trim().take(80),
        url = url.trim(),
        description = summary.orEmpty().trim().take(120),
        icon = icon.ifBlank { "link" }.take(32),
        isActive = isActive,
        position = position,
        clickCount = clickCount.coerceAtLeast(0),
        createdAt = IsoDateHelper.formatUtc(timestampEpochMillis),
        updatedAt = IsoDateHelper.formatUtc(System.currentTimeMillis()),
    )
}

enum class SortOrder(val labelRes: Int) {
    NEWEST(com.example.R.string.sort_newest),
    OLDEST(com.example.R.string.sort_oldest),
    TITLE(com.example.R.string.sort_title),
}

data class TagSummary(
    val tag: String,
    val count: Int,
)

data class DomainSummary(
    val host: String,
    val count: Int,
)

data class FeedSettings(
    val feedTitle: String = "My Link Feed",
    val feedVersion: Int = 1,
    val avatarEmoji: String = "🌿",
    val backendBaseUrl: String = "",
    val supabaseUrl: String = "",
    val supabasePublishableKey: String = "",
    val authUserId: String? = null,
    val authEmail: String? = null,
    val authAccessToken: String? = null,
    val authRefreshToken: String? = null,
    val username: String? = null,
    val lastSyncedEpochMillis: Long? = null,
    val lastSyncStatus: String? = null,
) {
    val supabaseConfigError: String?
        get() = when {
            supabaseUrl.isBlank() || supabaseUrl.contains("your-project-ref") ->
                "NEXT_PUBLIC_SUPABASE_URL is missing in AI Studio Secrets."
            !supabaseUrl.startsWith("https://") ->
                "NEXT_PUBLIC_SUPABASE_URL must be your Supabase project URL (https://<project-ref>.supabase.co) — it currently holds a non-URL value."
            supabasePublishableKey.isBlank() || supabasePublishableKey.contains("your-key-here") || supabasePublishableKey.length <= 20 ->
                "NEXT_PUBLIC_SUPABASE_PUBLISHABLE_KEY is missing or invalid in AI Studio Secrets."
            else -> null
        }

    val isSupabaseConfigured: Boolean
        get() = supabaseConfigError == null

    val isAuthenticated: Boolean
        get() = !authAccessToken.isNullOrBlank() && !authUserId.isNullOrBlank()
}

sealed class SyncState {
    data object Idle : SyncState()
    data class Running(val label: String) : SyncState()
    data class Success(val message: String) : SyncState()
    data class Error(val message: String) : SyncState()
}

val AvatarEmojiOptions: List<String> = listOf(
    "🌿", "🍃", "🌱", "🌵", "🍂", "🌻",
    "📚", "🔖", "🧭", "⚡", "🧠", "☕",
    "🪐", "🎨", "🛠️", "📰", "🎧", "🧪",
)

object IsoDateHelper {
    fun formatUtc(epochMillis: Long): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        return sdf.format(Date(epochMillis))
    }

    fun parseUtcOrFallback(raw: String?): Long {
        if (raw.isNullOrBlank()) return System.currentTimeMillis()
        val cleaned = raw.trim().replace(Regex("\\.\\d+(?=[Z+-])"), "")
        val patterns = listOf(
            "yyyy-MM-dd'T'HH:mm:ss'Z'",
            "yyyy-MM-dd'T'HH:mm:ssXXX",
            "yyyy-MM-dd HH:mm",
            "yyyy-MM-dd",
        )
        for (pattern in patterns) {
            try {
                val sdf = SimpleDateFormat(pattern, Locale.US).apply {
                    timeZone = TimeZone.getTimeZone("UTC")
                    isLenient = false
                }
                val parsed = sdf.parse(cleaned)
                if (parsed != null) return parsed.time
            } catch (_: Exception) {
                // try next pattern
            }
        }
        return System.currentTimeMillis()
    }
}

/**
 * Mirrors validation rules & reserved usernames from sahimplanet/Linkleaf `src/lib/validation.ts`.
 */
object LinkLeafValidation {
    val RESERVED_USERNAMES = setOf(
        "admin", "api", "app", "auth", "blog", "dashboard", "demo", "docs",
        "edit", "explore", "favicon.ico", "go", "help", "home", "legal",
        "link", "links", "login", "logout", "new", "onboarding", "pricing",
        "privacy", "profile", "robots.txt", "settings", "signup", "sitemap.xml",
        "static", "support", "terms", "u", "user", "users", "www",
    )

    val VALID_THEMES = setOf(
        "minimal-sand", "obsidian-night", "matcha-meadow",
        "sunset-clay", "ocean-glass", "lavender-mist",
    )

    val VALID_BUTTON_STYLES = setOf("rounded", "pill", "sharp", "shadow")

    val VALID_SOCIAL_PLATFORMS = setOf(
        "x", "instagram", "github", "linkedin", "youtube",
        "tiktok", "spotify", "website", "email", "threads",
    )

    fun normalizeUsername(raw: String): String =
        raw.trim()
            .lowercase(Locale.US)
            .replace(Regex("^@+"), "")
            .replace(Regex("[^a-z0-9_-]"), "")

    fun validateUsernameFormat(raw: String): String? {
        val username = normalizeUsername(raw)
        if (username.length < 3) return "Username must be at least 3 characters."
        if (username.length > 30) return "Username must be 30 characters or fewer."
        if (!Regex("^[a-z0-9](?:[a-z0-9_-]{1,28}[a-z0-9])$").matches(username)) {
            return "Start and end with a letter or number; use only a-z, 0-9, _ or -."
        }
        if (username in RESERVED_USERNAMES) {
            return "That handle is reserved. Please pick another."
        }
        return null
    }
}

object UrlHelper {
    private val EMAIL_REGEX = Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")
    private val MAILTO_REGEX = Regex("^mailto:[^\\s@]+@[^\\s@]+\\.[^\\s@]+$", RegexOption.IGNORE_CASE)

    fun isValidHttpUrl(raw: String): Boolean {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return false
        if (MAILTO_REGEX.matches(trimmed)) return true
        return try {
            val uri = URI(trimmed)
            val scheme = uri.scheme?.lowercase(Locale.US)
            (scheme == "http" || scheme == "https") && !uri.host.isNullOrBlank()
        } catch (_: Exception) {
            false
        }
    }

    fun normalizeUrl(raw: String, allowEmail: Boolean = true): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return ""
        if (allowEmail && EMAIL_REGEX.matches(trimmed)) {
            return "mailto:$trimmed"
        }
        return if (trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("https://", ignoreCase = true) ||
            trimmed.startsWith("mailto:", ignoreCase = true)
        ) {
            trimmed
        } else {
            "https://$trimmed"
        }
    }

    fun extractHost(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.startsWith("mailto:", ignoreCase = true)) {
            return trimmed.removePrefix("mailto:")
        }
        return try {
            val host = URI(trimmed).host ?: return trimmed
            host.removePrefix("www.")
        } catch (_: Exception) {
            trimmed
        }
    }

    fun extractFirstUrl(text: String): String? {
        val regex = Regex("""https?://[^\s<>"{}|\\^`\[\]]+""")
        return regex.find(text)?.value?.trimEnd('.', ',', ';', ')')
    }

    fun parseTagsCsv(raw: String): List<String> =
        raw.split(',')
            .map { it.trim().lowercase(Locale.US) }
            .filter { it.isNotEmpty() }
            .distinct()

    fun generateId(): String = UUID.randomUUID().toString()
}
