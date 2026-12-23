package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.ButtonShapeStyle
import com.example.data.LinkItem
import com.example.data.LinkLeafColorTheme
import com.example.data.PreviewMode
import com.example.data.SocialPlatformCatalog
import com.example.data.WorkspaceState
import com.example.ui.components.AppVersionFooter
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LivePreviewScreen(
    workspace: WorkspaceState,
    links: List<LinkItem>,
    mode: PreviewMode,
    onSelectMode: (PreviewMode) -> Unit,
    onOpenUrl: (String) -> Unit,
    onLinkClick: (LinkItem) -> Unit,
    onClose: () -> Unit,
) {
    val theme = LinkLeafColorTheme.fromId(workspace.appearance.themeId)
    val buttonStyle = ButtonShapeStyle.fromId(workspace.appearance.buttonShapeId)
    val activeLinks = links.filter { it.isActive }
    val activeProducts = workspace.products.filter { it.active }
    val activeApps = workspace.apps.filter { it.visibleOnProfile }
    var profileSection by remember { mutableStateOf("Links") }

    val frameMaxWidth = when (mode) {
        PreviewMode.PHONE -> 360.dp
        PreviewMode.CARD -> 420.dp
        PreviewMode.BROWSER -> 680.dp
        PreviewMode.COMPACT -> 300.dp
    }

    val buttonCornerShape = when (buttonStyle) {
        ButtonShapeStyle.ROUNDED -> RoundedCornerShape(12.dp)
        ButtonShapeStyle.PILL -> RoundedCornerShape(999.dp)
        ButtonShapeStyle.SHARP -> RoundedCornerShape(2.dp)
        ButtonShapeStyle.OFFSET -> RoundedCornerShape(10.dp)
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top Preview Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "Live Preview",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                IconButton(onClick = onClose, modifier = Modifier.testTag("close_preview_button")) {
                    Icon(Icons.Outlined.Close, contentDescription = "Close preview")
                }
            }

            // Mode switcher: Phone | Card | Browser | Compact
            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                PreviewMode.entries.forEach { option ->
                    FilterChip(
                        selected = mode == option,
                        onClick = { onSelectMode(option) },
                        label = { Text(option.label) },
                        modifier = Modifier.testTag("preview_mode_${option.name.lowercase()}"),
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Centered Frame Canvas
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                contentAlignment = Alignment.TopCenter,
            ) {
                val frameColor = Color(workspace.profile.backgroundColorHex)
                val layoutDir = if (workspace.appearance.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr

                Surface(
                    shape = when (mode) {
                        PreviewMode.PHONE -> RoundedCornerShape(32.dp)
                        PreviewMode.CARD -> RoundedCornerShape(20.dp)
                        PreviewMode.BROWSER -> RoundedCornerShape(14.dp)
                        PreviewMode.COMPACT -> RoundedCornerShape(18.dp)
                    },
                    color = if (workspace.appearance.themeId == LinkLeafColorTheme.OBSIDIAN.id) theme.canvas else frameColor,
                    border = BorderStroke(
                        width = if (mode == PreviewMode.PHONE) 4.dp else 1.dp,
                        color = theme.border,
                    ),
                    modifier = Modifier.widthIn(max = frameMaxWidth).fillMaxWidth(),
                ) {
                    CompositionLocalProvider(LocalLayoutDirection provides layoutDir) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            // Browser chrome bar for Browser mode
                            if (mode == PreviewMode.BROWSER) {
                                Surface(
                                    color = theme.card,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Box(Modifier.size(10.dp).clip(CircleShape).background(Color(0xFFE57373)))
                                        Box(Modifier.size(10.dp).clip(CircleShape).background(Color(0xFFFFD54F)))
                                        Box(Modifier.size(10.dp).clip(CircleShape).background(Color(0xFF81C784)))
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = "linkleaf/${workspace.profile.username.ifBlank { "username" }}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = theme.muted,
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = if (mode == PreviewMode.COMPACT) 14.dp else 20.dp, vertical = 22.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                if (workspace.settings.viewerDiscretionNotice) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = Color(0xFFFEE2E2),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Text(
                                            text = "Viewer discretion advised",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color(0xFF991B1B),
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.padding(8.dp),
                                        )
                                    }
                                }

                                // Avatar (photo if uploaded, otherwise Emoji avatar default)
                                if (!workspace.profile.avatarPhotoUri.isNullOrBlank()) {
                                    AsyncImage(
                                        model = workspace.profile.avatarPhotoUri,
                                        contentDescription = "Avatar",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(if (mode == PreviewMode.COMPACT) 56.dp else 72.dp)
                                            .clip(CircleShape)
                                            .border(2.dp, theme.border, CircleShape),
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .size(if (mode == PreviewMode.COMPACT) 56.dp else 72.dp)
                                            .clip(CircleShape)
                                            .background(theme.card)
                                            .border(2.dp, theme.border, CircleShape),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = workspace.profile.avatarEmoji.ifBlank { "🌿" },
                                            fontSize = if (mode == PreviewMode.COMPACT) 26.sp else 34.sp,
                                        )
                                    }
                                }

                                // Name + verified badge
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Text(
                                        text = workspace.profile.displayName.ifBlank { "Your Name" },
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = theme.ink,
                                    )
                                    if (workspace.profile.verified) {
                                        Icon(
                                            imageVector = Icons.Outlined.Verified,
                                            contentDescription = "Verified",
                                            tint = Color(0xFF2563EB),
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }

                                // Handle & CEO Tag
                                Text(
                                    text = "@${workspace.profile.username.ifBlank { "username" }}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = theme.muted,
                                )

                                if (workspace.profile.ceoTagEnabled && workspace.profile.companyName.isNotBlank()) {
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = theme.accent,
                                    ) {
                                        Text(
                                            text = "${workspace.profile.roleType} • ${workspace.profile.companyName}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        )
                                    }
                                }

                                if (workspace.profile.bio.isNotBlank()) {
                                    Text(
                                        text = workspace.profile.bio,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = theme.ink,
                                        textAlign = TextAlign.Center,
                                    )
                                }

                                if (workspace.profile.location.isNotBlank()) {
                                    Text(
                                        text = workspace.profile.location,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = theme.muted,
                                    )
                                }

                                // Social Icons Row
                                if (workspace.profile.socials.isNotEmpty()) {
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        workspace.profile.socials.forEach { s ->
                                            val label = SocialPlatformCatalog.firstOrNull { it.first == s.platform }?.second ?: s.platform
                                            Surface(
                                                shape = CircleShape,
                                                color = theme.card,
                                                border = BorderStroke(1.dp, theme.border),
                                                modifier = Modifier.clickable { onOpenUrl(s.url) },
                                            ) {
                                                Text(
                                                    text = label.take(2).uppercase(),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = theme.ink,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                                )
                                            }
                                        }
                                    }
                                }

                                // Spotlight Card
                                if (workspace.spotlight.enabled && workspace.spotlight.title.isNotBlank()) {
                                    Surface(
                                        shape = buttonCornerShape,
                                        color = theme.accent,
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Text(workspace.spotlight.title, style = MaterialTheme.typography.titleSmall, color = Color.White)
                                            if (workspace.spotlight.subtitle.isNotBlank()) {
                                                Text(workspace.spotlight.subtitle, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.9f))
                                            }
                                        }
                                    }
                                }

                                // Profile Tab Switcher (Links / Shop / Apps)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf("Links", "Shop", "Apps").forEach { sec ->
                                        FilterChip(
                                            selected = profileSection == sec,
                                            onClick = { profileSection = sec },
                                            label = { Text(sec) },
                                        )
                                    }
                                }

                                when (profileSection) {
                                    "Links" -> {
                                        if (activeLinks.isEmpty()) {
                                            Text(
                                                text = "No active links yet.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = theme.muted,
                                            )
                                        } else {
                                            activeLinks.forEach { link ->
                                                PreviewActionButton(
                                                    title = link.title,
                                                    subtitle = if (workspace.settings.linkPreviewButtonsEnabled) link.domain else null,
                                                    theme = theme,
                                                    shape = buttonCornerShape,
                                                    isOffset = buttonStyle == ButtonShapeStyle.OFFSET,
                                                    onClick = {
                                                        onLinkClick(link)
                                                        onOpenUrl(link.url)
                                                    },
                                                )
                                            }
                                        }
                                    }
                                    "Shop" -> {
                                        if (activeProducts.isEmpty()) {
                                            Text("No active products yet.", style = MaterialTheme.typography.bodySmall, color = theme.muted)
                                        } else {
                                            activeProducts.forEach { p ->
                                                PreviewActionButton(
                                                    title = p.name,
                                                    subtitle = "${if (p.currency == "KES") "KSh" else "$"}${String.format(Locale.US, "%.2f", p.price)} • ${p.category}",
                                                    theme = theme,
                                                    shape = buttonCornerShape,
                                                    isOffset = buttonStyle == ButtonShapeStyle.OFFSET,
                                                    onClick = { if (p.checkoutLink.isNotBlank()) onOpenUrl(p.checkoutLink) },
                                                )
                                            }
                                        }
                                    }
                                    else -> {
                                        if (activeApps.isEmpty()) {
                                            Text("No apps added yet.", style = MaterialTheme.typography.bodySmall, color = theme.muted)
                                        } else {
                                            activeApps.forEach { app ->
                                                PreviewActionButton(
                                                    title = "${app.emoji} ${app.appName}",
                                                    subtitle = app.tagline.ifBlank { "Play Store / App Store" },
                                                    theme = theme,
                                                    shape = buttonCornerShape,
                                                    isOffset = buttonStyle == ButtonShapeStyle.OFFSET,
                                                    onClick = {
                                                        val url = app.playStoreUrl.ifBlank { app.appStoreUrl }
                                                        if (url.isNotBlank()) onOpenUrl(url)
                                                    },
                                                )
                                            }
                                        }
                                    }
                                }

                                // Footer badge toggle
                                if (!workspace.settings.hideFooterBadge) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = "Made with LinkLeaf",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = theme.muted,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            AppVersionFooter()
        }
    }
}

@Composable
private fun PreviewActionButton(
    title: String,
    subtitle: String?,
    theme: LinkLeafColorTheme,
    shape: RoundedCornerShape,
    isOffset: Boolean,
    onClick: () -> Unit,
) {
    Box(modifier = Modifier.fillMaxWidth()) {
        if (isOffset) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .offset(x = 3.dp, y = 3.dp)
                    .clip(shape)
                    .background(theme.ink),
            )
        }
        Surface(
            shape = shape,
            color = theme.card,
            border = BorderStroke(if (isOffset) 2.dp else 1.dp, if (isOffset) theme.ink else theme.border),
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.titleSmall, color = theme.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (!subtitle.isNullOrBlank()) {
                        Text(subtitle, style = MaterialTheme.typography.labelSmall, color = theme.muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                Icon(Icons.AutoMirrored.Outlined.OpenInNew, contentDescription = null, tint = theme.accent, modifier = Modifier.size(16.dp))
            }
        }
    }
}
