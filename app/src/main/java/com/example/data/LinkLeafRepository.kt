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

/**
 * Coordinates local Room persistence with the real backend from:
 * https://github.com/sahimplanet/Linkleaf
 * - Supabase Auth (`/auth/v1/signup`, `/auth/v1/token`, `/auth/v1/logout`)
 * - Supabase PostgREST (`/rest/v1/profiles`, `/rest/v1/links`, `/rest/v1/social_links`)
 * - Supabase RPC (`/rest/v1/rpc/increment_link_click`)
 * - Next.js API routes (`/api/username/check`, `/api/links/{id}/click`, `/api/link-preview`)
 */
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
        val current = settingsStore.settings.value
        if (current.isSupabaseConfigured && current.isAuthenticated) {
            runCatching {
                val api = LinkLeafApiFactory.createSupabaseApi(current.supabaseUrl)
                api.deleteLink(
                    apiKey = current.supabasePublishableKey,
                    bearerToken = "Bearer ${current.authAccessToken}",
                    idFilter = "eq.$id",
                )
            }
        }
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

    fun updateSupabaseConfig(supabaseUrl: String, publishableKey: String) {
        settingsStore.updateSupabaseConfig(supabaseUrl, publishableKey)
    }

    suspend fun signInSupabase(email: String, password: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val current = settingsStore.settings.value
            check(current.isSupabaseConfigured) {
                "Configure NEXT_PUBLIC_SUPABASE_URL and NEXT_PUBLIC_SUPABASE_PUBLISHABLE_KEY first."
            }
            val api = LinkLeafApiFactory.createSupabaseApi(current.supabaseUrl)
            val res = api.signInWithPassword(
                apiKey = current.supabasePublishableKey,
                body = SupabaseAuthRequest(email = email.trim(), password = password),
            )
            if (!res.isSuccessful) {
                throw IllegalStateException("HTTP ${res.code()}: ${res.errorBody()?.string().orEmpty().ifBlank { res.message() }}")
            }
            val body = res.body() ?: throw IllegalStateException("Empty auth response.")
            val token = body.accessToken ?: throw IllegalStateException(body.errorDescription ?: body.msg ?: "Missing access token.")
            val user = body.user ?: throw IllegalStateException("Missing user payload.")
            val profileRes = api.getProfileById(
                apiKey = current.supabasePublishableKey,
                bearerToken = "Bearer $token",
                idFilter = "eq.${user.id}",
            )
            val profile = profileRes.body()?.firstOrNull()
            settingsStore.saveAuthSession(
                userId = user.id,
                email = user.email,
                accessToken = token,
                username = profile?.username,
            )
            if (profile != null && profile.displayName.isNotBlank()) {
                settingsStore.updateProfile(profile.displayName, current.avatarEmoji)
            }
            user.email ?: user.id
        }
    }

    suspend fun signOutSupabase(): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val current = settingsStore.settings.value
            if (current.isSupabaseConfigured && !current.authAccessToken.isNullOrBlank()) {
                runCatching {
                    val api = LinkLeafApiFactory.createSupabaseApi(current.supabaseUrl)
                    api.signOut(
                        apiKey = current.supabasePublishableKey,
                        bearerToken = "Bearer ${current.authAccessToken}",
                    )
                }
            }
            settingsStore.clearAuthSession()
        }
    }

    /**
     * Pulls either:
     * 1. Authenticated user's links from Supabase `rest/v1/links` when Supabase + Auth are active,
     * 2. Public profile links from Supabase `rest/v1/profiles?username=eq.{u}` when a handle URL (`https://host/{username}`) is given,
     * 3. Or validates connectivity against `/api/username/check` on the deployed Next.js backend.
     */
    suspend fun pullFromBackend(rawUrl: String): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val current = settingsStore.settings.value
            val trimmed = rawUrl.trim()

            // Direct Supabase sync if configured & signed in
            if (current.isSupabaseConfigured && current.isAuthenticated) {
                val api = LinkLeafApiFactory.createSupabaseApi(current.supabaseUrl)
                val bearer = "Bearer ${current.authAccessToken}"
                val response = api.getLinks(
                    apiKey = current.supabasePublishableKey,
                    bearerToken = bearer,
                    userIdFilter = "eq.${current.authUserId}",
                )
                if (!response.isSuccessful) {
                    throw IllegalStateException("Supabase HTTP ${response.code()}: ${response.message().ifBlank { "Request failed" }}")
                }
                val rows = response.body().orEmpty()
                val existingById = linkDao.getAllLinksOnce().associateBy { it.id }
                val entities = rows.filter {
                    it.title.isNotBlank() && UrlHelper.isValidHttpUrl(it.url)
                }.map { row ->
                    LinkEntity.fromSupabaseRow(row, existing = existingById[row.id])
                }
                if (entities.isNotEmpty()) {
                    linkDao.upsertAll(entities)
                }
                if (trimmed.isNotEmpty()) {
                    settingsStore.updateBackendUrl(trimmed)
                }
                val now = System.currentTimeMillis()
                settingsStore.recordSyncResult(now, "Pulled ${entities.size} link(s) from Supabase.")
                return@runCatching entities.size
            }

            // Public handle pull from Supabase (`https://host/username` or bare `@username` when Supabase is configured)
            val handleCandidate = extractHandleCandidate(trimmed)
            if (current.isSupabaseConfigured && handleCandidate != null) {
                val api = LinkLeafApiFactory.createSupabaseApi(current.supabaseUrl)
                val profileRes = api.getPublicProfileByUsername(
                    apiKey = current.supabasePublishableKey,
                    usernameFilter = "eq.$handleCandidate",
                )
                if (!profileRes.isSuccessful) {
                    throw IllegalStateException("Supabase HTTP ${profileRes.code()}: unable to load @$handleCandidate")
                }
                val profile = profileRes.body()?.firstOrNull()
                    ?: throw IllegalStateException("Profile @$handleCandidate was not found.")
                val linksRes = api.getPublicActiveLinks(
                    apiKey = current.supabasePublishableKey,
                    userIdFilter = "eq.${profile.id}",
                )
                if (!linksRes.isSuccessful) {
                    throw IllegalStateException("Supabase HTTP ${linksRes.code()}: unable to load links for @$handleCandidate")
                }
                val existingById = linkDao.getAllLinksOnce().associateBy { it.id }
                val entities = linksRes.body().orEmpty().filter {
                    it.title.isNotBlank() && UrlHelper.isValidHttpUrl(it.url)
                }.map { row ->
                    LinkEntity.fromSupabaseRow(row, existing = existingById[row.id])
                }
                if (entities.isNotEmpty()) {
                    linkDao.upsertAll(entities)
                }
                if (profile.displayName.isNotBlank()) {
                    settingsStore.updateProfile(profile.displayName, current.avatarEmoji)
                }
                val now = System.currentTimeMillis()
                settingsStore.recordSyncResult(now, "Pulled ${entities.size} active link(s) for @$handleCandidate.")
                return@runCatching entities.size
            }

            // Fallback: verify LinkLeaf Next.js API server reachability via GET /api/username/check
            val siteUrl = trimmed.ifEmpty { current.backendBaseUrl }
            check(siteUrl.isNotEmpty()) {
                "Configure NEXT_PUBLIC_SUPABASE_URL & key, or enter your deployed LinkLeaf site URL."
            }
            val webApi = LinkLeafApiFactory.createWebApi(siteUrl)
            val checkRes = webApi.checkUsername(handleCandidate ?: "creator")
            if (!checkRes.isSuccessful) {
                throw IllegalStateException("HTTP ${checkRes.code()}: ${checkRes.message().ifBlank { "Backend unreachable" }}")
            }
            settingsStore.updateBackendUrl(siteUrl)
            val body = checkRes.body()
            val statusMsg = if (body?.unconfigured == true) {
                "Connected to LinkLeaf API, but Supabase is not configured on that server yet."
            } else {
                "Connected to LinkLeaf API (${body?.username ?: "ok"}). Sign in with Supabase to sync private links."
            }
            settingsStore.recordSyncResult(System.currentTimeMillis(), statusMsg)
            0
        }.onFailure { err ->
            settingsStore.recordSyncResult(null, "Pull failed: ${err.localizedMessage ?: "Unknown error"}")
        }
    }

    suspend fun pushToBackend(rawUrl: String): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val current = settingsStore.settings.value
            val trimmed = rawUrl.trim()
            if (trimmed.isNotEmpty()) {
                settingsStore.updateBackendUrl(trimmed)
            }
            check(current.isSupabaseConfigured) {
                "Configure NEXT_PUBLIC_SUPABASE_URL and NEXT_PUBLIC_SUPABASE_PUBLISHABLE_KEY in Secrets / .env to push links."
            }
            check(current.isAuthenticated) {
                "Sign in to your LinkLeaf Supabase account to push links (Row Level Security requires auth.uid())."
            }
            val userId = current.authUserId!!
            val api = LinkLeafApiFactory.createSupabaseApi(current.supabaseUrl)
            val rows = linkDao.getAllLinksOnce()
                .mapIndexed { idx, entity ->
                    entity.toDomain().copy(position = idx).toSupabaseRow(ownerUserId = userId)
                }
            if (rows.isEmpty()) {
                settingsStore.recordSyncResult(System.currentTimeMillis(), "No local links to push.")
                return@runCatching 0
            }
            val response = api.upsertLinks(
                apiKey = current.supabasePublishableKey,
                bearerToken = "Bearer ${current.authAccessToken}",
                rows = rows,
            )
            if (!response.isSuccessful) {
                throw IllegalStateException("Supabase HTTP ${response.code()}: ${response.errorBody()?.string().orEmpty().ifBlank { response.message() }}")
            }
            val count = response.body()?.size ?: rows.size
            settingsStore.recordSyncResult(System.currentTimeMillis(), "Pushed $count link(s) to Supabase.")
            count
        }.onFailure { err ->
            settingsStore.recordSyncResult(null, "Push failed: ${err.localizedMessage ?: "Unknown error"}")
        }
    }

    /**
     * Tracks a click against the real sahimplanet/Linkleaf click analytics endpoint:
     * - Prefers Supabase RPC `increment_link_click(target_link_id, click_referrer)`
     * - Falls back to Next.js `POST /api/links/{id}/click`
     */
    suspend fun recordLinkClick(link: LinkItem, referrer: String = "android-app") = withContext(Dispatchers.IO) {
        val current = settingsStore.settings.value
        val updatedLocal = link.copy(clickCount = link.clickCount + 1)
        linkDao.upsertLink(LinkEntity.fromDomain(updatedLocal))

        if (current.isSupabaseConfigured) {
            val api = LinkLeafApiFactory.createSupabaseApi(current.supabaseUrl)
            val authHeader = "Bearer ${current.authAccessToken?.takeIf { it.isNotBlank() } ?: current.supabasePublishableKey}"
            runCatching {
                api.incrementLinkClick(
                    apiKey = current.supabasePublishableKey,
                    bearerToken = authHeader,
                    body = IncrementClickRpcRequest(targetLinkId = link.id, clickReferrer = referrer),
                )
            }
        } else if (current.backendBaseUrl.isNotBlank() && UrlHelper.isValidHttpUrl(current.backendBaseUrl)) {
            val webApi = LinkLeafApiFactory.createWebApi(current.backendBaseUrl)
            runCatching {
                webApi.trackLinkClick(link.id, ClickTrackRequest(referrer = referrer))
            }
        }
    }

    suspend fun checkUsernameAvailability(username: String): Result<UsernameCheckResponse> = withContext(Dispatchers.IO) {
        runCatching {
            val normalized = LinkLeafValidation.normalizeUsername(username)
            val formatErr = LinkLeafValidation.validateUsernameFormat(normalized)
            if (formatErr != null) {
                return@runCatching UsernameCheckResponse(available = false, username = normalized, reason = formatErr)
            }
            val current = settingsStore.settings.value
            if (current.backendBaseUrl.isNotBlank() && UrlHelper.isValidHttpUrl(current.backendBaseUrl)) {
                val webApi = LinkLeafApiFactory.createWebApi(current.backendBaseUrl)
                val res = webApi.checkUsername(normalized)
                if (res.isSuccessful && res.body() != null) {
                    return@runCatching res.body()!!
                }
            }
            if (current.isSupabaseConfigured) {
                val api = LinkLeafApiFactory.createSupabaseApi(current.supabaseUrl)
                val res = api.getPublicProfileByUsername(
                    apiKey = current.supabasePublishableKey,
                    usernameFilter = "eq.$normalized",
                    select = "id",
                )
                if (res.isSuccessful) {
                    val existing = res.body()?.firstOrNull()
                    val taken = existing != null && existing.id != current.authUserId
                    return@runCatching UsernameCheckResponse(
                        available = !taken,
                        username = normalized,
                        reason = if (taken) "@$normalized is already taken." else null,
                    )
                }
            }
            UsernameCheckResponse(available = true, username = normalized, unconfigured = true)
        }
    }

    suspend fun fetchLinkPreview(url: String): Result<LinkPreviewMetaDto> = withContext(Dispatchers.IO) {
        runCatching {
            val current = settingsStore.settings.value
            check(current.backendBaseUrl.isNotBlank() && UrlHelper.isValidHttpUrl(current.backendBaseUrl)) {
                "Set your LinkLeaf Next.js server URL to fetch link previews."
            }
            val webApi = LinkLeafApiFactory.createWebApi(current.backendBaseUrl)
            val res = webApi.getLinkPreview(url)
            if (!res.isSuccessful || res.body() == null) {
                throw IllegalStateException("HTTP ${res.code()}: preview unavailable.")
            }
            res.body()!!
        }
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
            appendLine("_Linkleaf • ${items.size} links_")
            appendLine()
            items.forEach { link ->
                appendLine("## [${link.title}](${link.url})")
                appendLine("- Date: `${link.displayDate}` • Clicks: `${link.clickCount}`")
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
                ?: throw IllegalArgumentException("Invalid Linkleaf JSON payload.")
            val validLinks = parsed.links.filter {
                it.title.isNotBlank() && UrlHelper.isValidHttpUrl(it.url)
            }
            val resolvedTitle = parsed.profile?.displayName?.takeIf { it.isNotBlank() } ?: parsed.title
            if (resolvedTitle.isNotBlank()) {
                settingsStore.updateProfile(resolvedTitle, settingsStore.settings.value.avatarEmoji)
            }
            val entities = validLinks.mapIndexed { idx, dto ->
                LinkEntity.fromDto(dto).let { if (it.position == 0) it.copy(position = idx) else it }
            }
            if (entities.isNotEmpty()) {
                linkDao.upsertAll(entities)
            }
            entities.size
        }
    }

    private fun extractHandleCandidate(raw: String): String? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return null
        if (!trimmed.startsWith("http://", ignoreCase = true) &&
            !trimmed.startsWith("https://", ignoreCase = true)
        ) {
            val normalized = LinkLeafValidation.normalizeUsername(trimmed)
            return normalized.takeIf { LinkLeafValidation.validateUsernameFormat(it) == null }
        }
        return try {
            val uri = java.net.URI(trimmed)
            val segments = uri.path.orEmpty().split('/').filter { it.isNotBlank() }
            if (segments.size == 1) {
                val candidate = LinkLeafValidation.normalizeUsername(segments[0])
                candidate.takeIf { LinkLeafValidation.validateUsernameFormat(it) == null }
            } else {
                null
            }
        } catch (_: Exception) {
            null
        }
    }
}
