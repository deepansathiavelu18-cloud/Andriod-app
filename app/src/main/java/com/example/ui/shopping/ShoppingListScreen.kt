package com.example.ui.shopping

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Error
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.db.ShoppingListItemEntity
import com.example.ui.auth.InlineErrorCard
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LocalStatusColors
import com.example.util.ReorderEvaluator
import com.example.util.StockFormatters

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ShoppingListScreen(
    items: List<ShoppingListItemEntity>,
    dialogState: ShoppingItemDialogState,
    onStartAddItem: () -> Unit,
    onStartEditItem: (ShoppingListItemEntity) -> Unit,
    onDialogNameChanged: (String) -> Unit,
    onDialogQuantityChanged: (String) -> Unit,
    onStepDialogQuantity: (Int) -> Unit,
    onDialogNoteChanged: (String) -> Unit,
    onSaveDialogItem: (onSaved: () -> Unit) -> Unit,
    onToggleChecked: (ShoppingListItemEntity) -> Unit,
    onDeleteItem: (String) -> Unit,
    onClearChecked: () -> Unit,
    onBack: () -> Unit,
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    var showItemDialog by remember { mutableStateOf(false) }

    val toBuyItems = remember(items) { items.filter { !it.isChecked } }
    val doneItems = remember(items) { items.filter { it.isChecked } }

    val shareTitle = stringResource(R.string.shopping_list_title)
    val shareEmptyHint = stringResource(R.string.shopping_list_share_empty)
    val shareChooserTitle = stringResource(R.string.shopping_list_share_chooser)

    fun shareList() {
        val shareText = ReorderEvaluator.formatShareText(
            title = shareTitle,
            items = items,
            emptyHint = shareEmptyHint,
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, shareTitle)
            putExtra(Intent.EXTRA_TEXT, shareText)
        }
        context.startActivity(Intent.createChooser(intent, shareChooserTitle))
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.shopping_list_title),
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.semantics { heading() },
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("shopping_list_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = { shareList() },
                        modifier = Modifier.testTag("share_shopping_list_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Share,
                            contentDescription = stringResource(R.string.cd_share_shopping_list),
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = {
                    onStartAddItem()
                    showItemDialog = true
                },
                icon = {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                    )
                },
                text = { Text(stringResource(R.string.shopping_list_add_button)) },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("shopping_list_add_fab"),
            )
        },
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
                    top = 8.dp,
                    bottom = 96.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Summary bar + Clear done button
                item(key = "summary_bar") {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                        ) {
                            Text(
                                text = stringResource(
                                    R.string.shopping_list_summary_format,
                                    toBuyItems.size,
                                    doneItems.size,
                                ),
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontFamily = JetBrainsMono,
                                    fontWeight = FontWeight.SemiBold,
                                ),
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            )
                        }

                        if (doneItems.isNotEmpty()) {
                            TextButton(
                                onClick = onClearChecked,
                                modifier = Modifier.testTag("clear_done_shopping_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.DeleteSweep,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(R.string.shopping_list_clear_done))
                            }
                        }
                    }
                }

                if (items.isEmpty()) {
                    item(key = "empty_state") {
                        EmptyShoppingListCard(
                            onAddClick = {
                                onStartAddItem()
                                showItemDialog = true
                            },
                        )
                    }
                } else {
                    if (toBuyItems.isNotEmpty()) {
                        item(key = "to_buy_header") {
                            Text(
                                text = stringResource(R.string.shopping_list_to_buy),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier
                                    .padding(top = 4.dp)
                                    .semantics { heading() },
                            )
                        }
                        items(
                            items = toBuyItems,
                            key = { it.id },
                        ) { item ->
                            ShoppingItemCard(
                                item = item,
                                onToggleChecked = { onToggleChecked(item) },
                                onEdit = {
                                    onStartEditItem(item)
                                    showItemDialog = true
                                },
                                onDelete = { onDeleteItem(item.id) },
                            )
                        }
                    }

                    if (doneItems.isNotEmpty()) {
                        item(key = "done_header") {
                            Text(
                                text = stringResource(R.string.shopping_list_done),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .padding(top = 8.dp)
                                    .semantics { heading() },
                            )
                        }
                        items(
                            items = doneItems,
                            key = { it.id },
                        ) { item ->
                            ShoppingItemCard(
                                item = item,
                                onToggleChecked = { onToggleChecked(item) },
                                onEdit = {
                                    onStartEditItem(item)
                                    showItemDialog = true
                                },
                                onDelete = { onDeleteItem(item.id) },
                            )
                        }
                    }
                }
            }
        }
    }

    if (showItemDialog) {
        ShoppingItemDialog(
            state = dialogState,
            onNameChanged = onDialogNameChanged,
            onQuantityChanged = onDialogQuantityChanged,
            onStepQuantity = onStepDialogQuantity,
            onNoteChanged = onDialogNoteChanged,
            onSave = {
                onSaveDialogItem { showItemDialog = false }
            },
            onDismiss = {
                if (!dialogState.isSaving) {
                    showItemDialog = false
                }
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ShoppingItemCard(
    item: ShoppingListItemEntity,
    onToggleChecked: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val statusColors = LocalStatusColors.current

    Surface(
        shape = MaterialTheme.shapes.large,
        color = if (item.isChecked) {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
        } else {
            MaterialTheme.colorScheme.surface
        },
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outline.copy(alpha = if (item.isChecked) 0.5f else 1f),
                shape = MaterialTheme.shapes.large,
            )
            .testTag("shopping_item_card_${item.id}"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 6.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Checkbox(
                checked = item.isChecked,
                onCheckedChange = { onToggleChecked() },
                modifier = Modifier.testTag("shopping_item_checkbox_${item.id}"),
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(top = 6.dp, end = 4.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.titleMedium.copy(
                        textDecoration = if (item.isChecked) TextDecoration.LineThrough else TextDecoration.None,
                    ),
                    color = if (item.isChecked) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                    ) {
                        Text(
                            text = stringResource(
                                R.string.product_total_qty_format,
                                StockFormatters.formatQuantity(item.quantityNeeded),
                            ),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMono,
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }

                    if (item.isAutoAdded) {
                        val isOut = item.autoReason == ReorderEvaluator.REASON_OUT
                        val bg = if (isOut) statusColors.expiredBg else statusColors.soonBg
                        val fg = if (isOut) statusColors.expiredFg else statusColors.soonFg
                        val icon = if (isOut) Icons.Rounded.Error else Icons.Rounded.Schedule
                        val labelRes = if (isOut) {
                            R.string.shopping_list_auto_out
                        } else {
                            R.string.shopping_list_auto_low
                        }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = bg,
                            border = BorderStroke(1.dp, fg.copy(alpha = 0.3f)),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = fg,
                                    modifier = Modifier.size(13.dp),
                                )
                                Text(
                                    text = stringResource(labelRes),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = fg,
                                )
                            }
                        }
                    }
                }

                if (item.note.isNotBlank()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.LocalShipping,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = item.note,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            Row {
                IconButton(
                    onClick = onEdit,
                    modifier = Modifier.testTag("edit_shopping_item_${item.id}"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Edit,
                        contentDescription = stringResource(R.string.cd_edit_shopping_item),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                }
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.testTag("delete_shopping_item_${item.id}"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Delete,
                        contentDescription = stringResource(R.string.cd_delete_shopping_item),
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyShoppingListCard(
    onAddClick: () -> Unit,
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
                    imageVector = Icons.Outlined.ShoppingCart,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(32.dp),
                )
            }
            Text(
                text = stringResource(R.string.shopping_list_empty_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
            Text(
                text = stringResource(R.string.shopping_list_empty_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Button(
                onClick = onAddClick,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .height(50.dp)
                    .testTag("empty_add_shopping_item_button"),
            ) {
                Text(stringResource(R.string.shopping_list_add_button))
            }
        }
    }
}

@Composable
private fun ShoppingItemDialog(
    state: ShoppingItemDialogState,
    onNameChanged: (String) -> Unit,
    onQuantityChanged: (String) -> Unit,
    onStepQuantity: (Int) -> Unit,
    onNoteChanged: (String) -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit,
) {
    val isEditing = state.existingId != null

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(
                    if (isEditing) R.string.shopping_list_edit_title
                    else R.string.shopping_list_add_title
                ),
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedTextField(
                    value = state.name,
                    onValueChange = onNameChanged,
                    label = { Text(stringResource(R.string.shopping_list_item_name_label)) },
                    placeholder = { Text(stringResource(R.string.shopping_list_item_name_placeholder)) },
                    isError = state.nameError != null,
                    supportingText = state.nameError?.let { { Text(it) } },
                    singleLine = true,
                    enabled = !state.isSaving,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Next,
                    ),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("shopping_dialog_name_input"),
                )

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = stringResource(R.string.shopping_list_qty_label),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        FilledTonalIconButton(
                            onClick = { onStepQuantity(-1) },
                            enabled = !state.isSaving,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("shopping_dialog_qty_minus"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Remove,
                                contentDescription = stringResource(R.string.cd_decrease_qty),
                            )
                        }
                        OutlinedTextField(
                            value = state.quantity,
                            onValueChange = onQuantityChanged,
                            isError = state.quantityError != null,
                            singleLine = true,
                            enabled = !state.isSaving,
                            textStyle = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = JetBrainsMono,
                            ),
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Decimal,
                                imeAction = ImeAction.Next,
                            ),
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("shopping_dialog_qty_input"),
                        )
                        FilledTonalIconButton(
                            onClick = { onStepQuantity(1) },
                            enabled = !state.isSaving,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("shopping_dialog_qty_plus"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = stringResource(R.string.cd_increase_qty),
                            )
                        }
                    }
                    state.quantityError?.let { msg ->
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }

                OutlinedTextField(
                    value = state.note,
                    onValueChange = onNoteChanged,
                    label = { Text(stringResource(R.string.shopping_list_note_label)) },
                    placeholder = { Text(stringResource(R.string.shopping_list_note_placeholder)) },
                    singleLine = true,
                    enabled = !state.isSaving,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Done,
                    ),
                    keyboardActions = KeyboardActions(onDone = { onSave() }),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("shopping_dialog_note_input"),
                )

                AnimatedVisibility(visible = state.generalError != null) {
                    InlineErrorCard(message = state.generalError.orEmpty())
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onSave,
                enabled = !state.isSaving,
                modifier = Modifier.testTag("shopping_dialog_save_button"),
            ) {
                if (state.isSaving) {
                    CircularProgressIndicator(
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(18.dp),
                    )
                } else {
                    Text(stringResource(R.string.ok_button))
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !state.isSaving,
            ) {
                Text(stringResource(R.string.cancel_button))
            }
        },
    )
}
