package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Sell
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.data.DiscountVoucher
import com.example.data.OrderItem
import com.example.data.ProductItem
import com.example.data.UrlHelper
import com.example.ui.components.AppVersionFooter
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.FlatMetricCard
import com.example.ui.components.StatusPill
import com.example.ui.components.StudioSectionCard
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EarnTabScreen(
    products: List<ProductItem>,
    orders: List<OrderItem>,
    discounts: List<DiscountVoucher>,
    onSaveProduct: (ProductItem) -> Unit,
    onToggleProductActive: (String) -> Unit,
    onDeleteProduct: (String) -> Unit,
    onSaveOrder: (OrderItem) -> Unit,
    onUpdateOrderStatus: (String, String) -> Unit,
    onDeleteOrder: (String) -> Unit,
    onSaveDiscount: (DiscountVoucher) -> Unit,
    onDeleteDiscount: (String) -> Unit,
    onShowMessage: (String) -> Unit,
) {
    val context = LocalContext.current
    var subTab by remember { mutableStateOf(0) } // 0=Products, 1=Orders, 2=Discounts
    var search by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf("All") } // All, Active, Hidden

    var showProductDialog by remember { mutableStateOf(false) }
    var showOrderDialog by remember { mutableStateOf(false) }
    var showDiscountDialog by remember { mutableStateOf(false) }

    val paidOrders = orders.filter { it.status == "Paid" || it.status == "Fulfilled" }
    val usdRevenue = paidOrders.filter { it.currency == "USD" }.sumOf { it.amount }
    val kesRevenue = paidOrders.filter { it.currency == "KES" }.sumOf { it.amount }
    val activeListings = products.count { it.active }
    val avgOrderUsd = if (paidOrders.any { it.currency == "USD" }) {
        paidOrders.filter { it.currency == "USD" }.map { it.amount }.average()
    } else 0.0

    val revenueLabel = when {
        usdRevenue > 0 && kesRevenue > 0 -> "$${fmt(usdRevenue)} + KSh ${fmt(kesRevenue)}"
        kesRevenue > 0 -> "KSh ${fmt(kesRevenue)}"
        else -> "$${fmt(usdRevenue)}"
    }

    val filteredProducts = products.filter { p ->
        val matchesFilter = when (filter) {
            "Active" -> p.active
            "Hidden" -> !p.active
            else -> true
        }
        val q = search.trim().lowercase()
        val matchesSearch = q.isEmpty() || p.name.lowercase().contains(q) || p.category.lowercase().contains(q)
        matchesFilter && matchesSearch
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Sub-tabs: Products | Orders | Discounts
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = subTab == 0,
                        onClick = { subTab = 0 },
                        label = { Text("Products (${products.size})") },
                        modifier = Modifier.weight(1f).testTag("earn_tab_products"),
                    )
                    FilterChip(
                        selected = subTab == 1,
                        onClick = { subTab = 1 },
                        label = { Text("Orders (${orders.size})") },
                        modifier = Modifier.weight(1f).testTag("earn_tab_orders"),
                    )
                    FilterChip(
                        selected = subTab == 2,
                        onClick = { subTab = 2 },
                        label = { Text("Discounts (${discounts.size})") },
                        modifier = Modifier.weight(1f).testTag("earn_tab_discounts"),
                    )
                }
            }

            // Overview Metrics (Real calculated numbers only)
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    FlatMetricCard("Shop Revenue", revenueLabel, "${paidOrders.size} paid", modifier = Modifier.weight(1f))
                    FlatMetricCard("Active Listings", "$activeListings", "${products.size} total", modifier = Modifier.weight(1f))
                    FlatMetricCard("Avg Order Value", "$${fmt(avgOrderUsd)}", "USD avg", modifier = Modifier.weight(1f))
                }
            }

            when (subTab) {
                0 -> {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            OutlinedTextField(
                                value = search,
                                onValueChange = { search = it },
                                placeholder = { Text("Search products…") },
                                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Button(
                                onClick = { showProductDialog = true },
                                modifier = Modifier.height(52.dp).testTag("add_product_button"),
                            ) {
                                Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Add")
                            }
                        }
                    }

                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("All", "Active", "Hidden").forEach { option ->
                                FilterChip(
                                    selected = filter == option,
                                    onClick = { filter = option },
                                    label = { Text(option) },
                                )
                            }
                        }
                    }

                    if (filteredProducts.isEmpty()) {
                        item {
                            EmptyStatePanel(
                                icon = Icons.Outlined.Storefront,
                                emoji = "🛍️",
                                title = "No products yet",
                                subtitle = "Create your first digital or physical product in USD or KES to sell from your profile.",
                                primaryLabel = "Add Product",
                                onPrimaryClick = { showProductDialog = true },
                            )
                        }
                    } else {
                        items(filteredProducts, key = { it.id }) { p ->
                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    if (!p.photoUri.isNullOrBlank()) {
                                        AsyncImage(
                                            model = p.photoUri,
                                            contentDescription = p.name,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .size(56.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(10.dp)),
                                        )
                                    } else {
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = MaterialTheme.colorScheme.primaryContainer,
                                            modifier = Modifier.size(56.dp),
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text(if (p.category == "Digital") "📦" else "🎁")
                                            }
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(p.name, style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            text = "${if (p.currency == "KES") "KSh" else "$"}${fmt(p.price)} • ${p.category}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                        if (p.descriptionMode == "link" && p.descriptionLink.isNotBlank()) {
                                            Text(p.descriptionLink, style = MaterialTheme.typography.bodySmall, maxLines = 1)
                                        } else if (p.description.isNotBlank()) {
                                            Text(p.description, style = MaterialTheme.typography.bodySmall, maxLines = 2)
                                        }
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Switch(checked = p.active, onCheckedChange = { onToggleProductActive(p.id) })
                                        IconButton(onClick = { onDeleteProduct(p.id) }) {
                                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete product", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                1 -> {
                    item {
                        Button(
                            onClick = { showOrderDialog = true },
                            modifier = Modifier.fillMaxWidth().testTag("add_order_button"),
                        ) {
                            Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Record New Order")
                        }
                    }
                    if (orders.isEmpty()) {
                        item {
                            EmptyStatePanel(
                                icon = Icons.Outlined.ReceiptLong,
                                emoji = "🧾",
                                title = "No orders recorded",
                                subtitle = "Orders you log appear here and calculate your real shop revenue automatically.",
                                primaryLabel = "Record Order",
                                onPrimaryClick = { showOrderDialog = true },
                            )
                        }
                    } else {
                        items(orders, key = { it.id }) { order ->
                            StudioSectionCard(
                                title = order.productName,
                                subtitle = order.buyerEmail.ifBlank { "Direct buyer" },
                                trailing = {
                                    StatusPill(text = "${if (order.currency == "KES") "KSh" else "$"}${fmt(order.amount)}")
                                },
                            ) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    listOf("Pending", "Paid", "Fulfilled", "Cancelled").forEach { status ->
                                        FilterChip(
                                            selected = order.status == status,
                                            onClick = { onUpdateOrderStatus(order.id, status) },
                                            label = { Text(status) },
                                        )
                                    }
                                }
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                    TextButton(onClick = { onDeleteOrder(order.id) }) {
                                        Text("Remove", color = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }
                }

                2 -> {
                    item {
                        Button(
                            onClick = { showDiscountDialog = true },
                            modifier = Modifier.fillMaxWidth().testTag("add_discount_button"),
                        ) {
                            Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Create Discount / Voucher")
                        }
                    }
                    if (discounts.isEmpty()) {
                        item {
                            EmptyStatePanel(
                                icon = Icons.Outlined.Sell,
                                emoji = "🏷️",
                                title = "No discounts yet",
                                subtitle = "Create voucher codes and share them directly to your email list for marketing.",
                                primaryLabel = "Create Voucher",
                                onPrimaryClick = { showDiscountDialog = true },
                            )
                        }
                    } else {
                        items(discounts, key = { it.id }) { voucher ->
                            StudioSectionCard(
                                title = voucher.code,
                                subtitle = buildString {
                                    append(
                                        if (voucher.type == "percent") "${fmt(voucher.value)}% off"
                                        else "${if (voucher.currency == "KES") "KSh" else "$"}${fmt(voucher.value)} off",
                                    )
                                    if (voucher.expiryDate.isNotBlank()) append(" • Expires ${voucher.expiryDate}")
                                },
                                trailing = {
                                    StatusPill(text = if (voucher.active) "Active" else "Paused")
                                },
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            val body = "Use voucher code ${voucher.code} to get ${
                                                if (voucher.type == "percent") "${fmt(voucher.value)}% off"
                                                else "${if (voucher.currency == "KES") "KSh" else "$"}${fmt(voucher.value)} off"
                                            }!"
                                            val mailIntent = Intent(Intent.ACTION_SENDTO).apply {
                                                data = Uri.parse("mailto:${Uri.encode(voucher.targetEmails)}")
                                                putExtra(Intent.EXTRA_SUBJECT, "Exclusive voucher: ${voucher.code}")
                                                putExtra(Intent.EXTRA_TEXT, body)
                                            }
                                            runCatching { context.startActivity(mailIntent) }
                                                .onFailure { onShowMessage("No email app found to send voucher.") }
                                        },
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Icon(Icons.Outlined.Email, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Send to Email")
                                    }
                                    TextButton(onClick = { onDeleteDiscount(voucher.id) }) {
                                        Text("Delete", color = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item(key = "earn_version_footer") {
                AppVersionFooter()
            }
        }
    }

    if (showProductDialog) {
        ProductEditorDialog(
            onDismiss = { showProductDialog = false },
            onSave = {
                onSaveProduct(it)
                showProductDialog = false
            },
            onShowMessage = onShowMessage,
        )
    }

    if (showOrderDialog) {
        OrderEditorDialog(
            productNames = products.map { it.name },
            onDismiss = { showOrderDialog = false },
            onSave = {
                onSaveOrder(it)
                showOrderDialog = false
            },
        )
    }

    if (showDiscountDialog) {
        DiscountEditorDialog(
            onDismiss = { showDiscountDialog = false },
            onSave = {
                onSaveDiscount(it)
                showDiscountDialog = false
            },
        )
    }
}

@Composable
private fun ProductEditorDialog(
    onDismiss: () -> Unit,
    onSave: (ProductItem) -> Unit,
    onShowMessage: (String) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var price by remember { mutableStateOf("") }
    var currency by remember { mutableStateOf("USD") }
    var category by remember { mutableStateOf("Digital") }
    var checkoutLink by remember { mutableStateOf("") }
    var descMode by remember { mutableStateOf("text") }
    var descText by remember { mutableStateOf("") }
    var descLink by remember { mutableStateOf("") }
    var photoUri by remember { mutableStateOf<String?>(null) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) photoUri = uri.toString()
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier.fillMaxWidth().padding(20.dp),
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text("Publish Product", style = MaterialTheme.typography.headlineSmall)
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Product Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = price,
                        onValueChange = { price = it },
                        label = { Text("Price *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    FilterChip(selected = currency == "USD", onClick = { currency = "USD" }, label = { Text("USD") })
                    FilterChip(selected = currency == "KES", onClick = { currency = "KES" }, label = { Text("KES") })
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = category == "Digital", onClick = { category = "Digital" }, label = { Text("Digital Product") })
                    FilterChip(selected = category == "Physical", onClick = { category = "Physical" }, label = { Text("Physical Product") })
                }
                OutlinedTextField(value = checkoutLink, onValueChange = { checkoutLink = it }, label = { Text("Checkout Link (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = descMode == "text", onClick = { descMode = "text" }, label = { Text("Description Text") })
                    FilterChip(selected = descMode == "link", onClick = { descMode = "link" }, label = { Text("Link Description") })
                }
                if (descMode == "text") {
                    OutlinedTextField(value = descText, onValueChange = { descText = it }, label = { Text("Description") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                } else {
                    OutlinedTextField(value = descLink, onValueChange = { descLink = it }, label = { Text("Description URL") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
                OutlinedButton(
                    onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Outlined.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (photoUri == null) "Upload Product Photo" else "Change Product Photo")
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("Cancel") }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(onClick = {
                        val parsedPrice = price.toDoubleOrNull()
                        if (name.isBlank() || parsedPrice == null || parsedPrice < 0.0) {
                            onShowMessage("Enter a valid product name and price.")
                            return@Button
                        }
                        onSave(
                            ProductItem(
                                id = UrlHelper.generateId(),
                                name = name.trim(),
                                price = parsedPrice,
                                currency = currency,
                                category = category,
                                checkoutLink = checkoutLink.trim(),
                                descriptionMode = descMode,
                                description = descText.trim(),
                                descriptionLink = descLink.trim(),
                                photoUri = photoUri,
                            ),
                        )
                    }) {
                        Text("Publish Product")
                    }
                }
            }
        }
    }
}

@Composable
private fun OrderEditorDialog(
    productNames: List<String>,
    onDismiss: () -> Unit,
    onSave: (OrderItem) -> Unit,
) {
    var productName by remember { mutableStateOf(productNames.firstOrNull().orEmpty()) }
    var buyerEmail by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }
    var currency by remember { mutableStateOf("USD") }
    var status by remember { mutableStateOf("Paid") }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier.fillMaxWidth().padding(20.dp),
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Record Order", style = MaterialTheme.typography.headlineSmall)
                OutlinedTextField(value = productName, onValueChange = { productName = it }, label = { Text("Product Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = buyerEmail, onValueChange = { buyerEmail = it }, label = { Text("Buyer Email") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = amount,
                        onValueChange = { amount = it },
                        label = { Text("Amount *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    FilterChip(selected = currency == "USD", onClick = { currency = "USD" }, label = { Text("USD") })
                    FilterChip(selected = currency == "KES", onClick = { currency = "KES" }, label = { Text("KES") })
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Pending", "Paid", "Fulfilled").forEach { st ->
                        FilterChip(selected = status == st, onClick = { status = st }, label = { Text(st) })
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("Cancel") }
                    Button(
                        onClick = {
                            val amt = amount.toDoubleOrNull() ?: return@Button
                            if (productName.isBlank()) return@Button
                            onSave(
                                OrderItem(
                                    id = UrlHelper.generateId(),
                                    productName = productName.trim(),
                                    buyerEmail = buyerEmail.trim(),
                                    amount = amt,
                                    currency = currency,
                                    status = status,
                                ),
                            )
                        },
                    ) { Text("Save Order") }
                }
            }
        }
    }
}

@Composable
private fun DiscountEditorDialog(
    onDismiss: () -> Unit,
    onSave: (DiscountVoucher) -> Unit,
) {
    var code by remember { mutableStateOf("") }
    var type by remember { mutableStateOf("percent") }
    var value by remember { mutableStateOf("") }
    var currency by remember { mutableStateOf("USD") }
    var expiry by remember { mutableStateOf("") }
    var targetEmails by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier.fillMaxWidth().padding(20.dp),
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Create Discount / Voucher", style = MaterialTheme.typography.headlineSmall)
                OutlinedTextField(value = code, onValueChange = { code = it.uppercase() }, label = { Text("Voucher Code *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = type == "percent", onClick = { type = "percent" }, label = { Text("% Off") })
                    FilterChip(selected = type == "flat", onClick = { type = "flat" }, label = { Text("Flat Amount") })
                    if (type == "flat") {
                        FilterChip(selected = currency == "USD", onClick = { currency = "USD" }, label = { Text("USD") })
                        FilterChip(selected = currency == "KES", onClick = { currency = "KES" }, label = { Text("KES") })
                    }
                }
                OutlinedTextField(
                    value = value,
                    onValueChange = { value = it },
                    label = { Text(if (type == "percent") "Percent Value *" else "Discount Amount *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(value = expiry, onValueChange = { expiry = it }, label = { Text("Expiry Date (optional)") }, placeholder = { Text("YYYY-MM-DD") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = targetEmails, onValueChange = { targetEmails = it }, label = { Text("Marketing Emails (comma-separated)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("Cancel") }
                    Button(
                        onClick = {
                            val v = value.toDoubleOrNull() ?: return@Button
                            if (code.isBlank()) return@Button
                            onSave(
                                DiscountVoucher(
                                    id = UrlHelper.generateId(),
                                    code = code.trim(),
                                    type = type,
                                    value = v,
                                    currency = currency,
                                    expiryDate = expiry.trim(),
                                    targetEmails = targetEmails.trim(),
                                ),
                            )
                        },
                    ) { Text("Save Voucher") }
                }
            }
        }
    }
}

private fun fmt(value: Double): String = String.format(Locale.US, "%.2f", value)
