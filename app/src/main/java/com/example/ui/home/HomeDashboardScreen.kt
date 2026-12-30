package com.example.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Error
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.db.ProductWithBatches
import com.example.data.model.ExpiryBucket
import com.example.data.model.UseType
import com.example.data.model.UseTypeVocabularies
import com.example.data.model.UserProfile
import com.example.ui.auth.DemoModeBadge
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
fun HomeDashboardScreen(
    profile: UserProfile,
    isDemoMode: Boolean,
    useType: UseType,
    products: List<ProductWithBatches>,
    isLoading: Boolean,
    errorMessage: String?,
    shoppingPendingCount: Int,
    onRetryLoad: () -> Unit,
    onDismissError: () -> Unit,
    onAddProduct: () -> Unit,
    onOpenAlerts: () -> Unit,
    onOpenProduct: (String) -> Unit,
    onOpenWasteReport: () -> Unit,
    onOpenShoppingList: () -> Unit,
    contentPadding: PaddingValues = PaddingValues(0.dp),
) {
    val vocab = remember(useType) { UseTypeVocabularies.forType(useType) }
    val statusColors = LocalStatusColors.current

    val summary = remember(products) {
        val today = ExpiryStatusClassifier.todayIsoLocal()
        var expiredCount = 0
        var soon7Count = 0
        var moneyAtRisk = 0.0
        var hasCostData = false
        var missingCostCount = 0
        val classified = mutableListOf<Pair<ProductWithBatches, ExpiryStatusInfo>>()

        for (item in products) {
            val statusInfo = ExpiryStatusClassifier.classifyProduct(item.batches, today)
            if (statusInfo != null) {
                classified.add(item to statusInfo)
                when (statusInfo.bucket) {
                    ExpiryBucket.EXPIRED -> expiredCount++
                    ExpiryBucket.EXPIRING_7_DAYS -> soon7Count++
                    else -> Unit
                }
            }
            for (batch in item.batches) {
                if (batch.quantity <= 0.0) continue
                val bInfo = ExpiryStatusClassifier.classifyDate(batch.expiryDate, today) ?: continue
                if (bInfo.bucket == ExpiryBucket.EXPIRED || bInfo.bucket == ExpiryBucket.EXPIRING_7_DAYS) {
                    val unitCost = batch.cost
                    if (unitCost != null && unitCost > 0.0) {
                        moneyAtRisk += batch.quantity * unitCost
                        hasCostData = true
                    } else {
                        missingCostCount++
                    }
                }
            }
        }

        val urgentList = classified
            .filter { it.second.bucket == ExpiryBucket.EXPIRED || it.second.bucket == ExpiryBucket.EXPIRING_7_DAYS }
            .sortedWith(compareBy<Pair<ProductWithBatches, ExpiryStatusInfo>> { it.second.daysDiff }.thenBy { it.first.product.name.lowercase() })
            .ifEmpty {
                classified
                    .filter { it.second.bucket == ExpiryBucket.EXPIRING_30_DAYS }
                    .sortedWith(compareBy<Pair<ProductWithBatches, ExpiryStatusInfo>> { it.second.daysDiff }.thenBy { it.first.product.name.lowercase() })
            }
            .take(5)

        HomeSummary(
            expiredCount = expiredCount,
            soon7Count = soon7Count,
            moneyAtRisk = moneyAtRisk,
            hasCostData = hasCostData,
            missingCostCount = missingCostCount,
            urgentItems = urgentList,
            totalBatches = products.sumOf { it.batches.size },
        )
    }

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
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Original ShelfKeep editorial hero card
            item(key = "home_hero") {
                HomeHeroCard(
                    profile = profile,
                    useTypeLabel = stringResource(vocab.labelRes),
                    workspaceFallback = stringResource(vocab.defaultWorkspaceRes),
                    isDemoMode = isDemoMode,
                    itemCount = products.size,
                    batchCount = summary.totalBatches,
                )
            }

            if (errorMessage != null) {
                item(key = "home_error") {
                    ErrorStateCard(
                        message = errorMessage,
                        onRetry = onRetryLoad,
                        onDismiss = onDismissError,
                    )
                }
            }

            // Summary cards: Expired, Expiring soon, Money at risk
            item(key = "home_summary_cards") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        SummaryMetricCard(
                            icon = Icons.Rounded.Error,
                            title = stringResource(R.string.status_expired),
                            value = summary.expiredCount.toString(),
                            subtitle = stringResource(R.string.home_summary_expired_sub),
                            bgColor = statusColors.expiredBg,
                            fgColor = statusColors.expiredFg,
                            onClick = onOpenAlerts,
                            testTag = "home_expired_card",
                            modifier = Modifier.weight(1f),
                        )
                        SummaryMetricCard(
                            icon = Icons.Rounded.Schedule,
                            title = stringResource(R.string.status_expiring_soon),
                            value = summary.soon7Count.toString(),
                            subtitle = stringResource(R.string.home_summary_soon_sub),
                            bgColor = statusColors.soonBg,
                            fgColor = statusColors.soonFg,
                            onClick = onOpenAlerts,
                            testTag = "home_soon_card",
                            modifier = Modifier.weight(1f),
                        )
                    }

                    // Money at risk card (prominent full-width highlight)
                    Surface(
                        onClick = onOpenWasteReport,
                        shape = MaterialTheme.shapes.large,
                        color = statusColors.moneyRiskBg,
                        border = BorderStroke(1.dp, statusColors.moneyRiskFg.copy(alpha = 0.28f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("home_money_at_risk_card"),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(48.dp)
                                    .background(
                                        color = statusColors.moneyRiskFg.copy(alpha = 0.14f),
                                        shape = RoundedCornerShape(14.dp),
                                    ),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Savings,
                                    contentDescription = null,
                                    tint = statusColors.moneyRiskFg,
                                    modifier = Modifier.size(26.dp),
                                )
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = stringResource(R.string.home_money_at_risk),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = statusColors.moneyRiskFg,
                                )
                                Text(
                                    text = StockFormatters.formatCost(summary.moneyAtRisk),
                                    style = MaterialTheme.typography.displaySmall.copy(
                                        fontFamily = JetBrainsMono,
                                        fontWeight = FontWeight.Bold,
                                    ),
                                    color = statusColors.moneyRiskFg,
                                )
                                Text(
                                    text = if (!summary.hasCostData && summary.missingCostCount > 0) {
                                        stringResource(R.string.home_cost_missing_short)
                                    } else {
                                        stringResource(R.string.home_money_at_risk_hint)
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = statusColors.moneyRiskFg.copy(alpha = 0.88f),
                                    maxLines = 2,
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = null,
                                tint = statusColors.moneyRiskFg,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
            }

            // Quick tools row
            item(key = "home_quick_tools") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.home_quick_tools),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.semantics { heading() },
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        QuickToolChip(
                            icon = Icons.Rounded.Add,
                            label = stringResource(R.string.home_add_item_short),
                            badge = 0,
                            isPrimary = true,
                            onClick = onAddProduct,
                            testTag = "home_add_item_button",
                            modifier = Modifier.weight(1f),
                        )
                        QuickToolChip(
                            icon = Icons.Outlined.ShoppingCart,
                            label = stringResource(R.string.shopping_list_button),
                            badge = shoppingPendingCount,
                            isPrimary = false,
                            onClick = onOpenShoppingList,
                            testTag = "home_shopping_button",
                            modifier = Modifier.weight(1f),
                        )
                        QuickToolChip(
                            icon = Icons.Outlined.Assessment,
                            label = stringResource(R.string.home_action_waste),
                            badge = 0,
                            isPrimary = false,
                            onClick = onOpenWasteReport,
                            testTag = "home_waste_button",
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            // Urgent items header
            item(key = "home_urgent_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.home_urgent_title),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.semantics { heading() },
                    )
                    if (summary.urgentItems.isNotEmpty()) {
                        TextButton(
                            onClick = onOpenAlerts,
                            modifier = Modifier.testTag("home_see_all_alerts"),
                        ) {
                            Text(stringResource(R.string.home_see_all_alerts))
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
            }

            // Loading / Empty / Urgent List
            when {
                isLoading -> {
                    item(key = "home_loading") {
                        LoadingStateCard()
                    }
                }
                products.isEmpty() -> {
                    item(key = "home_empty_all") {
                        EmptyStateCard(
                            title = stringResource(R.string.products_empty_title),
                            subtitle = stringResource(R.string.products_empty_subtitle),
                            showIllustration = true,
                            actionLabel = stringResource(vocab.addItemRes),
                            onAction = onAddProduct,
                            actionTestTag = "home_empty_add_button",
                        )
                    }
                }
                summary.urgentItems.isEmpty() -> {
                    item(key = "home_all_safe") {
                        EmptyStateCard(
                            title = stringResource(R.string.home_all_safe_title),
                            subtitle = stringResource(R.string.home_all_safe_subtitle),
                            showIllustration = false,
                            icon = Icons.Rounded.CheckCircle,
                            actionLabel = stringResource(vocab.addItemRes),
                            onAction = onAddProduct,
                            actionTestTag = "home_safe_add_button",
                        )
                    }
                }
                else -> {
                    items(
                        items = summary.urgentItems,
                        key = { "urgent_${it.first.product.id}" },
                    ) { (item, statusInfo) ->
                        UrgentItemRowCard(
                            item = item,
                            statusInfo = statusInfo,
                            onClick = { onOpenProduct(item.product.id) },
                        )
                    }
                }
            }
        }
    }
}

private data class HomeSummary(
    val expiredCount: Int,
    val soon7Count: Int,
    val moneyAtRisk: Double,
    val hasCostData: Boolean,
    val missingCostCount: Int,
    val urgentItems: List<Pair<ProductWithBatches, ExpiryStatusInfo>>,
    val totalBatches: Int,
)

@Composable
private fun HomeHeroCard(
    profile: UserProfile,
    useTypeLabel: String,
    workspaceFallback: String,
    isDemoMode: Boolean,
    itemCount: Int,
    batchCount: Int,
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_home_hero)
    } else {
        null
    }
    val workspaceName = profile.shop.ifBlank { workspaceFallback }
    val primary = MaterialTheme.colorScheme.primary
    val container = MaterialTheme.colorScheme.surfaceContainerHigh

    Surface(
        shape = MaterialTheme.shapes.extraLarge,
        color = container,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(148.dp),
        ) {
            AsyncImage(
                model = R.drawable.img_home_hero,
                contentDescription = stringResource(R.string.cd_home_hero),
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize(),
            )
            // Soft directional gradient scrim so text stays high-contrast in both light & dark modes
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        brush = Brush.horizontalGradient(
                            0.0f to primary.copy(alpha = 0.96f),
                            0.55f to primary.copy(alpha = 0.88f),
                            1.0f to primary.copy(alpha = 0.30f),
                        )
                    ),
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(18.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Image(
                        painter = painterResource(R.drawable.ic_shelfkeep_fg),
                        contentDescription = stringResource(R.string.cd_app_logo),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(28.dp)
                            .clip(RoundedCornerShape(8.dp)),
                    )
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.2f),
                    ) {
                        Text(
                            text = useTypeLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                    if (isDemoMode) {
                        DemoModeBadge(inverted = true)
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = workspaceName,
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.semantics { heading() },
                    )
                    Text(
                        text = stringResource(R.string.products_summary_format, itemCount, batchCount),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f),
                    )
                }
            }
        }
    }
}

@Composable
private fun SummaryMetricCard(
    icon: ImageVector,
    title: String,
    value: String,
    subtitle: String,
    bgColor: Color,
    fgColor: Color,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.large,
        color = bgColor,
        border = BorderStroke(1.dp, fgColor.copy(alpha = 0.22f)),
        modifier = modifier.testTag(testTag),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = fgColor,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = fgColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.displaySmall.copy(
                    fontFamily = JetBrainsMono,
                    fontWeight = FontWeight.Bold,
                ),
                color = fgColor,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = fgColor.copy(alpha = 0.85f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun QuickToolChip(
    icon: ImageVector,
    label: String,
    badge: Int,
    isPrimary: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
) {
    val bg = if (isPrimary) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
    val fg = if (isPrimary) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
    val border = if (isPrimary) MaterialTheme.colorScheme.primary.copy(alpha = 0.25f) else MaterialTheme.colorScheme.outlineVariant

    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        color = bg,
        border = BorderStroke(1.dp, border),
        modifier = modifier.testTag(testTag),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (isPrimary) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp),
                )
                if (badge > 0) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(start = 18.dp),
                    ) {
                        Text(
                            text = badge.toString(),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMono,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                        )
                    }
                }
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun UrgentItemRowCard(
    item: ProductWithBatches,
    statusInfo: ExpiryStatusInfo,
    onClick: () -> Unit,
) {
    val totalQty = remember(item.batches) { item.batches.sumOf { it.quantity } }
    val nearest = remember(item.batches) { ExpiryStatusClassifier.nearestBatch(item.batches) }

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large)
            .clickable(onClick = onClick)
            .testTag("home_urgent_item_${item.product.id}"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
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
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.stock_item_qty_format, StockFormatters.formatQuantity(totalQty)),
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = JetBrainsMono,
                            fontWeight = FontWeight.Medium,
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (nearest != null) {
                        Text(
                            text = stringResource(R.string.stock_item_exp_format, StockFormatters.formatDisplayDate(nearest.expiryDate)),
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMono),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                ExpiryStatusBadge(info = statusInfo)
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}
