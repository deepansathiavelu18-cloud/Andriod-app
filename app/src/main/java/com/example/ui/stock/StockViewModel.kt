package com.example.ui.stock

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.db.BatchEntity
import com.example.data.local.db.ProductEntity
import com.example.data.local.db.ProductWithBatches
import com.example.data.repository.StockRepository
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
import kotlinx.coroutines.ExperimentalCoroutinesApi

data class ProductFormState(
    val existingId: String? = null,
    val name: String = "",
    val barcode: String = "",
    val category: String = "",
    val supplier: String = "",
    val nameError: String? = null,
    val barcodeError: String? = null,
    val generalError: String? = null,
    val isSaving: Boolean = false,
)

data class BatchFormState(
    val existingId: String? = null,
    val productId: String = "",
    val productName: String = "",
    val batchNumber: String = "",
    val expiryDateIso: String = "",
    val quantity: String = "",
    val location: String = "",
    val cost: String = "",
    val expiryError: String? = null,
    val quantityError: String? = null,
    val costError: String? = null,
    val generalError: String? = null,
    val isSaving: Boolean = false,
)

@OptIn(ExperimentalCoroutinesApi::class)
class StockViewModel(
    private val stockRepository: StockRepository,
) : ViewModel() {

    private val activeShop = MutableStateFlow("")

    val products: StateFlow<List<ProductWithBatches>> = activeShop
        .flatMapLatest { shop ->
            if (shop.isBlank()) {
                flowOf(emptyList())
            } else {
                stockRepository.observeProductsWithBatches(shop).map { list ->
                    list.map { item ->
                        item.copy(
                            batches = item.batches.sortedWith(
                                compareBy<BatchEntity> { it.expiryDate }.thenBy { it.createdAt }
                            )
                        )
                    }
                }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList(),
        )

    private val _productForm = MutableStateFlow(ProductFormState())
    val productForm: StateFlow<ProductFormState> = _productForm.asStateFlow()

    private val _batchForm = MutableStateFlow(BatchFormState())
    val batchForm: StateFlow<BatchFormState> = _batchForm.asStateFlow()

    fun setShop(shop: String) {
        if (activeShop.value != shop) {
            activeShop.value = shop
        }
    }

    fun observeProductDetail(productId: String): StateFlow<ProductWithBatches?> =
        stockRepository.observeProductWithBatches(productId)
            .map { item ->
                item?.copy(
                    batches = item.batches.sortedWith(
                        compareBy<BatchEntity> { it.expiryDate }.thenBy { it.createdAt }
                    )
                )
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = null,
            )

    fun startNewProduct() {
        _productForm.value = ProductFormState()
    }

    fun startNewProductWithBarcode(barcode: String) {
        _productForm.value = ProductFormState(barcode = barcode.trim())
    }

    fun lookupScannedBarcode(
        barcode: String,
        onExistingProduct: (ProductEntity) -> Unit,
        onNewBarcode: (String) -> Unit,
    ) {
        val cleaned = barcode.trim()
        val shop = activeShop.value
        viewModelScope.launch {
            val existing = stockRepository.findProductByBarcode(shop, cleaned)
            if (existing != null) {
                onExistingProduct(existing)
            } else {
                onNewBarcode(cleaned)
            }
        }
    }

    fun startEditProduct(product: ProductEntity) {
        _productForm.value = ProductFormState(
            existingId = product.id,
            name = product.name,
            barcode = product.barcode.orEmpty(),
            category = product.category,
            supplier = product.supplier,
        )
    }

    fun loadProductForEdit(productId: String) {
        viewModelScope.launch {
            val product = stockRepository.getProductById(productId) ?: return@launch
            startEditProduct(product)
        }
    }

    fun onProductNameChanged(value: String) {
        _productForm.update { it.copy(name = value.take(100), nameError = null, generalError = null) }
    }

    fun onProductBarcodeChanged(value: String) {
        _productForm.update { it.copy(barcode = value.take(64), barcodeError = null, generalError = null) }
    }

    fun onProductCategoryChanged(value: String) {
        _productForm.update { it.copy(category = value.take(60), generalError = null) }
    }

    fun onProductSupplierChanged(value: String) {
        _productForm.update { it.copy(supplier = value.take(80), generalError = null) }
    }

    fun saveProduct(onSaved: (ProductEntity) -> Unit) {
        val current = _productForm.value
        val shop = activeShop.value
        if (current.name.trim().isEmpty()) {
            _productForm.update { it.copy(nameError = "Product name is required.") }
            return
        }
        if (shop.isBlank()) {
            _productForm.update { it.copy(generalError = "No active shop found. Log out and sign in again.") }
            return
        }

        viewModelScope.launch {
            _productForm.update { it.copy(isSaving = true, nameError = null, barcodeError = null, generalError = null) }
            stockRepository.saveProduct(
                existingId = current.existingId,
                shop = shop,
                barcodeInput = current.barcode,
                nameInput = current.name,
                categoryInput = current.category,
                supplierInput = current.supplier,
            ).fold(
                onSuccess = { saved ->
                    _productForm.update { it.copy(isSaving = false) }
                    onSaved(saved)
                },
                onFailure = { error ->
                    val msg = error.message ?: "Could not save product."
                    if (msg.contains("barcode", ignoreCase = true)) {
                        _productForm.update { it.copy(isSaving = false, barcodeError = msg) }
                    } else {
                        _productForm.update { it.copy(isSaving = false, generalError = msg) }
                    }
                },
            )
        }
    }

    fun deleteProduct(productId: String, onDeleted: () -> Unit) {
        viewModelScope.launch {
            stockRepository.deleteProduct(productId).onSuccess {
                onDeleted()
            }
        }
    }

    fun startNewBatch(productId: String, productName: String) {
        _batchForm.value = BatchFormState(
            productId = productId,
            productName = productName,
        )
    }

    fun loadBatchForEdit(productId: String, batchId: String) {
        viewModelScope.launch {
            val product = stockRepository.getProductById(productId)
            val batch = stockRepository.getBatchById(batchId) ?: return@launch
            _batchForm.value = BatchFormState(
                existingId = batch.id,
                productId = batch.productId,
                productName = product?.name.orEmpty(),
                batchNumber = batch.batchNumber.orEmpty(),
                expiryDateIso = batch.expiryDate,
                quantity = if (batch.quantity % 1.0 == 0.0) batch.quantity.toInt().toString() else batch.quantity.toString(),
                location = batch.location,
                cost = batch.cost?.let { if (it % 1.0 == 0.0) it.toInt().toString() else it.toString() }.orEmpty(),
            )
        }
    }

    fun loadProductNameForNewBatch(productId: String) {
        viewModelScope.launch {
            val product = stockRepository.getProductById(productId) ?: return@launch
            _batchForm.update {
                if (it.existingId == null && it.productId == productId) {
                    it.copy(productName = product.name)
                } else {
                    it
                }
            }
        }
    }

    fun onBatchNumberChanged(value: String) {
        _batchForm.update { it.copy(batchNumber = value.take(64), generalError = null) }
    }

    fun onBatchExpiryChanged(isoDate: String) {
        _batchForm.update { it.copy(expiryDateIso = isoDate, expiryError = null, generalError = null) }
    }

    fun onBatchQuantityChanged(value: String) {
        val cleaned = value.filter { it.isDigit() || it == '.' || it == '-' }.take(12)
        val inlineError = when {
            cleaned.contains('-') -> "Quantity cannot be negative."
            else -> null
        }
        _batchForm.update { it.copy(quantity = cleaned, quantityError = inlineError, generalError = null) }
    }

    fun onBatchLocationChanged(value: String) {
        _batchForm.update { it.copy(location = value.take(60), generalError = null) }
    }

    fun onBatchCostChanged(value: String) {
        val cleaned = value.filter { it.isDigit() || it == '.' || it == '-' }.take(12)
        val inlineError = when {
            cleaned.contains('-') -> "Cost cannot be negative."
            else -> null
        }
        _batchForm.update { it.copy(cost = cleaned, costError = inlineError, generalError = null) }
    }

    fun saveBatch(onSaved: () -> Unit) {
        val current = _batchForm.value
        val shop = activeShop.value

        var expiryError: String? = null
        var quantityError: String? = null
        var costError: String? = null

        if (current.expiryDateIso.isBlank()) {
            expiryError = "Expiry date is required."
        }

        val qtyText = current.quantity.trim()
        val parsedQty = qtyText.toDoubleOrNull()
        when {
            qtyText.isEmpty() -> quantityError = "Quantity is required."
            qtyText.contains('-') || (parsedQty != null && parsedQty < 0.0) ->
                quantityError = "Quantity cannot be negative."
            parsedQty == null -> quantityError = "Enter a valid number."
        }

        val costText = current.cost.trim()
        if (costText.isNotEmpty()) {
            val parsedCost = costText.toDoubleOrNull()
            when {
                costText.contains('-') || (parsedCost != null && parsedCost < 0.0) ->
                    costError = "Cost cannot be negative."
                parsedCost == null -> costError = "Enter a valid cost."
            }
        }

        if (expiryError != null || quantityError != null || costError != null) {
            _batchForm.update {
                it.copy(
                    expiryError = expiryError,
                    quantityError = quantityError,
                    costError = costError,
                )
            }
            return
        }

        if (shop.isBlank() || current.productId.isBlank()) {
            _batchForm.update { it.copy(generalError = "Product context is missing.") }
            return
        }

        viewModelScope.launch {
            _batchForm.update { it.copy(isSaving = true, generalError = null) }
            stockRepository.saveBatch(
                existingId = current.existingId,
                productId = current.productId,
                shop = shop,
                batchNumberInput = current.batchNumber,
                expiryDateIso = current.expiryDateIso,
                quantityInput = current.quantity,
                locationInput = current.location,
                costInput = current.cost,
            ).fold(
                onSuccess = {
                    _batchForm.update { it.copy(isSaving = false) }
                    onSaved()
                },
                onFailure = { error ->
                    _batchForm.update {
                        it.copy(
                            isSaving = false,
                            generalError = error.message ?: "Could not save batch.",
                        )
                    }
                },
            )
        }
    }

    fun deleteBatch(batchId: String, onDeleted: () -> Unit = {}) {
        viewModelScope.launch {
            stockRepository.deleteBatch(batchId).onSuccess {
                onDeleted()
            }
        }
    }

    class Factory(private val stockRepository: StockRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(StockViewModel::class.java)) {
                return StockViewModel(stockRepository) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
