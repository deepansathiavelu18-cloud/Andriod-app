package com.example.ui.waste

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.db.ActiveBatchOption
import com.example.data.repository.MonthlyWasteReport
import com.example.data.repository.WasteReportRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

data class YearMonthSelection(
    val year: Int,
    val monthZeroIndexed: Int,
) {
    fun previous(): YearMonthSelection {
        val cal = Calendar.getInstance().apply {
            clear()
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroIndexed)
            add(Calendar.MONTH, -1)
        }
        return YearMonthSelection(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH))
    }

    fun next(): YearMonthSelection {
        val cal = Calendar.getInstance().apply {
            clear()
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroIndexed)
            add(Calendar.MONTH, 1)
        }
        return YearMonthSelection(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH))
    }

    fun startMillis(): Long {
        val cal = Calendar.getInstance().apply {
            clear()
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroIndexed)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        return cal.timeInMillis
    }

    fun endMillis(): Long {
        val cal = Calendar.getInstance().apply {
            clear()
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroIndexed)
            set(Calendar.DAY_OF_MONTH, 1)
            add(Calendar.MONTH, 1)
        }
        return cal.timeInMillis
    }

    fun displayLabel(): String {
        val cal = Calendar.getInstance().apply {
            clear()
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroIndexed)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        return SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(cal.time)
    }

    companion object {
        fun current(): YearMonthSelection {
            val now = Calendar.getInstance()
            return YearMonthSelection(now.get(Calendar.YEAR), now.get(Calendar.MONTH))
        }
    }
}

data class WasteLogDialogState(
    val selectedBatchId: String = "",
    val quantity: String = "",
    val errorMessage: String? = null,
    val isSaving: Boolean = false,
)

@OptIn(ExperimentalCoroutinesApi::class)
class WasteReportViewModel(
    private val repository: WasteReportRepository,
) : ViewModel() {

    private val activeShop = MutableStateFlow("")
    private val activeUserId = MutableStateFlow("")

    private val _selectedMonth = MutableStateFlow(YearMonthSelection.current())
    val selectedMonth: StateFlow<YearMonthSelection> = _selectedMonth.asStateFlow()

    private val _logDialog = MutableStateFlow(WasteLogDialogState())
    val logDialog: StateFlow<WasteLogDialogState> = _logDialog.asStateFlow()

    val report: StateFlow<MonthlyWasteReport> = combine(activeShop, _selectedMonth) { shop, month ->
        shop to month
    }
        .flatMapLatest { (shop, month) ->
            if (shop.isBlank()) {
                flowOf(MonthlyWasteReport())
            } else {
                repository.observeMonthlyWasteReport(
                    shop = shop,
                    startMillis = month.startMillis(),
                    endMillis = month.endMillis(),
                )
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = MonthlyWasteReport(),
        )

    val availableBatches: StateFlow<List<ActiveBatchOption>> = activeShop
        .flatMapLatest { shop ->
            if (shop.isBlank()) flowOf(emptyList())
            else repository.observeAvailableBatches(shop)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList(),
        )

    fun setSessionContext(shop: String, userId: String) {
        if (activeShop.value != shop) activeShop.value = shop
        if (activeUserId.value != userId) activeUserId.value = userId
    }

    fun previousMonth() {
        _selectedMonth.update { it.previous() }
    }

    fun nextMonth() {
        _selectedMonth.update { it.next() }
    }

    fun prepareLogDialog() {
        val firstBatchId = availableBatches.value.firstOrNull()?.batchId.orEmpty()
        _logDialog.value = WasteLogDialogState(selectedBatchId = firstBatchId)
    }

    fun onSelectBatch(batchId: String) {
        _logDialog.update { it.copy(selectedBatchId = batchId, errorMessage = null) }
    }

    fun onWasteQuantityChanged(value: String) {
        val cleaned = value.filter { it.isDigit() || it == '.' || it == '-' }.take(12)
        val inlineError = if (cleaned.contains('-')) "Quantity cannot be negative." else null
        _logDialog.update { it.copy(quantity = cleaned, errorMessage = inlineError) }
    }

    fun recordWaste(onRecorded: () -> Unit) {
        val state = _logDialog.value
        val shop = activeShop.value
        val userId = activeUserId.value

        if (state.selectedBatchId.isBlank()) {
            _logDialog.update { it.copy(errorMessage = "Select a batch.") }
            return
        }
        if (state.quantity.trim().isEmpty()) {
            _logDialog.update { it.copy(errorMessage = "Enter quantity wasted.") }
            return
        }

        // Log waste into the currently viewed month so testing any month is straightforward.
        val currentMonth = YearMonthSelection.current()
        val viewed = _selectedMonth.value
        val timestamp = if (viewed == currentMonth) {
            System.currentTimeMillis()
        } else {
            viewed.startMillis() + 12 * 60 * 60 * 1000L
        }

        viewModelScope.launch {
            _logDialog.update { it.copy(isSaving = true, errorMessage = null) }
            repository.recordWaste(
                shop = shop,
                recordedByUserId = userId,
                batchId = state.selectedBatchId,
                quantityInput = state.quantity,
                timestampMillis = timestamp,
            ).fold(
                onSuccess = {
                    _logDialog.update { it.copy(isSaving = false) }
                    onRecorded()
                },
                onFailure = { error ->
                    _logDialog.update {
                        it.copy(
                            isSaving = false,
                            errorMessage = error.message ?: "Could not record waste.",
                        )
                    }
                },
            )
        }
    }

    class Factory(private val repository: WasteReportRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(WasteReportViewModel::class.java)) {
                return WasteReportViewModel(repository) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
