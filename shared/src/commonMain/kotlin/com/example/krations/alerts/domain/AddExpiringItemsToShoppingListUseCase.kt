package com.example.krations.alerts.domain

import com.example.krations.alerts.domain.model.ExpiringItem
import com.example.krations.shoppinglist.domain.ShoppingListRepository
import com.example.krations.shoppinglist.domain.model.isAbout
import kotlinx.coroutines.flow.first
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn
import kotlin.time.Clock

/**
 * adds to the shopping list the products that are expiring or already expired
 */
class AddExpiringItemsToShoppingListUseCase(
    private val shoppingListRepository: ShoppingListRepository,
) {
    /**
     * adds one item for each product that needs replacement, skipping the products that are
     * already in the list. the quantity is the one of the first batch of the product
     * @param items the current expiring items
     */
    suspend operator fun invoke(items: List<ExpiringItem>) {
        val today = Clock.System.todayIn(TimeZone.currentSystemDefault())
        val listItems = shoppingListRepository.observeItems().first()

        items
            .filter { ExpirationRules.needsReplacement(it.expirationDate, today, it.expiryAlertDays) }
            .distinctBy { it.productId }
            .filterNot { expiring ->
                listItems.any { it.isAbout(expiring.productName, expiring.productId) }
            }
            .forEach {
                shoppingListRepository.addItem(
                    name = it.productName,
                    quantityNeeded = it.quantity,
                    unit = it.unit,
                    productId = it.productId,
                )
            }
    }
}