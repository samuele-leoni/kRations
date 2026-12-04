package com.example.krations.shoppinglist.domain

import com.example.krations.shoppinglist.domain.model.isAbout
import kotlinx.coroutines.flow.first

/**
 * adds to the shopping list the product behind a low stock item
 */
class AddRestockItemToShoppingListUseCase(
    private val shoppingListRepository: ShoppingListRepository,
) {
    /**
     * adds the product, doing nothing when it is already on the list, matched by id or by name
     * @param productName the name of the product
     * @param unit the unit the quantity is counted in
     * @param minQuantity the minimum quantity of the product, used to compute the quantity to buy
     * @param productId the id of the product, null when it is not in the inventory
     */
    suspend operator fun invoke(
        productName: String,
        unit: String,
        minQuantity: Double,
        productId: String?,
    ) {
        val items = shoppingListRepository.observeItems().first()
        if (items.any { item -> item.isAbout(productName, productId) }) return

        shoppingListRepository.addItem(
            name = productName,
            quantityNeeded = RestockRules.quantity(minQuantity),
            unit = unit,
            productId = productId,
        )
    }
}
