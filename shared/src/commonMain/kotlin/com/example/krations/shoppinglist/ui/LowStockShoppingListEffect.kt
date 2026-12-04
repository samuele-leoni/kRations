package com.example.krations.shoppinglist.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import com.example.krations.shoppinglist.domain.AddNeedsRestockItemsUseCase
import org.koin.compose.koinInject

/**
 * puts the products needing restock on the shopping list once, when the app starts
 */
@Composable
fun LowStockShoppingListEffect() {
    val addNeedsRestockItems = koinInject<AddNeedsRestockItemsUseCase>()

    LaunchedEffect(Unit) {
        addNeedsRestockItems()
    }
}
