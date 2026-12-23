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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.data.AppStoreListing
import com.example.data.CreatorToolsState
import com.example.data.DashboardTab
import com.example.data.UrlHelper
import com.example.ui.components.AppVersionFooter
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.StatusPill
import com.example.ui.components.StudioSectionCard

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ToolsTabScreen(
    tools: CreatorToolsState,
    verified: Boolean,
    onUpdateTools: ((CreatorToolsState) -> CreatorToolsState) -> Unit,
    onAddSubscriber: (email: String, name: String) -> Unit,
    onAddAutoReply: (keyword: String, reply: String) -> Unit,
    onJumpToTab: (DashboardTab) -> Unit,
    onShowMessage: (String) -> Unit,
) {
    var subEmail by remember { mutableStateOf("") }
    var subName by remember { mutableStateOf("") }
    var replyKeyword by remember { mutableStateOf("") }
    var replyMessage by remember { mutableStateOf("") }
    var replyStatementDraft by remember { mutableStateOf("") }

    var instantDm by remember(tools.instantDmTemplate) { mutableStateOf(tools.instantDmTemplate) }
    var unsubFooter by remember(tools.unsubscribeFooter) { mutableStateOf(tools.unsubscribeFooter) }
    var unsubEmail by remember(tools.unsubscribeEmail) { mutableStateOf(tools.unsubscribeEmail) }
    var subBtnLabel by remember(tools.subscribeButtonLabel) { mutableStateOf(tools.subscribeButtonLabel) }
    var subBtnUrl by remember(tools.subscribeButtonUrl) { mutableStateOf(tools.subscribeButtonUrl) }
    var contractText by remember(tools.contractTemplate) { mutableStateOf(tools.contractTemplate) }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.widthIn(max = 760.dp).fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Quick jump cards: Verification Badge, Spotlight, Social Manager
            item {
                StudioSectionCard(
                    title = "Creator Verification & Quick Managers",
                    subtitle = "Apply for the blue badge or jump directly to Spotlight and Social Manager.",
                ) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { onJumpToTab(DashboardTab.PROFILE) }) {
                            Icon(Icons.Outlined.Verified, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (verified) "Verified Badge" else "Apply Blue Badge")
                        }
                        OutlinedButton(onClick = { onJumpToTab(DashboardTab.MESSAGES) }) { Text("Spotlight") }
                        OutlinedButton(onClick = { onJumpToTab(DashboardTab.PROFILE) }) { Text("Social Manager") }
                    }
                }
            }

            // Audience Manager
            item {
                StudioSectionCard(
                    title = "Audience Manager (${tools.subscribers.size})",
                    subtitle = "Manage your email subscribers locally.",
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = subName, onValueChange = { subName = it }, label = { Text("Name") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = subEmail, onValueChange = { subEmail = it }, label = { Text("Email") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    Button(
                        onClick = {
                            if (!subEmail.contains("@")) {
                                onShowMessage("Enter a valid subscriber email.")
                                return@Button
                            }
                            onAddSubscriber(subEmail, subName)
                            subName = ""
                            subEmail = ""
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("Add Subscriber") }
                    tools.subscribers.forEach { s ->
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(s.name.ifBlank { s.email }, style = MaterialTheme.typography.bodyMedium)
                                Text(s.email, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            IconButton(onClick = {
                                onUpdateTools { it.copy(subscribers = it.subscribers.filterNot { row -> row.id == s.id }) }
                            }) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Remove subscriber", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }

            // Auto Reply
            item {
                StudioSectionCard(
                    title = "Auto-Reply Rules (${tools.autoReplies.size})",
                    subtitle = "Keyword triggers and canned replies.",
                ) {
                    OutlinedTextField(value = replyKeyword, onValueChange = { replyKeyword = it }, label = { Text("Trigger keyword") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = replyMessage, onValueChange = { replyMessage = it }, label = { Text("Reply text") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                    Button(
                        onClick = {
                            if (replyKeyword.isBlank() || replyMessage.isBlank()) return@Button
                            onAddAutoReply(replyKeyword, replyMessage)
                            replyKeyword = ""
                            replyMessage = ""
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("Add Auto-Reply") }
                    tools.autoReplies.forEach { r ->
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("\"${r.keyword}\"", style = MaterialTheme.typography.titleSmall)
                                    Text(r.replyText, style = MaterialTheme.typography.bodySmall)
                                }
                                Switch(checked = r.enabled, onCheckedChange = { checked ->
                                    onUpdateTools { t -> t.copy(autoReplies = t.autoReplies.map { if (it.id == r.id) it.copy(enabled = checked) else it }) }
                                })
                                IconButton(onClick = {
                                    onUpdateTools { t -> t.copy(autoReplies = t.autoReplies.filterNot { it.id == r.id }) }
                                }) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete rule", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }

            // Instant DMs & Reply Statements
            item {
                StudioSectionCard(title = "Instant DMs & Reply Statements") {
                    OutlinedTextField(value = instantDm, onValueChange = { instantDm = it }, label = { Text("Instant DM Template") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                    OutlinedButton(onClick = {
                        onUpdateTools { it.copy(instantDmTemplate = instantDm.trim()) }
                        onShowMessage("Instant DM saved.")
                    }) { Text("Save Instant DM") }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(value = replyStatementDraft, onValueChange = { replyStatementDraft = it }, label = { Text("New reply statement") }, singleLine = true, modifier = Modifier.weight(1f))
                        Button(onClick = {
                            if (replyStatementDraft.isBlank()) return@Button
                            onUpdateTools { it.copy(replyStatements = it.replyStatements + replyStatementDraft.trim()) }
                            replyStatementDraft = ""
                        }) { Text("Add") }
                    }
                    tools.replyStatements.forEachIndexed { idx, stmt ->
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text("• $stmt", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                            TextButton(onClick = {
                                onUpdateTools { t -> t.copy(replyStatements = t.replyStatements.filterIndexed { i, _ -> i != idx }) }
                            }) { Text("Remove", color = MaterialTheme.colorScheme.error) }
                        }
                    }
                }
            }

            // Custom Subscribe Button & Unsubscribe
            item {
                StudioSectionCard(title = "Custom Subscribe Button & Unsubscribe") {
                    OutlinedTextField(value = subBtnLabel, onValueChange = { subBtnLabel = it }, label = { Text("Subscribe Button Label") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = subBtnUrl, onValueChange = { subBtnUrl = it }, label = { Text("Subscribe Destination URL") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = unsubEmail, onValueChange = { unsubEmail = it }, label = { Text("Unsubscribe Contact Email") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = unsubFooter, onValueChange = { unsubFooter = it }, label = { Text("Unsubscribe Notice") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Button(
                        onClick = {
                            onUpdateTools {
                                it.copy(
                                    subscribeButtonLabel = subBtnLabel.trim().ifBlank { "Subscribe" },
                                    subscribeButtonUrl = subBtnUrl.trim(),
                                    unsubscribeEmail = unsubEmail.trim(),
                                    unsubscribeFooter = unsubFooter.trim(),
                                )
                            }
                            onShowMessage("Subscribe & unsubscribe settings saved.")
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("Save Subscribe Controls") }
                }
            }

            // Contracts
            item {
                StudioSectionCard(
                    title = "Contracts & Brand Deal Terms",
                    subtitle = "Store reusable sponsor/collaboration agreement text.",
                ) {
                    OutlinedTextField(value = contractText, onValueChange = { contractText = it }, label = { Text("Contract Template") }, minLines = 4, modifier = Modifier.fillMaxWidth())
                    Button(
                        onClick = {
                            onUpdateTools { it.copy(contractTemplate = contractText.trim()) }
                            onShowMessage("Contract template saved.")
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("Save Contract Template") }
                }
            }

            item(key = "tools_version_footer") {
                AppVersionFooter()
            }
        }
    }
}

@Composable
fun AppsTabScreen(
    apps: List<AppStoreListing>,
    onSaveApp: (AppStoreListing) -> Unit,
    onDeleteApp: (String) -> Unit,
    onOpenUrl: (String) -> Unit,
    onShowMessage: (String) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var tagline by remember { mutableStateOf("") }
    var emoji by remember { mutableStateOf("📱") }
    var playUrl by remember { mutableStateOf("") }
    var appStoreUrl by remember { mutableStateOf("") }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.widthIn(max = 760.dp).fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                StudioSectionCard(
                    title = "Add Mobile App Link",
                    subtitle = "Appears in the Apps tab on your live profile page.",
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = emoji, onValueChange = { emoji = it.take(2) }, label = { Text("Emoji") }, singleLine = true, modifier = Modifier.width(84.dp))
                        OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("App Name *") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(value = tagline, onValueChange = { tagline = it }, label = { Text("Tagline (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = playUrl, onValueChange = { playUrl = it }, label = { Text("Google Play Store URL") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = appStoreUrl, onValueChange = { appStoreUrl = it }, label = { Text("Apple App Store URL") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Button(
                        onClick = {
                            if (name.isBlank()) {
                                onShowMessage("App name is required.")
                                return@Button
                            }
                            if (playUrl.isBlank() && appStoreUrl.isBlank()) {
                                onShowMessage("Add at least a Play Store or App Store link.")
                                return@Button
                            }
                            onSaveApp(
                                AppStoreListing(
                                    id = UrlHelper.generateId(),
                                    appName = name.trim(),
                                    tagline = tagline.trim(),
                                    emoji = emoji.ifBlank { "📱" },
                                    playStoreUrl = playUrl.trim(),
                                    appStoreUrl = appStoreUrl.trim(),
                                ),
                            )
                            name = ""
                            tagline = ""
                            playUrl = ""
                            appStoreUrl = ""
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Add App Listing")
                    }
                }
            }

            if (apps.isEmpty()) {
                item {
                    EmptyStatePanel(
                        icon = Icons.Outlined.Apps,
                        emoji = "📲",
                        title = "No apps listed",
                        subtitle = "Add your Play Store and App Store URLs above so visitors can download your apps.",
                    )
                }
            } else {
                items(apps, key = { it.id }) { app ->
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(app.emoji, style = MaterialTheme.typography.headlineSmall)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(app.appName, style = MaterialTheme.typography.titleMedium)
                                    if (app.tagline.isNotBlank()) Text(app.tagline, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                StatusPill(text = if (app.visibleOnProfile) "Shown" else "Hidden")
                                IconButton(onClick = { onDeleteApp(app.id) }) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete app", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (app.playStoreUrl.isNotBlank()) {
                                    OutlinedButton(onClick = { onOpenUrl(app.playStoreUrl) }, modifier = Modifier.weight(1f)) {
                                        Icon(Icons.AutoMirrored.Outlined.OpenInNew, contentDescription = null, modifier = Modifier.size(15.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Play Store")
                                    }
                                }
                                if (app.appStoreUrl.isNotBlank()) {
                                    OutlinedButton(onClick = { onOpenUrl(app.appStoreUrl) }, modifier = Modifier.weight(1f)) {
                                        Icon(Icons.AutoMirrored.Outlined.OpenInNew, contentDescription = null, modifier = Modifier.size(15.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("App Store")
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item(key = "apps_version_footer") {
                AppVersionFooter()
            }
        }
    }
}
