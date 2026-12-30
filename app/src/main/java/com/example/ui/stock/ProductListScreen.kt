package com.example.ui.stock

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
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Error
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.db.ProductWithBatches
import com.example.data.model.ExpiryBucket
import com.example.data.model.UseType
import com.example.data.model.UseTypeVocabularies
import com.example.data.model.UserProfile
import com.example.ui.auth.DemoModeBadge
import com.example.ui.components.ExpiryStatusBadge
import com.example.ui.theme.BrandTeal
import com.example.ui.theme.BrandTealDark
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LocalStatusColors
import com.example.ui.theme.SurfaceCard
import com.example.util.ExpiryStatus
import com.example.util.ExpiryStatusClassifier
import com.example.util.ExpiryStatusInfo
import com.example.util.StockFormatters

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProductListScreen(
    profile: UserProfile,
    isDemoMode: Boolean,
    useType: UseType,
    products: List<ProductWithBatches>,
    snackbarHostState: SnackbarHostState,
    onScanBarcode: () -> Unit,
    onAddProduct: () -> Unit,
    onOpenExpiringSoon: () -> Unit,
    onOpenProduct: (String) -> Unit,
    onEditProduct: (ProductWithBatches) -> Unit,
    onDeleteProduct: (String) -> Unit,
    onOpenWasteReport: () -> Unit,
    shoppingPendingCount: Int = 0,
    onOpenShoppingList: () -> Unit = {},
    onOpenSettings: () -> Unit,
    onSignOut: () -> Unit,
) {
    val vocab = remember(useType) { UseTypeVocabularies.forType(useType) }
    var pendingDelete by remember { mutableStateOf<ProductWithBatches?>(null) }
    var activeFilter by remember { mutableStateOf<ExpiryBucket?>(null) }

    val classified = remember(products) {
        val today = ExpiryStatusClassifier.todayIsoLocal()
        products.map { item ->
            item to ExpiryStatusClassifier.classifyProduct(item.batches, today)
        }
    }

    val expiredCount = remember(classified) {
        classified.count { it.second?.bucket == ExpiryBucket.EXPIRED }
    }
    val soon7Count = remember(classified) {
        classified.count { it.second?.bucket == ExpiryBucket.EXPIRING_7_DAYS }
    }
    val soon30Count = remember(classified) {
        classified.count { it.second?.bucket == ExpiryBucket.EXPIRING_30_DAYS }
    }
    val healthyCount = remember(classified) {
        classified.count { it.second?.bucket == ExpiryBucket.HEALTHY }
    }
    val urgentCount = expiredCount + soon7Count

    val displayed = remember(classified, activeFilter) {
        val filtered = if (activeFilter == null) classified
        else classified.filter { it.second?.bucket == activeFilter }
        filtered.sortedWith(
            compareBy<Pair<ProductWithBatches, ExpiryStatusInfo?>> { it.second?.daysDiff ?: Int.MAX_VALUE }
                .thenBy { it.first.product.name.lowercase() }
        )
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 600.dp),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 12.dp,
                    bottom = 32.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Header Banner (Spacious on small phones: Settings + Log out only)
                item(key = "home_header") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                brush = Brush.linearGradient(colors = listOf(BrandTeal, BrandTealDark)),
                                shape = MaterialTheme.shapes.large,
                            )
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = SurfaceCard.copy(alpha = 0.2f),
                                    ) {
                                        Text(
                                            text = stringResource(vocab.labelRes),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = SurfaceCard,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                        )
                                    }
                                    if (isDemoMode) {
                                        DemoModeBadge(inverted = true)
                                    }
                                }

                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        onClick = onOpenSettings,
                                        modifier = Modifier.testTag("settings_button"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Settings,
                                            contentDescription = stringResource(R.string.cd_settings),
                                            tint = SurfaceCard,
                                        )
                                    }
                                    IconButton(
                                        onClick = onSignOut,
                                        modifier = Modifier.testTag("logout_button"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.Logout,
                                            contentDescription = stringResource(R.string.cd_sign_out),
                                            tint = SurfaceCard,
                                        )
                                    }
                                }
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = profile.shop.ifBlank { stringResource(vocab.defaultWorkspaceRes) },
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = SurfaceCard,
                                    modifier = Modifier.semantics { heading() },
                                )
                                Text(
                                    text = stringResource(
                                        R.string.products_summary_format,
                                        products.size,
                                        products.sumOf { it.batches.size },
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SurfaceCard.copy(alpha = 0.88f),
                                )
                            }
                        }
                    }
                }

                // 3 Large Primary Action Buttons: Scan, Add item, Expiring soon
                item(key = "home_big_actions") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            BigActionTile(
                                icon = Icons.Rounded.QrCodeScanner,
                                title = stringResource(R.string.home_action_scan),
                                subtitle = stringResource(R.string.home_action_scan_desc),
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                                onClick = onScanBarcode,
                                testTag = "scan_barcode_button",
                                modifier = Modifier.weight(1f),
                            )
                            BigActionTile(
                                icon = Icons.Rounded.AddCircle,
                                title = stringResource(vocab.addItemRes),
                                subtitle = stringResource(R.string.home_action_add_desc),
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                onClick = onAddProduct,
                                testTag = "add_product_fab",
                                modifier = Modifier.weight(1f),
                            )
                        }

                        val statusColors = LocalStatusColors.current
                        Surface(
                            onClick = onOpenExpiringSoon,
                            shape = MaterialTheme.shapes.large,
                            color = if (urgentCount > 0) statusColors.soonBg else statusColors.safeBg,
                            border = BorderStroke(
                                width = 1.dp,
                                color = (if (urgentCount > 0) statusColors.soonFg else statusColors.safeFg).copy(alpha = 0.35f),
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("expiring_soon_button"),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 18.dp, vertical = 16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                            ) {
                                Icon(
                                    imageVector = if (urgentCount > 0) Icons.Rounded.Schedule else Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = if (urgentCount > 0) statusColors.soonFg else statusColors.safeFg,
                                    modifier = Modifier.size(30.dp),
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.home_action_expiring),
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = if (urgentCount > 0) statusColors.soonFg else statusColors.safeFg,
                                    )
                                    Text(
                                        text = stringResource(R.string.home_action_expiring_desc),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = (if (urgentCount > 0) statusColors.soonFg else statusColors.safeFg).copy(alpha = 0.9f),
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (urgentCount > 0) statusColors.soonFg else statusColors.safeFg,
                                ) {
                                    Text(
                                        text = urgentCount.toString(),
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontFamily = JetBrainsMono,
                                            fontWeight = FontWeight.Bold,
                                        ),
                                        color = MaterialTheme.colorScheme.surface,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                // Non-overlapping 4-bucket Status Overview (2x2 grid for small-phone readability)
                item(key = "status_strip") {
                    val statusColors = LocalStatusColors.current
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            StatusFilterCard(
                                icon = Icons.Rounded.Error,
                                label = stringResource(R.string.status_expired),
                                count = expiredCount,
                                bgColor = statusColors.expiredBg,
                                fgColor = statusColors.expiredFg,
                                isSelected = activeFilter == ExpiryBucket.EXPIRED,
                                onClick = {
                                    activeFilter = if (activeFilter == ExpiryBucket.EXPIRED) null else ExpiryBucket.EXPIRED
                                },
                                testTag = "filter_expired_card",
                                modifier = Modifier.weight(1f),
                            )
                            StatusFilterCard(
                                icon = Icons.Rounded.Schedule,
                                label = stringResource(R.string.expiring_section_7_days),
                                count = soon7Count,
                                bgColor = statusColors.soonBg,
                                fgColor = statusColors.soonFg,
                                isSelected = activeFilter == ExpiryBucket.EXPIRING_7_DAYS,
                                onClick = {
                                    activeFilter = if (activeFilter == ExpiryBucket.EXPIRING_7_DAYS) null else ExpiryBucket.EXPIRING_7_DAYS
                                },
                                testTag = "filter_soon_card",
                                modifier = Modifier.weight(1f),
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            StatusFilterCard(
                                icon = Icons.Rounded.CalendarMonth,
                                label = stringResource(R.string.status_within_30_days),
                                count = soon30Count,
                                bgColor = MaterialTheme.colorScheme.secondaryContainer,
                                fgColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                isSelected = activeFilter == ExpiryBucket.EXPIRING_30_DAYS,
                                onClick = {
                                    activeFilter = if (activeFilter == ExpiryBucket.EXPIRING_30_DAYS) null else ExpiryBucket.EXPIRING_30_DAYS
                                },
                                testTag = "filter_30_days_card",
                                modifier = Modifier.weight(1f),
                            )
                            StatusFilterCard(
                                icon = Icons.Rounded.CheckCircle,
                                label = stringResource(R.string.status_safe_over_30),
                                count = healthyCount,
                                bgColor = statusColors.safeBg,
                                fgColor = statusColors.safeFg,
                                isSelected = activeFilter == ExpiryBucket.HEALTHY,
                                onClick = {
                                    activeFilter = if (activeFilter == ExpiryBucket.HEALTHY) null else ExpiryBucket.HEALTHY
                                },
                                testTag = "filter_safe_card",
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }

                // Secondary row: All items + Waste report (icons + text labels)
                item(key = "secondary_actions") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedButton(
                            onClick = { activeFilter = null },
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("all_items_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Inventory2,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.size(6.dp))
                            Text(
                                text = stringResource(vocab.itemsPluralRes),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        OutlinedButton(
                            onClick = onOpenWasteReport,
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("waste_report_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Assessment,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.size(6.dp))
                            Text(
                                text = stringResource(R.string.home_action_waste),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = onOpenShoppingList,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("shopping_list_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ShoppingCart,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.size(8.dp))
                        Text(
                            text = stringResource(R.string.shopping_list_button),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (shoppingPendingCount > 0) {
                            Spacer(modifier = Modifier.size(8.dp))
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = MaterialTheme.colorScheme.primary,
                            ) {
                                Text(
                                    text = shoppingPendingCount.toString(),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = JetBrainsMono,
                                        fontWeight = FontWeight.Bold,
                                    ),
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                )
                            }
                        }
                    }
                }

                // Section Title + Reset Filter
                item(key = "list_header") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(vocab.itemsPluralRes),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.semantics { heading() },
                        )
                        if (activeFilter != null) {
                            TextButton(onClick = { activeFilter = null }) {
                                Text(stringResource(R.string.show_all_button))
                            }
                        }
                    }
                }

                if (products.isEmpty()) {
                    item(key = "empty_all") {
                        EmptyProductsCard(
                            title = stringResource(R.string.products_empty_title),
                            subtitle = stringResource(R.string.products_empty_subtitle),
                            onAddProduct = onAddProduct,
                        )
                    }
                } else if (displayed.isEmpty()) {
                    item(key = "empty_filtered") {
                        EmptyProductsCard(
                            title = stringResource(R.string.filtered_empty_title),
                            subtitle = stringResource(R.string.filtered_empty_subtitle),
                            actionLabel = stringResource(R.string.show_all_button),
                            onAddProduct = { activeFilter = null },
                        )
                    }
                } else {
                    items(
                        items = displayed,
                        key = { it.first.product.id },
                    ) { (item, statusInfo) ->
                        ProductCard(
                            item = item,
                            statusInfo = statusInfo,
                            onClick = { onOpenProduct(item.product.id) },
                            onEdit = { onEditProduct(item) },
                            onDelete = { pendingDelete = item },
                        )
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
                    modifier = Modifier.testTag("confirm_delete_product_button"),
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
private fun BigActionTile(
    icon: ImageVector,
    title: String,
    subtitle: String,
    containerColor: Color,
    contentColor: Color,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.large,
        color = containerColor,
        modifier = modifier.testTag(testTag),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.Start,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(30.dp),
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = contentColor,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = contentColor.copy(alpha = 0.85f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun StatusFilterCard(
    icon: ImageVector,
    label: String,
    count: Int,
    bgColor: Color,
    fgColor: Color,
    isSelected: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        color = bgColor,
        border = BorderStroke(
            width = if (isSelected) 2.dp else 1.dp,
            color = if (isSelected) fgColor else fgColor.copy(alpha = 0.25f),
        ),
        modifier = modifier
            .semantics { selected = isSelected }
            .testTag(testTag),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = fgColor,
                modifier = Modifier.size(20.dp),
            )
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.titleLarge.copy(
                    fontFamily = JetBrainsMono,
                    fontWeight = FontWeight.Bold,
                ),
                color = fgColor,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = fgColor,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProductCard(
    item: ProductWithBatches,
    statusInfo: ExpiryStatusInfo?,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val product = item.product
    val totalQty = remember(item.batches) { item.batches.sumOf { it.quantity } }
    val nearest = remember(item.batches) { ExpiryStatusClassifier.nearestBatch(item.batches) }

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outline,
                shape = MaterialTheme.shapes.large,
            )
            .clickable(onClick = onClick)
            .testTag("product_card_${product.id}"),
    ) {
        Column(
            modifier = Modifier.padding(start = 16.dp, end = 6.dp, top = 14.dp, bottom = 14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    ExpiryStatusBadge(info = statusInfo)
                    Text(
                        text = product.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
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
                    if (!product.barcode.isNullOrBlank()) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.QrCode2,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = product.barcode,
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMono),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }

                Row {
                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier.testTag("edit_product_icon_${product.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Edit,
                            contentDescription = stringResource(R.string.cd_edit_product),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.testTag("delete_product_icon_${product.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Delete,
                            contentDescription = stringResource(R.string.cd_delete_product),
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }

            if (product.category.isNotBlank() || product.supplier.isNotBlank()) {
                FlowRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(end = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    if (product.category.isNotBlank()) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Category,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = product.category,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    if (product.supplier.isNotBlank()) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.LocalShipping,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = product.supplier,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(end = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                ) {
                    Text(
                        text = stringResource(R.string.product_batch_count_format, item.batches.size),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    )
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                ) {
                    Text(
                        text = stringResource(
                            R.string.product_total_qty_format,
                            StockFormatters.formatQuantity(totalQty),
                        ),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMono,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyProductsCard(
    title: String,
    subtitle: String,
    actionLabel: String = stringResource(R.string.home_action_add),
    onAddProduct: () -> Unit,
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.large),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(64.dp)
                    .background(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                        shape = RoundedCornerShape(20.dp),
                    ),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Inventory2,
                    contentDescription = stringResource(R.string.cd_empty_products),
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(32.dp),
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Button(
                onClick = onAddProduct,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .height(50.dp)
                    .testTag("empty_add_product_button"),
            ) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
    }
}
