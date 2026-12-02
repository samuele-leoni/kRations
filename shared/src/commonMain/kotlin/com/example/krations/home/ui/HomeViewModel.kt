package com.example.krations.home.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.krations.alerts.domain.ExpirationRules
import com.example.krations.alerts.domain.ExpiringItemsRepository
import com.example.krations.alerts.domain.LowStockItemsRepository
import com.example.krations.alerts.domain.model.LowStockItem
import com.example.krations.core.state.STOP_TIMEOUT
import com.example.krations.home.ui.state.HomeUiState
import com.example.krations.inventory.domain.InventoryBatchRepository
import com.example.krations.shoppinglist.domain.AddRestockItemToShoppingListUseCase
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.time.Clock
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn

class HomeViewModel(
    expiringItemsRepository: ExpiringItemsRepository,
    lowStockItemsRepository: LowStockItemsRepository,
    private val addRestockItemToShoppingList: AddRestockItemToShoppingListUseCase,
    private val batchRepository: InventoryBatchRepository,
) : ViewModel() {

    val uiState: StateFlow<HomeUiState> = combine(
        expiringItemsRepository.observeItems(),
        lowStockItemsRepository.observeItems(),
    ) { expiringItems, lowStockItems ->
        val today = Clock.System.todayIn(TimeZone.currentSystemDefault())

        HomeUiState(
            expiringItems = expiringItems
                .filter { ExpirationRules.needsReplacement(it.expirationDate, today, it.expiryAlertDays) }
                .sortedBy { it.expirationDate },
            lowStockItems = lowStockItems,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT),
        initialValue = HomeUiState(),
    )

    fun onAddToShoppingList(item: LowStockItem) {
        viewModelScope.launch {
            addRestockItemToShoppingList(
                productName = item.productName,
                unit = item.unit,
                minQuantity = item.minQuantity,
                productId = item.productId,
            )
        }
    }

    fun onDeleteBatch(batchId: String) {
        viewModelScope.launch { batchRepository.deleteBatch(batchId) }
    }
}
