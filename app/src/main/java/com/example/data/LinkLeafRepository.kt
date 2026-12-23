package com.example.data

import android.net.Uri
import android.util.Base64
import com.example.data.local.FeedSettingsStore
import com.example.data.local.LinkDao
import com.example.data.local.LinkEntity
import com.example.data.remote.LinkLeafApiFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.net.URI
import java.net.URLDecoder
import java.net.URLEncoder
import java.security.MessageDigest
import java.security.SecureRandom

/**
 * Coordinates local Room persistence with the real backend from:
 * https://github.com/sahimplanet/Linkleaf
 * - Supabase Auth (`/auth/v1/signup`, `/auth/v1/token`, `/auth/v1/user`, `/auth/v1/authorize`, `/auth/v1/logout`)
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
        val current = settingsStore.settings.value
        if (current.isSupabaseConfigured && current.isAuthenticated) {
            val userId = current.authUserId!!
            val api = LinkLeafApiFactory.createSupabaseApi(current.supabaseUrl)
            runCatching {
                api.upsertLinks(
                    apiKey = current.supabasePublishableKey,
                    bearerToken = "Bearer ${current.authAccessToken}",
                    rows = listOf(item.toSupabaseRow(userId)),
                )
            }
        }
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

    suspend fun updateProfile(feedTitle: String, avatarEmoji: String) = withContext(Dispatchers.IO) {
        settingsStore.updateProfile(feedTitle, avatarEmoji)
        val current = settingsStore.settings.value
        if (current.isSupabaseConfigured && current.isAuthenticated) {
            val api = LinkLeafApiFactory.createSupabaseApi(current.supabaseUrl)
            runCatching {
                api.updateProfile(
                    apiKey = current.supabasePublishableKey,
                    bearerToken = "Bearer ${current.authAccessToken}",
                    idFilter = "eq.${current.authUserId}",
                    body = ProfileUpdateRequest(displayName = feedTitle.trim().take(60)),
                )
            }
        }
    }

    fun updateAvatarEmoji(emoji: String) {
        settingsStore.updateAvatarEmoji(emoji)
    }

    fun updateBackendUrl(url: String) {
        settingsStore.updateBackendUrl(url)
    }

    suspend fun signInSupabase(email: String, password: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val current = settingsStore.settings.value
            check(current.isSupabaseConfigured) {
                "Supabase is not configured yet. Set NEXT_PUBLIC_SUPABASE_URL and NEXT_PUBLIC_SUPABASE_PUBLISHABLE_KEY in AI Studio Secrets."
            }
            val api = LinkLeafApiFactory.createSupabaseApi(current.supabaseUrl)
            val res = api.signInWithPassword(
                apiKey = current.supabasePublishableKey,
                body = SupabaseAuthRequest(email = email.trim(), password = password),
            )
            if (!res.isSuccessful) {
                val errBody = res.errorBody()?.string().orEmpty()
                throw IllegalStateException(parseAuthError(errBody, res.code(), res.message()))
            }
            val body = res.body() ?: throw IllegalStateException("Empty sign-in response.")
            val token = body.accessToken
                ?: throw IllegalStateException(body.errorDescription ?: body.msg ?: "Missing access token.")
            val user = body.user ?: throw IllegalStateException("Missing user payload.")
            hydrateSessionAndPullLinks(
                supabaseUrl = current.supabaseUrl,
                apiKey = current.supabasePublishableKey,
                accessToken = token,
                refreshToken = body.refreshToken,
                userId = user.id,
                email = user.email,
            )
            user.email ?: user.id
        }
    }

    suspend fun signUpSupabase(
        email: String,
        password: String,
        username: String,
        displayName: String,
    ): Result<SignUpOutcome> = withContext(Dispatchers.IO) {
        runCatching {
            val current = settingsStore.settings.value
            check(current.isSupabaseConfigured) {
                "Supabase is not configured yet. Set NEXT_PUBLIC_SUPABASE_URL and NEXT_PUBLIC_SUPABASE_PUBLISHABLE_KEY in AI Studio Secrets."
            }
            val cleanedHandle = LinkLeafValidation.normalizeUsername(username)
            val formatErr = LinkLeafValidation.validateUsernameFormat(cleanedHandle)
            require(formatErr == null) { formatErr!! }

            val availability = checkUsernameAvailability(cleanedHandle).getOrNull()
            if (availability != null && !availability.available && availability.unconfigured != true) {
                throw IllegalStateException(availability.reason ?: "@$cleanedHandle is already taken.")
            }

            val cleanDisplay = displayName.trim().ifEmpty { cleanedHandle }.take(60)
            val api = LinkLeafApiFactory.createSupabaseApi(current.supabaseUrl)
            val res = api.signUp(
                apiKey = current.supabasePublishableKey,
                body = SupabaseAuthRequest(
                    email = email.trim(),
                    password = password,
                    data = mapOf(
                        "username" to cleanedHandle,
                        "display_name" to cleanDisplay,
                    ),
                ),
            )
            if (!res.isSuccessful) {
                val errBody = res.errorBody()?.string().orEmpty()
                throw IllegalStateException(parseAuthError(errBody, res.code(), res.message()))
            }
            val body = res.body() ?: throw IllegalStateException("Empty sign-up response.")
            val token = body.accessToken
            val user = body.user
            if (!token.isNullOrBlank() && user != null) {
                val count = hydrateSessionAndPullLinks(
                    supabaseUrl = current.supabaseUrl,
                    apiKey = current.supabasePublishableKey,
                    accessToken = token,
                    refreshToken = body.refreshToken,
                    userId = user.id,
                    email = user.email ?: email.trim(),
                    fallbackUsername = cleanedHandle,
                    fallbackDisplayName = cleanDisplay,
                )
                SignUpOutcome.SignedIn(user.email ?: email.trim(), count)
            } else {
                SignUpOutcome.ConfirmationRequired(email.trim())
            }
        }
    }

    /**
     * Generates a Supabase Hosted Google OAuth authorize URL using PKCE (S256).
     * Also supports implicit `#access_token` redirects if the Supabase project uses implicit flow.
     */
    fun buildGoogleOAuthLaunchUrl(redirectUri: String = OAUTH_REDIRECT_URI): Result<String> {
        return runCatching {
            val current = settingsStore.settings.value
            check(current.isSupabaseConfigured) {
                "Supabase is not configured yet. Set NEXT_PUBLIC_SUPABASE_URL and NEXT_PUBLIC_SUPABASE_PUBLISHABLE_KEY in AI Studio Secrets, and enable Google in Supabase Auth."
            }
            val verifier = generatePkceVerifier()
            val challenge = computePkceChallenge(verifier)
            settingsStore.savePendingPkceVerifier(verifier)

            val base = LinkLeafApiFactory.normalizeBaseUrl(current.supabaseUrl)
            val encodedRedirect = URLEncoder.encode(redirectUri, "UTF-8")
            val encodedChallenge = URLEncoder.encode(challenge, "UTF-8")
            "${base}auth/v1/authorize?provider=google&redirect_to=$encodedRedirect&code_challenge=$encodedChallenge&code_challenge_method=s256&prompt=select_account"
        }
    }

    suspend fun completeGoogleOAuthCallback(callbackUri: Uri): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val current = settingsStore.settings.value
            check(current.isSupabaseConfigured) {
                "Supabase is not configured yet."
            }

            val queryError = callbackUri.getQueryParameter("error_description")
                ?: callbackUri.getQueryParameter("error")
            val fragmentParams = parseKeyValueParams(callbackUri.fragment)
            val fragmentError = fragmentParams["error_description"] ?: fragmentParams["error"]
            if (!queryError.isNullOrBlank() || !fragmentError.isNullOrBlank()) {
                throw IllegalStateException(queryError ?: fragmentError ?: "Google sign-in was cancelled.")
            }

            val api = LinkLeafApiFactory.createSupabaseApi(current.supabaseUrl)
            val authCode = callbackUri.getQueryParameter("code")

            val (accessToken, refreshToken, knownUser) = if (!authCode.isNullOrBlank()) {
                val verifier = settingsStore.consumePendingPkceVerifier()
                    ?: throw IllegalStateException("Missing PKCE verifier for Google sign-in. Please try again.")
                val tokenRes = api.exchangePkceCode(
                    apiKey = current.supabasePublishableKey,
                    body = SupabasePkceRequest(authCode = authCode, codeVerifier = verifier),
                )
                if (!tokenRes.isSuccessful) {
                    val err = tokenRes.errorBody()?.string().orEmpty()
                    throw IllegalStateException(parseAuthError(err, tokenRes.code(), tokenRes.message()))
                }
                val body = tokenRes.body() ?: throw IllegalStateException("Empty Google OAuth token response.")
                Triple(
                    body.accessToken ?: throw IllegalStateException("Missing access token."),
                    body.refreshToken,
                    body.user,
                )
            } else {
                val token = fragmentParams["access_token"]
                    ?: callbackUri.getQueryParameter("access_token")
                    ?: throw IllegalStateException("Google OAuth callback did not contain an access token or code.")
                val refresh = fragmentParams["refresh_token"]
                    ?: callbackUri.getQueryParameter("refresh_token")
                Triple(token, refresh, null)
            }

            val user = knownUser ?: run {
                val userRes = api.getUser(
                    apiKey = current.supabasePublishableKey,
                    bearerToken = "Bearer $accessToken",
                )
                if (!userRes.isSuccessful || userRes.body() == null) {
                    throw IllegalStateException("Unable to load Supabase user profile (HTTP ${userRes.code()}).")
                }
                userRes.body()!!
            }

            hydrateSessionAndPullLinks(
                supabaseUrl = current.supabaseUrl,
                apiKey = current.supabasePublishableKey,
                accessToken = accessToken,
                refreshToken = refreshToken,
                userId = user.id,
                email = user.email,
            )
            user.email ?: user.id
        }
    }

    private suspend fun hydrateSessionAndPullLinks(
        supabaseUrl: String,
        apiKey: String,
        accessToken: String,
        refreshToken: String?,
        userId: String,
        email: String?,
        fallbackUsername: String? = null,
        fallbackDisplayName: String? = null,
    ): Int {
        val api = LinkLeafApiFactory.createSupabaseApi(supabaseUrl)
        val bearer = "Bearer $accessToken"
        val profile = runCatching {
            api.getProfileById(apiKey = apiKey, bearerToken = bearer, idFilter = "eq.$userId")
                .body()?.firstOrNull()
        }.getOrNull()

        settingsStore.saveAuthSession(
            userId = userId,
            email = email,
            accessToken = accessToken,
            refreshToken = refreshToken,
            username = profile?.username ?: fallbackUsername,
        )

        val resolvedName = profile?.displayName?.takeIf { it.isNotBlank() } ?: fallbackDisplayName
        if (!resolvedName.isNullOrBlank()) {
            settingsStore.updateProfile(resolvedName, settingsStore.settings.value.avatarEmoji)
        }

        val linksRes = runCatching {
            api.getLinks(apiKey = apiKey, bearerToken = bearer, userIdFilter = "eq.$userId")
        }.getOrNull()

        val rows = linksRes?.body().orEmpty()
        val existingById = linkDao.getAllLinksOnce().associateBy { it.id }
        val entities = rows.filter {
            it.title.isNotBlank() && UrlHelper.isValidHttpUrl(it.url)
        }.map { row ->
            LinkEntity.fromSupabaseRow(row, existing = existingById[row.id])
        }
        if (entities.isNotEmpty()) {
            linkDao.upsertAll(entities)
        }
        settingsStore.recordSyncResult(System.currentTimeMillis(), "Signed in and synced ${entities.size} link(s).")
        return entities.size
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
            settingsStore.recordSyncResult(null, "Signed out of Linkleaf.")
        }
    }

    suspend fun pullFromBackend(rawUrl: String): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val current = settingsStore.settings.value
            val trimmed = rawUrl.trim()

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
                settingsStore.recordSyncResult(System.currentTimeMillis(), "Pulled ${entities.size} link(s) from Supabase.")
                return@runCatching entities.size
            }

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
                settingsStore.recordSyncResult(System.currentTimeMillis(), "Pulled ${entities.size} active link(s) for @$handleCandidate.")
                return@runCatching entities.size
            }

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
                "Connected to LinkLeaf API (${body?.username ?: "ok"}). Sign in to sync your account links."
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
                "Configure NEXT_PUBLIC_SUPABASE_URL and NEXT_PUBLIC_SUPABASE_PUBLISHABLE_KEY in AI Studio Secrets to push links."
            }
            check(current.isAuthenticated) {
                "Sign in to your Linkleaf Supabase account first."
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
            if (current.backendBaseUrl.isNotBlank() && UrlHelper.isValidHttpUrl(current.backendBaseUrl)) {
                val webApi = LinkLeafApiFactory.createWebApi(current.backendBaseUrl)
                val res = webApi.checkUsername(normalized)
                if (res.isSuccessful && res.body() != null) {
                    return@runCatching res.body()!!
                }
            }
            UsernameCheckResponse(available = true, username = normalized, unconfigured = true)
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
            val uri = URI(trimmed)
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

    private fun parseAuthError(rawBody: String, code: Int, fallback: String): String {
        val jsonHint = listOf("msg", "error_description", "message", "error")
            .firstNotNullOfOrNull { key ->
                Regex(""""$key"\s*:\s*"([^"]+)"""").find(rawBody)?.groupValues?.getOrNull(1)
            }
        return jsonHint ?: fallback.ifBlank { "HTTP $code authentication error." }
    }

    private fun parseKeyValueParams(raw: String?): Map<String, String> {
        if (raw.isNullOrBlank()) return emptyMap()
        return raw.split('&')
            .mapNotNull { pair ->
                val idx = pair.indexOf('=')
                if (idx <= 0) return@mapNotNull null
                val key = URLDecoder.decode(pair.substring(0, idx), "UTF-8")
                val value = URLDecoder.decode(pair.substring(idx + 1), "UTF-8")
                key to value
            }
            .toMap()
    }

    private fun generatePkceVerifier(): String {
        val bytes = ByteArray(32)
        SecureRandom().nextBytes(bytes)
        return Base64.encodeToString(bytes, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
    }

    private fun computePkceChallenge(verifier: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(verifier.toByteArray(Charsets.US_ASCII))
        return Base64.encodeToString(digest, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
    }

    companion object {
        const val OAUTH_REDIRECT_URI = "linkleaf://auth/callback"
    }
}
