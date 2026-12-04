package com.example.krations.shoppinglist.ui.state

import com.example.krations.shoppinglist.domain.model.ShoppingListItem

data class ShoppingListUiState (
    val items: List<ShoppingListItem> = emptyList(),
    /**
     * what a reminder can be set on: everything still to buy, no matter which tab is open or what
     * is typed in the search, because the filter of a list must not decide what gets notified
     */
    val reminderItems: List<ShoppingListItem> = emptyList(),
    val selectedTab: ShoppingListTab = ShoppingListTab.ToBuy,
    val searchQuery: String = "",
)