package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Sort
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.LinkItem
import com.example.data.SortOrder
import com.example.data.WorkspaceState
import com.example.ui.LinkLeafUiState
import com.example.ui.components.AppVersionFooter
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.LinkCard

@Composable
fun LinksTabScreen(
    state: LinkLeafUiState,
    workspace: WorkspaceState,
    onDismissUpdatesBanner: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onTagSelect: (String?) -> Unit,
    onSortSelect: (SortOrder) -> Unit,
    onAddClick: () -> Unit,
    onImportClick: () -> Unit,
    onLinkClick: (LinkItem) -> Unit,
    onToggleLinkActive: (LinkItem) -> Unit,
    onOpenUrl: (LinkItem) -> Unit,
    onCopyUrl: (LinkItem) -> Unit,
    onShareLink: (LinkItem) -> Unit,
    onDeleteLink: (LinkItem) -> Unit,
) {
    var sortExpanded by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Updates Banner (strictly flat, real workspace state, no fake announcements)
            if (!workspace.settings.updatesBannerDismissed) {
                item(key = "updates_banner") {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 14.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Info,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Workspace updates",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                )
                                Text(
                                    text = if (state.settings.isAuthenticated) {
                                        "Connected to cloud sync • ${state.allLinks.size} link(s) stored."
                                    } else {
                                        "Running locally on device • Connect Supabase in Settings to sync /${workspace.profile.username.ifBlank { "username" }}."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                )
                            }
                            IconButton(
                                onClick = onDismissUpdatesBanner,
                                modifier = Modifier.testTag("dismiss_updates_banner"),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = "Dismiss updates banner",
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
            }

            // Header action row (aligned Add Link button + count)
            item(key = "links_header_actions") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Your Links",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Text(
                            text = "${state.allLinks.count { it.isActive }} active • ${state.allLinks.size} total",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Button(
                        onClick = onAddClick,
                        modifier = Modifier.testTag("links_header_add_button"),
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Add Link")
                    }
                }
            }

            // Search + Sort row
            item(key = "links_search_sort") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = state.searchQuery,
                        onValueChange = onSearchQueryChange,
                        placeholder = { Text(stringResource(R.string.search_placeholder), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null, modifier = Modifier.size(20.dp)) },
                        trailingIcon = if (state.searchQuery.isNotEmpty()) ({
                            IconButton(onClick = { onSearchQueryChange("") }) {
                                Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.action_clear_search), modifier = Modifier.size(18.dp))
                            }
                        }) else null,
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("links_search_input"),
                    )

                    Box {
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .height(54.dp)
                                .clickable { sortExpanded = true }
                                .testTag("links_sort_button"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.Sort,
                                    contentDescription = stringResource(R.string.cd_sort_menu),
                                    modifier = Modifier.size(20.dp),
                                )
                                Text(
                                    text = stringResource(state.sortOrder.labelRes),
                                    style = MaterialTheme.typography.labelLarge,
                                )
                            }
                        }
                        DropdownMenu(
                            expanded = sortExpanded,
                            onDismissRequest = { sortExpanded = false },
                        ) {
                            SortOrder.entries.forEach { order ->
                                DropdownMenuItem(
                                    text = { Text(stringResource(order.labelRes)) },
                                    onClick = {
                                        onSortSelect(order)
                                        sortExpanded = false
                                    },
                                )
                            }
                        }
                    }
                }
            }

            // Tag filter chips
            if (state.tagSummaries.isNotEmpty()) {
                item(key = "links_tag_filters") {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        item {
                            FilterChip(
                                selected = state.selectedTag == null,
                                onClick = { onTagSelect(null) },
                                label = { Text("All (${state.allLinks.size})") },
                            )
                        }
                        items(state.tagSummaries, key = { it.tag }) { summary ->
                            FilterChip(
                                selected = state.selectedTag == summary.tag,
                                onClick = { onTagSelect(summary.tag) },
                                label = { Text("#${summary.tag} (${summary.count})") },
                            )
                        }
                    }
                }
            }

            if (state.filteredLinks.isEmpty()) {
                item(key = "links_empty") {
                    val hasAny = state.allLinks.isNotEmpty()
                    EmptyStatePanel(
                        icon = Icons.Outlined.Link,
                        emoji = workspace.profile.avatarEmoji,
                        title = stringResource(if (hasAny) R.string.empty_filtered_title else R.string.empty_feed_title),
                        subtitle = stringResource(if (hasAny) R.string.empty_filtered_subtitle else R.string.empty_feed_subtitle),
                        primaryLabel = if (hasAny) "Clear Filters" else stringResource(R.string.action_add_link),
                        onPrimaryClick = {
                            if (hasAny) {
                                onSearchQueryChange("")
                                onTagSelect(null)
                            } else {
                                onAddClick()
                            }
                        },
                        secondaryLabel = if (hasAny) null else stringResource(R.string.action_import_json),
                        onSecondaryClick = if (hasAny) null else onImportClick,
                    )
                }
            } else {
                items(state.filteredLinks, key = { it.id }) { link ->
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        LinkCard(
                            link = link,
                            onCardClick = { onLinkClick(link) },
                            onOpenUrl = { onOpenUrl(link) },
                            onCopyUrl = { onCopyUrl(link) },
                            onShare = { onShareLink(link) },
                            onDelete = { onDeleteLink(link) },
                            onTagClick = { onTagSelect(it) },
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "${link.clickCount} clicks • ${if (link.isActive) "Visible on profile" else "Hidden"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Switch(
                                checked = link.isActive,
                                onCheckedChange = { onToggleLinkActive(link) },
                                modifier = Modifier.testTag("link_active_switch_${link.id}"),
                            )
                        }
                    }
                }
            }

            item(key = "links_version_footer") {
                AppVersionFooter()
            }
        }
    }
}
