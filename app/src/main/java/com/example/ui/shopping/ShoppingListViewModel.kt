package com.example.ui.shopping

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.db.ProductWithBatches
import com.example.data.local.db.ShoppingListItemEntity
import com.example.data.repository.ShoppingListRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ShoppingItemDialogState(
    val existingId: String? = null,
    val name: String = "",
    val quantity: String = "1",
    val note: String = "",
    val nameError: String? = null,
    val quantityError: String? = null,
    val generalError: String? = null,
    val isSaving: Boolean = false,
)

@OptIn(ExperimentalCoroutinesApi::class)
class ShoppingListViewModel(
    private val repository: ShoppingListRepository,
) : ViewModel() {

    private val activeShop = MutableStateFlow("")

    val items: StateFlow<List<ShoppingListItemEntity>> = activeShop
        .flatMapLatest { shop ->
            if (shop.isBlank()) flowOf(emptyList())
            else repository.observeByShop(shop)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList(),
        )

    val pendingCount: StateFlow<Int> = items
        .map { list -> list.count { !it.isChecked } }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = 0,
        )

    private val _dialogState = MutableStateFlow(ShoppingItemDialogState())
    val dialogState: StateFlow<ShoppingItemDialogState> = _dialogState.asStateFlow()

    fun setShop(shop: String) {
        if (activeShop.value != shop) {
            activeShop.value = shop
        }
    }

    fun syncWithStock(products: List<ProductWithBatches>) {
        val shop = activeShop.value
        if (shop.isBlank() || products.isEmpty()) return
        viewModelScope.launch {
            repository.syncAutoReorderItems(shop, products)
        }
    }

    fun startAddItem() {
        _dialogState.value = ShoppingItemDialogState()
    }

    fun startEditItem(item: ShoppingListItemEntity) {
        val qtyText = if (item.quantityNeeded % 1.0 == 0.0) {
            item.quantityNeeded.toInt().toString()
        } else {
            item.quantityNeeded.toString()
        }
        _dialogState.value = ShoppingItemDialogState(
            existingId = item.id,
            name = item.name,
            quantity = qtyText,
            note = item.note,
        )
    }

    fun onDialogNameChanged(value: String) {
        _dialogState.update { it.copy(name = value.take(100), nameError = null, generalError = null) }
    }

    fun onDialogQuantityChanged(value: String) {
        val cleaned = value.filter { it.isDigit() || it == '.' || it == '-' }.take(10)
        val error = if (cleaned.contains('-')) "Quantity must be more than 0." else null
        _dialogState.update { it.copy(quantity = cleaned, quantityError = error, generalError = null) }
    }

    fun stepDialogQuantity(delta: Int) {
        _dialogState.update { state ->
            val current = state.quantity.trim().toDoubleOrNull() ?: 1.0
            val next = (current + delta).coerceAtLeast(1.0)
            val formatted = if (next % 1.0 == 0.0) next.toInt().toString() else next.toString()
            state.copy(quantity = formatted, quantityError = null, generalError = null)
        }
    }

    fun onDialogNoteChanged(value: String) {
        _dialogState.update { it.copy(note = value.take(100), generalError = null) }
    }

    fun saveDialogItem(onSaved: () -> Unit) {
        val state = _dialogState.value
        val shop = activeShop.value

        val nameError = if (state.name.trim().isEmpty()) "Please enter an item name." else null
        val parsedQty = state.quantity.trim().toDoubleOrNull()
        val qtyError = when {
            state.quantity.trim().isEmpty() -> "Please enter a quantity (1 or more)."
            parsedQty == null || parsedQty <= 0.0 -> "Quantity must be more than 0."
            else -> null
        }

        if (nameError != null || qtyError != null) {
            _dialogState.update { it.copy(nameError = nameError, quantityError = qtyError) }
            return
        }
        if (shop.isBlank()) {
            _dialogState.update { it.copy(generalError = "Please sign in again before saving.") }
            return
        }

        viewModelScope.launch {
            _dialogState.update { it.copy(isSaving = true, generalError = null) }
            repository.saveItem(
                existingId = state.existingId,
                shop = shop,
                nameInput = state.name,
                quantityInput = state.quantity,
                noteInput = state.note,
            ).fold(
                onSuccess = {
                    _dialogState.update { it.copy(isSaving = false) }
                    onSaved()
                },
                onFailure = { err ->
                    _dialogState.update {
                        it.copy(
                            isSaving = false,
                            generalError = err.message ?: "Could not save item.",
                        )
                    }
                },
            )
        }
    }

    fun toggleChecked(item: ShoppingListItemEntity) {
        viewModelScope.launch {
            repository.toggleChecked(item)
        }
    }

    fun deleteItem(id: String) {
        viewModelScope.launch {
            repository.deleteItem(id)
        }
    }

    fun clearChecked() {
        val shop = activeShop.value
        if (shop.isBlank()) return
        viewModelScope.launch {
            repository.clearChecked(shop)
        }
    }

    class Factory(private val repository: ShoppingListRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(ShoppingListViewModel::class.java)) {
                return ShoppingListViewModel(repository) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
