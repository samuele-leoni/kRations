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

/**
 * feeds the home screen with the batches needing replacement and the products running low
 * @param expiringItemsRepository source of the expiring section
 * @param lowStockItemsRepository source of the low stock section
 * @param addRestockItemToShoppingList used when a low stock card asks to be restocked
 * @param batchRepository used to delete a batch that is already expired
 */
class HomeViewModel(
    expiringItemsRepository: ExpiringItemsRepository,
    lowStockItemsRepository: LowStockItemsRepository,
    private val addRestockItemToShoppingList: AddRestockItemToShoppingListUseCase,
    private val batchRepository: InventoryBatchRepository,
) : ViewModel() {

    /**
     * the two sections of the home screen; the expiring one keeps only the batches already expired
     * or inside their own expiryAlertDays window, most urgent first
     */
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

    /**
     * adds a restock entry to the shopping list for a product that dropped under its minimum
     * @param item the low stock product tapped in the low stock section
     */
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

    /**
     * removes a batch from the inventory, used for the expired cards only
     * @param batchId the batch confirmed in the delete dialog
     */
    fun onDeleteBatch(batchId: String) {
        viewModelScope.launch { batchRepository.deleteBatch(batchId) }
    }
}
