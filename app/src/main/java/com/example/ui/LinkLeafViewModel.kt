package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.DomainSummary
import com.example.data.FeedSettings
import com.example.data.LinkItem
import com.example.data.LinkLeafRepository
import com.example.data.SortOrder
import com.example.data.SyncState
import com.example.data.TagSummary
import com.example.data.UrlHelper
import com.example.data.local.FeedSettingsStore
import com.example.data.local.LinkLeafDatabase
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class AppDestination {
    FEED,
    TAGS,
    SYNC,
}

data class LinkLeafUiState(
    val allLinks: List<LinkItem> = emptyList(),
    val filteredLinks: List<LinkItem> = emptyList(),
    val tagSummaries: List<TagSummary> = emptyList(),
    val domainSummaries: List<DomainSummary> = emptyList(),
    val selectedTag: String? = null,
    val searchQuery: String = "",
    val sortOrder: SortOrder = SortOrder.NEWEST,
    val settings: FeedSettings = FeedSettings(),
    val syncState: SyncState = SyncState.Idle,
)

class LinkLeafViewModel(application: Application) : AndroidViewModel(application) {
    private val database = LinkLeafDatabase.getInstance(application)
    private val settingsStore = FeedSettingsStore(application)
    private val repository = LinkLeafRepository(database.linkDao(), settingsStore)

    private val _selectedTag = MutableStateFlow<String?>(null)
    private val _searchQuery = MutableStateFlow("")
    private val _sortOrder = MutableStateFlow(SortOrder.NEWEST)
    private val _syncState = MutableStateFlow<SyncState>(SyncState.Idle)
    private val _authUiState = MutableStateFlow<com.example.data.AuthUiState>(com.example.data.AuthUiState.Idle)
    val authUiState: StateFlow<com.example.data.AuthUiState> = _authUiState.asStateFlow()

    private val _usernameCheck = MutableStateFlow<com.example.data.UsernameCheckResponse?>(null)
    val usernameCheck: StateFlow<com.example.data.UsernameCheckResponse?> = _usernameCheck.asStateFlow()

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val events: SharedFlow<String> = _events.asSharedFlow()

    private val _currentTab = MutableStateFlow(AppDestination.FEED)
    val currentTab: StateFlow<AppDestination> = _currentTab.asStateFlow()

    val uiState: StateFlow<LinkLeafUiState> = combine(
        repository.links,
        _selectedTag,
        _searchQuery,
        _sortOrder,
        repository.settings,
    ) { allLinks, selectedTag, query, sortOrder, settings ->
        val normalizedQuery = query.trim().lowercase()
        val activeTag = selectedTag?.takeIf { tag ->
            allLinks.any { it.tags.contains(tag) }
        }

        val filtered = allLinks
            .filter { link ->
                val matchesTag = activeTag == null || link.tags.contains(activeTag)
                val matchesQuery = normalizedQuery.isEmpty() ||
                    link.title.lowercase().contains(normalizedQuery) ||
                    link.url.lowercase().contains(normalizedQuery) ||
                    (link.summary?.lowercase()?.contains(normalizedQuery) == true) ||
                    link.tags.any { it.contains(normalizedQuery) } ||
                    (link.viaUrl?.lowercase()?.contains(normalizedQuery) == true)
                matchesTag && matchesQuery
            }
            .let { list ->
                when (sortOrder) {
                    SortOrder.NEWEST -> list.sortedByDescending { it.timestampEpochMillis }
                    SortOrder.OLDEST -> list.sortedBy { it.timestampEpochMillis }
                    SortOrder.TITLE -> list.sortedBy { it.title.lowercase() }
                }
            }

        val tagCounts = allLinks
            .flatMap { it.tags }
            .groupingBy { it }
            .eachCount()
            .entries
            .sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key })
            .map { TagSummary(it.key, it.value) }

        val domainCounts = allLinks
            .map { it.domain.lowercase() }
            .groupingBy { it }
            .eachCount()
            .entries
            .sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key })
            .map { DomainSummary(it.key, it.value) }

        LinkLeafUiState(
            allLinks = allLinks,
            filteredLinks = filtered,
            tagSummaries = tagCounts,
            domainSummaries = domainCounts,
            selectedTag = activeTag,
            searchQuery = query,
            sortOrder = sortOrder,
            settings = settings,
            syncState = _syncState.value,
        )
    }.combine(_syncState) { state, sync ->
        state.copy(syncState = sync)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = LinkLeafUiState(settings = settingsStore.settings.value),
    )

    fun selectTab(tab: AppDestination) {
        _currentTab.value = tab
    }

    fun openFeedWithTag(tag: String) {
        _selectedTag.value = tag
        _currentTab.value = AppDestination.FEED
    }

    fun selectTag(tag: String?) {
        _selectedTag.value = if (_selectedTag.value == tag) null else tag
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun updateSortOrder(order: SortOrder) {
        _sortOrder.value = order
    }

    fun saveLink(
        existingId: String?,
        title: String,
        url: String,
        summary: String,
        tagsCsv: String,
        viaUrl: String,
        existingTimestamp: Long?,
    ) {
        viewModelScope.launch {
            val normalizedUrl = UrlHelper.normalizeUrl(url)
            val normalizedVia = viaUrl.trim().takeIf { it.isNotEmpty() }?.let { UrlHelper.normalizeUrl(it) }
            val existing = existingId?.let { id -> uiState.value.allLinks.firstOrNull { it.id == id } }
            val item = LinkItem(
                id = existingId ?: UrlHelper.generateId(),
                title = title.trim().take(80),
                url = normalizedUrl,
                timestampEpochMillis = existingTimestamp ?: System.currentTimeMillis(),
                summary = summary.trim().takeIf { it.isNotEmpty() }?.take(120),
                tags = UrlHelper.parseTagsCsv(tagsCsv),
                viaUrl = normalizedVia,
                userId = existing?.userId ?: uiState.value.settings.authUserId,
                icon = existing?.icon ?: "link",
                isActive = existing?.isActive ?: true,
                position = existing?.position ?: uiState.value.allLinks.size,
                clickCount = existing?.clickCount ?: 0,
            )
            repository.saveLink(item)
            _events.emit(if (existingId == null) "Link saved to feed." else "Link updated.")
        }
    }

    fun recordLinkClick(link: LinkItem) {
        viewModelScope.launch {
            repository.recordLinkClick(link)
        }
    }

    fun deleteLink(id: String) {
        viewModelScope.launch {
            repository.deleteLink(id)
            _events.emit("Link removed.")
        }
    }

    fun clearAllLinks() {
        viewModelScope.launch {
            repository.clearAllLinks()
            _selectedTag.value = null
            _events.emit("All local links cleared.")
        }
    }

    fun updateAvatarEmoji(emoji: String) {
        repository.updateAvatarEmoji(emoji)
    }

    fun updateProfile(feedTitle: String, avatarEmoji: String) {
        viewModelScope.launch {
            repository.updateProfile(feedTitle, avatarEmoji)
            _events.emit("Feed profile updated.")
        }
    }

    fun clearAuthState() {
        _authUiState.value = com.example.data.AuthUiState.Idle
    }

    fun checkUsername(username: String) {
        viewModelScope.launch {
            repository.checkUsernameAvailability(username)
                .onSuccess { _usernameCheck.value = it }
        }
    }

    fun signInWithEmail(email: String, password: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _authUiState.value = com.example.data.AuthUiState.Loading("Signing in…")
            repository.signInSupabase(email, password)
                .onSuccess { id ->
                    _authUiState.value = com.example.data.AuthUiState.Idle
                    _events.emit("Signed in as $id")
                    onSuccess()
                }
                .onFailure { err ->
                    _authUiState.value = com.example.data.AuthUiState.Error(
                        err.localizedMessage ?: "Sign-in failed.",
                    )
                }
        }
    }

    fun signUpWithEmail(
        email: String,
        password: String,
        username: String,
        displayName: String,
        onSignedIn: () -> Unit,
    ) {
        viewModelScope.launch {
            _authUiState.value = com.example.data.AuthUiState.Loading("Creating account…")
            repository.signUpSupabase(email, password, username, displayName)
                .onSuccess { outcome ->
                    when (outcome) {
                        is com.example.data.SignUpOutcome.SignedIn -> {
                            _authUiState.value = com.example.data.AuthUiState.Idle
                            _events.emit("Account created and signed in as ${outcome.identifier}")
                            onSignedIn()
                        }
                        is com.example.data.SignUpOutcome.ConfirmationRequired -> {
                            _authUiState.value = com.example.data.AuthUiState.Notice(
                                "Account created! Check ${outcome.email} to confirm your email, then sign in.",
                            )
                        }
                    }
                }
                .onFailure { err ->
                    _authUiState.value = com.example.data.AuthUiState.Error(
                        err.localizedMessage ?: "Sign-up failed.",
                    )
                }
        }
    }

    fun buildGoogleOAuthUrl(): Result<String> {
        val result = repository.buildGoogleOAuthLaunchUrl()
        result.onFailure { err ->
            _authUiState.value = com.example.data.AuthUiState.Error(
                err.localizedMessage ?: "Unable to start Google Sign-In.",
            )
            viewModelScope.launch {
                _events.emit(err.localizedMessage ?: "Unable to start Google Sign-In.")
            }
        }
        return result
    }

    fun handleOAuthCallback(uri: android.net.Uri) {
        viewModelScope.launch {
            _authUiState.value = com.example.data.AuthUiState.Loading("Completing Google sign-in…")
            repository.completeGoogleOAuthCallback(uri)
                .onSuccess { id ->
                    _authUiState.value = com.example.data.AuthUiState.Idle
                    _events.emit("Signed in with Google as $id")
                }
                .onFailure { err ->
                    val msg = err.localizedMessage ?: "Google sign-in failed."
                    _authUiState.value = com.example.data.AuthUiState.Error(msg)
                    _events.emit("Google sign-in failed: $msg")
                }
        }
    }

    fun signOut() {
        viewModelScope.launch {
            repository.signOutSupabase()
            _authUiState.value = com.example.data.AuthUiState.Idle
            _events.emit("Signed out.")
        }
    }

    fun saveBackendUrl(url: String) {
        repository.updateBackendUrl(url)
        viewModelScope.launch {
            _events.emit("Backend URL saved.")
        }
    }

    fun importJsonContent(rawJson: String) {
        viewModelScope.launch {
            repository.importFeedJson(rawJson)
                .onSuccess { count ->
                    _events.emit("Imported $count link(s) from Linkleaf JSON.")
                }
                .onFailure { err ->
                    _events.emit("Import failed: ${err.localizedMessage ?: "Invalid JSON"}")
                }
        }
    }

    suspend fun getExportJson(): String = repository.exportFeedJson()

    suspend fun getExportMarkdown(): String = repository.exportFeedMarkdown()

    fun pullFromBackend(rawUrl: String) {
        val url = rawUrl.trim()
        val hasSupabase = uiState.value.settings.isSupabaseConfigured
        if (!hasSupabase && url.isNotEmpty() && !UrlHelper.isValidHttpUrl(url)) {
            _syncState.value = SyncState.Error("Enter a valid http:// or https:// backend URL.")
            return
        }
        viewModelScope.launch {
            _syncState.value = SyncState.Running("Syncing from Linkleaf backend…")
            repository.pullFromBackend(url)
                .onSuccess { count ->
                    val msg = if (count > 0) "Pulled $count link(s) from Linkleaf backend." else uiState.value.settings.lastSyncStatus ?: "Connected to Linkleaf backend."
                    _syncState.value = SyncState.Success(msg)
                    _events.emit(msg)
                }
                .onFailure { err ->
                    val msg = err.localizedMessage ?: "Unable to reach backend."
                    _syncState.value = SyncState.Error(msg)
                    _events.emit("Sync failed: $msg")
                }
        }
    }

    fun pushToBackend(rawUrl: String) {
        val url = rawUrl.trim()
        val hasSupabase = uiState.value.settings.isSupabaseConfigured
        if (!hasSupabase && url.isNotEmpty() && !UrlHelper.isValidHttpUrl(url)) {
            _syncState.value = SyncState.Error("Enter a valid http:// or https:// backend URL.")
            return
        }
        viewModelScope.launch {
            _syncState.value = SyncState.Running("Pushing local links to Linkleaf backend…")
            repository.pushToBackend(url)
                .onSuccess { count ->
                    val msg = "Pushed $count link(s) to Linkleaf backend."
                    _syncState.value = SyncState.Success(msg)
                    _events.emit(msg)
                }
                .onFailure { err ->
                    val msg = err.localizedMessage ?: "Unable to push to backend."
                    _syncState.value = SyncState.Error(msg)
                    _events.emit("Push failed: $msg")
                }
        }
    }

    fun clearSyncBanner() {
        _syncState.value = SyncState.Idle
    }
}
