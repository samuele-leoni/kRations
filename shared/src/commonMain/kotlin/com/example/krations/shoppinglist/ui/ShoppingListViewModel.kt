package com.example.krations.shoppinglist.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.krations.alerts.domain.ShoppingReminderNotifier
import com.example.krations.shoppinglist.domain.SetItemPurchasedUseCase
import com.example.krations.shoppinglist.domain.ShoppingListRepository
import com.example.krations.shoppinglist.domain.model.ShoppingListItem
import com.example.krations.shoppinglist.ui.state.ShoppingListTab
import com.example.krations.shoppinglist.ui.state.ShoppingListUiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDateTime

class ShoppingListViewModel(
    private val repository: ShoppingListRepository,
    private val setItemPurchasedUseCase: SetItemPurchasedUseCase,
    private val shoppingReminderNotifier: ShoppingReminderNotifier,
) : ViewModel() {
    private val selectedTab = MutableStateFlow(ShoppingListTab.ToBuy)
    private val searchQuery = MutableStateFlow("")

    fun onTabSelected(tab: ShoppingListTab) {
        selectedTab.value = tab
    }

    fun onSearchQueryChange(query: String) {
        searchQuery.value = query
    }

    val uiState: StateFlow<ShoppingListUiState> = combine(
        repository.observeItems(),
        selectedTab,
        searchQuery,
    ) { items, tab, query ->
        ShoppingListUiState(
            items = items.filter {
                it.isPurchased == (tab == ShoppingListTab.Purchased) && it.name.contains(
                    query.trim(),
                    ignoreCase = true
                )
            },
            selectedTab = tab,
            searchQuery = query,
            reminderItems = items.filter { !it.isPurchased },
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ShoppingListUiState(),
    )

    /**
     * raises the amount to buy; an item already bought is a record of what was picked up, so its
     * amount is not stepped anymore
     */
    fun increaseQuantity(item: ShoppingListItem) {
        if (item.isPurchased) return
        updateItem(item.copy(quantityNeeded = item.quantityNeeded + 1))
    }

    /**
     * lowers the amount to buy, which stays at one, and does nothing on a bought item for the same
     * reason as above
     */
    fun decreaseQuantity(item: ShoppingListItem) {
        if (item.isPurchased) return
        item.quantityNeeded.takeIf { it > 1 }?.let {
            updateItem(item.copy(quantityNeeded = it - 1))
        }
    }

    fun addItem(name: String, quantityNeeded: Double, unit: String) {
        viewModelScope.launch {
            repository.addItem(
                name = name,
                quantityNeeded = quantityNeeded,
                unit = unit,
            )
        }
    }

    fun updateItem(item: ShoppingListItem) {
        viewModelScope.launch {
            repository.updateItem(item)
        }
    }

    fun deleteItem(id: String) {
        viewModelScope.launch {
            repository.deleteItem(id)
        }
    }

    /**
     * removes the purchased items that are on the screen: with something typed in the search the list
     * shown is a subset, and what the user cannot see must not disappear
     */
    fun deletePurchasedItems() {
        viewModelScope.launch {
            repository.deleteItems(uiState.value.items.filter { it.isPurchased }.map { it.id })
        }
    }

    fun setItemPurchased(item: ShoppingListItem, quantity: Double, expirationDate: String?) {
        viewModelScope.launch { setItemPurchasedUseCase(item, quantity, expirationDate) }
    }

    /**
     * buys the items on the screen, following the same rule as the removal: the bulk action works on
     * the list the user is looking at, not on the whole account
     */
    fun setAllItemsPurchased() {
        viewModelScope.launch {
            uiState.value.items.filter { !it.isPurchased }.forEach {
                setItemPurchasedUseCase(it, it.quantityNeeded, null)
            }
        }
    }

    /**
     * schedules the shopping reminder, replacing the previous one
     * @param itemNames the names of the items to buy
     * @param reminderDate the date of the reminder
     */
    fun setReminder(itemNames: List<String>, reminderDate: LocalDateTime) {
        shoppingReminderNotifier.cancel()
        shoppingReminderNotifier.schedule(itemNames, reminderDate)
    }
}