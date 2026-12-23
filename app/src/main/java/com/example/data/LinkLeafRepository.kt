package com.example.data

import com.example.data.local.FeedSettingsStore
import com.example.data.local.LinkDao
import com.example.data.local.LinkEntity
import com.example.data.remote.LinkLeafApiFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class LinkLeafRepository(
    private val linkDao: LinkDao,
    private val settingsStore: FeedSettingsStore,
) {
    val links: Flow<List<LinkItem>> = linkDao.observeAllLinks().map { rows ->
        rows.map { it.toDomain() }
    }

    val settings: StateFlow<FeedSettings> = settingsStore.settings

    private val feedAdapter = LinkLeafApiFactory.moshi.adapter(FeedDto::class.java).indent("  ")

    suspend fun saveLink(item: LinkItem) = withContext(Dispatchers.IO) {
        linkDao.upsertLink(LinkEntity.fromDomain(item))
    }

    suspend fun deleteLink(id: String) = withContext(Dispatchers.IO) {
        linkDao.deleteById(id)
    }

    suspend fun clearAllLinks() = withContext(Dispatchers.IO) {
        linkDao.deleteAll()
    }

    fun updateProfile(feedTitle: String, avatarEmoji: String) {
        settingsStore.updateProfile(feedTitle, avatarEmoji)
    }

    fun updateAvatarEmoji(emoji: String) {
        settingsStore.updateAvatarEmoji(emoji)
    }

    fun updateBackendUrl(url: String) {
        settingsStore.updateBackendUrl(url)
    }

    suspend fun exportFeedJson(): String = withContext(Dispatchers.IO) {
        val currentSettings = settingsStore.settings.value
        val items = linkDao.getAllLinksOnce().map { it.toDomain().toDto() }
        val dto = FeedDto(
            title = currentSettings.feedTitle,
            version = currentSettings.feedVersion,
            links = items,
        )
        feedAdapter.toJson(dto)
    }

    suspend fun exportFeedMarkdown(): String = withContext(Dispatchers.IO) {
        val currentSettings = settingsStore.settings.value
        val items = linkDao.getAllLinksOnce().map { it.toDomain() }
        buildString {
            appendLine("# ${currentSettings.feedTitle}")
            appendLine()
            appendLine("_Format: linkleaf.v${currentSettings.feedVersion} • ${items.size} links_")
            appendLine()
            items.forEach { link ->
                appendLine("## [${link.title}](${link.url})")
                appendLine("- Date: `${link.displayDate}`")
                if (link.tags.isNotEmpty()) {
                    appendLine("- Tags: ${link.tags.joinToString(", ") { "`#$it`" }}")
                }
                link.summary?.let {
                    appendLine()
                    appendLine(it)
                }
                link.viaUrl?.let {
                    appendLine()
                    appendLine("Via: <$it>")
                }
                appendLine()
            }
        }.trimEnd() + "\n"
    }

    suspend fun importFeedJson(rawJson: String): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val parsed = feedAdapter.fromJson(rawJson.trim())
                ?: throw IllegalArgumentException("Invalid linkleaf.v1 JSON payload.")
            val validLinks = parsed.links.filter {
                it.title.isNotBlank() && UrlHelper.isValidHttpUrl(it.url)
            }
            if (parsed.title.isNotBlank()) {
                settingsStore.updateProfile(parsed.title, settingsStore.settings.value.avatarEmoji)
            }
            val entities = validLinks.map { LinkEntity.fromDto(it) }
            if (entities.isNotEmpty()) {
                linkDao.upsertAll(entities)
            }
            entities.size
        }
    }

    suspend fun pullFromBackend(baseUrl: String): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val api = LinkLeafApiFactory.create(baseUrl)
            val response = api.getFeed()
            if (!response.isSuccessful) {
                throw IllegalStateException("HTTP ${response.code()}: ${response.message().ifBlank { "Request failed" }}")
            }
            val feed = response.body()
                ?: throw IllegalStateException("Backend returned an empty feed response.")
            val validLinks = feed.links.filter {
                it.title.isNotBlank() && UrlHelper.isValidHttpUrl(it.url)
            }
            val entities = validLinks.map { LinkEntity.fromDto(it) }
            if (entities.isNotEmpty()) {
                linkDao.upsertAll(entities)
            }
            if (feed.title.isNotBlank()) {
                settingsStore.updateProfile(feed.title, settingsStore.settings.value.avatarEmoji)
            }
            val now = System.currentTimeMillis()
            settingsStore.updateBackendUrl(baseUrl)
            settingsStore.recordSyncResult(now, "Pulled ${entities.size} link(s) from backend.")
            entities.size
        }.onFailure { err ->
            settingsStore.recordSyncResult(null, "Pull failed: ${err.localizedMessage ?: "Unknown error"}")
        }
    }

    suspend fun pushToBackend(baseUrl: String): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val api = LinkLeafApiFactory.create(baseUrl)
            val localLinks = linkDao.getAllLinksOnce().map { it.toDomain().toDto() }
            var pushedCount = 0
            for (dto in localLinks) {
                val response = api.upsertLink(dto)
                if (!response.isSuccessful) {
                    throw IllegalStateException(
                        "HTTP ${response.code()} while pushing \"${dto.title}\"",
                    )
                }
                pushedCount++
            }
            val now = System.currentTimeMillis()
            settingsStore.updateBackendUrl(baseUrl)
            settingsStore.recordSyncResult(now, "Pushed $pushedCount link(s) to backend.")
            pushedCount
        }.onFailure { err ->
            settingsStore.recordSyncResult(null, "Push failed: ${err.localizedMessage ?: "Unknown error"}")
        }
    }
}
