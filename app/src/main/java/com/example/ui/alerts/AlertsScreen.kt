package com.example.ui.alerts

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.db.ProductWithBatches
import com.example.data.model.ExpiryBucket
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.ExpiryStatusBadge
import com.example.ui.components.LoadingStateCard
import com.example.ui.components.ProductThumbnail
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LocalStatusColors
import com.example.util.ExpiryStatusClassifier
import com.example.util.ExpiryStatusInfo
import com.example.util.StockFormatters

@Composable
fun AlertsScreen(
    products: List<ProductWithBatches>,
    isLoading: Boolean,
    errorMessage: String?,
    shoppingPendingCount: Int,
    onRetryLoad: () -> Unit,
    onDismissError: () -> Unit,
    onOpenProduct: (String) -> Unit,
    onDeleteProduct: (String) -> Unit,
    onOpenWasteReport: () -> Unit,
    onOpenShoppingList: () -> Unit,
    contentPadding: PaddingValues = PaddingValues(0.dp),
) {
    var pendingDelete by remember { mutableStateOf<ProductWithBatches?>(null) }

    // Strictly non-overlapping calendar-date buckets in the phone's time zone.
    val buckets = remember(products) {
        val today = ExpiryStatusClassifier.todayIsoLocal()
        val classified = products.mapNotNull { item ->
            val info = ExpiryStatusClassifier.classifyProduct(item.batches, today) ?: return@mapNotNull null
            item to info
        }
        Triple(
            classified.filter { it.second.bucket == ExpiryBucket.EXPIRED }.sortedBy { it.second.daysDiff },
            classified.filter { it.second.bucket == ExpiryBucket.EXPIRING_7_DAYS }.sortedBy { it.second.daysDiff },
            classified.filter { it.second.bucket == ExpiryBucket.EXPIRING_30_DAYS }.sortedBy { it.second.daysDiff },
        )
    }
    val expiredItems = buckets.first
    val within7DaysItems = buckets.second
    val within30DaysItems = buckets.third
    val isAllClear = expiredItems.isEmpty() && within7DaysItems.isEmpty() && within30DaysItems.isEmpty()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "alerts_header") {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = stringResource(R.string.alerts_screen_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.semantics { heading() },
                    )
                    Text(
                        text = stringResource(R.string.alerts_screen_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // Summary strip + quick shortcuts to Waste report & Shopping list
            item(key = "alerts_summary") {
                val statusColors = LocalStatusColors.current
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = if (expiredItems.isNotEmpty()) statusColors.expiredBg
                        else if (within7DaysItems.isNotEmpty()) statusColors.soonBg
                        else statusColors.safeBg,
                        border = BorderStroke(
                            width = 1.dp,
                            color = (if (expiredItems.isNotEmpty()) statusColors.expiredFg
                            else if (within7DaysItems.isNotEmpty()) statusColors.soonFg
                            else statusColors.safeFg).copy(alpha = 0.25f),
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        val fg = if (expiredItems.isNotEmpty()) statusColors.expiredFg
                        else if (within7DaysItems.isNotEmpty()) statusColors.soonFg
                        else statusColors.safeFg
                        Text(
                            text = stringResource(
                                R.string.alerts_summary_format,
                                expiredItems.size,
                                within7DaysItems.size,
                                within30DaysItems.size,
                            ),
                            style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMono),
                            color = fg,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Surface(
                            onClick = onOpenWasteReport,
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("alerts_waste_report_button"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Assessment,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.home_action_waste),
                                    style = MaterialTheme.typography.labelLarge,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }

                        Surface(
                            onClick = onOpenShoppingList,
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("alerts_shopping_list_button"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.ShoppingCart,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (shoppingPendingCount > 0) {
                                        "${stringResource(R.string.shopping_list_button)} ($shoppingPendingCount)"
                                    } else {
                                        stringResource(R.string.shopping_list_button)
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }

            if (errorMessage != null) {
                item(key = "alerts_error") {
                    ErrorStateCard(
                        message = errorMessage,
                        onRetry = onRetryLoad,
                        onDismiss = onDismissError,
                    )
                }
            }

            when {
                isLoading -> {
                    item(key = "alerts_loading") {
                        LoadingStateCard()
                    }
                }
                isAllClear -> {
                    item(key = "alerts_empty") {
                        EmptyStateCard(
                            title = stringResource(R.string.expiring_soon_empty_title),
                            subtitle = stringResource(R.string.expiring_soon_empty_subtitle),
                            showIllustration = false,
                            icon = Icons.Rounded.CheckCircle,
                        )
                    }
                }
                else -> {
                    if (expiredItems.isNotEmpty()) {
                        item(key = "hdr_expired") {
                            AlertSectionHeader(
                                title = stringResource(R.string.expiring_section_expired),
                                count = expiredItems.size,
                            )
                        }
                        items(expiredItems, key = { "exp_${it.first.product.id}" }) { (item, info) ->
                            AlertItemCard(
                                item = item,
                                statusInfo = info,
                                onOpen = { onOpenProduct(item.product.id) },
                                onDelete = { pendingDelete = item },
                            )
                        }
                    }

                    if (within7DaysItems.isNotEmpty()) {
                        item(key = "hdr_7d") {
                            AlertSectionHeader(
                                title = stringResource(R.string.expiring_section_7_days),
                                count = within7DaysItems.size,
                            )
                        }
                        items(within7DaysItems, key = { "d7_${it.first.product.id}" }) { (item, info) ->
                            AlertItemCard(
                                item = item,
                                statusInfo = info,
                                onOpen = { onOpenProduct(item.product.id) },
                                onDelete = { pendingDelete = item },
                            )
                        }
                    }

                    if (within30DaysItems.isNotEmpty()) {
                        item(key = "hdr_30d") {
                            AlertSectionHeader(
                                title = stringResource(R.string.expiring_section_30_days),
                                count = within30DaysItems.size,
                            )
                        }
                        items(within30DaysItems, key = { "d30_${it.first.product.id}" }) { (item, info) ->
                            AlertItemCard(
                                item = item,
                                statusInfo = info,
                                onOpen = { onOpenProduct(item.product.id) },
                                onDelete = { pendingDelete = item },
                            )
                        }
                    }
                }
            }
        }
    }

    pendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text(stringResource(R.string.delete_product_dialog_title)) },
            text = {
                Text(
                    stringResource(
                        R.string.delete_product_dialog_message_format,
                        target.product.name,
                        target.batches.size,
                    )
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        pendingDelete = null
                        onDeleteProduct(target.product.id)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError,
                    ),
                ) {
                    Text(stringResource(R.string.delete_button))
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text(stringResource(R.string.cancel_button))
                }
            },
        )
    }
}

@Composable
private fun AlertSectionHeader(title: String, count: Int) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.semantics { heading() },
        )
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
        ) {
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFamily = JetBrainsMono,
                    fontWeight = FontWeight.Bold,
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
            )
        }
    }
}

@Composable
private fun AlertItemCard(
    item: ProductWithBatches,
    statusInfo: ExpiryStatusInfo,
    onOpen: () -> Unit,
    onDelete: () -> Unit,
) {
    val nearest = remember(item.batches) { ExpiryStatusClassifier.nearestBatch(item.batches) }
    val totalQty = remember(item.batches) { item.batches.sumOf { it.quantity } }

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large)
            .clickable(onClick = onOpen)
            .testTag("urgent_item_${item.product.id}"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 4.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            ProductThumbnail(
                photoUri = item.product.photoUri,
                productName = item.product.name,
                size = 56.dp,
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = item.product.name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (nearest != null) {
                        Text(
                            text = stringResource(
                                R.string.stock_item_exp_format,
                                StockFormatters.formatDisplayDate(nearest.expiryDate),
                            ),
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMono),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Text(
                        text = stringResource(
                            R.string.stock_item_qty_format,
                            StockFormatters.formatQuantity(totalQty),
                        ),
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMono),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                ExpiryStatusBadge(info = statusInfo)
            }
            IconButton(
                onClick = onDelete,
                modifier = Modifier.testTag("delete_urgent_item_${item.product.id}"),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Delete,
                    contentDescription = stringResource(R.string.cd_delete_product),
                    tint = MaterialTheme.colorScheme.error,
                )
            }
        }
    }
}
