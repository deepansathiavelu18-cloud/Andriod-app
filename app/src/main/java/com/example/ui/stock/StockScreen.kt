package com.example.ui.stock

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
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
import com.example.data.model.UseType
import com.example.data.model.UseTypeVocabularies
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.ExpiryStatusBadge
import com.example.ui.components.LoadingStateCard
import com.example.ui.components.ProductThumbnail
import com.example.ui.theme.JetBrainsMono
import com.example.util.ExpiryStatusClassifier
import com.example.util.ExpiryStatusInfo
import com.example.util.StockFormatters

enum class StockSortOption(val labelRes: Int) {
    URGENCY(R.string.stock_sort_urgency),
    NAME(R.string.stock_sort_name),
    QTY_LOW(R.string.stock_sort_qty_low),
    QTY_HIGH(R.string.stock_sort_qty_high),
    RECENTLY_UPDATED(R.string.stock_sort_updated),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StockScreen(
    useType: UseType,
    products: List<ProductWithBatches>,
    isLoading: Boolean,
    errorMessage: String?,
    shoppingPendingCount: Int,
    onRetryLoad: () -> Unit,
    onDismissError: () -> Unit,
    onAddProduct: () -> Unit,
    onOpenProduct: (String) -> Unit,
    onEditProduct: (ProductWithBatches) -> Unit,
    onDeleteProduct: (String) -> Unit,
    onOpenShoppingList: () -> Unit,
    contentPadding: PaddingValues = PaddingValues(0.dp),
) {
    val vocab = remember(useType) { UseTypeVocabularies.forType(useType) }
    var searchQuery by remember { mutableStateOf("") }
    var activeBucket by remember { mutableStateOf<ExpiryBucket?>(null) }
    var activeCategory by remember { mutableStateOf<String?>(null) }
    var sortOption by remember { mutableStateOf(StockSortOption.URGENCY) }
    var showSortSheet by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<ProductWithBatches?>(null) }

    val classified = remember(products) {
        val today = ExpiryStatusClassifier.todayIsoLocal()
        products.map { item ->
            item to ExpiryStatusClassifier.classifyProduct(item.batches, today)
        }
    }

    val categories = remember(products) {
        products.mapNotNull { it.product.category.trim().takeIf(String::isNotEmpty) }
            .distinctBy { it.lowercase() }
            .sortedBy { it.lowercase() }
    }

    val displayed = remember(classified, searchQuery, activeBucket, activeCategory, sortOption) {
        val q = searchQuery.trim().lowercase()
        val filtered = classified.filter { (item, statusInfo) ->
            val matchesQuery = q.isEmpty() ||
                item.product.name.lowercase().contains(q) ||
                item.product.barcode.orEmpty().lowercase().contains(q) ||
                item.product.category.lowercase().contains(q) ||
                item.product.supplier.lowercase().contains(q)
            val matchesBucket = activeBucket == null || statusInfo?.bucket == activeBucket
            val matchesCategory = activeCategory == null ||
                item.product.category.equals(activeCategory, ignoreCase = true)
            matchesQuery && matchesBucket && matchesCategory
        }

        when (sortOption) {
            StockSortOption.URGENCY -> filtered.sortedWith(
                compareBy<Pair<ProductWithBatches, ExpiryStatusInfo?>> { it.second?.daysDiff ?: Int.MAX_VALUE }
                    .thenBy { it.first.product.name.lowercase() }
            )
            StockSortOption.NAME -> filtered.sortedBy { it.first.product.name.lowercase() }
            StockSortOption.QTY_LOW -> filtered.sortedWith(
                compareBy<Pair<ProductWithBatches, ExpiryStatusInfo?>> { it.first.batches.sumOf { b -> b.quantity } }
                    .thenBy { it.first.product.name.lowercase() }
            )
            StockSortOption.QTY_HIGH -> filtered.sortedWith(
                compareByDescending<Pair<ProductWithBatches, ExpiryStatusInfo?>> { it.first.batches.sumOf { b -> b.quantity } }
                    .thenBy { it.first.product.name.lowercase() }
            )
            StockSortOption.RECENTLY_UPDATED -> filtered.sortedByDescending { it.first.product.updatedAt }
        }
    }

    val hasActiveFilters = searchQuery.isNotBlank() || activeBucket != null || activeCategory != null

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
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Header with title, Shopping list shortcut, and Sort button
            item(key = "stock_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(
                            text = stringResource(R.string.stock_screen_title),
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.semantics { heading() },
                        )
                        Text(
                            text = stringResource(R.string.stock_results_count_format, displayed.size),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(
                            onClick = onOpenShoppingList,
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.testTag("stock_shopping_button"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.ShoppingCart,
                                    contentDescription = stringResource(R.string.shopping_list_button),
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp),
                                )
                                if (shoppingPendingCount > 0) {
                                    Text(
                                        text = shoppingPendingCount.toString(),
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontFamily = JetBrainsMono,
                                            fontWeight = FontWeight.Bold,
                                        ),
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }
                        }
                        Surface(
                            onClick = { showSortSheet = true },
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.testTag("stock_sort_button"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Sort,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = stringResource(R.string.stock_sort_label),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                )
                            }
                        }
                    }
                }
            }

            // Search bar
            item(key = "stock_search") {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = {
                        Text(
                            text = stringResource(R.string.stock_search_placeholder),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { searchQuery = "" },
                                modifier = Modifier.testTag("stock_clear_search"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = stringResource(R.string.cd_clear_search),
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(999.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("stock_search_input"),
                )
            }

            // Status filter chips + optional dynamic category chips
            item(key = "stock_filters") {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        StatusChip(
                            label = stringResource(R.string.stock_filter_all),
                            selected = activeBucket == null,
                            onClick = { activeBucket = null },
                            testTag = "filter_chip_all",
                        )
                        StatusChip(
                            label = stringResource(R.string.stock_filter_expired),
                            selected = activeBucket == ExpiryBucket.EXPIRED,
                            onClick = {
                                activeBucket = if (activeBucket == ExpiryBucket.EXPIRED) null else ExpiryBucket.EXPIRED
                            },
                            testTag = "filter_chip_expired",
                        )
                        StatusChip(
                            label = stringResource(R.string.stock_filter_soon),
                            selected = activeBucket == ExpiryBucket.EXPIRING_7_DAYS,
                            onClick = {
                                activeBucket = if (activeBucket == ExpiryBucket.EXPIRING_7_DAYS) null else ExpiryBucket.EXPIRING_7_DAYS
                            },
                            testTag = "filter_chip_7d",
                        )
                        StatusChip(
                            label = stringResource(R.string.stock_filter_30_days),
                            selected = activeBucket == ExpiryBucket.EXPIRING_30_DAYS,
                            onClick = {
                                activeBucket = if (activeBucket == ExpiryBucket.EXPIRING_30_DAYS) null else ExpiryBucket.EXPIRING_30_DAYS
                            },
                            testTag = "filter_chip_30d",
                        )
                        StatusChip(
                            label = stringResource(R.string.stock_filter_safe),
                            selected = activeBucket == ExpiryBucket.HEALTHY,
                            onClick = {
                                activeBucket = if (activeBucket == ExpiryBucket.HEALTHY) null else ExpiryBucket.HEALTHY
                            },
                            testTag = "filter_chip_safe",
                        )
                    }
                    if (categories.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            categories.forEach { category ->
                                val isSel = activeCategory.equals(category, ignoreCase = true)
                                StatusChip(
                                    label = category,
                                    selected = isSel,
                                    onClick = { activeCategory = if (isSel) null else category },
                                    testTag = "filter_cat_${category.lowercase().replace(" ", "_")}",
                                )
                            }
                        }
                    }
                }
            }

            if (errorMessage != null) {
                item(key = "stock_error") {
                    ErrorStateCard(
                        message = errorMessage,
                        onRetry = onRetryLoad,
                        onDismiss = onDismissError,
                    )
                }
            }

            // Main states: Loading / Empty / Filtered empty / Item cards
            when {
                isLoading -> {
                    item(key = "stock_loading") {
                        LoadingStateCard()
                    }
                }
                products.isEmpty() -> {
                    item(key = "stock_empty_all") {
                        EmptyStateCard(
                            title = stringResource(R.string.products_empty_title),
                            subtitle = stringResource(R.string.products_empty_subtitle),
                            showIllustration = true,
                            actionLabel = stringResource(vocab.addItemRes),
                            onAction = onAddProduct,
                            actionTestTag = "empty_add_product_button",
                        )
                    }
                }
                displayed.isEmpty() -> {
                    item(key = "stock_empty_filtered") {
                        EmptyStateCard(
                            title = stringResource(R.string.stock_search_empty_title),
                            subtitle = stringResource(R.string.stock_search_empty_subtitle),
                            showIllustration = true,
                            actionLabel = if (hasActiveFilters) stringResource(R.string.stock_clear_filters) else null,
                            onAction = if (hasActiveFilters) {
                                {
                                    searchQuery = ""
                                    activeBucket = null
                                    activeCategory = null
                                }
                            } else null,
                            actionTestTag = "stock_clear_filters_button",
                        )
                    }
                }
                else -> {
                    items(
                        items = displayed,
                        key = { it.first.product.id },
                    ) { (item, statusInfo) ->
                        StockItemCard(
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

        FloatingActionButton(
            onClick = onAddProduct,
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 18.dp, bottom = 18.dp)
                .testTag("add_product_fab"),
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = stringResource(vocab.addItemRes),
            )
        }
    }

    if (showSortSheet) {
        ModalBottomSheet(
            onDismissRequest = { showSortSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MaterialTheme.colorScheme.surface,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = stringResource(R.string.stock_sort_title),
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier
                        .padding(bottom = 8.dp)
                        .semantics { heading() },
                )
                StockSortOption.entries.forEach { option ->
                    val isSelected = sortOption == option
                    Surface(
                        onClick = {
                            sortOption = option
                            showSortSheet = false
                        },
                        shape = MaterialTheme.shapes.medium,
                        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("sort_option_${option.name.lowercase()}"),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = stringResource(option.labelRes),
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                ),
                                color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                            )
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                            }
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
private fun StatusChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
            )
        },
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
        ),
        shape = RoundedCornerShape(999.dp),
        modifier = Modifier.testTag(testTag),
    )
}

@Composable
private fun StockItemCard(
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
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large)
            .clickable(onClick = onClick)
            .testTag("product_card_${product.id}"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 4.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            ProductThumbnail(
                photoUri = product.photoUri,
                productName = product.name,
                size = 68.dp,
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Text(
                    text = product.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    ) {
                        Text(
                            text = stringResource(
                                R.string.stock_item_qty_format,
                                StockFormatters.formatQuantity(totalQty),
                            ),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMono,
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                        )
                    }
                    Text(
                        text = if (nearest != null) {
                            stringResource(
                                R.string.stock_item_exp_format,
                                StockFormatters.formatDisplayDate(nearest.expiryDate),
                            )
                        } else {
                            stringResource(R.string.stock_item_no_batch)
                        },
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMono),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                ExpiryStatusBadge(info = statusInfo)
            }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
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
    }
}
