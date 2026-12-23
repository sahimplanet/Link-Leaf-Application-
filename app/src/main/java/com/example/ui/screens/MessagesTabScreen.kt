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
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.MailOutline
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.BroadcastPost
import com.example.data.SpotlightState
import com.example.data.UrlHelper
import com.example.data.VisitorMessage
import com.example.ui.components.AlignedSwitchRow
import com.example.ui.components.AppVersionFooter
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.StatusPill
import com.example.ui.components.StudioSectionCard

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MessagesTabScreen(
    messages: List<VisitorMessage>,
    broadcasts: List<BroadcastPost>,
    spotlight: SpotlightState,
    onSaveMessage: (VisitorMessage) -> Unit,
    onUpdateMessageStatus: (String, String) -> Unit,
    onDeleteMessage: (String) -> Unit,
    onSaveBroadcast: (BroadcastPost) -> Unit,
    onDeleteBroadcast: (String) -> Unit,
    onSaveSpotlight: (SpotlightState) -> Unit,
) {
    var subTab by remember { mutableStateOf(0) } // 0=Inbox, 1=Broadcasts, 2=Spotlight

    // Inbox compose
    var senderName by remember { mutableStateOf("") }
    var senderEmail by remember { mutableStateOf("") }
    var msgBody by remember { mutableStateOf("") }

    // Broadcast compose
    var bTitle by remember { mutableStateOf("") }
    var bBody by remember { mutableStateOf("") }
    var bCategory by remember { mutableStateOf("Stack") }
    var bFilter by remember { mutableStateOf("All") }
    var bUrl by remember { mutableStateOf("") }

    // Spotlight edit
    var sEnabled by remember(spotlight.enabled) { mutableStateOf(spotlight.enabled) }
    var sTitle by remember(spotlight.title) { mutableStateOf(spotlight.title) }
    var sSubtitle by remember(spotlight.subtitle) { mutableStateOf(spotlight.subtitle) }
    var sCtaLabel by remember(spotlight.ctaLabel) { mutableStateOf(spotlight.ctaLabel) }
    var sCtaUrl by remember(spotlight.ctaUrl) { mutableStateOf(spotlight.ctaUrl) }

    val filteredBroadcasts = if (bFilter == "All") broadcasts else broadcasts.filter { it.category == bFilter }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = subTab == 0, onClick = { subTab = 0 }, label = { Text("Inbox (${messages.size})") }, modifier = Modifier.weight(1f))
                    FilterChip(selected = subTab == 1, onClick = { subTab = 1 }, label = { Text("Broadcasts") }, modifier = Modifier.weight(1f))
                    FilterChip(selected = subTab == 2, onClick = { subTab = 2 }, label = { Text("Spotlight") }, modifier = Modifier.weight(1f))
                }
            }

            when (subTab) {
                0 -> {
                    item {
                        StudioSectionCard(
                            title = "Log Visitor Inquiry",
                            subtitle = "Track messages sent by visitors to your profile.",
                        ) {
                            OutlinedTextField(value = senderName, onValueChange = { senderName = it }, label = { Text("Sender Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = senderEmail, onValueChange = { senderEmail = it }, label = { Text("Sender Email") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = msgBody, onValueChange = { msgBody = it }, label = { Text("Message") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                            Button(
                                onClick = {
                                    if (msgBody.isBlank()) return@Button
                                    onSaveMessage(
                                        VisitorMessage(
                                            id = UrlHelper.generateId(),
                                            senderName = senderName.trim().ifBlank { "Visitor" },
                                            senderEmail = senderEmail.trim(),
                                            body = msgBody.trim(),
                                        ),
                                    )
                                    senderName = ""
                                    senderEmail = ""
                                    msgBody = ""
                                },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Add Message")
                            }
                        }
                    }

                    if (messages.isEmpty()) {
                        item {
                            EmptyStatePanel(
                                icon = Icons.Outlined.MailOutline,
                                emoji = "📬",
                                title = "Inbox is empty",
                                subtitle = "Visitor inquiries will appear here as soon as they are received or logged.",
                            )
                        }
                    } else {
                        items(messages, key = { it.id }) { m ->
                            StudioSectionCard(
                                title = m.senderName,
                                subtitle = m.senderEmail,
                                trailing = { StatusPill(text = m.status) },
                            ) {
                                Text(m.body, style = MaterialTheme.typography.bodyMedium)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    FilterChip(selected = m.status == "Read", onClick = { onUpdateMessageStatus(m.id, "Read") }, label = { Text("Read") })
                                    FilterChip(selected = m.status == "Replied", onClick = { onUpdateMessageStatus(m.id, "Replied") }, label = { Text("Replied") })
                                    Spacer(modifier = Modifier.weight(1f))
                                    IconButton(onClick = { onDeleteMessage(m.id) }) {
                                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete message", tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }
                }

                1 -> {
                    item {
                        StudioSectionCard(
                            title = "Publish Broadcast",
                            subtitle = "Post straight to your live profile under Stack, Product Broadcast, or Update.",
                        ) {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("Stack", "Product Broadcast", "Update").forEach { cat ->
                                    FilterChip(selected = bCategory == cat, onClick = { bCategory = cat }, label = { Text(cat) })
                                }
                            }
                            OutlinedTextField(value = bTitle, onValueChange = { bTitle = it }, label = { Text("Headline *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = bBody, onValueChange = { bBody = it }, label = { Text("Broadcast message *") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = bUrl, onValueChange = { bUrl = it }, label = { Text("Optional URL") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            Button(
                                onClick = {
                                    if (bTitle.isBlank() || bBody.isBlank()) return@Button
                                    onSaveBroadcast(
                                        BroadcastPost(
                                            id = UrlHelper.generateId(),
                                            title = bTitle.trim(),
                                            body = bBody.trim(),
                                            category = bCategory,
                                            linkedUrl = bUrl.trim(),
                                        ),
                                    )
                                    bTitle = ""
                                    bBody = ""
                                    bUrl = ""
                                },
                                modifier = Modifier.fillMaxWidth().testTag("publish_broadcast_button"),
                            ) {
                                Text("Publish Broadcast")
                            }
                        }
                    }

                    item {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("All", "Stack", "Product Broadcast", "Update").forEach { option ->
                                FilterChip(selected = bFilter == option, onClick = { bFilter = option }, label = { Text(option) })
                            }
                        }
                    }

                    if (filteredBroadcasts.isEmpty()) {
                        item {
                            EmptyStatePanel(
                                icon = Icons.Outlined.Campaign,
                                emoji = "📢",
                                title = "No broadcasts yet",
                                subtitle = "Publish your first Stack update or Product Broadcast above.",
                            )
                        }
                    } else {
                        items(filteredBroadcasts, key = { it.id }) { post ->
                            StudioSectionCard(
                                title = post.title,
                                subtitle = post.category,
                                trailing = {
                                    IconButton(onClick = { onDeleteBroadcast(post.id) }) {
                                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete broadcast", tint = MaterialTheme.colorScheme.error)
                                    }
                                },
                            ) {
                                Text(post.body, style = MaterialTheme.typography.bodyMedium)
                                if (post.linkedUrl.isNotBlank()) {
                                    Text(post.linkedUrl, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }
                }

                2 -> {
                    item {
                        StudioSectionCard(
                            title = "Profile Spotlight",
                            subtitle = "Pin a highlighted card at the top of your public profile.",
                        ) {
                            AlignedSwitchRow(
                                title = "Enable Spotlight Card",
                                checked = sEnabled,
                                onCheckedChange = { sEnabled = it },
                            )
                            OutlinedTextField(value = sTitle, onValueChange = { sTitle = it }, label = { Text("Spotlight Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = sSubtitle, onValueChange = { sSubtitle = it }, label = { Text("Subtitle") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = sCtaLabel, onValueChange = { sCtaLabel = it }, label = { Text("Button Label") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = sCtaUrl, onValueChange = { sCtaUrl = it }, label = { Text("Button URL") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            Button(
                                onClick = {
                                    onSaveSpotlight(
                                        SpotlightState(
                                            enabled = sEnabled,
                                            title = sTitle.trim(),
                                            subtitle = sSubtitle.trim(),
                                            ctaLabel = sCtaLabel.trim().ifBlank { "View" },
                                            ctaUrl = sCtaUrl.trim(),
                                        ),
                                    )
                                },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text("Save Spotlight")
                            }
                        }
                    }
                }
            }

            item(key = "messages_version_footer") {
                AppVersionFooter()
            }
        }
    }
}
