package com.example.ui.stock

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.auth.InlineErrorCard
import com.example.ui.components.ProductPhotoPickerRow
import com.example.ui.theme.JetBrainsMono

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductFormScreen(
    formState: ProductFormState,
    batchCountForDelete: Int = 0,
    onNameChanged: (String) -> Unit,
    onBarcodeChanged: (String) -> Unit,
    onCategoryChanged: (String) -> Unit,
    onSupplierChanged: (String) -> Unit,
    onMinQtyChanged: (String) -> Unit = {},
    onPhotoChanged: (String?) -> Unit = {},
    onSave: () -> Unit,
    onDelete: (() -> Unit)? = null,
    onBack: () -> Unit,
) {
    BackHandler(enabled = !formState.isSaving) { onBack() }

    val isEditing = formState.existingId != null
    var showDeleteDialog by remember { mutableStateOf(false) }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(
                            if (isEditing) R.string.edit_product_title else R.string.new_product_title
                        ),
                        style = MaterialTheme.typography.titleLarge,
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        enabled = !formState.isSaving,
                        modifier = Modifier.testTag("product_form_back_button"),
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
                        ProductPhotoPickerRow(
                            photoUri = formState.photoUri,
                            productName = formState.name,
                            onPhotoChanged = onPhotoChanged,
                        )

                        OutlinedTextField(
                            value = formState.name,
                            onValueChange = onNameChanged,
                            label = { Text(stringResource(R.string.product_name_label)) },
                            placeholder = { Text(stringResource(R.string.product_name_placeholder)) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Outlined.Inventory2,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp),
                                )
                            },
                            isError = formState.nameError != null,
                            supportingText = formState.nameError?.let { { Text(it) } },
                            singleLine = true,
                            enabled = !formState.isSaving,
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Words,
                                imeAction = ImeAction.Next,
                            ),
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("product_name_input"),
                        )

                        OutlinedTextField(
                            value = formState.barcode,
                            onValueChange = onBarcodeChanged,
                            label = { Text(stringResource(R.string.product_barcode_label)) },
                            placeholder = {
                                Text(
                                    text = stringResource(R.string.product_barcode_placeholder),
                                    fontFamily = JetBrainsMono,
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Outlined.QrCode2,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp),
                                )
                            },
                            isError = formState.barcodeError != null,
                            supportingText = {
                                Text(
                                    text = formState.barcodeError
                                        ?: formState.barcodeWarning
                                        ?: stringResource(R.string.product_barcode_helper),
                                    color = if (formState.barcodeError != null) {
                                        MaterialTheme.colorScheme.error
                                    } else if (formState.barcodeWarning != null) {
                                        com.example.ui.theme.LocalStatusColors.current.soonFg
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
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
                                .testTag("product_barcode_input"),
                        )

                        OutlinedTextField(
                            value = formState.category,
                            onValueChange = onCategoryChanged,
                            label = { Text(stringResource(R.string.product_category_label)) },
                            placeholder = { Text(stringResource(R.string.product_category_placeholder)) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Outlined.Category,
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
                                .testTag("product_category_input"),
                        )

                        OutlinedTextField(
                            value = formState.supplier,
                            onValueChange = onSupplierChanged,
                            label = { Text(stringResource(R.string.product_supplier_label)) },
                            placeholder = { Text(stringResource(R.string.product_supplier_placeholder)) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Outlined.LocalShipping,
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
                                .testTag("product_supplier_input"),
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
                                .testTag("product_min_qty_input"),
                        )
                    }
                }

                AnimatedVisibility(visible = formState.generalError != null) {
                    InlineErrorCard(message = formState.generalError.orEmpty())
                }

                Button(
                    onClick = onSave,
                    enabled = !formState.isSaving,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("save_product_button"),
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
                            text = stringResource(R.string.save_product_button),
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
                            .testTag("delete_product_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Delete,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.delete_product_button),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }
        }
    }

    if (showDeleteDialog && onDelete != null) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text(stringResource(R.string.delete_product_dialog_title)) },
            text = {
                Text(
                    stringResource(
                        R.string.delete_product_dialog_message_format,
                        formState.name,
                        batchCountForDelete,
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
                    modifier = Modifier.testTag("confirm_delete_product_button"),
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
}
