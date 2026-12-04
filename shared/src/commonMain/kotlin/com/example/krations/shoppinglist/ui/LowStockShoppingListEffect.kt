package com.example.krations.shoppinglist.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import com.example.krations.inventory.domain.ProductRepository
import com.example.krations.inventory.domain.model.needsRestock
import com.example.krations.inventory.domain.model.stockStatus
import com.example.krations.shoppinglist.domain.AddNeedsRestockItemsUseCase
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.map
import org.koin.compose.koinInject

/**
 * keeps the shopping list fed with the products that need restocking
 *
 * The check follows the inventory instead of running once at startup: at startup the session is not
 * restored yet, so the very first read of the products is empty and nothing would ever be added. A
 * product that drops under its minimum while the app is open lands on the list by itself a moment
 * later, which is also what the Unusable and low stock badges do on the other screens.
 */
@OptIn(FlowPreview::class)
@Composable
fun LowStockShoppingListEffect() {
    val productRepository = koinInject<ProductRepository>()
    val addNeedsRestockItems = koinInject<AddNeedsRestockItemsUseCase>()

    LaunchedEffect(Unit) {
        productRepository.observeAllProducts()
            .map { products -> products.any { it.stockStatus().needsRestock } }
            .debounce(RESTOCK_DEBOUNCE)
            .collect { anythingNeedsRestock ->
                if (anythingNeedsRestock) addNeedsRestockItems()
            }
    }
}

// how long the inventory stays still before the list is fed, so a burst of edits queues once
private val RESTOCK_DEBOUNCE = 1200.milliseconds
