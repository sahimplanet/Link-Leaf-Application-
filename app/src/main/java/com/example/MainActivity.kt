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
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Tag
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material.icons.outlined.Tag
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.LinkItem
import com.example.data.UrlHelper
import com.example.ui.AppDestination
import com.example.ui.LinkLeafViewModel
import com.example.ui.components.AuthDialog
import com.example.ui.components.AuthMode
import com.example.ui.components.AvatarEmojiPickerDialog
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.LinkDetailDialog
import com.example.ui.components.LinkEditorDialog
import com.example.ui.screens.FeedScreen
import com.example.ui.screens.SyncScreen
import com.example.ui.screens.TagsScreen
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
                LinkLeafApp(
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
private fun LinkLeafApp(
    viewModel: LinkLeafViewModel,
    sharedLink: Pair<String, String>?,
    onSharedLinkConsumed: () -> Unit,
    oauthCallbackUri: Uri?,
    onOAuthCallbackConsumed: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val authState by viewModel.authUiState.collectAsStateWithLifecycle()
    val usernameCheck by viewModel.usernameCheck.collectAsStateWithLifecycle()
    val currentTab by viewModel.currentTab.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    var showEditor by remember { mutableStateOf(false) }
    var editingLink by remember { mutableStateOf<LinkItem?>(null) }
    var prefillUrl by remember { mutableStateOf("") }
    var prefillTitle by remember { mutableStateOf("") }
    var viewingLink by remember { mutableStateOf<LinkItem?>(null) }
    var pendingDeleteLink by remember { mutableStateOf<LinkItem?>(null) }
    var showClearAllDialog by remember { mutableStateOf(false) }
    var showAvatarPicker by remember { mutableStateOf(false) }
    var showAuthDialog by remember { mutableStateOf(false) }
    var authDialogMode by remember { mutableStateOf(AuthMode.SIGN_IN) }

    LaunchedEffect(Unit) {
        viewModel.events.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    LaunchedEffect(oauthCallbackUri) {
        if (oauthCallbackUri != null) {
            showAuthDialog = false
            viewModel.handleOAuthCallback(oauthCallbackUri)
            onOAuthCallbackConsumed()
        }
    }

    LaunchedEffect(sharedLink) {
        if (sharedLink != null) {
            editingLink = null
            prefillUrl = sharedLink.first
            prefillTitle = sharedLink.second
            showEditor = true
            viewModel.selectTab(AppDestination.FEED)
            onSharedLinkConsumed()
        }
    }

    // Back from secondary tabs returns to Feed
    BackHandler(enabled = currentTab != AppDestination.FEED) {
        viewModel.selectTab(AppDestination.FEED)
    }

    // Zero-permission SAF launchers for linkleaf.v1 JSON / Markdown import & export
    val importJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val raw = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    }.getOrNull()
                }
                if (raw != null) {
                    viewModel.importJsonContent(raw)
                } else {
                    snackbarHostState.showSnackbar("Unable to read selected JSON file.")
                }
            }
        }
    }

    val exportJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val json = viewModel.getExportJson()
                val ok = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { it.write(json) }
                        true
                    }.getOrDefault(false)
                }
                snackbarHostState.showSnackbar(
                    if (ok) "Exported linkleaf.v1 JSON feed." else "Failed to write JSON file.",
                )
            }
        }
    }

    val exportMarkdownLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/markdown"),
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val md = viewModel.getExportMarkdown()
                val ok = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { it.write(md) }
                        true
                    }.getOrDefault(false)
                }
                snackbarHostState.showSnackbar(
                    if (ok) "Exported Markdown feed." else "Failed to write Markdown file.",
                )
            }
        }
    }

    val openUrl: (String) -> Unit = { rawUrl ->
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(rawUrl))
            context.startActivity(intent)
        }.onFailure {
            scope.launch { snackbarHostState.showSnackbar("No app found to open this URL.") }
        }
    }

    val copyUrl: (String) -> Unit = { url ->
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("Link URL", url))
        scope.launch { snackbarHostState.showSnackbar("URL copied to clipboard.") }
    }

    val shareLink: (LinkItem) -> Unit = { link ->
        val shareText = buildString {
            appendLine(link.title)
            append(link.url)
            if (!link.summary.isNullOrBlank()) {
                appendLine()
                append(link.summary)
            }
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, link.title)
            putExtra(Intent.EXTRA_TEXT, shareText)
        }
        context.startActivity(Intent.createChooser(intent, "Share link"))
    }

    val shareFeed: () -> Unit = {
        scope.launch {
            val md = viewModel.getExportMarkdown()
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, state.settings.feedTitle)
                putExtra(Intent.EXTRA_TEXT, md)
            }
            context.startActivity(Intent.createChooser(intent, "Share feed"))
        }
    }

    val launchGoogleOAuth: () -> Unit = {
        viewModel.buildGoogleOAuthUrl()
            .onSuccess { authUrl ->
                openUrl(authUrl)
            }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            floatingActionButton = {
                if (currentTab == AppDestination.FEED) {
                    if (useRail) {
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
                            Icon(
                                imageVector = Icons.Outlined.Add,
                                contentDescription = stringResource(R.string.action_add_link),
                            )
                        }
                    } else {
                        ExtendedFloatingActionButton(
                            onClick = {
                                editingLink = null
                                prefillUrl = ""
                                prefillTitle = ""
                                showEditor = true
                            },
                            icon = {
                                Icon(
                                    imageVector = Icons.Outlined.Add,
                                    contentDescription = null,
                                )
                            },
                            text = { Text(stringResource(R.string.action_add_link)) },
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.testTag("add_link_fab"),
                        )
                    }
                }
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        windowInsets = WindowInsets.navigationBars,
                    ) {
                        AppDestination.entries.forEach { dest ->
                            val selected = currentTab == dest
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(dest) },
                                icon = { DestinationIcon(dest, selected) },
                                label = { Text(destinationLabel(dest)) },
                                modifier = Modifier.testTag("nav_${dest.name.lowercase()}"),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                    ) {
                        AppDestination.entries.forEach { dest ->
                            val selected = currentTab == dest
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(dest) },
                                icon = { DestinationIcon(dest, selected) },
                                label = { Text(destinationLabel(dest)) },
                                modifier = Modifier.testTag("rail_${dest.name.lowercase()}"),
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    when (currentTab) {
                        AppDestination.FEED -> {
                            FeedScreen(
                                state = state,
                                onAvatarClick = { showAvatarPicker = true },
                                onAccountClick = {
                                    viewModel.clearAuthState()
                                    if (state.settings.isAuthenticated) {
                                        viewModel.selectTab(AppDestination.SYNC)
                                    } else {
                                        authDialogMode = AuthMode.SIGN_IN
                                        showAuthDialog = true
                                    }
                                },
                                onSearchQueryChange = viewModel::updateSearchQuery,
                                onTagSelect = viewModel::selectTag,
                                onSortSelect = viewModel::updateSortOrder,
                                onAddClick = {
                                    editingLink = null
                                    prefillUrl = ""
                                    prefillTitle = ""
                                    showEditor = true
                                },
                                onImportClick = {
                                    importJsonLauncher.launch(arrayOf("application/json", "text/plain"))
                                },
                                onLinkClick = { viewingLink = it },
                                onOpenUrl = { link ->
                                    viewModel.recordLinkClick(link)
                                    openUrl(link.url)
                                },
                                onCopyUrl = { copyUrl(it.url) },
                                onShareLink = shareLink,
                                onDeleteLink = { pendingDeleteLink = it },
                            )
                        }

                        AppDestination.TAGS -> {
                            TagsScreen(
                                state = state,
                                onTagClick = { tag -> viewModel.openFeedWithTag(tag) },
                                onAddClick = {
                                    editingLink = null
                                    prefillUrl = ""
                                    prefillTitle = ""
                                    showEditor = true
                                },
                            )
                        }

                        AppDestination.SYNC -> {
                            SyncScreen(
                                state = state,
                                onAvatarClick = { showAvatarPicker = true },
                                onSignInClick = {
                                    viewModel.clearAuthState()
                                    authDialogMode = AuthMode.SIGN_IN
                                    showAuthDialog = true
                                },
                                onSignUpClick = {
                                    viewModel.clearAuthState()
                                    authDialogMode = AuthMode.SIGN_UP
                                    showAuthDialog = true
                                },
                                onGoogleSignInClick = launchGoogleOAuth,
                                onSignOutClick = viewModel::signOut,
                                onSaveProfile = { title, emoji ->
                                    viewModel.updateProfile(title, emoji)
                                },
                                onSaveBackendUrl = viewModel::saveBackendUrl,
                                onPullSync = viewModel::pullFromBackend,
                                onPushSync = viewModel::pushToBackend,
                                onImportJson = {
                                    importJsonLauncher.launch(arrayOf("application/json", "text/plain"))
                                },
                                onExportJson = {
                                    exportJsonLauncher.launch("linkleaf-feed.json")
                                },
                                onExportMarkdown = {
                                    exportMarkdownLauncher.launch("linkleaf-feed.md")
                                },
                                onShareFeed = shareFeed,
                                onClearAllClick = { showClearAllDialog = true },
                            )
                        }
                    }
                }
            }
        }
    }

    if (showEditor) {
        LinkEditorDialog(
            initialLink = editingLink,
            prefillUrl = prefillUrl,
            prefillTitle = prefillTitle,
            existingTags = state.tagSummaries.map { it.tag },
            onDismiss = {
                showEditor = false
                editingLink = null
                prefillUrl = ""
                prefillTitle = ""
            },
            onSave = { title, url, summary, tagsCsv, viaUrl ->
                viewModel.saveLink(
                    existingId = editingLink?.id,
                    title = title,
                    url = url,
                    summary = summary,
                    tagsCsv = tagsCsv,
                    viaUrl = viaUrl,
                    existingTimestamp = editingLink?.timestampEpochMillis,
                )
                showEditor = false
                editingLink = null
                prefillUrl = ""
                prefillTitle = ""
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
            onShare = shareLink,
            onEdit = { toEdit ->
                viewingLink = null
                editingLink = toEdit
                showEditor = true
            },
            onDelete = { toDelete ->
                viewingLink = null
                pendingDeleteLink = toDelete
            },
        )
    }

    pendingDeleteLink?.let { link ->
        ConfirmActionDialog(
            title = stringResource(R.string.dialog_delete_title),
            body = "\"${link.title}\" — ${stringResource(R.string.dialog_delete_body)}",
            confirmLabel = stringResource(R.string.action_delete),
            onConfirm = {
                viewModel.deleteLink(link.id)
                pendingDeleteLink = null
            },
            onDismiss = { pendingDeleteLink = null },
        )
    }

    if (showClearAllDialog) {
        ConfirmActionDialog(
            title = stringResource(R.string.dialog_clear_title),
            body = stringResource(R.string.dialog_clear_body),
            confirmLabel = stringResource(R.string.action_clear_all),
            onConfirm = {
                viewModel.clearAllLinks()
                showClearAllDialog = false
            },
            onDismiss = { showClearAllDialog = false },
        )
    }

    if (showAvatarPicker) {
        AvatarEmojiPickerDialog(
            selectedEmoji = state.settings.avatarEmoji,
            onSelect = { emoji ->
                viewModel.updateAvatarEmoji(emoji)
                showAvatarPicker = false
            },
            onDismiss = { showAvatarPicker = false },
        )
    }

    if (showAuthDialog) {
        AuthDialog(
            initialMode = authDialogMode,
            avatarEmoji = state.settings.avatarEmoji,
            supabaseConfigured = state.settings.isSupabaseConfigured,
            authState = authState,
            usernameCheck = usernameCheck,
            onCheckUsername = viewModel::checkUsername,
            onSignIn = { email, password ->
                viewModel.signInWithEmail(email, password) {
                    showAuthDialog = false
                }
            },
            onSignUp = { email, password, username, displayName ->
                viewModel.signUpWithEmail(email, password, username, displayName) {
                    showAuthDialog = false
                }
            },
            onContinueWithGoogle = launchGoogleOAuth,
            onClearAuthState = viewModel::clearAuthState,
            onDismiss = {
                viewModel.clearAuthState()
                showAuthDialog = false
            },
        )
    }
}

@Composable
private fun DestinationIcon(destination: AppDestination, selected: Boolean) {
    val icon = when (destination) {
        AppDestination.FEED -> if (selected) Icons.Filled.Bookmarks else Icons.Outlined.Bookmarks
        AppDestination.TAGS -> if (selected) Icons.Filled.Tag else Icons.Outlined.Tag
        AppDestination.SYNC -> if (selected) Icons.Filled.Sync else Icons.Outlined.Sync
    }
    Icon(
        imageVector = icon,
        contentDescription = destinationLabel(destination),
    )
}

@Composable
private fun destinationLabel(destination: AppDestination): String = when (destination) {
    AppDestination.FEED -> stringResource(R.string.nav_feed)
    AppDestination.TAGS -> stringResource(R.string.nav_tags)
    AppDestination.SYNC -> stringResource(R.string.nav_sync)
}
