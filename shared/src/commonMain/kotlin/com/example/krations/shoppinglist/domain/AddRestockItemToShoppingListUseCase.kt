package com.example.krations.shoppinglist.domain

import com.example.krations.shoppinglist.domain.model.isAbout
import kotlinx.coroutines.flow.first

class AddRestockItemToShoppingListUseCase(
    private val shoppingListRepository: ShoppingListRepository,
) {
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
