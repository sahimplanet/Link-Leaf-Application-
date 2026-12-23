package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AnalyticsPreferences
import com.example.data.AppStoreListing
import com.example.data.AppearanceState
import com.example.data.AudienceSubscriber
import com.example.data.AuthUiState
import com.example.data.AutoReplyRule
import com.example.data.BroadcastPost
import com.example.data.CreatorToolsState
import com.example.data.DashboardTab
import com.example.data.DiscountVoucher
import com.example.data.DomainSummary
import com.example.data.FeedSettings
import com.example.data.LinkItem
import com.example.data.LinkLeafRepository
import com.example.data.LinkLeafValidation
import com.example.data.OrderItem
import com.example.data.PlanTier
import com.example.data.PreviewMode
import com.example.data.ProductItem
import com.example.data.ProfileExtendedState
import com.example.data.RemoteSyncResult
import com.example.data.SessionHydrationSummary
import com.example.data.SignUpOutcome
import com.example.data.SocialIconEntry
import com.example.data.SortOrder
import com.example.data.SpotlightState
import com.example.data.SyncState
import com.example.data.TagSummary
import com.example.data.UrlHelper
import com.example.data.UsernameCheckResponse
import com.example.data.VisitorMessage
import com.example.data.WorkspaceSettingsState
import com.example.data.WorkspaceState
import com.example.data.local.FeedSettingsStore
import com.example.data.local.LinkLeafDatabase
import com.example.data.local.WorkspaceStore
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

sealed class ProfileSyncBanner {
    data object Saving : ProfileSyncBanner()
    data class Synced(val message: String) : ProfileSyncBanner()
    data class Partial(val message: String) : ProfileSyncBanner()
    data class Failed(val message: String) : ProfileSyncBanner()
    data class LocalOnly(val message: String) : ProfileSyncBanner()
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
    private val workspaceStore = WorkspaceStore(application)
    private val repository = LinkLeafRepository(database.linkDao(), settingsStore)

    private val _selectedTag = MutableStateFlow<String?>(null)
    private val _searchQuery = MutableStateFlow("")
    private val _sortOrder = MutableStateFlow(SortOrder.NEWEST)
    private val _syncState = MutableStateFlow<SyncState>(SyncState.Idle)
    private val _authUiState = MutableStateFlow<AuthUiState>(AuthUiState.Idle)
    val authUiState: StateFlow<AuthUiState> = _authUiState.asStateFlow()

    private val _usernameCheck = MutableStateFlow<UsernameCheckResponse?>(null)
    val usernameCheck: StateFlow<UsernameCheckResponse?> = _usernameCheck.asStateFlow()

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val events: SharedFlow<String> = _events.asSharedFlow()

    private val _currentTab = MutableStateFlow(AppDestination.FEED)
    val currentTab: StateFlow<AppDestination> = _currentTab.asStateFlow()

    private val _dashboardTab = MutableStateFlow(DashboardTab.LINKS)
    val dashboardTab: StateFlow<DashboardTab> = _dashboardTab.asStateFlow()

    private val _showPreview = MutableStateFlow(false)
    val showPreview: StateFlow<Boolean> = _showPreview.asStateFlow()

    private val _previewMode = MutableStateFlow(PreviewMode.PHONE)
    val previewMode: StateFlow<PreviewMode> = _previewMode.asStateFlow()

    private val _resetStatus = MutableStateFlow<String?>(null)
    val resetStatus: StateFlow<String?> = _resetStatus.asStateFlow()

    private val _profileSyncStatus = MutableStateFlow<ProfileSyncBanner?>(null)
    val profileSyncStatus: StateFlow<ProfileSyncBanner?> = _profileSyncStatus.asStateFlow()

    val workspace: StateFlow<WorkspaceState> = workspaceStore.state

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

    // --- Navigation & Shell ---
    fun selectTab(tab: AppDestination) {
        _currentTab.value = tab
    }

    fun selectDashboardTab(tab: DashboardTab) {
        _dashboardTab.value = tab
    }

    fun setShowPreview(visible: Boolean) {
        _showPreview.value = visible
    }

    fun selectPreviewMode(mode: PreviewMode) {
        _previewMode.value = mode
    }

    fun openLocalWorkspace() {
        workspaceStore.update { it.copy(localWorkspaceEntered = true) }
    }

    fun exitToLogin() {
        workspaceStore.update { it.copy(localWorkspaceEntered = false) }
        _showPreview.value = false
    }

    // --- Links ---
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
            val syncRes = repository.saveLink(item)
            val baseLabel = if (existingId == null) "Link added" else "Link updated"
            when (syncRes) {
                RemoteSyncResult.Synced -> _events.emit("$baseLabel and synced to Supabase.")
                RemoteSyncResult.LocalOnly -> _events.emit("$baseLabel locally.")
                is RemoteSyncResult.PartialSync -> _events.emit("$baseLabel (${syncRes.notice})")
                is RemoteSyncResult.Failed -> _events.emit("$baseLabel locally (sync failed: ${syncRes.error})")
            }
        }
    }

    fun toggleLinkActive(link: LinkItem) {
        viewModelScope.launch {
            when (val syncRes = repository.saveLink(link.copy(isActive = !link.isActive))) {
                is RemoteSyncResult.Failed -> _events.emit("Link toggle saved locally (sync failed: ${syncRes.error})")
                else -> Unit
            }
        }
    }

    fun recordLinkClick(link: LinkItem) {
        viewModelScope.launch {
            repository.recordLinkClick(link)
        }
    }

    fun deleteLink(id: String) {
        viewModelScope.launch {
            when (val syncRes = repository.deleteLink(id)) {
                RemoteSyncResult.Synced -> _events.emit("Link deleted from device and Supabase.")
                RemoteSyncResult.LocalOnly -> _events.emit("Link deleted locally.")
                is RemoteSyncResult.PartialSync -> _events.emit("Link deleted (${syncRes.notice})")
                is RemoteSyncResult.Failed -> _events.emit("Link deleted locally (sync failed: ${syncRes.error})")
            }
        }
    }

    fun clearAllLinks() {
        viewModelScope.launch {
            repository.clearAllLinks()
            _selectedTag.value = null
            _events.emit("All links cleared.")
        }
    }

    // --- Profile & Socials ---
    fun dismissProfileSyncStatus() {
        _profileSyncStatus.value = null
    }

    fun updateAvatarEmoji(emoji: String) {
        repository.updateAvatarEmoji(emoji)
        workspaceStore.update { it.copy(profile = it.profile.copy(avatarEmoji = emoji)) }
    }

    fun saveProfile(profile: ProfileExtendedState) {
        workspaceStore.update { it.copy(profile = profile) }
        viewModelScope.launch {
            _profileSyncStatus.value = ProfileSyncBanner.Saving
            when (val res = repository.syncProfileDetails(profile)) {
                RemoteSyncResult.Synced -> {
                    _profileSyncStatus.value = ProfileSyncBanner.Synced("Profile saved and synced to Supabase.")
                    _events.emit("Profile saved and synced to Supabase.")
                }
                RemoteSyncResult.LocalOnly -> {
                    _profileSyncStatus.value = ProfileSyncBanner.LocalOnly("Profile saved on this device. Sign in to sync with Supabase.")
                    _events.emit("Profile saved locally.")
                }
                is RemoteSyncResult.PartialSync -> {
                    _profileSyncStatus.value = ProfileSyncBanner.Partial(res.notice)
                    _events.emit(res.notice)
                }
                is RemoteSyncResult.Failed -> {
                    _profileSyncStatus.value = ProfileSyncBanner.Failed(res.error)
                    _events.emit("Saved locally (sync failed: ${res.error})")
                }
            }
        }
    }

    fun addOrUpdateSocial(entry: SocialIconEntry) {
        workspaceStore.update { ws ->
            val current = ws.profile.socials
            val updated = if (current.any { it.id == entry.id }) {
                current.map { if (it.id == entry.id) entry else it }
            } else {
                current + entry
            }
            ws.copy(profile = ws.profile.copy(socials = updated))
        }
        emitAsync("Social link saved.")
    }

    fun deleteSocial(id: String) {
        workspaceStore.update { ws ->
            ws.copy(profile = ws.profile.copy(socials = ws.profile.socials.filterNot { it.id == id }))
        }
        emitAsync("Social link removed.")
    }

    // --- Appearance ---
    fun saveAppearance(appearance: AppearanceState) {
        workspaceStore.update { it.copy(appearance = appearance) }
        viewModelScope.launch {
            when (val res = repository.syncAppearance(appearance)) {
                RemoteSyncResult.Synced -> _events.emit("Appearance saved and synced.")
                RemoteSyncResult.LocalOnly -> _events.emit("Appearance saved locally.")
                is RemoteSyncResult.PartialSync -> _events.emit("Appearance saved (${res.notice})")
                is RemoteSyncResult.Failed -> _events.emit("Appearance saved locally (sync failed: ${res.error})")
            }
        }
    }

    // --- Earn: Products, Orders, Discounts ---
    fun saveProduct(product: ProductItem) {
        workspaceStore.update { ws ->
            val exists = ws.products.any { it.id == product.id }
            val next = if (exists) ws.products.map { if (it.id == product.id) product else it } else listOf(product) + ws.products
            ws.copy(products = next)
        }
        emitAsync("Product published.")
    }

    fun toggleProductActive(id: String) {
        workspaceStore.update { ws ->
            ws.copy(products = ws.products.map { if (it.id == id) it.copy(active = !it.active) else it })
        }
    }

    fun deleteProduct(id: String) {
        workspaceStore.update { ws -> ws.copy(products = ws.products.filterNot { it.id == id }) }
        emitAsync("Product deleted.")
    }

    fun saveOrder(order: OrderItem) {
        workspaceStore.update { ws ->
            val exists = ws.orders.any { it.id == order.id }
            val next = if (exists) ws.orders.map { if (it.id == order.id) order else it } else listOf(order) + ws.orders
            ws.copy(orders = next)
        }
        emitAsync("Order saved.")
    }

    fun updateOrderStatus(id: String, status: String) {
        workspaceStore.update { ws ->
            ws.copy(orders = ws.orders.map { if (it.id == id) it.copy(status = status) else it })
        }
    }

    fun deleteOrder(id: String) {
        workspaceStore.update { ws -> ws.copy(orders = ws.orders.filterNot { it.id == id }) }
        emitAsync("Order deleted.")
    }

    fun saveDiscount(voucher: DiscountVoucher) {
        workspaceStore.update { ws ->
            val exists = ws.discounts.any { it.id == voucher.id }
            val next = if (exists) ws.discounts.map { if (it.id == voucher.id) voucher else it } else listOf(voucher) + ws.discounts
            ws.copy(discounts = next)
        }
        emitAsync("Discount voucher saved.")
    }

    fun deleteDiscount(id: String) {
        workspaceStore.update { ws -> ws.copy(discounts = ws.discounts.filterNot { it.id == id }) }
        emitAsync("Discount removed.")
    }

    // --- Messages, Broadcasts, Spotlight ---
    fun saveMessage(msg: VisitorMessage) {
        workspaceStore.update { ws ->
            val exists = ws.messages.any { it.id == msg.id }
            val next = if (exists) ws.messages.map { if (it.id == msg.id) msg else it } else listOf(msg) + ws.messages
            ws.copy(messages = next)
        }
        emitAsync("Message saved.")
    }

    fun updateMessageStatus(id: String, status: String) {
        workspaceStore.update { ws ->
            ws.copy(messages = ws.messages.map { if (it.id == id) it.copy(status = status) else it })
        }
    }

    fun deleteMessage(id: String) {
        workspaceStore.update { ws -> ws.copy(messages = ws.messages.filterNot { it.id == id }) }
    }

    fun saveBroadcast(post: BroadcastPost) {
        workspaceStore.update { ws ->
            val exists = ws.broadcasts.any { it.id == post.id }
            val next = if (exists) ws.broadcasts.map { if (it.id == post.id) post else it } else listOf(post) + ws.broadcasts
            ws.copy(broadcasts = next)
        }
        emitAsync("Broadcast published.")
    }

    fun deleteBroadcast(id: String) {
        workspaceStore.update { ws -> ws.copy(broadcasts = ws.broadcasts.filterNot { it.id == id }) }
    }

    fun saveSpotlight(spotlight: SpotlightState) {
        workspaceStore.update { it.copy(spotlight = spotlight) }
        emitAsync("Spotlight updated.")
    }

    // --- Tools ---
    fun updateTools(transform: (CreatorToolsState) -> CreatorToolsState) {
        workspaceStore.update { it.copy(tools = transform(it.tools)) }
    }

    fun addSubscriber(email: String, name: String) {
        val clean = email.trim()
        if (!clean.contains("@")) return
        val entry = AudienceSubscriber(id = UrlHelper.generateId(), email = clean, name = name.trim())
        workspaceStore.update { ws ->
            ws.copy(tools = ws.tools.copy(subscribers = listOf(entry) + ws.tools.subscribers))
        }
        emitAsync("Subscriber added.")
    }

    fun addAutoReply(keyword: String, replyText: String) {
        val rule = AutoReplyRule(id = UrlHelper.generateId(), keyword = keyword.trim(), replyText = replyText.trim())
        workspaceStore.update { ws ->
            ws.copy(tools = ws.tools.copy(autoReplies = listOf(rule) + ws.tools.autoReplies))
        }
        emitAsync("Auto-reply added.")
    }

    // --- Apps ---
    fun saveAppListing(app: AppStoreListing) {
        workspaceStore.update { ws ->
            val exists = ws.apps.any { it.id == app.id }
            val next = if (exists) ws.apps.map { if (it.id == app.id) app else it } else listOf(app) + ws.apps
            ws.copy(apps = next)
        }
        emitAsync("App listing saved.")
    }

    fun deleteAppListing(id: String) {
        workspaceStore.update { ws -> ws.copy(apps = ws.apps.filterNot { it.id == id }) }
        emitAsync("App removed.")
    }

    // --- Connectors ---
    fun saveConnector(id: String, value: String, enabled: Boolean) {
        workspaceStore.update { ws ->
            ws.copy(
                connectors = ws.connectors.map {
                    if (it.id == id) it.copy(value = value.trim(), enabled = enabled) else it
                },
            )
        }
        emitAsync("Connector updated.")
    }

    fun testWebhook(url: String) {
        viewModelScope.launch {
            _events.emit("Sending webhook ping…")
            repository.pingWebhook(url)
                .onSuccess { status ->
                    workspaceStore.update { ws ->
                        ws.copy(
                            connectors = ws.connectors.map {
                                if (it.id == "webhook") it.copy(lastPingStatus = status, value = url.trim()) else it
                            },
                        )
                    }
                    _events.emit("Webhook response: $status")
                }
                .onFailure { err ->
                    val status = "Failed: ${err.localizedMessage ?: "unreachable"}"
                    workspaceStore.update { ws ->
                        ws.copy(
                            connectors = ws.connectors.map {
                                if (it.id == "webhook") it.copy(lastPingStatus = status) else it
                            },
                        )
                    }
                    _events.emit(status)
                }
        }
    }

    // --- Analytics ---
    fun updateAnalyticsPrefs(transform: (AnalyticsPreferences) -> AnalyticsPreferences) {
        workspaceStore.update { it.copy(analyticsPrefs = transform(it.analyticsPrefs)) }
    }

    // --- Settings & Account ---
    fun updateSettings(transform: (WorkspaceSettingsState) -> WorkspaceSettingsState) {
        workspaceStore.update { it.copy(settings = transform(it.settings)) }
    }

    fun dismissUpdatesBanner() {
        workspaceStore.update { it.copy(settings = it.settings.copy(updatesBannerDismissed = true)) }
    }

    fun selectPlanTier(tier: PlanTier) {
        workspaceStore.update { it.copy(planTierId = tier.id) }
        emitAsync("Plan set to ${tier.label}.")
    }

    fun resetCustomization() {
        workspaceStore.update {
            it.copy(
                appearance = AppearanceState(),
                settings = WorkspaceSettingsState(),
                analyticsPrefs = AnalyticsPreferences(),
            )
        }
        emitAsync("Customization reset to defaults.")
    }

    fun clearAllWorkspaceData() {
        viewModelScope.launch {
            repository.clearAllLinks()
            workspaceStore.clearAll()
            _selectedTag.value = null
            _dashboardTab.value = DashboardTab.LINKS
            _events.emit("All workspace data cleared.")
        }
    }

    // --- Auth ---
    fun clearAuthState() {
        _authUiState.value = AuthUiState.Idle
    }

    fun clearResetStatus() {
        _resetStatus.value = null
    }

    fun checkUsername(username: String) {
        viewModelScope.launch {
            repository.checkUsernameAvailability(username)
                .onSuccess { _usernameCheck.value = it }
        }
    }

    private fun applyHydration(
        emailFallback: String?,
        usernameFallback: String?,
        displayNameFallback: String?,
        hydration: SessionHydrationSummary?,
    ) {
        workspaceStore.update { ws ->
            val p = ws.profile
            val nextPhoto = p.avatarPhotoUri?.takeIf { it.isNotBlank() } ?: hydration?.remoteAvatarUrl
            val nextProfile = p.copy(
                accountEmail = uiState.value.settings.authEmail ?: emailFallback ?: p.accountEmail,
                username = uiState.value.settings.username ?: usernameFallback ?: p.username,
                displayName = displayNameFallback?.takeIf { it.isNotBlank() } ?: uiState.value.settings.feedTitle.takeIf { it != "My Link Feed" } ?: p.displayName,
                avatarPhotoUri = nextPhoto,
                bio = hydration?.bio?.takeIf { it.isNotBlank() } ?: p.bio,
                location = hydration?.location?.takeIf { it.isNotBlank() } ?: p.location,
                verified = hydration?.verified ?: p.verified,
                ceoTagEnabled = hydration?.ceoTagEnabled ?: p.ceoTagEnabled,
                roleType = hydration?.roleType?.takeIf { it.isNotBlank() } ?: p.roleType,
                companyName = hydration?.companyName?.takeIf { it.isNotBlank() } ?: p.companyName,
                verificationRequested = hydration?.verificationRequested ?: p.verificationRequested,
                verificationNote = hydration?.verificationNote?.takeIf { it.isNotBlank() } ?: p.verificationNote,
            )
            val nextAppearance = ws.appearance.copy(
                themeId = hydration?.themeId ?: ws.appearance.themeId,
                buttonShapeId = hydration?.buttonShapeId ?: ws.appearance.buttonShapeId,
            )
            ws.copy(
                localWorkspaceEntered = true,
                profile = nextProfile,
                appearance = nextAppearance,
            )
        }
    }

    fun signInWithEmail(email: String, password: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _authUiState.value = AuthUiState.Loading("Signing in…")
            repository.signInSupabase(email, password)
                .onSuccess { (id, hydration) ->
                    applyHydration(email.trim(), null, null, hydration)
                    _authUiState.value = AuthUiState.Idle
                    _events.emit("Signed in as $id")
                    onSuccess()
                }
                .onFailure { err ->
                    _authUiState.value = AuthUiState.Error(err.localizedMessage ?: "Sign-in failed.")
                }
        }
    }

    fun signUpWithEmail(
        email: String,
        password: String,
        username: String,
        displayName: String,
        onSignedIn: () -> Unit = {},
    ) {
        viewModelScope.launch {
            _authUiState.value = AuthUiState.Loading("Creating account…")
            repository.signUpSupabase(email, password, username, displayName)
                .onSuccess { outcome ->
                    when (outcome) {
                        is SignUpOutcome.SignedIn -> {
                            applyHydration(
                                emailFallback = email.trim(),
                                usernameFallback = LinkLeafValidation.normalizeUsername(username),
                                displayNameFallback = displayName.trim().ifBlank { username },
                                hydration = outcome.hydration,
                            )
                            _authUiState.value = AuthUiState.Idle
                            _events.emit("Account created and signed in as ${outcome.identifier}")
                            onSignedIn()
                        }
                        is SignUpOutcome.ConfirmationRequired -> {
                            _authUiState.value = AuthUiState.Notice(
                                "Account created! Check ${outcome.email} to confirm your email, then sign in.",
                            )
                        }
                    }
                }
                .onFailure { err ->
                    _authUiState.value = AuthUiState.Error(err.localizedMessage ?: "Sign-up failed.")
                }
        }
    }

    fun sendPasswordReset(email: String) {
        viewModelScope.launch {
            _resetStatus.value = "Sending reset link…"
            repository.sendPasswordRecovery(email)
                .onSuccess {
                    _resetStatus.value = "Password reset email sent to ${email.trim()}."
                }
                .onFailure { err ->
                    _resetStatus.value = err.localizedMessage ?: "Unable to send reset email."
                }
        }
    }

    fun buildGoogleOAuthUrl(): Result<String> {
        val result = repository.buildGoogleOAuthLaunchUrl()
        result.onFailure { err ->
            _authUiState.value = AuthUiState.Error(err.localizedMessage ?: "Unable to start Google Sign-In.")
            emitAsync(err.localizedMessage ?: "Unable to start Google Sign-In.")
        }
        return result
    }

    fun startGoogleLinkIdentity(onUrlReady: (String) -> Unit) {
        viewModelScope.launch {
            _events.emit("Connecting to Google to link your account…")
            repository.linkGoogleIdentity()
                .onSuccess { url -> onUrlReady(url) }
                .onFailure { err ->
                    val msg = err.localizedMessage ?: "Unable to link Google account."
                    _events.emit("Google link failed: $msg")
                }
        }
    }

    fun handleOAuthCallback(uri: Uri) {
        viewModelScope.launch {
            _authUiState.value = AuthUiState.Loading("Completing Google sign-in…")
            repository.completeGoogleOAuthCallback(uri)
                .onSuccess { (id, hydration) ->
                    applyHydration(null, null, null, hydration)
                    _authUiState.value = AuthUiState.Idle
                    _events.emit("Signed in with Google as $id")
                }
                .onFailure { err ->
                    val msg = err.localizedMessage ?: "Google sign-in failed."
                    _authUiState.value = AuthUiState.Error(msg)
                    _events.emit("Google sign-in failed: $msg")
                }
        }
    }

    fun signOut() {
        viewModelScope.launch {
            repository.signOutSupabase()
            workspaceStore.update { it.copy(localWorkspaceEntered = false) }
            _showPreview.value = false
            _authUiState.value = AuthUiState.Idle
            _events.emit("Signed out.")
        }
    }

    fun saveBackendUrl(url: String) {
        repository.updateBackendUrl(url)
        emitAsync("Backend URL saved.")
    }

    // --- Export / Import ---
    suspend fun getExportJson(): String = repository.exportFeedJson()
    suspend fun getExportMarkdown(): String = repository.exportFeedMarkdown()
    fun getWorkspaceExportJson(): String = workspaceStore.exportJson()

    fun importJsonContent(rawJson: String) {
        viewModelScope.launch {
            // Try workspace JSON first if it contains "appearance" or "connectors"
            if (rawJson.contains("\"appearance\"") || rawJson.contains("\"connectors\"")) {
                workspaceStore.parseWorkspaceJson(rawJson)
                    .onSuccess { ws ->
                        workspaceStore.replace(ws.copy(localWorkspaceEntered = true))
                        _events.emit("Workspace JSON imported.")
                        return@launch
                    }
            }
            repository.importFeedJson(rawJson)
                .onSuccess { count -> _events.emit("Imported $count link(s) from JSON.") }
                .onFailure { err -> _events.emit("Import failed: ${err.localizedMessage ?: "Invalid JSON"}") }
        }
    }

    fun pullFromBackend(rawUrl: String) {
        val url = rawUrl.trim()
        val hasSupabase = uiState.value.settings.isSupabaseConfigured
        if (!hasSupabase && url.isNotEmpty() && !UrlHelper.isValidHttpUrl(url)) {
            _syncState.value = SyncState.Error("Enter a valid http:// or https:// backend URL.")
            return
        }
        viewModelScope.launch {
            _syncState.value = SyncState.Running("Syncing from LinkLeaf backend…")
            repository.pullFromBackend(url)
                .onSuccess { count ->
                    val msg = if (count > 0) "Pulled $count link(s)." else uiState.value.settings.lastSyncStatus ?: "Connected."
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
            _syncState.value = SyncState.Running("Pushing links to backend…")
            repository.pushToBackend(url)
                .onSuccess { count ->
                    val msg = "Pushed $count link(s)."
                    _syncState.value = SyncState.Success(msg)
                    _events.emit(msg)
                }
                .onFailure { err ->
                    val msg = err.localizedMessage ?: "Unable to push."
                    _syncState.value = SyncState.Error(msg)
                    _events.emit("Push failed: $msg")
                }
        }
    }

    private fun emitAsync(msg: String) {
        viewModelScope.launch { _events.emit(msg) }
    }
}
