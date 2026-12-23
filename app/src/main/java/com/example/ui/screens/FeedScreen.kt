package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Sort
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.LinkItem
import com.example.data.SortOrder
import com.example.ui.LinkLeafUiState
import com.example.ui.components.EmojiAvatar
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.LinkCard
import com.example.ui.components.SchemaBadge

@Composable
fun FeedScreen(
    state: LinkLeafUiState,
    onAvatarClick: () -> Unit,
    onAccountClick: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onTagSelect: (String?) -> Unit,
    onSortSelect: (SortOrder) -> Unit,
    onAddClick: () -> Unit,
    onImportClick: () -> Unit,
    onLinkClick: (LinkItem) -> Unit,
    onOpenUrl: (LinkItem) -> Unit,
    onCopyUrl: (LinkItem) -> Unit,
    onShareLink: (LinkItem) -> Unit,
    onDeleteLink: (LinkItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    var searchExpanded by remember { mutableStateOf(state.searchQuery.isNotEmpty()) }
    var sortMenuExpanded by remember { mutableStateOf(false) }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "header") {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        EmojiAvatar(
                            emoji = state.settings.avatarEmoji,
                            contentDescription = stringResource(R.string.cd_avatar_button),
                            size = 52.dp,
                            onClick = onAvatarClick,
                            modifier = Modifier.testTag("feed_avatar_button"),
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = state.settings.feedTitle,
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                SchemaBadge(
                                    text = state.settings.username?.let { "@$it" }
                                        ?: stringResource(R.string.schema_badge),
                                )
                                Text(
                                    text = "${state.allLinks.size} link${if (state.allLinks.size == 1) "" else "s"}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        IconButton(
                            onClick = onAccountClick,
                            modifier = Modifier.testTag("feed_account_button"),
                        ) {
                            Icon(
                                imageVector = if (state.settings.isAuthenticated) {
                                    androidx.compose.material.icons.Icons.Filled.AccountCircle
                                } else {
                                    androidx.compose.material.icons.Icons.Outlined.AccountCircle
                                },
                                contentDescription = stringResource(R.string.cd_account),
                                tint = if (state.settings.isAuthenticated) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                            )
                        }
                        IconButton(
                            onClick = {
                                if (searchExpanded && state.searchQuery.isNotEmpty()) {
                                    onSearchQueryChange("")
                                }
                                searchExpanded = !searchExpanded
                            },
                            modifier = Modifier.testTag("feed_search_toggle"),
                        ) {
                            Icon(
                                imageVector = if (searchExpanded) Icons.Outlined.Close else Icons.Outlined.Search,
                                contentDescription = stringResource(R.string.action_search),
                                tint = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        Box {
                            IconButton(
                                onClick = { sortMenuExpanded = true },
                                modifier = Modifier.testTag("feed_sort_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.Sort,
                                    contentDescription = stringResource(R.string.cd_sort_menu),
                                    tint = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                            DropdownMenu(
                                expanded = sortMenuExpanded,
                                onDismissRequest = { sortMenuExpanded = false },
                            ) {
                                SortOrder.entries.forEach { order ->
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = stringResource(order.labelRes),
                                                color = if (order == state.sortOrder) {
                                                    MaterialTheme.colorScheme.primary
                                                } else {
                                                    MaterialTheme.colorScheme.onSurface
                                                },
                                            )
                                        },
                                        onClick = {
                                            onSortSelect(order)
                                            sortMenuExpanded = false
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item(key = "search_bar") {
                AnimatedVisibility(visible = searchExpanded) {
                    OutlinedTextField(
                        value = state.searchQuery,
                        onValueChange = onSearchQueryChange,
                        placeholder = { Text(stringResource(R.string.search_placeholder)) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.Search,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                            )
                        },
                        trailingIcon = if (state.searchQuery.isNotEmpty()) {
                            {
                                IconButton(
                                    onClick = { onSearchQueryChange("") },
                                    modifier = Modifier.testTag("search_clear_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Close,
                                        contentDescription = stringResource(R.string.action_clear_search),
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        } else {
                            null
                        },
                        singleLine = true,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("feed_search_input"),
                    )
                }
            }

            if (state.tagSummaries.isNotEmpty()) {
                item(key = "tag_filter_row") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        FilterChip(
                            selected = state.selectedTag == null,
                            onClick = { onTagSelect(null) },
                            label = { Text(stringResource(R.string.filter_all)) },
                            modifier = Modifier.testTag("filter_chip_all"),
                        )
                        state.tagSummaries.forEach { tagSummary ->
                            FilterChip(
                                selected = state.selectedTag == tagSummary.tag,
                                onClick = { onTagSelect(tagSummary.tag) },
                                label = { Text("#${tagSummary.tag} (${tagSummary.count})") },
                                modifier = Modifier.testTag("filter_chip_${tagSummary.tag}"),
                            )
                        }
                    }
                }
            }

            if (state.allLinks.isEmpty()) {
                item(key = "empty_all") {
                    EmptyStatePanel(
                        icon = Icons.Outlined.BookmarkAdd,
                        emoji = state.settings.avatarEmoji,
                        title = stringResource(R.string.empty_feed_title),
                        subtitle = stringResource(R.string.empty_feed_subtitle),
                        primaryLabel = stringResource(R.string.action_add_link),
                        onPrimaryClick = onAddClick,
                        secondaryLabel = stringResource(R.string.action_import_json),
                        onSecondaryClick = onImportClick,
                        modifier = Modifier.padding(top = 12.dp),
                    )
                }
            } else if (state.filteredLinks.isEmpty()) {
                item(key = "empty_filtered") {
                    EmptyStatePanel(
                        icon = Icons.Outlined.SearchOff,
                        title = stringResource(R.string.empty_filtered_title),
                        subtitle = stringResource(R.string.empty_filtered_subtitle),
                        primaryLabel = stringResource(R.string.filter_all),
                        onPrimaryClick = {
                            onTagSelect(null)
                            onSearchQueryChange("")
                        },
                        modifier = Modifier.padding(top = 12.dp),
                    )
                }
            } else {
                items(
                    items = state.filteredLinks,
                    key = { it.id },
                ) { link ->
                    LinkCard(
                        link = link,
                        onCardClick = { onLinkClick(link) },
                        onOpenUrl = { onOpenUrl(link) },
                        onCopyUrl = { onCopyUrl(link) },
                        onShare = { onShareLink(link) },
                        onDelete = { onDeleteLink(link) },
                        onTagClick = { tag -> onTagSelect(tag) },
                    )
                }
            }
        }
    }
}
