package com.example

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.DashboardTab
import com.example.data.LinkItem
import com.example.data.UrlHelper
import com.example.ui.LinkLeafViewModel
import com.example.ui.components.AvatarEmojiPickerDialog
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.LinkDetailDialog
import com.example.ui.components.LinkEditorDialog
import com.example.ui.components.PasswordResetDialog
import com.example.ui.components.PolicyInfoDialog
import com.example.ui.components.ProfileAvatar
import com.example.ui.components.icon
import com.example.ui.screens.AccountTabScreen
import com.example.ui.screens.AnalyticsTabScreen
import com.example.ui.screens.AppearanceTabScreen
import com.example.ui.screens.AppsTabScreen
import com.example.ui.screens.ConnectorsTabScreen
import com.example.ui.screens.EarnTabScreen
import com.example.ui.screens.LinksTabScreen
import com.example.ui.screens.LivePreviewScreen
import com.example.ui.screens.LoginScreen
import com.example.ui.screens.MessagesTabScreen
import com.example.ui.screens.ProfileTabScreen
import com.example.ui.screens.SettingsTabScreen
import com.example.ui.screens.ToolsTabScreen
import com.example.ui.theme.LinkLeafTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    private val pendingSharedUrl = mutableStateOf<Pair<String, String>?>(null)
    private val pendingOAuthCallback = mutableStateOf<Uri?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        captureIncomingIntent(intent)

        setContent {
            LinkLeafTheme {
                val vm: LinkLeafViewModel = viewModel()
                LinkLeafRoot(
                    viewModel = vm,
                    sharedLink = pendingSharedUrl.value,
                    onSharedLinkConsumed = { pendingSharedUrl.value = null },
                    oauthCallbackUri = pendingOAuthCallback.value,
                    onOAuthCallbackConsumed = { pendingOAuthCallback.value = null },
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        captureIncomingIntent(intent)
    }

    private fun captureIncomingIntent(intent: Intent?) {
        if (intent == null) return
        if (intent.action == Intent.ACTION_VIEW) {
            val data = intent.data
            if (data != null && data.scheme == "linkleaf" && data.host == "auth") {
                pendingOAuthCallback.value = data
                return
            }
        }
        if (intent.action == Intent.ACTION_SEND && intent.type == "text/plain") {
            val sharedText = intent.getStringExtra(Intent.EXTRA_TEXT).orEmpty()
            val sharedSubject = intent.getStringExtra(Intent.EXTRA_SUBJECT).orEmpty()
            val extractedUrl = UrlHelper.extractFirstUrl(sharedText) ?: sharedText.trim()
            if (extractedUrl.isNotEmpty()) {
                pendingSharedUrl.value = extractedUrl to sharedSubject
            }
        }
    }
}

@Composable
private fun LinkLeafRoot(
    viewModel: LinkLeafViewModel,
    sharedLink: Pair<String, String>?,
    onSharedLinkConsumed: () -> Unit,
    oauthCallbackUri: Uri?,
    onOAuthCallbackConsumed: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val workspace by viewModel.workspace.collectAsStateWithLifecycle()
    val authState by viewModel.authUiState.collectAsStateWithLifecycle()
    val usernameCheck by viewModel.usernameCheck.collectAsStateWithLifecycle()
    val activeTab by viewModel.dashboardTab.collectAsStateWithLifecycle()
    val showPreview by viewModel.showPreview.collectAsStateWithLifecycle()
    val previewMode by viewModel.previewMode.collectAsStateWithLifecycle()
    val resetStatus by viewModel.resetStatus.collectAsStateWithLifecycle()
    val profileSyncStatus by viewModel.profileSyncStatus.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    var showEditor by remember { mutableStateOf(false) }
    var editingLink by remember { mutableStateOf<LinkItem?>(null) }
    var prefillUrl by remember { mutableStateOf("") }
    var prefillTitle by remember { mutableStateOf("") }
    var viewingLink by remember { mutableStateOf<LinkItem?>(null) }
    var pendingDeleteLink by remember { mutableStateOf<LinkItem?>(null) }
    var showAvatarPicker by remember { mutableStateOf(false) }
    var showResetDialog by remember { mutableStateOf(false) }
    var resetInitialEmail by remember { mutableStateOf("") }
    var policyDialogMode by remember { mutableStateOf<String?>(null) } // "privacy" or "terms"
    var confirmAction by remember { mutableStateOf<String?>(null) } // "reset", "clear", "delete_account"

    val showDashboard = state.settings.isAuthenticated || workspace.localWorkspaceEntered

    LaunchedEffect(Unit) {
        viewModel.events.collect { msg -> snackbarHostState.showSnackbar(msg) }
    }

    LaunchedEffect(oauthCallbackUri) {
        if (oauthCallbackUri != null) {
            viewModel.handleOAuthCallback(oauthCallbackUri)
            onOAuthCallbackConsumed()
        }
    }

    LaunchedEffect(sharedLink) {
        if (sharedLink != null) {
            viewModel.openLocalWorkspace()
            editingLink = null
            prefillUrl = sharedLink.first
            prefillTitle = sharedLink.second
            showEditor = true
            viewModel.selectDashboardTab(DashboardTab.LINKS)
            onSharedLinkConsumed()
        }
    }

    // Back handlers
    BackHandler(enabled = showPreview) { viewModel.setShowPreview(false) }
    BackHandler(enabled = !showPreview && showDashboard && activeTab != DashboardTab.LINKS) {
        viewModel.selectDashboardTab(DashboardTab.LINKS)
    }

    // SAF launchers
    val importJsonLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                val raw = withContext(Dispatchers.IO) {
                    runCatching { context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() } }.getOrNull()
                }
                if (raw != null) viewModel.importJsonContent(raw)
                else snackbarHostState.showSnackbar("Unable to read selected JSON file.")
            }
        }
    }

    val exportJsonLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) {
            scope.launch {
                val json = viewModel.getWorkspaceExportJson()
                val ok = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { it.write(json) }
                        true
                    }.getOrDefault(false)
                }
                snackbarHostState.showSnackbar(if (ok) "Exported workspace JSON." else "Export failed.")
            }
        }
    }

    val exportMarkdownLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/markdown")) { uri ->
        if (uri != null) {
            scope.launch {
                val md = viewModel.getExportMarkdown()
                val ok = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { it.write(md) }
                        true
                    }.getOrDefault(false)
                }
                snackbarHostState.showSnackbar(if (ok) "Exported Markdown feed." else "Export failed.")
            }
        }
    }

    val openUrl: (String) -> Unit = { raw ->
        val normalized = UrlHelper.normalizeUrl(raw)
        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(normalized))) }
            .onFailure { scope.launch { snackbarHostState.showSnackbar("No app found to open URL.") } }
    }

    val copyUrl: (String) -> Unit = { url ->
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("Link URL", url))
        scope.launch { snackbarHostState.showSnackbar("URL copied.") }
    }

    val shareText: (String, String) -> Unit = { subject, body ->
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, body)
        }
        context.startActivity(Intent.createChooser(intent, subject))
    }

    val launchGoogleOAuth: () -> Unit = {
        viewModel.buildGoogleOAuthUrl().onSuccess { authUrl -> openUrl(authUrl) }
    }

    val showToast: (String) -> Unit = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            if (showDashboard && !showPreview && activeTab == DashboardTab.LINKS) {
                FloatingActionButton(
                    onClick = {
                        editingLink = null
                        prefillUrl = ""
                        prefillTitle = ""
                        showEditor = true
                    },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.testTag("add_link_fab"),
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = stringResource(R.string.action_add_link))
                }
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            if (!showDashboard) {
                LoginScreen(
                    supabaseConfigured = state.settings.isSupabaseConfigured,
                    supabaseConfigError = state.settings.supabaseConfigError,
                    authState = authState,
                    usernameCheck = usernameCheck,
                    onCheckUsername = viewModel::checkUsername,
                    onContinueWithGoogle = launchGoogleOAuth,
                    onSignIn = { email, pw -> viewModel.signInWithEmail(email, pw) },
                    onSignUp = { email, pw, handle, name -> viewModel.signUpWithEmail(email, pw, handle, name) },
                    onForgotPasswordClick = { email ->
                        viewModel.clearResetStatus()
                        resetInitialEmail = email
                        showResetDialog = true
                    },
                    onOpenLocalWorkspace = viewModel::openLocalWorkspace,
                    onOpenTerms = { policyDialogMode = "terms" },
                    onOpenPrivacy = { policyDialogMode = "privacy" },
                    onOpenDataUse = { policyDialogMode = "data_use" },
                    onOpenAgeRequirement = { policyDialogMode = "age_req" },
                    onClearAuthState = viewModel::clearAuthState,
                )
            } else if (showPreview) {
                LivePreviewScreen(
                    workspace = workspace,
                    links = state.allLinks,
                    mode = previewMode,
                    onSelectMode = viewModel::selectPreviewMode,
                    onOpenUrl = openUrl,
                    onLinkClick = viewModel::recordLinkClick,
                    onClose = { viewModel.setShowPreview(false) },
                )
            } else {
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val useRail = maxWidth >= 600.dp

                    Row(modifier = Modifier.fillMaxSize()) {
                        if (useRail) {
                            NavigationRail(
                                containerColor = MaterialTheme.colorScheme.surface,
                                modifier = Modifier.verticalScroll(rememberScrollState()),
                            ) {
                                DashboardTab.entries.forEach { tab ->
                                    val selected = activeTab == tab
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = { viewModel.selectDashboardTab(tab) },
                                        icon = { Icon(tab.icon(selected), contentDescription = tab.label) },
                                        label = { Text(tab.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                        modifier = Modifier.testTag("rail_${tab.name.lowercase()}"),
                                    )
                                }
                            }
                        }

                        Column(modifier = Modifier.weight(1f).fillMaxSize()) {
                            // Clean aligned top header (NO overlays)
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.weight(1f),
                                        ) {
                                            ProfileAvatar(
                                                photoUri = workspace.profile.avatarPhotoUri,
                                                emoji = workspace.profile.avatarEmoji,
                                                contentDescription = "Change avatar",
                                                size = 40.dp,
                                                onClick = { showAvatarPicker = true },
                                            )
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = stringResource(R.string.app_name),
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                                Text(
                                                    text = "/${workspace.profile.username.ifBlank { "username" }} • ${activeTab.label}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.width(8.dp))
                                        OutlinedButton(
                                            onClick = { viewModel.setShowPreview(true) },
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                            modifier = Modifier.testTag("open_preview_button"),
                                        ) {
                                            Icon(Icons.Outlined.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(stringResource(R.string.action_preview))
                                        }
                                    }

                                    // Scrollable dashboard tabs row on compact screens — zero truncation, zero overlap!
                                    if (!useRail) {
                                        LazyRow(
                                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            items(DashboardTab.entries, key = { it.name }) { tab ->
                                                val selected = activeTab == tab
                                                FilterChip(
                                                    selected = selected,
                                                    onClick = { viewModel.selectDashboardTab(tab) },
                                                    leadingIcon = {
                                                        Icon(tab.icon(selected), contentDescription = null, modifier = Modifier.size(16.dp))
                                                    },
                                                    label = { Text(tab.label, maxLines = 1) },
                                                    modifier = Modifier.testTag("tab_${tab.name.lowercase()}"),
                                                )
                                            }
                                        }
                                    }
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                }
                            }

                            // Active Tab Body
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .background(MaterialTheme.colorScheme.background),
                            ) {
                                when (activeTab) {
                                    DashboardTab.LINKS -> LinksTabScreen(
                                        state = state,
                                        workspace = workspace,
                                        onDismissUpdatesBanner = viewModel::dismissUpdatesBanner,
                                        onSearchQueryChange = viewModel::updateSearchQuery,
                                        onTagSelect = viewModel::selectTag,
                                        onSortSelect = viewModel::updateSortOrder,
                                        onAddClick = {
                                            editingLink = null
                                            prefillUrl = ""
                                            prefillTitle = ""
                                            showEditor = true
                                        },
                                        onImportClick = { importJsonLauncher.launch(arrayOf("application/json", "text/plain")) },
                                        onLinkClick = { viewingLink = it },
                                        onToggleLinkActive = viewModel::toggleLinkActive,
                                        onOpenUrl = { link ->
                                            viewModel.recordLinkClick(link)
                                            openUrl(link.url)
                                        },
                                        onCopyUrl = { copyUrl(it.url) },
                                        onShareLink = { shareText(it.title, "${it.title}\n${it.url}") },
                                        onDeleteLink = { pendingDeleteLink = it },
                                    )

                                    DashboardTab.PROFILE -> ProfileTabScreen(
                                        profile = workspace.profile,
                                        accountPortalUrl = workspace.settings.changeUsernameUrl.ifBlank { workspace.settings.accountPortalUrl },
                                        usernameCheck = usernameCheck,
                                        syncStatus = profileSyncStatus,
                                        onDismissSyncStatus = viewModel::dismissProfileSyncStatus,
                                        onCheckUsername = viewModel::checkUsername,
                                        onAvatarEmojiClick = { showAvatarPicker = true },
                                        onSaveProfile = viewModel::saveProfile,
                                        onSaveSocial = viewModel::addOrUpdateSocial,
                                        onDeleteSocial = viewModel::deleteSocial,
                                        onOpenUrl = openUrl,
                                        onShowMessage = showToast,
                                    )

                                    DashboardTab.APPEARANCE -> AppearanceTabScreen(
                                        appearance = workspace.appearance,
                                        onSaveAppearance = viewModel::saveAppearance,
                                    )

                                    DashboardTab.EARN -> EarnTabScreen(
                                        products = workspace.products,
                                        orders = workspace.orders,
                                        discounts = workspace.discounts,
                                        onSaveProduct = viewModel::saveProduct,
                                        onToggleProductActive = viewModel::toggleProductActive,
                                        onDeleteProduct = viewModel::deleteProduct,
                                        onSaveOrder = viewModel::saveOrder,
                                        onUpdateOrderStatus = viewModel::updateOrderStatus,
                                        onDeleteOrder = viewModel::deleteOrder,
                                        onSaveDiscount = viewModel::saveDiscount,
                                        onDeleteDiscount = viewModel::deleteDiscount,
                                        onShowMessage = showToast,
                                    )

                                    DashboardTab.MESSAGES -> MessagesTabScreen(
                                        messages = workspace.messages,
                                        broadcasts = workspace.broadcasts,
                                        spotlight = workspace.spotlight,
                                        onSaveMessage = viewModel::saveMessage,
                                        onUpdateMessageStatus = viewModel::updateMessageStatus,
                                        onDeleteMessage = viewModel::deleteMessage,
                                        onSaveBroadcast = viewModel::saveBroadcast,
                                        onDeleteBroadcast = viewModel::deleteBroadcast,
                                        onSaveSpotlight = viewModel::saveSpotlight,
                                    )

                                    DashboardTab.TOOLS -> ToolsTabScreen(
                                        tools = workspace.tools,
                                        verified = workspace.profile.verified,
                                        onUpdateTools = viewModel::updateTools,
                                        onAddSubscriber = viewModel::addSubscriber,
                                        onAddAutoReply = viewModel::addAutoReply,
                                        onJumpToTab = viewModel::selectDashboardTab,
                                        onShowMessage = showToast,
                                    )

                                    DashboardTab.APPS -> AppsTabScreen(
                                        apps = workspace.apps,
                                        onSaveApp = viewModel::saveAppListing,
                                        onDeleteApp = viewModel::deleteAppListing,
                                        onOpenUrl = openUrl,
                                        onShowMessage = showToast,
                                    )

                                    DashboardTab.CONNECTORS -> ConnectorsTabScreen(
                                        connectors = workspace.connectors,
                                        onSaveConnector = viewModel::saveConnector,
                                        onTestWebhook = viewModel::testWebhook,
                                    )

                                    DashboardTab.ANALYTICS -> AnalyticsTabScreen(
                                        links = state.allLinks,
                                        orders = workspace.orders,
                                        prefs = workspace.analyticsPrefs,
                                        onUpdatePrefs = viewModel::updateAnalyticsPrefs,
                                        onExportReport = { report -> shareText("LinkLeaf Analytics", report) },
                                    )

                                    DashboardTab.SETTINGS -> SettingsTabScreen(
                                        workspace = workspace,
                                        state = state,
                                        onUpdateSettings = viewModel::updateSettings,
                                        onSaveAppearance = viewModel::saveAppearance,
                                        onSaveBackendUrl = viewModel::saveBackendUrl,
                                        onPullSync = viewModel::pullFromBackend,
                                        onPushSync = viewModel::pushToBackend,
                                        onExportJson = { exportJsonLauncher.launch("linkleaf-workspace.json") },
                                        onImportJson = { importJsonLauncher.launch(arrayOf("application/json", "text/plain")) },
                                        onExportMarkdown = { exportMarkdownLauncher.launch("linkleaf-feed.md") },
                                        onResetCustomizationClick = { confirmAction = "reset" },
                                        onOpenPrivacy = { policyDialogMode = "privacy" },
                                        onOpenTerms = { policyDialogMode = "terms" },
                                        onOpenDataUse = { policyDialogMode = "data_use" },
                                        onOpenAgeRequirement = { policyDialogMode = "age_req" },
                                    )

                                    DashboardTab.ACCOUNT -> AccountTabScreen(
                                        workspace = workspace,
                                        state = state,
                                        onAvatarEmojiClick = { showAvatarPicker = true },
                                        onSelectPlan = viewModel::selectPlanTier,
                                        onForgotPasswordClick = { email ->
                                            viewModel.clearResetStatus()
                                            resetInitialEmail = email
                                            showResetDialog = true
                                        },
                                        onOpenUrl = openUrl,
                                        onOpenPrivacy = { policyDialogMode = "privacy" },
                                        onOpenTerms = { policyDialogMode = "terms" },
                                        onOpenDataUse = { policyDialogMode = "data_use" },
                                        onOpenAgeRequirement = { policyDialogMode = "age_req" },
                                        onLinkGoogleIdentity = {
                                            viewModel.startGoogleLinkIdentity { url -> openUrl(url) }
                                        },
                                        onSignOutClick = viewModel::signOut,
                                        onClearWorkspaceClick = { confirmAction = "clear" },
                                        onDeleteAccountClick = { confirmAction = "delete_account" },
                                        onShowMessage = showToast,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Dialogs
    if (showEditor) {
        LinkEditorDialog(
            initialLink = editingLink,
            prefillUrl = prefillUrl,
            prefillTitle = prefillTitle,
            existingTags = state.tagSummaries.map { it.tag },
            onDismiss = { showEditor = false; editingLink = null },
            onSave = { title, url, summary, tagsCsv, viaUrl ->
                viewModel.saveLink(editingLink?.id, title, url, summary, tagsCsv, viaUrl, editingLink?.timestampEpochMillis)
                showEditor = false
                editingLink = null
            },
        )
    }

    viewingLink?.let { link ->
        LinkDetailDialog(
            link = link,
            onDismiss = { viewingLink = null },
            onOpenUrl = { raw ->
                if (raw == link.url) viewModel.recordLinkClick(link)
                openUrl(raw)
            },
            onCopyUrl = copyUrl,
            onShare = { shareText(it.title, "${it.title}\n${it.url}") },
            onEdit = { toEdit -> viewingLink = null; editingLink = toEdit; showEditor = true },
            onDelete = { toDelete -> viewingLink = null; pendingDeleteLink = toDelete },
        )
    }

    pendingDeleteLink?.let { link ->
        ConfirmActionDialog(
            title = stringResource(R.string.dialog_delete_title),
            body = "\"${link.title}\" — ${stringResource(R.string.dialog_delete_body)}",
            confirmLabel = stringResource(R.string.action_delete),
            onConfirm = { viewModel.deleteLink(link.id); pendingDeleteLink = null },
            onDismiss = { pendingDeleteLink = null },
        )
    }

    if (showAvatarPicker) {
        AvatarEmojiPickerDialog(
            selectedEmoji = workspace.profile.avatarEmoji,
            onSelect = { emoji -> viewModel.updateAvatarEmoji(emoji); showAvatarPicker = false },
            onDismiss = { showAvatarPicker = false },
        )
    }

    if (showResetDialog) {
        PasswordResetDialog(
            initialEmail = resetInitialEmail,
            statusMessage = resetStatus,
            onSendReset = viewModel::sendPasswordReset,
            onDismiss = { showResetDialog = false; viewModel.clearResetStatus() },
        )
    }

    policyDialogMode?.let { mode ->
        val (title, body, url) = when (mode) {
            "privacy" -> Triple(
                "Privacy Policy",
                "LinkLeaf stores your workspace locally on-device unless you sign in and sync with your configured Supabase backend. No ad trackers or third-party cookies are used.",
                workspace.settings.privacyPolicyUrl,
            )
            "terms" -> Triple(
                "Terms of Service",
                "By using LinkLeaf you agree to publish only lawful links, products, and content you own or have permission to share. You control your exported data at any time.",
                workspace.settings.termsUrl,
            )
            "data_use" -> Triple(
                "How Data Is Used",
                "Review how LinkLeaf stores, processes, and protects your profile, link, and analytics data in the full documentation online.",
                workspace.settings.dataUseUrl,
            )
            else -> Triple(
                "Age Requirement",
                "Review the minimum age requirement and account eligibility rules for using LinkLeaf in the full document online.",
                workspace.settings.ageRequirementUrl,
            )
        }
        PolicyInfoDialog(
            title = title,
            body = body,
            portalUrl = url,
            onOpenUrl = openUrl,
            onDismiss = { policyDialogMode = null },
        )
    }

    confirmAction?.let { action ->
        when (action) {
            "reset" -> ConfirmActionDialog(
                title = "Reset customization?",
                body = "This resets theme, button shape, SEO toggles, and analytics preferences to defaults.",
                confirmLabel = "Reset",
                onConfirm = { viewModel.resetCustomization(); confirmAction = null },
                onDismiss = { confirmAction = null },
            )
            "clear" -> ConfirmActionDialog(
                title = "Clear workspace data?",
                body = "This removes all local links, products, orders, discounts, messages, and settings from this device.",
                confirmLabel = "Clear All",
                onConfirm = { viewModel.clearAllWorkspaceData(); confirmAction = null },
                onDismiss = { confirmAction = null },
            )
            "delete_account" -> ConfirmActionDialog(
                title = "Delete account?",
                body = "This clears your local workspace and signs you out. If you use Supabase cloud auth, also remove the account in your Account Portal.",
                confirmLabel = "Delete & Sign Out",
                onConfirm = {
                    viewModel.clearAllWorkspaceData()
                    viewModel.signOut()
                    confirmAction = null
                },
                onDismiss = { confirmAction = null },
            )
        }
    }
}
