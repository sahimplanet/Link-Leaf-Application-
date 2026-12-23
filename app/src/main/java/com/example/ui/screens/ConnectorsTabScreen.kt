package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Send
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.data.ConnectorEntry
import com.example.ui.components.AppVersionFooter
import com.example.ui.components.StatusPill
import com.example.ui.components.StudioSectionCard

@Composable
fun ConnectorsTabScreen(
    connectors: List<ConnectorEntry>,
    onSaveConnector: (id: String, value: String, enabled: Boolean) -> Unit,
    onTestWebhook: (String) -> Unit,
) {
    val activeCount = connectors.count { it.enabled && it.value.isNotBlank() }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.widthIn(max = 760.dp).fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                StudioSectionCard(
                    title = "Integrations & Connectors",
                    subtitle = "$activeCount of ${connectors.size} connectors configured. All values stay stored locally and export with your JSON backup.",
                ) {
                    Text(
                        text = "Configure webhooks, newsletter, booking calendar, payments, analytics, and ad manager links below.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            items(connectors, key = { it.id }) { connector ->
                var value by remember(connector.id, connector.value) { mutableStateOf(connector.value) }
                var enabled by remember(connector.id, connector.enabled) { mutableStateOf(connector.enabled) }

                StudioSectionCard(
                    title = connector.name,
                    subtitle = connector.category,
                    trailing = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            StatusPill(text = if (enabled && value.isNotBlank()) "Connected" else "Off")
                            Switch(
                                checked = enabled,
                                onCheckedChange = {
                                    enabled = it
                                    onSaveConnector(connector.id, value, it)
                                },
                            )
                        }
                    },
                ) {
                    OutlinedTextField(
                        value = value,
                        onValueChange = { value = it },
                        label = { Text(connector.fieldLabel) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (!connector.lastPingStatus.isNullOrBlank()) {
                        Text(
                            text = "Last ping: ${connector.lastPingStatus}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Button(
                            onClick = { onSaveConnector(connector.id, value, enabled) },
                            modifier = Modifier.weight(1f),
                        ) {
                            Text("Save")
                        }
                        if (connector.id == "webhook") {
                            OutlinedButton(
                                onClick = { onTestWebhook(value) },
                                enabled = value.isNotBlank(),
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(Icons.Outlined.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Test Ping")
                            }
                        }
                    }
                }
            }

            item(key = "connectors_version_footer") {
                AppVersionFooter()
            }
        }
    }
}
