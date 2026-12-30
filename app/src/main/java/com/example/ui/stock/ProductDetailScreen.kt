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
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Inventory
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.db.BatchEntity
import com.example.data.local.db.MovementEntity
import com.example.data.local.db.ProductWithBatches
import com.example.data.model.MovementType
import com.example.ui.components.ExpiryStatusBadge
import com.example.ui.components.ProductThumbnail
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LocalStatusColors
import com.example.util.ExpiryStatusClassifier
import com.example.util.StockFormatters
import com.example.util.WasteRiskPrediction
import com.example.util.WasteRiskPredictor

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductDetailScreen(
    productWithBatches: ProductWithBatches?,
    onBack: () -> Unit,
    onEditProduct: () -> Unit,
    onDeleteProduct: () -> Unit,
    onAddBatch: () -> Unit,
    onEditBatch: (BatchEntity) -> Unit,
    onDeleteBatch: (String) -> Unit,
    movements: List<MovementEntity> = emptyList(),
    onRecordMovement: (batchId: String, type: MovementType, qtyInput: String, onSuccess: () -> Unit, onError: (String) -> Unit) -> Unit = { _, _, _, ok, _ -> ok() },
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
) {
    BackHandler { onBack() }

    var showDeleteProductDialog by remember { mutableStateOf(false) }
    var pendingDeleteBatch by remember { mutableStateOf<BatchEntity?>(null) }
    var movementTargetBatch by remember { mutableStateOf<BatchEntity?>(null) }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = productWithBatches?.product?.name
                            ?: stringResource(R.string.products_title),
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("product_detail_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                        )
                    }
                },
                actions = {
                    if (productWithBatches != null) {
                        IconButton(
                            onClick = onEditProduct,
                            modifier = Modifier.testTag("detail_edit_product_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Edit,
                                contentDescription = stringResource(R.string.cd_edit_product),
                            )
                        }
                        IconButton(
                            onClick = { showDeleteProductDialog = true },
                            modifier = Modifier.testTag("detail_delete_product_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Delete,
                                contentDescription = stringResource(R.string.cd_delete_product),
                                tint = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
            )
        },
        floatingActionButton = {
            if (productWithBatches != null) {
                ExtendedFloatingActionButton(
                    onClick = onAddBatch,
                    icon = {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = stringResource(R.string.cd_add_batch),
                        )
                    },
                    text = {
                        Text(
                            text = stringResource(R.string.add_batch_button),
                            style = MaterialTheme.typography.labelLarge,
                        )
                    },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.testTag("add_batch_fab"),
                )
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            if (productWithBatches == null) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.product_not_found),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                val product = productWithBatches.product
                val batches = productWithBatches.batches
                val totalQty = remember(batches) { batches.sumOf { it.quantity } }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 600.dp),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 8.dp,
                        bottom = 96.dp,
                    ),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    item(key = "product_summary") {
                        Surface(
                            shape = MaterialTheme.shapes.large,
                            color = MaterialTheme.colorScheme.surface,
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(
                                    width = 1.dp,
                                    color = MaterialTheme.colorScheme.outline,
                                    shape = MaterialTheme.shapes.large,
                                ),
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                val productStatus = remember(batches) {
                                    ExpiryStatusClassifier.classifyProduct(batches)
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    ProductThumbnail(
                                        photoUri = product.photoUri,
                                        productName = product.name,
                                        size = 72.dp,
                                        cornerRadius = 16.dp,
                                    )
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        ExpiryStatusBadge(info = productStatus)
                                        Text(
                                            text = product.name,
                                            style = MaterialTheme.typography.headlineSmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                    }
                                }

                                MetadataRow(
                                    icon = Icons.Outlined.QrCode2,
                                    text = product.barcode?.takeIf { it.isNotBlank() }
                                        ?: stringResource(R.string.product_no_barcode),
                                    monospace = true,
                                )

                                if (product.category.isNotBlank()) {
                                    MetadataRow(
                                        icon = Icons.Outlined.Category,
                                        text = product.category,
                                    )
                                }

                                if (product.supplier.isNotBlank()) {
                                    MetadataRow(
                                        icon = Icons.Outlined.LocalShipping,
                                        text = product.supplier,
                                    )
                                }

                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.padding(top = 4.dp),
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                    ) {
                                        Text(
                                            text = stringResource(R.string.product_batch_count_format, batches.size),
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

                    item(key = "prediction_card") {
                        val nearest = remember(batches) { ExpiryStatusClassifier.nearestBatch(batches) }
                        if (nearest != null) {
                            val prediction = remember(batches, movements) {
                                WasteRiskPredictor.predict(
                                    quantity = totalQty,
                                    expiryIso = nearest.expiryDate,
                                    movements = movements,
                                )
                            }
                            WasteRiskCard(prediction = prediction)
                        }
                    }

                    item(key = "batches_header") {
                        Text(
                            text = stringResource(R.string.batches_section_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.padding(top = 8.dp),
                        )
                    }

                    if (batches.isEmpty()) {
                        item(key = "batches_empty") {
                            Surface(
                                shape = MaterialTheme.shapes.large,
                                color = MaterialTheme.colorScheme.surface,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(
                                        width = 1.dp,
                                        color = MaterialTheme.colorScheme.outline,
                                        shape = MaterialTheme.shapes.large,
                                    ),
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 24.dp, vertical = 32.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Inventory,
                                        contentDescription = stringResource(R.string.cd_empty_batches),
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(32.dp),
                                    )
                                    Text(
                                        text = stringResource(R.string.batches_empty_title),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = stringResource(R.string.batches_empty_subtitle),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center,
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Button(
                                        onClick = onAddBatch,
                                        shape = MaterialTheme.shapes.medium,
                                        modifier = Modifier.testTag("empty_add_batch_button"),
                                    ) {
                                        Text(stringResource(R.string.add_batch_button))
                                    }
                                }
                            }
                        }
                    } else {
                        items(
                            items = batches,
                            key = { it.id },
                        ) { batch ->
                            BatchCard(
                                batch = batch,
                                onEdit = { onEditBatch(batch) },
                                onDelete = { pendingDeleteBatch = batch },
                                onRecordMovement = { movementTargetBatch = batch },
                            )
                        }
                    }
                }
            }
        }
    }

    if (showDeleteProductDialog && productWithBatches != null) {
        AlertDialog(
            onDismissRequest = { showDeleteProductDialog = false },
            title = { Text(stringResource(R.string.delete_product_dialog_title)) },
            text = {
                Text(
                    stringResource(
                        R.string.delete_product_dialog_message_format,
                        productWithBatches.product.name,
                        productWithBatches.batches.size,
                    )
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteProductDialog = false
                        onDeleteProduct()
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
                TextButton(onClick = { showDeleteProductDialog = false }) {
                    Text(stringResource(R.string.cancel_button))
                }
            },
        )
    }

    pendingDeleteBatch?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDeleteBatch = null },
            title = { Text(stringResource(R.string.delete_batch_dialog_title)) },
            text = {
                Text(
                    stringResource(
                        R.string.delete_batch_dialog_message_format,
                        target.batchNumber?.takeIf { it.isNotBlank() }
                            ?: stringResource(R.string.batch_no_number),
                        StockFormatters.formatDisplayDate(target.expiryDate),
                    )
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        pendingDeleteBatch = null
                        onDeleteBatch(target.id)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError,
                    ),
                    modifier = Modifier.testTag("confirm_delete_batch_button"),
                ) {
                    Text(stringResource(R.string.delete_button))
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteBatch = null }) {
                    Text(stringResource(R.string.cancel_button))
                }
            },
        )
    }

    movementTargetBatch?.let { target ->
        RecordMovementDialog(
            batch = target,
            onDismiss = { movementTargetBatch = null },
            onConfirm = { type, qtyInput, onErr ->
                onRecordMovement(
                    target.id,
                    type,
                    qtyInput,
                    { movementTargetBatch = null },
                    onErr,
                )
            },
        )
    }
}

@Composable
private fun WasteRiskCard(prediction: WasteRiskPrediction) {
    val statusColors = LocalStatusColors.current
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.large)
            .testTag("waste_risk_card"),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.prediction_title),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (prediction is WasteRiskPrediction.Estimate) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                    ) {
                        Text(
                            text = stringResource(R.string.prediction_estimate_badge),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                        )
                    }
                }
            }

            when (prediction) {
                is WasteRiskPrediction.NotEnoughData -> {
                    Text(
                        text = stringResource(R.string.prediction_not_enough_data),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = stringResource(
                            R.string.prediction_not_enough_data_detail_format,
                            prediction.observedDays,
                            prediction.requiredDays,
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                is WasteRiskPrediction.Estimate -> {
                    val (bg, fg, labelRes) = when {
                        prediction.riskScore >= 0.5 -> Triple(statusColors.expiredBg, statusColors.expiredFg, R.string.prediction_risk_high)
                        prediction.riskScore >= 0.2 -> Triple(statusColors.soonBg, statusColors.soonFg, R.string.prediction_risk_medium)
                        else -> Triple(statusColors.safeBg, statusColors.safeFg, R.string.prediction_risk_low)
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = bg,
                    ) {
                        Text(
                            text = stringResource(labelRes),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = fg,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                    Text(
                        text = stringResource(
                            R.string.prediction_estimate_detail_format,
                            StockFormatters.formatQuantity(prediction.estimatedLeftover),
                            StockFormatters.formatQuantity(prediction.averageDailySales),
                            prediction.observedDays,
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun RecordMovementDialog(
    batch: BatchEntity,
    onDismiss: () -> Unit,
    onConfirm: (type: MovementType, qtyInput: String, onError: (String) -> Unit) -> Unit,
) {
    val options = remember {
        listOf(
            MovementType.SOLD to R.string.movement_type_sold,
            MovementType.USED to R.string.movement_type_used,
            MovementType.RETURNED to R.string.movement_type_returned,
            MovementType.WASTED to R.string.movement_type_wasted,
            MovementType.STOCK_IN to R.string.movement_type_stock_in,
        )
    }
    var selectedType by remember { mutableStateOf(MovementType.SOLD) }
    var qtyText by remember { mutableStateOf("1") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.movement_dialog_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "${batch.batchNumber ?: stringResource(R.string.batch_no_number)} · Qty ${StockFormatters.formatQuantity(batch.quantity)}",
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMono),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                androidx.compose.foundation.layout.FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    options.forEach { (type, labelRes) ->
                        androidx.compose.material3.FilterChip(
                            selected = selectedType == type,
                            onClick = {
                                selectedType = type
                                errorMsg = null
                            },
                            label = { Text(stringResource(labelRes)) },
                        )
                    }
                }
                androidx.compose.material3.OutlinedTextField(
                    value = qtyText,
                    onValueChange = { raw ->
                        qtyText = raw.filter { it.isDigit() || it == '.' }.take(10)
                        errorMsg = null
                    },
                    label = { Text(stringResource(R.string.movement_quantity_label)) },
                    isError = errorMsg != null,
                    supportingText = errorMsg?.let { { Text(it) } },
                    singleLine = true,
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                        keyboardType = androidx.compose.ui.text.input.KeyboardType.Decimal,
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("movement_qty_input"),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirm(selectedType, qtyText) { msg -> errorMsg = msg }
                },
                modifier = Modifier.testTag("movement_confirm_button"),
            ) {
                Text(stringResource(R.string.ok_button))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel_button))
            }
        },
    )
}

@Composable
private fun BatchCard(
    batch: BatchEntity,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onRecordMovement: () -> Unit = {},
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outline,
                shape = MaterialTheme.shapes.large,
            )
            .clickable(onClick = onEdit)
            .testTag("batch_card_${batch.id}"),
    ) {
        Column(
            modifier = Modifier.padding(start = 16.dp, end = 6.dp, top = 12.dp, bottom = 14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    val batchStatus = remember(batch.expiryDate) {
                        ExpiryStatusClassifier.classifyDate(batch.expiryDate)
                    }
                    ExpiryStatusBadge(info = batchStatus)
                    Text(
                        text = batch.batchNumber?.takeIf { it.isNotBlank() }
                            ?: stringResource(R.string.batch_no_number),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = if (!batch.batchNumber.isNullOrBlank()) JetBrainsMono else MaterialTheme.typography.titleMedium.fontFamily,
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    MetadataRow(
                        icon = Icons.Outlined.CalendarToday,
                        text = stringResource(
                            R.string.batch_expiry_prefix_format,
                            StockFormatters.formatDisplayDate(batch.expiryDate),
                        ),
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                    ) {
                        Text(
                            text = stringResource(
                                R.string.product_total_qty_format,
                                StockFormatters.formatQuantity(batch.quantity),
                            ),
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = JetBrainsMono,
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        )
                    }
                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier.testTag("edit_batch_icon_${batch.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Edit,
                            contentDescription = stringResource(R.string.cd_edit_batch),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.testTag("delete_batch_icon_${batch.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Delete,
                            contentDescription = stringResource(R.string.cd_delete_batch),
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }

            if (batch.location.isNotBlank() || batch.cost != null) {
                Row(
                    modifier = Modifier.padding(end = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    if (batch.location.isNotBlank()) {
                        MetadataRow(
                            icon = Icons.Outlined.LocationOn,
                            text = stringResource(R.string.batch_location_prefix_format, batch.location),
                        )
                    }
                    batch.cost?.let { cost ->
                        MetadataRow(
                            icon = Icons.Outlined.Payments,
                            text = stringResource(
                                R.string.batch_cost_prefix_format,
                                StockFormatters.formatCost(cost),
                            ),
                            monospace = true,
                        )
                    }
                }
            }

            androidx.compose.material3.TextButton(
                onClick = onRecordMovement,
                modifier = Modifier.testTag("record_movement_button_${batch.id}"),
            ) {
                Text(stringResource(R.string.movement_record_button))
            }
        }
    }
}

@Composable
private fun MetadataRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String,
    monospace: Boolean = false,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(15.dp),
        )
        Text(
            text = text,
            style = if (monospace) {
                MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMono)
            } else {
                MaterialTheme.typography.bodySmall
            },
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
