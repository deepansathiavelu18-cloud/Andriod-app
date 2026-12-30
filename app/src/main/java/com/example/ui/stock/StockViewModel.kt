package com.example.ui.stock

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.db.BatchEntity
import com.example.data.local.db.MovementEntity
import com.example.data.local.db.ProductEntity
import com.example.data.local.db.ProductWithBatches
import com.example.data.model.MovementType
import com.example.data.repository.DeleteSnapshot
import com.example.data.repository.StockRepository
import com.example.util.BarcodeValidator
import com.example.util.ExpiryStatusClassifier
import com.example.util.StockFormatters
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ProductFormState(
    val existingId: String? = null,
    val name: String = "",
    val barcode: String = "",
    val category: String = "",
    val supplier: String = "",
    val minQuantity: String = "",
    val photoUri: String? = null,
    val nameError: String? = null,
    val barcodeError: String? = null,
    val barcodeWarning: String? = null,
    val minQuantityError: String? = null,
    val generalError: String? = null,
    val isSaving: Boolean = false,
)

data class BatchFormState(
    val existingId: String? = null,
    val productId: String = "",
    val productName: String = "",
    val batchNumber: String = "",
    val expiryDateIso: String = "",
    val isMonthEndAssumed: Boolean = false,
    val quantity: String = "1",
    val location: String = "",
    val cost: String = "",
    val expiryError: String? = null,
    val quantityError: String? = null,
    val costError: String? = null,
    val pastExpiryWarning: Boolean = false,
    val duplicateBatchWarning: String? = null,
    val generalError: String? = null,
    val isSaving: Boolean = false,
)

data class QuickAddFormState(
    val name: String = "",
    val expiryDateIso: String = ExpiryStatusClassifier.addDaysToTodayIso(ExpiryStatusClassifier.EXPIRING_SOON_DAYS),
    val isMonthEndAssumed: Boolean = false,
    val quantity: String = "1",
    val category: String = "",
    val barcode: String = "",
    val supplier: String = "",
    val batchNumber: String = "",
    val location: String = "",
    val cost: String = "",
    val minQuantity: String = "",
    val photoUri: String? = null,
    val showMoreDetails: Boolean = false,
    val nameError: String? = null,
    val expiryError: String? = null,
    val quantityError: String? = null,
    val barcodeError: String? = null,
    val barcodeWarning: String? = null,
    val costError: String? = null,
    val minQuantityError: String? = null,
    val pastExpiryWarning: Boolean = false,
    val generalError: String? = null,
    val isSaving: Boolean = false,
)

@OptIn(ExperimentalCoroutinesApi::class)
class StockViewModel(
    private val stockRepository: StockRepository,
) : ViewModel() {

    private val activeShop = MutableStateFlow("")
    private var activeUserId: String = ""

    private val _isLoading = MutableStateFlow(true)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _successMessage = MutableStateFlow<String?>(null)
    val successMessage: StateFlow<String?> = _successMessage.asStateFlow()

    private val _reloadTrigger = MutableStateFlow(0)

    val products: StateFlow<List<ProductWithBatches>> = combine(activeShop, _reloadTrigger) { shop, _ -> shop }
        .flatMapLatest { shop ->
            if (shop.isBlank()) {
                _isLoading.value = false
                flowOf(emptyList())
            } else {
                _isLoading.value = true
                stockRepository.observeProductsWithBatches(shop)
                    .map { list ->
                        _isLoading.value = false
                        _errorMessage.value = null
                        list.map { item ->
                            item.copy(
                                batches = item.batches.sortedWith(
                                    compareBy<BatchEntity> { it.expiryDate }.thenBy { it.createdAt }
                                )
                            )
                        }
                    }
                    .catch { err ->
                        _isLoading.value = false
                        _errorMessage.value = err.message ?: "Could not load your inventory."
                        emit(emptyList())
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

    private val _quickAddForm = MutableStateFlow(QuickAddFormState())
    val quickAddForm: StateFlow<QuickAddFormState> = _quickAddForm.asStateFlow()

    private val _pendingUndo = MutableStateFlow<DeleteSnapshot?>(null)
    val pendingUndo: StateFlow<DeleteSnapshot?> = _pendingUndo.asStateFlow()

    fun dismissError() {
        _errorMessage.value = null
    }

    fun dismissSuccess() {
        _successMessage.value = null
    }

    fun retryLoad() {
        _errorMessage.value = null
        if (activeShop.value.isNotBlank()) {
            _isLoading.value = true
            _reloadTrigger.value += 1
        }
    }

    // Tracks which form requested the expiry date camera scan so confirmed dates land in the right form.
    var expiryScanTarget: ExpiryScanTarget = ExpiryScanTarget.BATCH_FORM

    enum class ExpiryScanTarget {
        BATCH_FORM,
        QUICK_ADD,
    }

    fun setSessionContext(shop: String, userId: String) {
        if (activeShop.value != shop) {
            activeShop.value = shop
        }
        activeUserId = userId
    }

    fun setShop(shop: String) {
        if (activeShop.value != shop) {
            activeShop.value = shop
        }
    }

    fun observeMovementsForProduct(productId: String): StateFlow<List<MovementEntity>> =
        (stockRepository.observeMovementsForProduct(productId) ?: flowOf(emptyList()))
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = emptyList(),
            )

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

    // --- Quick Add (Item + Initial Batch in one step) ---

    fun startQuickAdd(prefillBarcode: String = "") {
        _quickAddForm.value = QuickAddFormState(
            expiryDateIso = ExpiryStatusClassifier.addDaysToTodayIso(ExpiryStatusClassifier.EXPIRING_SOON_DAYS),
            quantity = "1",
            barcode = prefillBarcode.trim(),
            showMoreDetails = prefillBarcode.isNotBlank(),
        )
    }

    fun onQuickNameChanged(value: String) {
        _quickAddForm.update { it.copy(name = value.take(100), nameError = null, generalError = null) }
    }

    fun onQuickExpiryChanged(isoDate: String, isMonthEndAssumed: Boolean = false) {
        val valid = StockFormatters.isValidIsoDate(isoDate)
        val past = valid && (ExpiryStatusClassifier.daysUntilExpiry(isoDate) ?: 0) < 0
        _quickAddForm.update {
            it.copy(
                expiryDateIso = isoDate,
                isMonthEndAssumed = isMonthEndAssumed,
                expiryError = if (isoDate.isNotBlank() && !valid) "That date does not exist on the calendar." else null,
                pastExpiryWarning = past,
                generalError = null,
            )
        }
    }

    fun onQuickQuantityChanged(value: String) {
        val cleaned = value.filter { it.isDigit() || it == '.' || it == '-' }.take(12)
        val inlineError = if (cleaned.contains('-')) "Quantity cannot be less than 0." else null
        _quickAddForm.update { it.copy(quantity = cleaned, quantityError = inlineError, generalError = null) }
    }

    fun stepQuickQuantity(delta: Int) {
        _quickAddForm.update { current ->
            val parsed = current.quantity.trim().toDoubleOrNull() ?: 1.0
            val next = (parsed + delta).coerceAtLeast(0.0)
            val formatted = if (next % 1.0 == 0.0) next.toInt().toString() else next.toString()
            current.copy(quantity = formatted, quantityError = null, generalError = null)
        }
    }

    fun onQuickCategoryChanged(value: String) {
        _quickAddForm.update { it.copy(category = value.take(60), generalError = null) }
    }

    fun onQuickBarcodeChanged(value: String) {
        val trimmed = value.take(64)
        val warn = if (!BarcodeValidator.hasValidManualCheckDigit(trimmed)) {
            "Check digit looks invalid for EAN/UPC."
        } else null
        _quickAddForm.update {
            it.copy(barcode = trimmed, barcodeError = null, barcodeWarning = warn, generalError = null)
        }
    }

    fun onQuickSupplierChanged(value: String) {
        _quickAddForm.update { it.copy(supplier = value.take(80), generalError = null) }
    }

    fun onQuickBatchNumberChanged(value: String) {
        _quickAddForm.update { it.copy(batchNumber = value.take(64), generalError = null) }
    }

    fun onQuickLocationChanged(value: String) {
        _quickAddForm.update { it.copy(location = value.take(60), generalError = null) }
    }

    fun onQuickCostChanged(value: String) {
        val cleaned = value.filter { it.isDigit() || it == '.' || it == '-' }.take(12)
        val inlineError = if (cleaned.contains('-')) "Cost cannot be less than 0." else null
        _quickAddForm.update { it.copy(cost = cleaned, costError = inlineError, generalError = null) }
    }

    fun onQuickMinQtyChanged(value: String) {
        val cleaned = value.filter { it.isDigit() || it == '.' || it == '-' }.take(12)
        val inlineError = if (cleaned.contains('-')) "Minimum stock cannot be less than 0." else null
        _quickAddForm.update { it.copy(minQuantity = cleaned, minQuantityError = inlineError, generalError = null) }
    }

    fun onQuickPhotoChanged(uri: String?) {
        _quickAddForm.update { it.copy(photoUri = uri, generalError = null) }
    }

    fun toggleQuickMoreDetails() {
        _quickAddForm.update { it.copy(showMoreDetails = !it.showMoreDetails) }
    }

    fun saveQuickItem(onSaved: (ProductEntity) -> Unit) {
        val current = _quickAddForm.value
        val shop = activeShop.value

        val nameError = if (current.name.trim().isEmpty()) "Please enter a name for this item." else null
        val expiryError = when {
            current.expiryDateIso.isBlank() -> "Please pick or scan an expiry date."
            !StockFormatters.isValidIsoDate(current.expiryDateIso) -> "That date does not exist on the calendar."
            else -> null
        }

        val qtyText = current.quantity.trim()
        val parsedQty = qtyText.toDoubleOrNull()
        val quantityError = when {
            qtyText.isEmpty() -> "Please enter a quantity (1 or more)."
            qtyText.contains('-') || (parsedQty != null && parsedQty < 0.0) -> "Quantity cannot be less than 0."
            parsedQty == null -> "Please type a number like 1, 2, or 5."
            else -> null
        }

        val costText = current.cost.trim()
        val costError = if (costText.isNotEmpty()) {
            val parsedCost = costText.toDoubleOrNull()
            when {
                costText.contains('-') || (parsedCost != null && parsedCost < 0.0) -> "Cost cannot be less than 0."
                parsedCost == null -> "Please type a valid amount like 50 or 12.50."
                else -> null
            }
        } else {
            null
        }

        val minQtyText = current.minQuantity.trim()
        val minQtyError = if (minQtyText.isNotEmpty()) {
            val parsedMin = minQtyText.toDoubleOrNull()
            when {
                minQtyText.contains('-') || (parsedMin != null && parsedMin < 0.0) -> "Minimum stock cannot be less than 0."
                parsedMin == null -> "Please type a number like 2, 5, or 10."
                else -> null
            }
        } else {
            null
        }

        if (nameError != null || expiryError != null || quantityError != null || costError != null || minQtyError != null) {
            _quickAddForm.update {
                it.copy(
                    nameError = nameError,
                    expiryError = expiryError,
                    quantityError = quantityError,
                    costError = costError,
                    minQuantityError = minQtyError,
                    showMoreDetails = it.showMoreDetails || costError != null || minQtyError != null,
                )
            }
            return
        }

        if (shop.isBlank()) {
            _quickAddForm.update { it.copy(generalError = "Please sign in again before saving.") }
            return
        }

        viewModelScope.launch {
            _quickAddForm.update { it.copy(isSaving = true, generalError = null, barcodeError = null) }
            stockRepository.saveQuickItemAndBatch(
                shop = shop,
                nameInput = current.name,
                expiryDateIso = current.expiryDateIso,
                quantityInput = current.quantity,
                categoryInput = current.category,
                barcodeInput = current.barcode,
                supplierInput = current.supplier,
                batchNumberInput = current.batchNumber,
                locationInput = current.location,
                costInput = current.cost,
                minQuantityInput = current.minQuantity,
                photoUri = current.photoUri,
                recordedByUserId = activeUserId,
            ).fold(
                onSuccess = { saved ->
                    _quickAddForm.update { it.copy(isSaving = false) }
                    _successMessage.value = "Saved \"${saved.name}\""
                    onSaved(saved)
                },
                onFailure = { error ->
                    val msg = error.message ?: "Could not save. Please try again."
                    if (msg.contains("barcode", ignoreCase = true)) {
                        _quickAddForm.update {
                            it.copy(isSaving = false, barcodeError = msg, showMoreDetails = true)
                        }
                    } else {
                        _quickAddForm.update { it.copy(isSaving = false, generalError = msg) }
                    }
                },
            )
        }
    }

    fun applyScannedExpiryDate(isoDate: String, isMonthEndAssumed: Boolean = false) {
        when (expiryScanTarget) {
            ExpiryScanTarget.BATCH_FORM -> onBatchExpiryChanged(isoDate, isMonthEndAssumed)
            ExpiryScanTarget.QUICK_ADD -> onQuickExpiryChanged(isoDate, isMonthEndAssumed)
        }
    }

    // --- Existing Product & Batch CRUD (Unchanged Flows) ---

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
        val minText = product.minQuantity?.let {
            if (it % 1.0 == 0.0) it.toInt().toString() else it.toString()
        }.orEmpty()
        _productForm.value = ProductFormState(
            existingId = product.id,
            name = product.name,
            barcode = product.barcode.orEmpty(),
            category = product.category,
            supplier = product.supplier,
            minQuantity = minText,
            photoUri = product.photoUri,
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
        val trimmed = value.take(64)
        val warn = if (!BarcodeValidator.hasValidManualCheckDigit(trimmed)) {
            "Check digit looks invalid for EAN/UPC."
        } else null
        _productForm.update {
            it.copy(barcode = trimmed, barcodeError = null, barcodeWarning = warn, generalError = null)
        }
    }

    fun onProductCategoryChanged(value: String) {
        _productForm.update { it.copy(category = value.take(60), generalError = null) }
    }

    fun onProductSupplierChanged(value: String) {
        _productForm.update { it.copy(supplier = value.take(80), generalError = null) }
    }

    fun onProductMinQtyChanged(value: String) {
        val cleaned = value.filter { it.isDigit() || it == '.' || it == '-' }.take(12)
        val inlineError = if (cleaned.contains('-')) "Minimum stock cannot be less than 0." else null
        _productForm.update { it.copy(minQuantity = cleaned, minQuantityError = inlineError, generalError = null) }
    }

    fun onProductPhotoChanged(uri: String?) {
        _productForm.update { it.copy(photoUri = uri, generalError = null) }
    }

    fun saveProduct(onSaved: (ProductEntity) -> Unit) {
        val current = _productForm.value
        val shop = activeShop.value
        val nameError = if (current.name.trim().isEmpty()) "Please enter a name for this item." else null
        val minQtyText = current.minQuantity.trim()
        val minQtyError = if (minQtyText.isNotEmpty()) {
            val parsedMin = minQtyText.toDoubleOrNull()
            when {
                minQtyText.contains('-') || (parsedMin != null && parsedMin < 0.0) -> "Minimum stock cannot be less than 0."
                parsedMin == null -> "Please type a number like 2, 5, or 10."
                else -> null
            }
        } else {
            null
        }
        if (nameError != null || minQtyError != null) {
            _productForm.update { it.copy(nameError = nameError, minQuantityError = minQtyError) }
            return
        }
        if (shop.isBlank()) {
            _productForm.update { it.copy(generalError = "Please sign in again before saving.") }
            return
        }

        viewModelScope.launch {
            _productForm.update {
                it.copy(isSaving = true, nameError = null, barcodeError = null, minQuantityError = null, generalError = null)
            }
            stockRepository.saveProduct(
                existingId = current.existingId,
                shop = shop,
                barcodeInput = current.barcode,
                nameInput = current.name,
                categoryInput = current.category,
                supplierInput = current.supplier,
                minQuantityInput = current.minQuantity,
                photoUri = current.photoUri,
            ).fold(
                onSuccess = { saved ->
                    _productForm.update { it.copy(isSaving = false) }
                    _successMessage.value = "Saved \"${saved.name}\""
                    onSaved(saved)
                },
                onFailure = { error ->
                    val msg = error.message ?: "Could not save item."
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
            stockRepository.deleteProductWithSnapshot(productId).fold(
                onSuccess = { snapshot ->
                    if (snapshot != null) {
                        _pendingUndo.value = snapshot
                    }
                    onDeleted()
                },
                onFailure = { error ->
                    _errorMessage.value = error.message ?: "Could not delete item."
                },
            )
        }
    }

    fun startNewBatch(productId: String, productName: String) {
        _batchForm.value = BatchFormState(
            productId = productId,
            productName = productName,
            expiryDateIso = ExpiryStatusClassifier.addDaysToTodayIso(ExpiryStatusClassifier.EXPIRING_SOON_DAYS),
            quantity = "1",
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
        checkDuplicateBatchWarning()
    }

    fun onBatchExpiryChanged(isoDate: String, isMonthEndAssumed: Boolean = false) {
        val valid = StockFormatters.isValidIsoDate(isoDate)
        val past = valid && (ExpiryStatusClassifier.daysUntilExpiry(isoDate) ?: 0) < 0
        _batchForm.update {
            it.copy(
                expiryDateIso = isoDate,
                isMonthEndAssumed = isMonthEndAssumed,
                expiryError = if (isoDate.isNotBlank() && !valid) "That date does not exist on the calendar." else null,
                pastExpiryWarning = past,
                generalError = null,
            )
        }
        checkDuplicateBatchWarning()
    }

    private fun checkDuplicateBatchWarning() {
        val state = _batchForm.value
        if (state.productId.isBlank()) return
        viewModelScope.launch {
            val dup = stockRepository.findDuplicateBatch(
                productId = state.productId,
                batchNumberInput = state.batchNumber,
                expiryDateIso = state.expiryDateIso,
                excludeBatchId = state.existingId,
            )
            val warning = dup?.let {
                "Similar batch already exists (Exp ${StockFormatters.formatDisplayDate(it.expiryDate)} · Qty ${StockFormatters.formatQuantity(it.quantity)})."
            }
            _batchForm.update { current ->
                if (current.productId == state.productId) current.copy(duplicateBatchWarning = warning)
                else current
            }
        }
    }

    fun onBatchQuantityChanged(value: String) {
        val cleaned = value.filter { it.isDigit() || it == '.' || it == '-' }.take(12)
        val inlineError = if (cleaned.contains('-')) "Quantity cannot be less than 0." else null
        _batchForm.update { it.copy(quantity = cleaned, quantityError = inlineError, generalError = null) }
    }

    fun onBatchLocationChanged(value: String) {
        _batchForm.update { it.copy(location = value.take(60), generalError = null) }
    }

    fun onBatchCostChanged(value: String) {
        val cleaned = value.filter { it.isDigit() || it == '.' || it == '-' }.take(12)
        val inlineError = if (cleaned.contains('-')) "Cost cannot be less than 0." else null
        _batchForm.update { it.copy(cost = cleaned, costError = inlineError, generalError = null) }
    }

    fun saveBatch(onSaved: () -> Unit) {
        val current = _batchForm.value
        val shop = activeShop.value

        var expiryError: String? = null
        var quantityError: String? = null
        var costError: String? = null

        if (current.expiryDateIso.isBlank()) {
            expiryError = "Please pick or scan an expiry date."
        } else if (!StockFormatters.isValidIsoDate(current.expiryDateIso)) {
            expiryError = "That date does not exist on the calendar."
        }

        val qtyText = current.quantity.trim()
        val parsedQty = qtyText.toDoubleOrNull()
        when {
            qtyText.isEmpty() -> quantityError = "Please enter a quantity (1 or more)."
            qtyText.contains('-') || (parsedQty != null && parsedQty < 0.0) ->
                quantityError = "Quantity cannot be less than 0."
            parsedQty == null -> quantityError = "Please type a number like 1, 2, or 5."
        }

        val costText = current.cost.trim()
        if (costText.isNotEmpty()) {
            val parsedCost = costText.toDoubleOrNull()
            when {
                costText.contains('-') || (parsedCost != null && parsedCost < 0.0) ->
                    costError = "Cost cannot be less than 0."
                parsedCost == null -> costError = "Please type a valid amount like 50 or 12.50."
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
            _batchForm.update { it.copy(generalError = "Could not find this item. Please go back and try again.") }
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
                recordedByUserId = activeUserId,
            ).fold(
                onSuccess = {
                    _batchForm.update { it.copy(isSaving = false) }
                    _successMessage.value = "Batch saved"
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

    fun recordMovement(
        batchId: String,
        type: MovementType,
        quantityInput: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit,
    ) {
        val shop = activeShop.value
        if (shop.isBlank() || activeUserId.isBlank()) {
            onError("Please sign in again before updating stock.")
            return
        }
        viewModelScope.launch {
            stockRepository.recordMovement(
                shop = shop,
                recordedByUserId = activeUserId,
                batchId = batchId,
                type = type,
                quantityInput = quantityInput,
            ).fold(
                onSuccess = {
                    _successMessage.value = "Stock movement recorded"
                    onSuccess()
                },
                onFailure = { err -> onError(err.message ?: "Could not update stock.") },
            )
        }
    }

    fun deleteBatch(batchId: String, onDeleted: () -> Unit = {}) {
        viewModelScope.launch {
            stockRepository.deleteBatchWithSnapshot(batchId).onSuccess { snapshot ->
                if (snapshot != null) {
                    _pendingUndo.value = snapshot
                }
                onDeleted()
            }
        }
    }

    fun undoLastDelete() {
        val snapshot = _pendingUndo.value ?: return
        _pendingUndo.value = null
        viewModelScope.launch {
            stockRepository.restoreSnapshot(snapshot)
        }
    }

    fun dismissUndo() {
        _pendingUndo.value = null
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
