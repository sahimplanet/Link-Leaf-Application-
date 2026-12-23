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
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AppearanceState
import com.example.data.ButtonShapeStyle
import com.example.data.LinkLeafColorTheme
import com.example.data.ProfileAnimationStyle
import com.example.ui.components.AlignedSwitchRow
import com.example.ui.components.AppVersionFooter
import com.example.ui.components.StudioSectionCard

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AppearanceTabScreen(
    appearance: AppearanceState,
    onSaveAppearance: (AppearanceState) -> Unit,
) {
    var themeId by remember(appearance.themeId) { mutableStateOf(appearance.themeId) }
    var buttonShapeId by remember(appearance.buttonShapeId) { mutableStateOf(appearance.buttonShapeId) }
    var isRtl by remember(appearance.isRtl) { mutableStateOf(appearance.isRtl) }
    var animationId by remember(appearance.animationStyleId) { mutableStateOf(appearance.animationStyleId) }

    val selectedTheme = LinkLeafColorTheme.fromId(themeId)
    val selectedShape = ButtonShapeStyle.fromId(buttonShapeId)

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Theme Visualizer (Zero gradients — flat palette blocks)
            item {
                StudioSectionCard(
                    title = "Theme Visualizer",
                    subtitle = "Live flat swatch preview for ${selectedTheme.displayName}.",
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        SwatchTile("Canvas", selectedTheme.canvas, selectedTheme.border, Modifier.weight(1f))
                        SwatchTile("Card", selectedTheme.card, selectedTheme.border, Modifier.weight(1f))
                        SwatchTile("Accent", selectedTheme.accent, selectedTheme.border, Modifier.weight(1f))
                        SwatchTile("Ink", selectedTheme.ink, selectedTheme.border, Modifier.weight(1f))
                    }

                    // Mini button sample inside canvas
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = selectedTheme.canvas,
                        border = BorderStroke(1.dp, selectedTheme.border),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Box(modifier = Modifier.padding(16.dp)) {
                            val sampleShape = when (selectedShape) {
                                ButtonShapeStyle.ROUNDED -> RoundedCornerShape(12.dp)
                                ButtonShapeStyle.PILL -> RoundedCornerShape(999.dp)
                                ButtonShapeStyle.SHARP -> RoundedCornerShape(2.dp)
                                ButtonShapeStyle.OFFSET -> RoundedCornerShape(10.dp)
                            }
                            if (selectedShape == ButtonShapeStyle.OFFSET) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .offset(x = 4.dp, y = 4.dp)
                                        .clip(sampleShape)
                                        .background(selectedTheme.ink),
                                )
                            }
                            Surface(
                                shape = sampleShape,
                                color = selectedTheme.card,
                                border = BorderStroke(
                                    width = if (selectedShape == ButtonShapeStyle.OFFSET) 2.dp else 1.dp,
                                    color = if (selectedShape == ButtonShapeStyle.OFFSET) selectedTheme.ink else selectedTheme.border,
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = "Sample link button (${selectedShape.label})",
                                        color = selectedTheme.ink,
                                        style = MaterialTheme.typography.titleSmall,
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(selectedTheme.accent),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 6 Color Themes
            item {
                StudioSectionCard(
                    title = "Color Theme",
                    subtitle = "Flat solid palettes with zero gradients.",
                ) {
                    val rows = LinkLeafColorTheme.entries.chunked(2)
                    rows.forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            pair.forEach { theme ->
                                val selected = theme.id == themeId
                                Surface(
                                    shape = MaterialTheme.shapes.medium,
                                    color = theme.canvas,
                                    border = BorderStroke(
                                        width = if (selected) 2.5.dp else 1.dp,
                                        color = if (selected) MaterialTheme.colorScheme.primary else theme.border,
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { themeId = theme.id }
                                        .testTag("theme_${theme.id}"),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            ColorDot(theme.card, theme.border)
                                            ColorDot(theme.accent, theme.border)
                                            ColorDot(theme.ink, theme.border)
                                        }
                                        Text(
                                            text = theme.displayName,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            color = theme.ink,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Button Shapes
            item {
                StudioSectionCard(
                    title = "Button Shapes",
                    subtitle = "Applies to links and CTAs on your live profile.",
                ) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        ButtonShapeStyle.entries.forEach { style ->
                            FilterChip(
                                selected = buttonShapeId == style.id,
                                onClick = { buttonShapeId = style.id },
                                label = { Text(style.label) },
                                modifier = Modifier.testTag("button_shape_${style.id}"),
                            )
                        }
                    }
                }
            }

            // Display Direction & Animation
            item {
                StudioSectionCard(
                    title = "Display Direction & Animation",
                    subtitle = "Control reading direction and entrance motion.",
                ) {
                    AlignedSwitchRow(
                        title = "Right-to-left (RTL) layout",
                        subtitle = "Flip profile alignment for RTL languages.",
                        checked = isRtl,
                        onCheckedChange = { isRtl = it },
                        testTag = "appearance_rtl_switch",
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        ProfileAnimationStyle.entries.forEach { anim ->
                            FilterChip(
                                selected = animationId == anim.id,
                                onClick = { animationId = anim.id },
                                label = { Text(anim.label) },
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))
                    Button(
                        onClick = {
                            onSaveAppearance(
                                AppearanceState(
                                    themeId = themeId,
                                    buttonShapeId = buttonShapeId,
                                    isRtl = isRtl,
                                    animationStyleId = animationId,
                                ),
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("save_appearance_button"),
                    ) {
                        Text("Save Theme & Style")
                    }
                }
            }

            item(key = "appearance_version_footer") {
                AppVersionFooter()
            }
        }
    }
}

@Composable
private fun SwatchTile(label: String, color: Color, border: Color, modifier: Modifier = Modifier) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(38.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(color)
                .border(1.dp, border, RoundedCornerShape(10.dp)),
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun ColorDot(color: Color, border: Color) {
    Box(
        modifier = Modifier
            .size(18.dp)
            .clip(CircleShape)
            .background(color)
            .border(1.dp, border, CircleShape),
    )
}
