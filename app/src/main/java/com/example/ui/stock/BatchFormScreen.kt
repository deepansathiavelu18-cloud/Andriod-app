package com.example.ui.stock

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Numbers
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Tag
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.auth.InlineErrorCard
import com.example.ui.theme.JetBrainsMono
import com.example.util.StockFormatters

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BatchFormScreen(
    formState: BatchFormState,
    onBatchNumberChanged: (String) -> Unit,
    onExpiryDateSelected: (String) -> Unit,
    onQuantityChanged: (String) -> Unit,
    onLocationChanged: (String) -> Unit,
    onCostChanged: (String) -> Unit,
    onSave: () -> Unit,
    onScanExpiryDate: () -> Unit = {},
    onDelete: (() -> Unit)? = null,
    onBack: () -> Unit,
) {
    BackHandler(enabled = !formState.isSaving) { onBack() }

    val isEditing = formState.existingId != null
    var showDatePicker by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showWarningsConfirm by remember { mutableStateOf(false) }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = stringResource(
                                if (isEditing) R.string.edit_batch_title else R.string.new_batch_title
                            ),
                            style = MaterialTheme.typography.titleLarge,
                        )
                        if (formState.productName.isNotBlank()) {
                            Text(
                                text = formState.productName,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        enabled = !formState.isSaving,
                        modifier = Modifier.testTag("batch_form_back_button"),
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
                    .widthIn(max = 520.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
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
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        OutlinedTextField(
                            value = formState.batchNumber,
                            onValueChange = onBatchNumberChanged,
                            label = { Text(stringResource(R.string.batch_number_label)) },
                            placeholder = {
                                Text(
                                    text = stringResource(R.string.batch_number_placeholder),
                                    fontFamily = JetBrainsMono,
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Outlined.Tag,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp),
                                )
                            },
                            textStyle = MaterialTheme.typography.bodyLarge.copy(
                                fontFamily = JetBrainsMono,
                            ),
                            singleLine = true,
                            enabled = !formState.isSaving,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("batch_number_input"),
                        )

                        // Expiry Date Picker Trigger + Camera Scan Button
                        val formattedExpiry = remember(formState.expiryDateIso) {
                            if (formState.expiryDateIso.isBlank()) {
                                ""
                            } else {
                                StockFormatters.formatDisplayDate(formState.expiryDateIso)
                            }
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
                                    .testTag("batch_expiry_field"),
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
                                        disabledLeadingIconColor = if (formState.expiryError != null) {
                                            MaterialTheme.colorScheme.error
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        disabledLabelColor = if (formState.expiryError != null) {
                                            MaterialTheme.colorScheme.error
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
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
                                    .testTag("scan_expiry_date_button"),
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
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("batch_past_expiry_warning"),
                            ) {
                                Text(
                                    text = stringResource(R.string.warning_past_expiry),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = statusColors.expiredFg,
                                    modifier = Modifier.padding(10.dp),
                                )
                            }
                        }

                        formState.duplicateBatchWarning?.let { dupMsg ->
                            val statusColors = com.example.ui.theme.LocalStatusColors.current
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = statusColors.soonBg,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("batch_duplicate_warning"),
                            ) {
                                Text(
                                    text = dupMsg,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = statusColors.soonFg,
                                    modifier = Modifier.padding(10.dp),
                                )
                            }
                        }

                        OutlinedTextField(
                            value = formState.quantity,
                            onValueChange = onQuantityChanged,
                            label = { Text(stringResource(R.string.batch_quantity_label)) },
                            placeholder = {
                                Text(
                                    text = stringResource(R.string.batch_quantity_placeholder),
                                    fontFamily = JetBrainsMono,
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Outlined.Numbers,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp),
                                )
                            },
                            isError = formState.quantityError != null,
                            supportingText = {
                                Text(
                                    text = formState.quantityError
                                        ?: stringResource(R.string.batch_quantity_helper),
                                )
                            },
                            textStyle = MaterialTheme.typography.bodyLarge.copy(
                                fontFamily = JetBrainsMono,
                            ),
                            singleLine = true,
                            enabled = !formState.isSaving,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Decimal,
                                imeAction = ImeAction.Next,
                            ),
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("batch_quantity_input"),
                        )

                        OutlinedTextField(
                            value = formState.location,
                            onValueChange = onLocationChanged,
                            label = { Text(stringResource(R.string.batch_location_label)) },
                            placeholder = { Text(stringResource(R.string.batch_location_placeholder)) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Outlined.LocationOn,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp),
                                )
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
                                .testTag("batch_location_input"),
                        )

                        OutlinedTextField(
                            value = formState.cost,
                            onValueChange = onCostChanged,
                            label = { Text(stringResource(R.string.batch_cost_label)) },
                            placeholder = {
                                Text(
                                    text = stringResource(R.string.batch_cost_placeholder),
                                    fontFamily = JetBrainsMono,
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Outlined.Payments,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp),
                                )
                            },
                            isError = formState.costError != null,
                            supportingText = formState.costError?.let { { Text(it) } },
                            textStyle = MaterialTheme.typography.bodyLarge.copy(
                                fontFamily = JetBrainsMono,
                            ),
                            singleLine = true,
                            enabled = !formState.isSaving,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Decimal,
                                imeAction = ImeAction.Done,
                            ),
                            keyboardActions = KeyboardActions(onDone = { onSave() }),
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("batch_cost_input"),
                        )
                    }
                }

                AnimatedVisibility(visible = formState.generalError != null) {
                    InlineErrorCard(message = formState.generalError.orEmpty())
                }

                Button(
                    onClick = {
                        if (formState.pastExpiryWarning || formState.duplicateBatchWarning != null) {
                            showWarningsConfirm = true
                        } else {
                            onSave()
                        }
                    },
                    enabled = !formState.isSaving,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("save_batch_button"),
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
                            text = stringResource(R.string.save_batch_button),
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }

                if (isEditing && onDelete != null) {
                    OutlinedButton(
                        onClick = { showDeleteDialog = true },
                        enabled = !formState.isSaving,
                        shape = MaterialTheme.shapes.medium,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("delete_batch_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Delete,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.delete_batch_button),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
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
                    modifier = Modifier.testTag("date_picker_confirm_button"),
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

    if (showDeleteDialog && onDelete != null) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text(stringResource(R.string.delete_batch_dialog_title)) },
            text = {
                Text(
                    stringResource(
                        R.string.delete_batch_dialog_message_format,
                        formState.batchNumber.ifBlank { stringResource(R.string.batch_no_number) },
                        if (formState.expiryDateIso.isNotBlank()) {
                            StockFormatters.formatDisplayDate(formState.expiryDateIso)
                        } else {
                            "—"
                        },
                    )
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteDialog = false
                        onDelete()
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
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text(stringResource(R.string.cancel_button))
                }
            },
        )
    }

    if (showWarningsConfirm) {
        AlertDialog(
            onDismissRequest = { showWarningsConfirm = false },
            title = { Text(stringResource(R.string.warning_save_anyway_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (formState.pastExpiryWarning) {
                        Text(stringResource(R.string.warning_past_expiry))
                    }
                    formState.duplicateBatchWarning?.let { dup ->
                        Text(dup)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showWarningsConfirm = false
                        onSave()
                    },
                    modifier = Modifier.testTag("confirm_save_with_warning_button"),
                ) {
                    Text(stringResource(R.string.warning_save_anyway_button))
                }
            },
            dismissButton = {
                TextButton(onClick = { showWarningsConfirm = false }) {
                    Text(stringResource(R.string.warning_go_back_button))
                }
            },
        )
    }
}
