package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material.icons.outlined.Upload
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.AppearanceState
import com.example.data.PlanTier
import com.example.data.ProfileAnimationStyle
import com.example.data.WorkspaceSettingsState
import com.example.data.WorkspaceState
import com.example.ui.LinkLeafUiState
import com.example.ui.components.AlignedSwitchRow
import com.example.ui.components.AppVersionFooter
import com.example.ui.components.ProfileAvatar
import com.example.ui.components.StatusPill
import com.example.ui.components.StudioSectionCard

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsTabScreen(
    workspace: WorkspaceState,
    state: LinkLeafUiState,
    onUpdateSettings: ((WorkspaceSettingsState) -> WorkspaceSettingsState) -> Unit,
    onSaveAppearance: (AppearanceState) -> Unit,
    onSaveBackendUrl: (String) -> Unit,
    onPullSync: (String) -> Unit,
    onPushSync: (String) -> Unit,
    onExportJson: () -> Unit,
    onImportJson: () -> Unit,
    onExportMarkdown: () -> Unit,
    onResetCustomizationClick: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onOpenTerms: () -> Unit,
    onOpenDataUse: () -> Unit,
    onOpenAgeRequirement: () -> Unit,
) {
    val s = workspace.settings
    var metaTitle by remember(s.seoMetaTitle) { mutableStateOf(s.seoMetaTitle) }
    var metaDesc by remember(s.seoMetaDescription) { mutableStateOf(s.seoMetaDescription) }
    var portalUrl by remember(s.accountPortalUrl) { mutableStateOf(s.accountPortalUrl) }
    var changeUsernameUrl by remember(s.changeUsernameUrl) { mutableStateOf(s.changeUsernameUrl) }
    var changePhoneUrl by remember(s.changePhoneUrl) { mutableStateOf(s.changePhoneUrl) }
    var changeEmailUrl by remember(s.changeEmailUrl) { mutableStateOf(s.changeEmailUrl) }
    var forgotPasswordUrl by remember(s.forgotPasswordUrl) { mutableStateOf(s.forgotPasswordUrl) }
    var dataUseUrl by remember(s.dataUseUrl) { mutableStateOf(s.dataUseUrl) }
    var ageReqUrl by remember(s.ageRequirementUrl) { mutableStateOf(s.ageRequirementUrl) }
    var privacyUrl by remember(s.privacyPolicyUrl) { mutableStateOf(s.privacyPolicyUrl) }
    var termsUrl by remember(s.termsUrl) { mutableStateOf(s.termsUrl) }
    var backendUrl by remember(state.settings.backendBaseUrl) { mutableStateOf(state.settings.backendBaseUrl) }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.widthIn(max = 760.dp).fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Direction & Animation
            item {
                StudioSectionCard(title = "Direction & Animation") {
                    AlignedSwitchRow(
                        title = "Right-to-left (RTL) layout",
                        checked = workspace.appearance.isRtl,
                        onCheckedChange = { rtl -> onSaveAppearance(workspace.appearance.copy(isRtl = rtl)) },
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ProfileAnimationStyle.entries.forEach { anim ->
                            FilterChip(
                                selected = workspace.appearance.animationStyleId == anim.id,
                                onClick = { onSaveAppearance(workspace.appearance.copy(animationStyleId = anim.id)) },
                                label = { Text(anim.label) },
                            )
                        }
                    }
                }
            }

            // SEO & Display Toggles
            item {
                StudioSectionCard(
                    title = "SEO & Profile Controls",
                    subtitle = "Badges, link previews, footer branding, viewer notice, indexing, and cookieless analytics.",
                ) {
                    AlignedSwitchRow(
                        title = "SEO Badges",
                        checked = s.seoBadgesEnabled,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(seoBadgesEnabled = v) } },
                    )
                    OutlinedTextField(value = metaTitle, onValueChange = { metaTitle = it }, label = { Text("Meta Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = metaDesc, onValueChange = { metaDesc = it }, label = { Text("Meta Description") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                    OutlinedButton(onClick = {
                        onUpdateSettings { it.copy(seoMetaTitle = metaTitle.trim(), seoMetaDescription = metaDesc.trim()) }
                    }) { Text("Save SEO Meta") }

                    AlignedSwitchRow(
                        title = "Link preview buttons on profile",
                        checked = s.linkPreviewButtonsEnabled,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(linkPreviewButtonsEnabled = v) } },
                    )
                    AlignedSwitchRow(
                        title = "Hide LinkLeaf footer badge",
                        checked = s.hideFooterBadge,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(hideFooterBadge = v) } },
                    )
                    AlignedSwitchRow(
                        title = "Viewer discretion notice",
                        checked = s.viewerDiscretionNotice,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(viewerDiscretionNotice = v) } },
                    )
                    AlignedSwitchRow(
                        title = "Allow search engine indexing",
                        checked = s.allowSearchEngineIndex,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(allowSearchEngineIndex = v) } },
                    )
                    AlignedSwitchRow(
                        title = "Privacy-friendly click analytics",
                        subtitle = "Count clicks without cookies or trackers.",
                        checked = s.privacyFriendlyAnalytics,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(privacyFriendlyAnalytics = v) } },
                    )
                }
            }

            // Data Export & Import
            item {
                StudioSectionCard(title = "Profile Data Export & Import") {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = onExportJson, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Export JSON")
                        }
                        OutlinedButton(onClick = onImportJson, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Outlined.Upload, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Import JSON")
                        }
                    }
                    OutlinedButton(onClick = onExportMarkdown, modifier = Modifier.fillMaxWidth()) {
                        Text("Export Markdown Feed")
                    }
                }
            }

            // Backend & Portal URLs
            item {
                StudioSectionCard(title = "Backend Sync & Direct Links") {
                    OutlinedTextField(value = backendUrl, onValueChange = { backendUrl = it }, label = { Text("Site / API Base URL") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { onSaveBackendUrl(backendUrl) }, modifier = Modifier.weight(1f)) { Text("Save URL") }
                        OutlinedButton(onClick = { onPullSync(backendUrl) }, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Outlined.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Pull")
                        }
                        OutlinedButton(onClick = { onPushSync(backendUrl) }, modifier = Modifier.weight(1f)) { Text("Push") }
                    }
                    OutlinedTextField(value = portalUrl, onValueChange = { portalUrl = it }, label = { Text("Account Portal URL") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = changeUsernameUrl, onValueChange = { changeUsernameUrl = it }, label = { Text("Change Username URL") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = changePhoneUrl, onValueChange = { changePhoneUrl = it }, label = { Text("Change Phone Number URL") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = changeEmailUrl, onValueChange = { changeEmailUrl = it }, label = { Text("Change Email URL") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = forgotPasswordUrl, onValueChange = { forgotPasswordUrl = it }, label = { Text("Forgot Password URL") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = dataUseUrl, onValueChange = { dataUseUrl = it }, label = { Text("How Data Is Used URL") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = ageReqUrl, onValueChange = { ageReqUrl = it }, label = { Text("Age Requirement URL") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = privacyUrl, onValueChange = { privacyUrl = it }, label = { Text("Privacy Policy URL") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = termsUrl, onValueChange = { termsUrl = it }, label = { Text("Terms of Service URL") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Button(
                        onClick = {
                            onUpdateSettings {
                                it.copy(
                                    accountPortalUrl = portalUrl.trim(),
                                    changeUsernameUrl = changeUsernameUrl.trim(),
                                    changePhoneUrl = changePhoneUrl.trim(),
                                    changeEmailUrl = changeEmailUrl.trim(),
                                    forgotPasswordUrl = forgotPasswordUrl.trim(),
                                    dataUseUrl = dataUseUrl.trim(),
                                    ageRequirementUrl = ageReqUrl.trim(),
                                    privacyPolicyUrl = privacyUrl.trim(),
                                    termsUrl = termsUrl.trim(),
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("Save Direct Links") }
                }
            }

            // Reset Customization + Legal
            item {
                StudioSectionCard(title = "Customization Reset & Legal") {
                    OutlinedButton(onClick = onResetCustomizationClick, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Outlined.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Reset Theme & Settings Customization")
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(onClick = onOpenPrivacy) { Text("Privacy Policy") }
                        OutlinedButton(onClick = onOpenTerms) { Text("Terms of Service") }
                        OutlinedButton(onClick = onOpenDataUse) { Text("How Data Is Used") }
                        OutlinedButton(onClick = onOpenAgeRequirement) { Text("Age Requirement") }
                    }
                }
            }

            item(key = "settings_version_footer") {
                AppVersionFooter()
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AccountTabScreen(
    workspace: WorkspaceState,
    state: LinkLeafUiState,
    onAvatarEmojiClick: () -> Unit,
    onSelectPlan: (PlanTier) -> Unit,
    onForgotPasswordClick: (String) -> Unit,
    onOpenUrl: (String) -> Unit,
    onOpenPrivacy: () -> Unit,
    onOpenTerms: () -> Unit,
    onOpenDataUse: () -> Unit,
    onOpenAgeRequirement: () -> Unit,
    onLinkGoogleIdentity: () -> Unit = {},
    onSignOutClick: () -> Unit,
    onClearWorkspaceClick: () -> Unit,
    onDeleteAccountClick: () -> Unit,
    onShowMessage: (String) -> Unit,
) {
    val activePlan = PlanTier.fromId(workspace.planTierId)
    val emailDisplay = state.settings.authEmail?.takeIf { it.isNotBlank() }
        ?: workspace.profile.accountEmail.ifBlank { "Local workspace (not signed in)" }
    val s = workspace.settings
    val portalUrl = s.forgotPasswordUrl.ifBlank { s.accountPortalUrl }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.widthIn(max = 760.dp).fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Profile & Metadata Card
            item {
                StudioSectionCard(
                    title = workspace.profile.displayName.ifBlank { "LinkLeaf Creator" },
                    subtitle = emailDisplay,
                    trailing = { StatusPill(text = activePlan.label) },
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        ProfileAvatar(
                            photoUri = workspace.profile.avatarPhotoUri,
                            emoji = workspace.profile.avatarEmoji,
                            contentDescription = "Change avatar",
                            size = 56.dp,
                            onClick = onAvatarEmojiClick,
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Handle: /${workspace.profile.username.ifBlank { "username" }}", style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = if (state.settings.isAuthenticated) "Auth: Supabase Session Active" else "Mode: Local Device Workspace",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = "Metadata: ${state.allLinks.size} links • ${workspace.products.size} products • ${workspace.apps.size} apps",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            // Plan Selector (Starter / Pro / Max)
            item {
                StudioSectionCard(
                    title = "Plan Tier",
                    subtitle = activePlan.summary,
                ) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PlanTier.entries.forEach { tier ->
                            FilterChip(
                                selected = activePlan == tier,
                                onClick = { onSelectPlan(tier) },
                                label = { Text(tier.label) },
                            )
                        }
                    }
                }
            }

            // Password & Recovery + Account Changes
            item {
                StudioSectionCard(title = "Account Portal & Recovery") {
                    if (state.settings.isAuthenticated) {
                        Button(
                            onClick = onLinkGoogleIdentity,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("account_link_google_button"),
                        ) {
                            Text("Continue with Google (Link Account)")
                        }
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(onClick = { onOpenUrl(s.changeUsernameUrl) }) {
                            Icon(Icons.AutoMirrored.Outlined.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Change Username")
                        }
                        OutlinedButton(onClick = { onOpenUrl(s.changePhoneUrl) }) {
                            Icon(Icons.AutoMirrored.Outlined.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Change Phone")
                        }
                        OutlinedButton(onClick = { onOpenUrl(s.changeEmailUrl) }) {
                            Icon(Icons.AutoMirrored.Outlined.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Change Email")
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            if (portalUrl.isNotBlank()) onOpenUrl(portalUrl)
                            else onShowMessage("Add your Account Portal URL in Settings to open password change directly.")
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.AutoMirrored.Outlined.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Forgot Password Portal")
                    }
                    OutlinedButton(
                        onClick = { onForgotPasswordClick(state.settings.authEmail ?: workspace.profile.accountEmail) },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Outlined.Key, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Send Password Recovery Email")
                    }
                }
            }

            // Privacy & Legal
            item {
                StudioSectionCard(title = "Privacy, Terms & Policies") {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(onClick = onOpenPrivacy) { Text("Privacy Policy") }
                        OutlinedButton(onClick = onOpenTerms) { Text("Terms of Service") }
                        OutlinedButton(onClick = onOpenDataUse) { Text("How Data Is Used") }
                        OutlinedButton(onClick = onOpenAgeRequirement) { Text("Age Requirement") }
                    }
                }
            }

            // Session & Risks
            item {
                StudioSectionCard(
                    title = "Session & Risks",
                    subtitle = "Sign out, wipe workspace data, or remove account.",
                ) {
                    OutlinedButton(onClick = onSignOutClick, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Sign Out")
                    }
                    OutlinedButton(onClick = onClearWorkspaceClick, modifier = Modifier.fillMaxWidth()) {
                        Text("Clear Workspace Data", color = MaterialTheme.colorScheme.error)
                    }
                    Button(
                        onClick = onDeleteAccountClick,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = MaterialTheme.colorScheme.onError,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Outlined.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Delete Account")
                    }
                }
            }

            item(key = "account_version_footer") {
                AppVersionFooter()
            }
        }
    }
}
