package com.example.ui.stock

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.db.ProductWithBatches
import com.example.data.model.ExpiryBucket
import com.example.ui.components.ExpiryStatusBadge
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LocalStatusColors
import com.example.util.ExpiryStatusClassifier
import com.example.util.ExpiryStatusInfo
import com.example.util.StockFormatters

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExpiringSoonScreen(
    products: List<ProductWithBatches>,
    snackbarHostState: SnackbarHostState,
    onOpenProduct: (String) -> Unit,
    onDeleteProduct: (String) -> Unit,
    onBack: () -> Unit,
) {
    BackHandler { onBack() }
    var pendingDelete by remember { mutableStateOf<ProductWithBatches?>(null) }

    // Strictly non-overlapping calendar-date groups in the phone's time zone.
    val classified = remember(products) {
        val today = ExpiryStatusClassifier.todayIsoLocal()
        products.mapNotNull { item ->
            val info = ExpiryStatusClassifier.classifyProduct(item.batches, today)
                ?: return@mapNotNull null
            item to info
        }
    }

    val expiredItems = remember(classified) {
        classified.filter { it.second.bucket == ExpiryBucket.EXPIRED }.sortedBy { it.second.daysDiff }
    }
    val within7DaysItems = remember(classified) {
        classified.filter { it.second.bucket == ExpiryBucket.EXPIRING_7_DAYS }.sortedBy { it.second.daysDiff }
    }
    val within30DaysItems = remember(classified) {
        classified.filter { it.second.bucket == ExpiryBucket.EXPIRING_30_DAYS }.sortedBy { it.second.daysDiff }
    }

    val isAllClear = expiredItems.isEmpty() && within7DaysItems.isEmpty() && within30DaysItems.isEmpty()

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = stringResource(R.string.expiring_soon_screen_title),
                            style = MaterialTheme.typography.titleLarge,
                            modifier = Modifier.semantics { heading() },
                        )
                        Text(
                            text = stringResource(R.string.expiring_soon_screen_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("expiring_soon_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
            )
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            if (isAllClear) {
                val statusColors = LocalStatusColors.current
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 520.dp)
                        .padding(32.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(72.dp)
                            .background(statusColors.safeBg, RoundedCornerShape(22.dp)),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = statusColors.safeFg,
                            modifier = Modifier.size(38.dp),
                        )
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = stringResource(R.string.expiring_soon_empty_title),
                        style = MaterialTheme.typography.headlineSmall,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.expiring_soon_empty_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 600.dp),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (expiredItems.isNotEmpty()) {
                        item(key = "hdr_expired") {
                            SectionHeader(
                                title = stringResource(R.string.expiring_section_expired),
                                count = expiredItems.size,
                            )
                        }
                        items(expiredItems, key = { "exp_${it.first.product.id}" }) { (item, info) ->
                            UrgentProductCard(
                                item = item,
                                statusInfo = info,
                                onOpen = { onOpenProduct(item.product.id) },
                                onDelete = { pendingDelete = item },
                            )
                        }
                    }

                    if (within7DaysItems.isNotEmpty()) {
                        item(key = "hdr_7d") {
                            SectionHeader(
                                title = stringResource(R.string.expiring_section_7_days),
                                count = within7DaysItems.size,
                            )
                        }
                        items(within7DaysItems, key = { "d7_${it.first.product.id}" }) { (item, info) ->
                            UrgentProductCard(
                                item = item,
                                statusInfo = info,
                                onOpen = { onOpenProduct(item.product.id) },
                                onDelete = { pendingDelete = item },
                            )
                        }
                    }

                    if (within30DaysItems.isNotEmpty()) {
                        item(key = "hdr_30d") {
                            SectionHeader(
                                title = stringResource(R.string.expiring_section_30_days),
                                count = within30DaysItems.size,
                            )
                        }
                        items(within30DaysItems, key = { "d30_${it.first.product.id}" }) { (item, info) ->
                            UrgentProductCard(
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
private fun SectionHeader(title: String, count: Int) {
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
            color = MaterialTheme.colorScheme.surfaceVariant,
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
private fun UrgentProductCard(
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
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .border(1.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.large)
            .clickable(onClick = onOpen)
            .testTag("urgent_item_${item.product.id}"),
    ) {
        Row(
            modifier = Modifier.padding(start = 16.dp, end = 6.dp, top = 14.dp, bottom = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                ExpiryStatusBadge(info = statusInfo)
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
                                R.string.batch_expiry_prefix_format,
                                StockFormatters.formatDisplayDate(nearest.expiryDate),
                            ),
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMono),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Text(
                        text = stringResource(
                            R.string.product_total_qty_format,
                            StockFormatters.formatQuantity(totalQty),
                        ),
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMono),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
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
