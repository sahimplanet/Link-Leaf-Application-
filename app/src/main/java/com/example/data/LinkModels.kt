package com.example.data

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import java.net.URI
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.UUID

/**
 * Mirrors linkleaf.v1 `DateTime` message fields.
 */
@JsonClass(generateAdapter = true)
data class LinkDateTime(
    val year: Int,
    val month: Int,
    val day: Int,
    val hours: Int = 0,
    val minutes: Int = 0,
    val seconds: Int = 0,
    val nanos: Int = 0,
) {
    fun toEpochMillis(): Long {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
        cal.set(year, (month - 1).coerceIn(0, 11), day.coerceIn(1, 31), hours, minutes, seconds)
        cal.set(Calendar.MILLISECOND, (nanos / 1_000_000).coerceIn(0, 999))
        return cal.timeInMillis
    }

    fun toIsoDate(): String = String.format(Locale.US, "%04d-%02d-%02d", year, month, day)

    companion object {
        fun fromEpochMillis(epochMillis: Long): LinkDateTime {
            val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                timeInMillis = epochMillis
            }
            return LinkDateTime(
                year = cal.get(Calendar.YEAR),
                month = cal.get(Calendar.MONTH) + 1,
                day = cal.get(Calendar.DAY_OF_MONTH),
                hours = cal.get(Calendar.HOUR_OF_DAY),
                minutes = cal.get(Calendar.MINUTE),
                seconds = cal.get(Calendar.SECOND),
                nanos = cal.get(Calendar.MILLISECOND) * 1_000_000,
            )
        }

        fun parseIsoDate(dateStr: String?): LinkDateTime? {
            if (dateStr.isNullOrBlank()) return null
            val patterns = listOf("yyyy-MM-dd'T'HH:mm:ss'Z'", "yyyy-MM-dd HH:mm", "yyyy-MM-dd")
            for (pattern in patterns) {
                try {
                    val sdf = SimpleDateFormat(pattern, Locale.US).apply {
                        timeZone = TimeZone.getTimeZone("UTC")
                        isLenient = false
                    }
                    val parsed = sdf.parse(dateStr.trim()) ?: continue
                    return fromEpochMillis(parsed.time)
                } catch (_: Exception) {
                    // Try next pattern
                }
            }
            return null
        }
    }
}

/**
 * Mirrors linkleaf.v1 `Link` message.
 */
@JsonClass(generateAdapter = true)
data class LinkDto(
    val id: String? = null,
    val title: String,
    val url: String,
    val date: String? = null,
    val datetime: LinkDateTime? = null,
    val summary: String? = null,
    val tags: List<String> = emptyList(),
    val via: String? = null,
)

/**
 * Mirrors linkleaf.v1 `Feed` message.
 */
@JsonClass(generateAdapter = true)
data class FeedDto(
    val title: String = "My Link Feed",
    val version: Int = 1,
    val links: List<LinkDto> = emptyList(),
)

/**
 * Domain model used throughout the UI.
 */
data class LinkItem(
    val id: String,
    val title: String,
    val url: String,
    val timestampEpochMillis: Long,
    val summary: String?,
    val tags: List<String>,
    val viaUrl: String?,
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
        title = title,
        url = url,
        date = displayDate,
        datetime = LinkDateTime.fromEpochMillis(timestampEpochMillis),
        summary = summary?.takeIf { it.isNotBlank() },
        tags = tags,
        via = viaUrl?.takeIf { it.isNotBlank() },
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
    val lastSyncedEpochMillis: Long? = null,
    val lastSyncStatus: String? = null,
)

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

object UrlHelper {
    fun isValidHttpUrl(raw: String): Boolean {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return false
        return try {
            val uri = URI(trimmed)
            val scheme = uri.scheme?.lowercase(Locale.US)
            (scheme == "http" || scheme == "https") && !uri.host.isNullOrBlank()
        } catch (_: Exception) {
            false
        }
    }

    fun normalizeUrl(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return ""
        return if (trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("https://", ignoreCase = true)
        ) {
            trimmed
        } else {
            "https://$trimmed"
        }
    }

    fun extractHost(raw: String): String {
        return try {
            val host = URI(raw.trim()).host ?: return raw
            host.removePrefix("www.")
        } catch (_: Exception) {
            raw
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
