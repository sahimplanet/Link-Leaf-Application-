package com.example.ui.screens

import android.net.Uri
import android.provider.OpenableColumns
import java.io.File
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.BackgroundBlendMode
import com.example.data.LinkLeafValidation
import com.example.data.ProfileBackgroundSwatches
import com.example.data.ProfileExtendedState
import com.example.data.SocialIconEntry
import com.example.data.SocialPlatformCatalog
import com.example.data.UrlHelper
import com.example.data.UsernameCheckResponse
import com.example.ui.ProfileSyncBanner
import com.example.ui.components.AlignedSwitchRow
import com.example.ui.components.AppVersionFooter
import com.example.ui.components.ProfileAvatar
import com.example.ui.components.StatusPill
import com.example.ui.components.StudioSectionCard

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileTabScreen(
    profile: ProfileExtendedState,
    accountPortalUrl: String,
    usernameCheck: UsernameCheckResponse?,
    syncStatus: ProfileSyncBanner? = null,
    onDismissSyncStatus: () -> Unit = {},
    onCheckUsername: (String) -> Unit,
    onAvatarEmojiClick: () -> Unit,
    onSaveProfile: (ProfileExtendedState) -> Unit,
    onSaveSocial: (SocialIconEntry) -> Unit,
    onDeleteSocial: (String) -> Unit,
    onOpenUrl: (String) -> Unit,
    onShowMessage: (String) -> Unit,
) {
    val context = LocalContext.current
    var subTab by remember { mutableStateOf(0) } // 0 = Profile, 1 = Social

    var displayName by remember(profile.displayName) { mutableStateOf(profile.displayName) }
    var username by remember(profile.username) { mutableStateOf(profile.username) }
    var displayEmail by remember(profile.displayEmail) { mutableStateOf(profile.displayEmail) }
    var accountEmail by remember(profile.accountEmail) { mutableStateOf(profile.accountEmail) }
    var bio by remember(profile.bio) { mutableStateOf(profile.bio) }
    var location by remember(profile.location) { mutableStateOf(profile.location) }
    var photoUri by remember(profile.avatarPhotoUri) { mutableStateOf(profile.avatarPhotoUri) }
    var photoMime by remember(profile.avatarPhotoMime) { mutableStateOf(profile.avatarPhotoMime) }
    var photoSize by remember(profile.avatarPhotoSizeBytes) { mutableStateOf(profile.avatarPhotoSizeBytes) }

    var ceoEnabled by remember(profile.ceoTagEnabled) { mutableStateOf(profile.ceoTagEnabled) }
    var roleType by remember(profile.roleType) { mutableStateOf(profile.roleType) }
    var companyName by remember(profile.companyName) { mutableStateOf(profile.companyName) }
    var verificationNote by remember(profile.verificationNote) { mutableStateOf(profile.verificationNote) }
    var verificationRequested by remember(profile.verificationRequested) { mutableStateOf(profile.verificationRequested) }

    var bgHex by remember(profile.backgroundColorHex) { mutableLongStateOf(profile.backgroundColorHex) }
    var blendMode by remember(profile.backgroundBlendMode) { mutableStateOf(profile.backgroundBlendMode) }

    // Social editor
    var selectedPlatform by remember { mutableStateOf("x") }
    var socialUrl by remember { mutableStateOf("") }

    val allowedMimes = remember { setOf("image/png", "image/jpeg", "image/webp", "image/gif") }
    val maxBytes = 2L * 1024L * 1024L // 2 MB

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri: Uri? ->
        if (uri != null) {
            val mime = context.contentResolver.getType(uri).orEmpty()
            var sizeBytes = 0L
            context.contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { c ->
                val idx = c.getColumnIndex(OpenableColumns.SIZE)
                if (c.moveToFirst() && idx >= 0) sizeBytes = c.getLong(idx)
            }
            when {
                mime.isNotEmpty() && mime !in allowedMimes -> {
                    onShowMessage("Unsupported file type. Use PNG, JPEG, WebP, or GIF.")
                }
                sizeBytes > maxBytes -> {
                    onShowMessage("Image exceeds the 2 MB limit.")
                }
                else -> {
                    val ext = when (mime) {
                        "image/png" -> "png"
                        "image/webp" -> "webp"
                        "image/gif" -> "gif"
                        else -> "jpg"
                    }
                    val copiedPath = runCatching {
                        val dest = File(context.filesDir, "profile_avatar_${System.currentTimeMillis()}.$ext")
                        context.contentResolver.openInputStream(uri)?.use { input ->
                            dest.outputStream().use { output -> input.copyTo(output) }
                        }
                        if (dest.exists() && dest.length() > 0L) Uri.fromFile(dest).toString() else null
                    }.getOrNull()
                    val resolvedUri = copiedPath ?: uri.toString()
                    photoUri = resolvedUri
                    photoMime = mime.ifBlank { "image/*" }
                    photoSize = sizeBytes
                    onSaveProfile(
                        profile.copy(
                            displayName = displayName.trim(),
                            username = LinkLeafValidation.normalizeUsername(username),
                            displayEmail = displayEmail.trim(),
                            accountEmail = accountEmail.trim(),
                            bio = bio.trim(),
                            location = location.trim(),
                            avatarPhotoUri = resolvedUri,
                            avatarPhotoMime = mime.ifBlank { "image/*" },
                            avatarPhotoSizeBytes = sizeBytes,
                            ceoTagEnabled = ceoEnabled,
                            roleType = roleType.trim().ifBlank { "CEO" },
                            companyName = companyName.trim(),
                            verificationRequested = verificationRequested,
                            verificationNote = verificationNote.trim(),
                            backgroundColorHex = bgHex,
                            backgroundBlendMode = blendMode,
                        ),
                    )
                    onShowMessage("Profile photo updated across the app.")
                }
            }
        }
    }

    val buildUpdatedProfile = {
        profile.copy(
            displayName = displayName.trim(),
            username = LinkLeafValidation.normalizeUsername(username),
            displayEmail = displayEmail.trim(),
            accountEmail = accountEmail.trim(),
            bio = bio.trim(),
            location = location.trim(),
            avatarPhotoUri = photoUri,
            avatarPhotoMime = photoMime,
            avatarPhotoSizeBytes = photoSize,
            ceoTagEnabled = ceoEnabled,
            roleType = roleType.trim().ifBlank { "CEO" },
            companyName = companyName.trim(),
            verificationRequested = verificationRequested,
            verificationNote = verificationNote.trim(),
            backgroundColorHex = bgHex,
            backgroundBlendMode = blendMode,
        )
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Sub-tabs: Profile | Social
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilterChip(
                        selected = subTab == 0,
                        onClick = { subTab = 0 },
                        label = { Text("Profile") },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("profile_subtab_profile"),
                    )
                    FilterChip(
                        selected = subTab == 1,
                        onClick = { subTab = 1 },
                        label = { Text("Social (${profile.socials.size})") },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("profile_subtab_social"),
                    )
                }
            }

            if (subTab == 0) {
                // Avatar & Identity Card
                item {
                    StudioSectionCard(
                        title = "Identity & /${username.ifBlank { "username" }}",
                        subtitle = "Customize how visitors see your profile at /username.",
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            ProfileAvatar(
                                photoUri = photoUri,
                                emoji = profile.avatarEmoji,
                                contentDescription = "Profile avatar",
                                size = 64.dp,
                                onClick = onAvatarEmojiClick,
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    OutlinedButton(
                                        onClick = onAvatarEmojiClick,
                                        modifier = Modifier.testTag("profile_emoji_button"),
                                    ) {
                                        Text("Emoji Avatar")
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            photoPicker.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                            )
                                        },
                                        modifier = Modifier.testTag("profile_upload_photo_button"),
                                    ) {
                                        Icon(Icons.Outlined.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Upload Photo")
                                    }
                                }
                                Text(
                                    text = "PNG, JPEG, WebP, GIF up to 2 MB. Your uploaded photo is shown across the app.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                if (!photoUri.isNullOrBlank()) {
                                    TextButton(onClick = {
                                        photoUri = null
                                        photoMime = null
                                        photoSize = null
                                        onSaveProfile(
                                            profile.copy(
                                                avatarPhotoUri = null,
                                                avatarPhotoMime = null,
                                                avatarPhotoSizeBytes = null,
                                            ),
                                        )
                                    }) {
                                        Text("Remove photo & use emoji")
                                    }
                                }
                            }
                        }

                        OutlinedTextField(
                            value = displayName,
                            onValueChange = { displayName = it },
                            label = { Text("Display Name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )

                        OutlinedTextField(
                            value = username,
                            onValueChange = { username = LinkLeafValidation.normalizeUsername(it) },
                            label = { Text("User Handle (/username)") },
                            prefix = { Text("@") },
                            singleLine = true,
                            supportingText = {
                                val msg = when {
                                    usernameCheck?.username == username && username.isNotBlank() && usernameCheck.available && usernameCheck.unconfigured != true ->
                                        "@$username is available in database"
                                    usernameCheck?.username == username && username.isNotBlank() && !usernameCheck.available ->
                                        usernameCheck.reason ?: "@$username is taken"
                                    else -> "To change username on your live account, use the Account Portal link below."
                                }
                                Text(msg)
                            },
                            modifier = Modifier.fillMaxWidth(),
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedButton(
                                onClick = {
                                    if (username.isNotBlank()) onCheckUsername(username)
                                },
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(Icons.Outlined.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Check Handle")
                            }
                            OutlinedButton(
                                onClick = {
                                    if (accountPortalUrl.isNotBlank()) {
                                        onOpenUrl(accountPortalUrl)
                                    } else {
                                        onShowMessage("Set the Account Portal URL inside Settings to open username change directly.")
                                    }
                                },
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(Icons.AutoMirrored.Outlined.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Change Username")
                            }
                        }

                        OutlinedTextField(
                            value = displayEmail,
                            onValueChange = { displayEmail = it },
                            label = { Text("Display Email (public)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )

                        OutlinedTextField(
                            value = accountEmail,
                            onValueChange = { accountEmail = it },
                            label = { Text("Account Email") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )

                        OutlinedTextField(
                            value = bio,
                            onValueChange = { bio = it },
                            label = { Text("Bio") },
                            minLines = 3,
                            maxLines = 5,
                            modifier = Modifier.fillMaxWidth(),
                        )

                        OutlinedTextField(
                            value = location,
                            onValueChange = { location = it },
                            label = { Text("Location") },
                            placeholder = { Text("City, Country") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )

                        Button(
                            onClick = { onSaveProfile(buildUpdatedProfile()) },
                            enabled = syncStatus != ProfileSyncBanner.Saving,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("save_profile_button"),
                        ) {
                            Text(if (syncStatus == ProfileSyncBanner.Saving) "Saving Profile…" else "Save Profile")
                        }

                        if (syncStatus != null && syncStatus != ProfileSyncBanner.Saving) {
                            val bg: Color
                            val fg: Color
                            val titleText: String
                            val detailText: String
                            when (syncStatus) {
                                is ProfileSyncBanner.Synced -> {
                                    bg = MaterialTheme.colorScheme.secondaryContainer
                                    fg = MaterialTheme.colorScheme.onSecondaryContainer
                                    titleText = "Synced to Supabase"
                                    detailText = syncStatus.message
                                }
                                is ProfileSyncBanner.Partial -> {
                                    bg = MaterialTheme.colorScheme.tertiaryContainer
                                    fg = MaterialTheme.colorScheme.onTertiaryContainer
                                    titleText = "Partial Sync"
                                    detailText = syncStatus.message
                                }
                                is ProfileSyncBanner.Failed -> {
                                    bg = MaterialTheme.colorScheme.errorContainer
                                    fg = MaterialTheme.colorScheme.onErrorContainer
                                    titleText = "Saved Locally — Sync Failed"
                                    detailText = syncStatus.message
                                }
                                is ProfileSyncBanner.LocalOnly -> {
                                    bg = MaterialTheme.colorScheme.surfaceContainerHigh
                                    fg = MaterialTheme.colorScheme.onSurfaceVariant
                                    titleText = "Saved Locally"
                                    detailText = syncStatus.message
                                }
                                ProfileSyncBanner.Saving -> {
                                    bg = MaterialTheme.colorScheme.surfaceContainerHigh
                                    fg = MaterialTheme.colorScheme.onSurfaceVariant
                                    titleText = "Saving"
                                    detailText = ""
                                }
                            }
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = bg,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("profile_sync_status_banner"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = titleText,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = fg,
                                        )
                                        Text(
                                            text = detailText,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = fg,
                                        )
                                    }
                                    TextButton(onClick = onDismissSyncStatus) {
                                        Text("Dismiss", color = fg)
                                    }
                                }
                            }
                        }
                    }
                }

                // CEO & Verification Tags Card
                item {
                    StudioSectionCard(
                        title = "CEO & Verification Tags",
                        subtitle = "Display a role/company tag and apply for the blue verification badge.",
                        trailing = {
                            StatusPill(
                                text = if (profile.verified) "Verified" else "Not Verified",
                                containerColor = if (profile.verified) Color(0xFFDBEAFE) else MaterialTheme.colorScheme.surfaceContainer,
                                contentColor = if (profile.verified) Color(0xFF1D4ED8) else MaterialTheme.colorScheme.onSurfaceVariant,
                                leadingIcon = if (profile.verified) Icons.Outlined.Verified else null,
                            )
                        },
                    ) {
                        AlignedSwitchRow(
                            title = "Show role / CEO tag on profile",
                            subtitle = "Displays your title and company beside your name.",
                            checked = ceoEnabled,
                            onCheckedChange = { ceoEnabled = it },
                        )

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            listOf("CEO", "Founder", "Relation", "Director", "Creator").forEach { role ->
                                FilterChip(
                                    selected = roleType.equals(role, ignoreCase = true),
                                    onClick = { roleType = role },
                                    label = { Text(role) },
                                )
                            }
                        }

                        OutlinedTextField(
                            value = companyName,
                            onValueChange = { companyName = it },
                            label = { Text("Company Name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )

                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = "How verification works: Submit your role, company name, and proof link below. Verified profiles receive the blue verification badge once approved in your database.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(12.dp),
                            )
                        }

                        OutlinedTextField(
                            value = verificationNote,
                            onValueChange = { verificationNote = it },
                            label = { Text("Verification proof / website URL") },
                            minLines = 2,
                            modifier = Modifier.fillMaxWidth(),
                        )

                        Button(
                            onClick = {
                                verificationRequested = true
                                onSaveProfile(buildUpdatedProfile().copy(verificationRequested = true))
                                onShowMessage("Blue verification badge application saved.")
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(Icons.Outlined.Verified, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                if (verificationRequested) "Update Verification Application" else "Apply for Blue Verification Tag",
                            )
                        }
                    }
                }

                // Profile Background & Blending (ZERO gradients — flat swatches only)
                item {
                    StudioSectionCard(
                        title = "Profile Background & Blending",
                        subtitle = "Choose a solid flat canvas color and card blending style for /${username.ifBlank { "username" }}.",
                    ) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            ProfileBackgroundSwatches.forEach { (label, hex) ->
                                val selected = bgHex == hex
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clickable { bgHex = hex },
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(CircleShape)
                                            .background(Color(hex))
                                            .border(
                                                width = if (selected) 3.dp else 1.dp,
                                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                                shape = CircleShape,
                                            ),
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                    )
                                }
                            }
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            BackgroundBlendMode.entries.forEach { mode ->
                                FilterChip(
                                    selected = blendMode == mode.id,
                                    onClick = { blendMode = mode.id },
                                    label = { Text(mode.label) },
                                )
                            }
                        }

                        OutlinedButton(
                            onClick = { onSaveProfile(buildUpdatedProfile()) },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text("Save Background Style")
                        }
                    }
                }
            } else {
                // Social Icons Sub-tab
                item {
                    StudioSectionCard(
                        title = "Add Social Icon",
                        subtitle = "Supported: X (Twitter), Instagram, GitHub, LinkedIn, YouTube, TikTok, Spotify, Threads, Website, and Email.",
                    ) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            SocialPlatformCatalog.forEach { (id, label) ->
                                FilterChip(
                                    selected = selectedPlatform == id,
                                    onClick = { selectedPlatform = id },
                                    label = { Text(label) },
                                )
                            }
                        }

                        OutlinedTextField(
                            value = socialUrl,
                            onValueChange = { socialUrl = it },
                            label = {
                                Text(if (selectedPlatform == "email") "Email Address" else "Profile URL")
                            },
                            placeholder = {
                                Text(if (selectedPlatform == "email") "you@domain.com" else "https://...")
                            },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )

                        Button(
                            onClick = {
                                val normalized = UrlHelper.normalizeUrl(socialUrl, allowEmail = selectedPlatform == "email")
                                if (!UrlHelper.isValidHttpUrl(normalized)) {
                                    onShowMessage("Enter a valid URL or email address.")
                                    return@Button
                                }
                                onSaveSocial(
                                    SocialIconEntry(
                                        id = UrlHelper.generateId(),
                                        platform = selectedPlatform,
                                        url = normalized,
                                    ),
                                )
                                socialUrl = ""
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Add Social Icon")
                        }
                    }
                }

                if (profile.socials.isEmpty()) {
                    item {
                        Surface(
                            shape = MaterialTheme.shapes.large,
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = "No social icons added yet. Pick a platform above to display it on your profile.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(20.dp),
                            )
                        }
                    }
                } else {
                    items(profile.socials, key = { it.id }) { social ->
                        val label = SocialPlatformCatalog.firstOrNull { it.first == social.platform }?.second ?: social.platform
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(label, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        text = social.url,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        maxLines = 1,
                                    )
                                }
                                IconButton(onClick = { onOpenUrl(social.url) }) {
                                    Icon(Icons.AutoMirrored.Outlined.OpenInNew, contentDescription = "Open $label", modifier = Modifier.size(18.dp))
                                }
                                IconButton(onClick = { onDeleteSocial(social.id) }) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Remove $label", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(20.dp))
                                }
                            }
                        }
                    }
                }
            }

            item(key = "profile_version_footer") {
                AppVersionFooter()
            }
        }
    }
}
