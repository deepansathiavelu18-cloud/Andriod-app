package com.example.ui.stock

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.Tag
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.UseType
import com.example.data.model.UseTypeVocabularies
import com.example.ui.auth.InlineErrorCard
import com.example.ui.components.ProductPhotoPickerRow
import com.example.ui.theme.JetBrainsMono
import com.example.util.StockFormatters

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun QuickAddItemScreen(
    useType: UseType,
    formState: QuickAddFormState,
    onNameChanged: (String) -> Unit,
    onExpiryDateSelected: (String) -> Unit,
    onScanExpiryDate: () -> Unit,
    onQuantityChanged: (String) -> Unit,
    onStepQuantity: (Int) -> Unit,
    onCategoryChanged: (String) -> Unit,
    onBarcodeChanged: (String) -> Unit,
    onSupplierChanged: (String) -> Unit,
    onBatchNumberChanged: (String) -> Unit,
    onLocationChanged: (String) -> Unit,
    onCostChanged: (String) -> Unit,
    onMinQtyChanged: (String) -> Unit = {},
    onPhotoChanged: (String?) -> Unit = {},
    onToggleMoreDetails: () -> Unit,
    onSave: () -> Unit,
    onBack: () -> Unit,
) {
    BackHandler(enabled = !formState.isSaving) { onBack() }

    val vocab = remember(useType) { UseTypeVocabularies.forType(useType) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showPastExpiryConfirm by remember { mutableStateOf(false) }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(vocab.addItemRes),
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.semantics { heading() },
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        enabled = !formState.isSaving,
                        modifier = Modifier.testTag("quick_add_back_button"),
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
                .padding(innerPadding)
                .imePadding(),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 540.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Text(
                    text = stringResource(R.string.quick_add_subtitle),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                ProductPhotoPickerRow(
                    photoUri = formState.photoUri,
                    productName = formState.name,
                    onPhotoChanged = onPhotoChanged,
                )

                // Essential 3 Fields Card
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.large),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        // 1. Name (Required)
                        OutlinedTextField(
                            value = formState.name,
                            onValueChange = onNameChanged,
                            label = { Text(stringResource(R.string.product_name_label)) },
                            placeholder = { Text(stringResource(R.string.product_name_placeholder)) },
                            isError = formState.nameError != null,
                            supportingText = formState.nameError?.let { msg ->
                                {
                                    Text(
                                        text = msg,
                                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                                    )
                                }
                            },
                            singleLine = true,
                            enabled = !formState.isSaving,
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Words,
                                imeAction = ImeAction.Next,
                            ),
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("quick_add_name_input"),
                        )

                        // 2. Expiry Date (Default = +7 days, calendar picker + Scan date)
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            val formattedExpiry = remember(formState.expiryDateIso) {
                                if (formState.expiryDateIso.isBlank()) ""
                                else StockFormatters.formatDisplayDate(formState.expiryDateIso)
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.Top,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable(enabled = !formState.isSaving) { showDatePicker = true }
                                        .testTag("quick_add_expiry_field"),
                                ) {
                                    OutlinedTextField(
                                        value = formattedExpiry,
                                        onValueChange = {},
                                        readOnly = true,
                                        enabled = false,
                                        label = { Text(stringResource(R.string.batch_expiry_label)) },
                                        placeholder = { Text(stringResource(R.string.batch_expiry_placeholder)) },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Outlined.CalendarToday,
                                                contentDescription = stringResource(R.string.cd_calendar),
                                                modifier = Modifier.size(20.dp),
                                            )
                                        },
                                        isError = formState.expiryError != null,
                                        supportingText = formState.expiryError?.let { { Text(it) } },
                                        colors = OutlinedTextFieldDefaults.colors(
                                            disabledTextColor = MaterialTheme.colorScheme.onSurface,
                                            disabledBorderColor = if (formState.expiryError != null) {
                                                MaterialTheme.colorScheme.error
                                            } else {
                                                MaterialTheme.colorScheme.outline
                                            },
                                            disabledLeadingIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                            disabledLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                            disabledPlaceholderColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                            disabledSupportingTextColor = MaterialTheme.colorScheme.error,
                                        ),
                                        shape = MaterialTheme.shapes.medium,
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }

                                OutlinedButton(
                                    onClick = onScanExpiryDate,
                                    enabled = !formState.isSaving,
                                    shape = MaterialTheme.shapes.medium,
                                    modifier = Modifier
                                        .padding(top = 8.dp)
                                        .height(56.dp)
                                        .testTag("quick_add_scan_date_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DocumentScanner,
                                        contentDescription = stringResource(R.string.cd_scan_expiry_date),
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = stringResource(R.string.scan_expiry_date_button),
                                        style = MaterialTheme.typography.labelLarge,
                                        maxLines = 1,
                                    )
                                }
                            }
                            Text(
                                text = stringResource(R.string.quick_add_expiry_default_hint),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            if (formState.isMonthEndAssumed) {
                                val statusColors = com.example.ui.theme.LocalStatusColors.current
                                Surface(
                                    shape = MaterialTheme.shapes.small,
                                    color = statusColors.soonBg,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(
                                        text = "${stringResource(R.string.expiry_assumed_month_end_badge)}: ${stringResource(R.string.expiry_assumed_month_end_note)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = statusColors.soonFg,
                                        modifier = Modifier.padding(10.dp),
                                    )
                                }
                            }
                            if (formState.pastExpiryWarning) {
                                val statusColors = com.example.ui.theme.LocalStatusColors.current
                                Surface(
                                    shape = MaterialTheme.shapes.small,
                                    color = statusColors.expiredBg,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(
                                        text = stringResource(R.string.warning_past_expiry),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = statusColors.expiredFg,
                                        modifier = Modifier.padding(10.dp),
                                    )
                                }
                            }
                        }

                        // 3. Quantity with big - / + stepper buttons (Default = 1)
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = stringResource(R.string.batch_quantity_label),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                FilledTonalIconButton(
                                    onClick = { onStepQuantity(-1) },
                                    enabled = !formState.isSaving,
                                    modifier = Modifier
                                        .size(52.dp)
                                        .testTag("quick_add_qty_minus"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Remove,
                                        contentDescription = stringResource(R.string.cd_decrease_qty),
                                    )
                                }
                                OutlinedTextField(
                                    value = formState.quantity,
                                    onValueChange = onQuantityChanged,
                                    isError = formState.quantityError != null,
                                    singleLine = true,
                                    enabled = !formState.isSaving,
                                    textStyle = MaterialTheme.typography.titleMedium.copy(
                                        fontFamily = JetBrainsMono,
                                    ),
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Decimal,
                                        imeAction = ImeAction.Done,
                                    ),
                                    keyboardActions = KeyboardActions(onDone = { onSave() }),
                                    shape = MaterialTheme.shapes.medium,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("quick_add_qty_input"),
                                )
                                FilledTonalIconButton(
                                    onClick = { onStepQuantity(1) },
                                    enabled = !formState.isSaving,
                                    modifier = Modifier
                                        .size(52.dp)
                                        .testTag("quick_add_qty_plus"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Add,
                                        contentDescription = stringResource(R.string.cd_increase_qty),
                                    )
                                }
                            }
                            formState.quantityError?.let { msg ->
                                Text(
                                    text = msg,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                                )
                            }
                        }

                        // Tailored Quick Category Chips (1 tap optional)
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = stringResource(R.string.quick_add_category_hint),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                vocab.categoryChipsRes.forEach { resId ->
                                    val label = stringResource(resId)
                                    FilterChip(
                                        selected = formState.category.equals(label, ignoreCase = true),
                                        onClick = {
                                            onCategoryChanged(
                                                if (formState.category.equals(label, ignoreCase = true)) "" else label
                                            )
                                        },
                                        label = { Text(label) },
                                    )
                                }
                            }
                        }
                    }
                }

                // Expandable Optional Details Section
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.large),
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = !formState.isSaving) { onToggleMoreDetails() }
                                .padding(horizontal = 16.dp, vertical = 14.dp)
                                .testTag("quick_add_more_details_toggle"),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = stringResource(
                                    if (formState.showMoreDetails) R.string.quick_add_hide_details
                                    else R.string.quick_add_more_details
                                ),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Icon(
                                imageVector = if (formState.showMoreDetails) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }

                        AnimatedVisibility(visible = formState.showMoreDetails) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                // Quick location chips
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    vocab.locationChipsRes.forEach { resId ->
                                        val loc = stringResource(resId)
                                        FilterChip(
                                            selected = formState.location.equals(loc, ignoreCase = true),
                                            onClick = { onLocationChanged(loc) },
                                            label = { Text(loc) },
                                        )
                                    }
                                }

                                OutlinedTextField(
                                    value = formState.location,
                                    onValueChange = onLocationChanged,
                                    label = { Text(stringResource(vocab.locationLabelRes)) },
                                    leadingIcon = {
                                        Icon(Icons.Outlined.LocationOn, contentDescription = null, modifier = Modifier.size(20.dp))
                                    },
                                    singleLine = true,
                                    shape = MaterialTheme.shapes.medium,
                                    modifier = Modifier.fillMaxWidth(),
                                )

                                OutlinedTextField(
                                    value = formState.barcode,
                                    onValueChange = onBarcodeChanged,
                                    label = { Text(stringResource(R.string.product_barcode_label)) },
                                    leadingIcon = {
                                        Icon(Icons.Outlined.QrCode2, contentDescription = null, modifier = Modifier.size(20.dp))
                                    },
                                    isError = formState.barcodeError != null,
                                    supportingText = (formState.barcodeError ?: formState.barcodeWarning)?.let { msg ->
                                        {
                                            Text(
                                                text = msg,
                                                color = if (formState.barcodeError != null) {
                                                    MaterialTheme.colorScheme.error
                                                } else {
                                                    com.example.ui.theme.LocalStatusColors.current.soonFg
                                                },
                                            )
                                        }
                                    },
                                    textStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = JetBrainsMono),
                                    singleLine = true,
                                    shape = MaterialTheme.shapes.medium,
                                    modifier = Modifier.fillMaxWidth(),
                                )

                                OutlinedTextField(
                                    value = formState.supplier,
                                    onValueChange = onSupplierChanged,
                                    label = { Text(stringResource(vocab.supplierLabelRes)) },
                                    leadingIcon = {
                                        Icon(Icons.Outlined.LocalShipping, contentDescription = null, modifier = Modifier.size(20.dp))
                                    },
                                    singleLine = true,
                                    shape = MaterialTheme.shapes.medium,
                                    modifier = Modifier.fillMaxWidth(),
                                )

                                OutlinedTextField(
                                    value = formState.batchNumber,
                                    onValueChange = onBatchNumberChanged,
                                    label = { Text(stringResource(R.string.batch_number_label)) },
                                    leadingIcon = {
                                        Icon(Icons.Outlined.Tag, contentDescription = null, modifier = Modifier.size(20.dp))
                                    },
                                    textStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = JetBrainsMono),
                                    singleLine = true,
                                    shape = MaterialTheme.shapes.medium,
                                    modifier = Modifier.fillMaxWidth(),
                                )

                                OutlinedTextField(
                                    value = formState.cost,
                                    onValueChange = onCostChanged,
                                    label = { Text(stringResource(R.string.batch_cost_label)) },
                                    leadingIcon = {
                                        Icon(Icons.Outlined.Payments, contentDescription = null, modifier = Modifier.size(20.dp))
                                    },
                                    isError = formState.costError != null,
                                    supportingText = formState.costError?.let { { Text(it) } },
                                    textStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = JetBrainsMono),
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Decimal,
                                        imeAction = ImeAction.Next,
                                    ),
                                    shape = MaterialTheme.shapes.medium,
                                    modifier = Modifier.fillMaxWidth(),
                                )

                                OutlinedTextField(
                                    value = formState.minQuantity,
                                    onValueChange = onMinQtyChanged,
                                    label = { Text(stringResource(R.string.product_min_qty_label)) },
                                    placeholder = { Text(stringResource(R.string.product_min_qty_placeholder)) },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Outlined.NotificationsActive,
                                            contentDescription = null,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    },
                                    isError = formState.minQuantityError != null,
                                    supportingText = {
                                        Text(
                                            text = formState.minQuantityError
                                                ?: stringResource(R.string.product_min_qty_helper),
                                        )
                                    },
                                    textStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = JetBrainsMono),
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Decimal,
                                        imeAction = ImeAction.Done,
                                    ),
                                    shape = MaterialTheme.shapes.medium,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("quick_add_min_qty_input"),
                                )
                            }
                        }
                    }
                }

                AnimatedVisibility(visible = formState.generalError != null) {
                    InlineErrorCard(message = formState.generalError.orEmpty())
                }

                Button(
                    onClick = {
                        if (formState.pastExpiryWarning) showPastExpiryConfirm = true
                        else onSave()
                    },
                    enabled = !formState.isSaving,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(58.dp)
                        .testTag("quick_add_save_button"),
                ) {
                    if (formState.isSaving) {
                        CircularProgressIndicator(
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(stringResource(R.string.saving_label))
                    } else {
                        Text(
                            text = stringResource(R.string.quick_add_save_button),
                            style = MaterialTheme.typography.titleMedium,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }

    if (showDatePicker) {
        val initialMillis = remember(formState.expiryDateIso) {
            StockFormatters.utcMillisFromIsoDate(formState.expiryDateIso)
        }
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            onExpiryDateSelected(StockFormatters.isoDateFromUtcMillis(millis))
                        }
                        showDatePicker = false
                    },
                    modifier = Modifier.testTag("quick_add_date_confirm_button"),
                ) {
                    Text(stringResource(R.string.ok_button))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(stringResource(R.string.cancel_button))
                }
            },
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showPastExpiryConfirm) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showPastExpiryConfirm = false },
            title = { Text(stringResource(R.string.warning_save_anyway_title)) },
            text = { Text(stringResource(R.string.warning_past_expiry)) },
            confirmButton = {
                Button(
                    onClick = {
                        showPastExpiryConfirm = false
                        onSave()
                    },
                ) {
                    Text(stringResource(R.string.warning_save_anyway_button))
                }
            },
            dismissButton = {
                TextButton(onClick = { showPastExpiryConfirm = false }) {
                    Text(stringResource(R.string.warning_go_back_button))
                }
            },
        )
    }
}
