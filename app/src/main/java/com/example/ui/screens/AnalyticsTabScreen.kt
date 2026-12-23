package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.ColorLens
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.AnalyticsPreferences
import com.example.data.LinkItem
import com.example.data.LinkLeafColorTheme
import com.example.data.OrderItem
import com.example.ui.components.AlignedSwitchRow
import com.example.ui.components.AppVersionFooter
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.FlatMetricCard
import com.example.ui.components.StudioSectionCard
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AnalyticsTabScreen(
    links: List<LinkItem>,
    orders: List<OrderItem>,
    prefs: AnalyticsPreferences,
    onUpdatePrefs: ((AnalyticsPreferences) -> AnalyticsPreferences) -> Unit,
    onExportReport: (String) -> Unit,
) {
    var inspectMode by remember { mutableStateOf(false) }
    var linkPickerOpen by remember { mutableStateOf(false) }

    val totalClicks = links.sumOf { it.clickCount }
    val activeLinks = links.count { it.isActive }
    val paidOrders = orders.filter { it.status == "Paid" || it.status == "Fulfilled" }
    val totalRevenueUsd = paidOrders.filter { it.currency == "USD" }.sumOf { it.amount }
    val totalRevenueKes = paidOrders.filter { it.currency == "KES" }.sumOf { it.amount }
    val revenueDisplay = if (totalRevenueKes > 0 && totalRevenueUsd == 0.0) {
        "KSh ${String.format(Locale.US, "%.2f", totalRevenueKes)}"
    } else {
        "$${String.format(Locale.US, "%.2f", totalRevenueUsd)}"
    }

    val topLinks = links.sortedByDescending { it.clickCount }.take(6)
    val selectedLink = links.firstOrNull { it.id == prefs.selectedLinkId } ?: topLinks.firstOrNull()

    val paletteThemes = LinkLeafColorTheme.entries
    val remixTheme = paletteThemes[prefs.remixThemeIndex % paletteThemes.size]
    val barColor = remixTheme.accent
    val altColor = remixTheme.ink.copy(alpha = 0.72f)
    val gridColor = MaterialTheme.colorScheme.outlineVariant

    val chartPoints: List<Pair<String, Float>> = if (prefs.metricFilter == "revenue") {
        paidOrders.take(6).map { it.productName.take(10) to it.amount.toFloat() }
    } else {
        topLinks.map { it.title.take(10) to it.clickCount.toFloat() }
    }
    val hasChartData = chartPoints.any { it.second > 0f }

    val exportReportText = buildString {
        appendLine("# LinkLeaf Analytics Export")
        appendLine("- Total Clicks: $totalClicks")
        appendLine("- Active Links: $activeLinks / ${links.size}")
        appendLine("- Paid Revenue (USD): $${String.format(Locale.US, "%.2f", totalRevenueUsd)}")
        appendLine("- Paid Revenue (KES): KSh ${String.format(Locale.US, "%.2f", totalRevenueKes)}")
        appendLine()
        appendLine("## Link Performance")
        topLinks.forEach { appendLine("- ${it.title}: ${it.clickCount} clicks (${it.url})") }
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.widthIn(max = 760.dp).fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // KPI Cards (Real calculated data only)
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    FlatMetricCard("Total Clicks", "$totalClicks", "${links.size} links", barColor, Modifier.weight(1f))
                    FlatMetricCard("Shop Revenue", revenueDisplay, "${paidOrders.size} paid", barColor, Modifier.weight(1f))
                    FlatMetricCard("Active Links", "$activeLinks", "Visible", barColor, Modifier.weight(1f))
                }
            }

            // Chart Studio Card (Flat solid Canvas — ZERO gradients)
            item {
                StudioSectionCard(
                    title = "Data Studio",
                    subtitle = "Switch chart views, remix flat colors, inspect values, and export.",
                ) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        listOf("bar" to "Bar", "area" to "Area", "share" to "Share").forEach { (id, label) ->
                            FilterChip(
                                selected = prefs.chartView == id,
                                onClick = { onUpdatePrefs { it.copy(chartView = id) } },
                                label = { Text(label) },
                                modifier = Modifier.testTag("analytics_view_$id"),
                            )
                        }
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        FilterChip(
                            selected = prefs.metricFilter == "clicks",
                            onClick = { onUpdatePrefs { it.copy(metricFilter = "clicks") } },
                            label = { Text("Clicks") },
                        )
                        FilterChip(
                            selected = prefs.metricFilter == "revenue",
                            onClick = { onUpdatePrefs { it.copy(metricFilter = "revenue") } },
                            label = { Text("Revenue") },
                        )
                        OutlinedButton(onClick = {
                            onUpdatePrefs { it.copy(remixThemeIndex = (it.remixThemeIndex + 1) % paletteThemes.size) }
                        }) {
                            Icon(Icons.Outlined.ColorLens, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Remix (${remixTheme.displayName})")
                        }
                    }

                    if (!hasChartData) {
                        EmptyStatePanel(
                            icon = Icons.Outlined.Analytics,
                            emoji = "📊",
                            title = if (prefs.metricFilter == "revenue") "No revenue data yet" else "No click activity yet",
                            subtitle = if (prefs.metricFilter == "revenue") {
                                "Record paid orders in the Earn tab to plot real revenue bars."
                            } else {
                                "Open links from your feed or preview to record real click analytics."
                            },
                        )
                    } else {
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Canvas(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(180.dp),
                                ) {
                                    val maxVal = (chartPoints.maxOfOrNull { it.second } ?: 1f).coerceAtLeast(1f)
                                    val count = chartPoints.size.coerceAtLeast(1)

                                    if (prefs.showGridLabels && prefs.chartView != "share") {
                                        for (i in 0..3) {
                                            val y = size.height * (i / 3f)
                                            drawLine(
                                                color = gridColor,
                                                start = Offset(0f, y),
                                                end = Offset(size.width, y),
                                                strokeWidth = 1.dp.toPx(),
                                            )
                                        }
                                    }

                                    when (prefs.chartView) {
                                        "bar" -> {
                                            val gap = 14.dp.toPx()
                                            val barWidth = ((size.width - gap * (count + 1)) / count).coerceAtLeast(12.dp.toPx())
                                            val radius = if (prefs.roundedBars) CornerRadius(8.dp.toPx(), 8.dp.toPx()) else CornerRadius.Zero
                                            chartPoints.forEachIndexed { idx, (_, value) ->
                                                val h = (value / maxVal) * (size.height - 12.dp.toPx())
                                                val x = gap + idx * (barWidth + gap)
                                                val y = size.height - h
                                                drawRoundRect(
                                                    color = if (idx % 2 == 0) barColor else altColor,
                                                    topLeft = Offset(x, y),
                                                    size = Size(barWidth, h.coerceAtLeast(2f)),
                                                    cornerRadius = radius,
                                                )
                                            }
                                        }
                                        "area" -> {
                                            val stepX = if (count > 1) size.width / (count - 1) else size.width
                                            val fillPath = Path().apply {
                                                moveTo(0f, size.height)
                                                chartPoints.forEachIndexed { idx, (_, value) ->
                                                    val x = if (count > 1) idx * stepX else size.width / 2f
                                                    val y = size.height - (value / maxVal) * (size.height - 14.dp.toPx())
                                                    lineTo(x, y)
                                                }
                                                lineTo(size.width, size.height)
                                                close()
                                            }
                                            drawPath(path = fillPath, color = barColor.copy(alpha = 0.25f))
                                            val linePath = Path().apply {
                                                chartPoints.forEachIndexed { idx, (_, value) ->
                                                    val x = if (count > 1) idx * stepX else size.width / 2f
                                                    val y = size.height - (value / maxVal) * (size.height - 14.dp.toPx())
                                                    if (idx == 0) moveTo(x, y) else lineTo(x, y)
                                                }
                                            }
                                            drawPath(
                                                path = linePath,
                                                color = barColor,
                                                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round),
                                            )
                                        }
                                        else -> { // share stacked horizontal bar (flat colors)
                                            val total = chartPoints.sumOf { it.second.toDouble() }.toFloat().coerceAtLeast(1f)
                                            var curX = 0f
                                            val barH = 44.dp.toPx()
                                            val topY = (size.height - barH) / 2f
                                            val colors = listOf(barColor, altColor, remixTheme.muted, Color(0xFF476353), Color(0xFF965134), Color(0xFF5A4E8C))
                                            chartPoints.forEachIndexed { idx, (_, value) ->
                                                val w = (value / total) * size.width
                                                drawRect(
                                                    color = colors[idx % colors.size],
                                                    topLeft = Offset(curX, topY),
                                                    size = Size(w.coerceAtLeast(2f), barH),
                                                )
                                                curX += w
                                            }
                                        }
                                    }
                                }

                                if (prefs.showGridLabels || inspectMode) {
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        chartPoints.forEach { (label, value) ->
                                            Text(
                                                text = "$label: ${if (prefs.metricFilter == "revenue") String.format(Locale.US, "%.2f", value) else value.toInt()}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    AlignedSwitchRow(
                        title = "Grid labels",
                        checked = prefs.showGridLabels,
                        onCheckedChange = { c -> onUpdatePrefs { it.copy(showGridLabels = c) } },
                    )
                    AlignedSwitchRow(
                        title = "Rounded bars",
                        checked = prefs.roundedBars,
                        onCheckedChange = { c -> onUpdatePrefs { it.copy(roundedBars = c) } },
                    )

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { inspectMode = !inspectMode }, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Outlined.Search, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (inspectMode) "Hide Inspect" else "Inspect")
                        }
                        Button(onClick = { onExportReport(exportReportText) }, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Export View")
                        }
                    }
                }
            }

            // Link Performance Selector
            item {
                StudioSectionCard(
                    title = "Link Performance",
                    subtitle = "Select any link to inspect clicks and share.",
                ) {
                    if (links.isEmpty()) {
                        Text(
                            text = "Add links in the Links tab to inspect per-link performance.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        Box {
                            OutlinedButton(
                                onClick = { linkPickerOpen = true },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(selectedLink?.title ?: "Select a link")
                            }
                            DropdownMenu(expanded = linkPickerOpen, onDismissRequest = { linkPickerOpen = false }) {
                                links.forEach { link ->
                                    DropdownMenuItem(
                                        text = { Text("${link.title} (${link.clickCount} clicks)") },
                                        onClick = {
                                            onUpdatePrefs { it.copy(selectedLinkId = link.id) }
                                            linkPickerOpen = false
                                        },
                                    )
                                }
                            }
                        }

                        selectedLink?.let { item ->
                            val sharePct = if (totalClicks > 0) (item.clickCount * 100f / totalClicks) else 0f
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                FlatMetricCard("Clicks", "${item.clickCount}", item.domain, barColor, Modifier.weight(1f))
                                FlatMetricCard("Share", "${String.format(Locale.US, "%.1f", sharePct)}%", if (item.isActive) "Active" else "Hidden", barColor, Modifier.weight(1f))
                            }
                        }
                    }
                }
            }

            item(key = "analytics_version_footer") {
                AppVersionFooter()
            }
        }
    }
}
