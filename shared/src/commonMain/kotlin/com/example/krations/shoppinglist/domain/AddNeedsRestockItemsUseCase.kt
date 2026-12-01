package com.example.krations.shoppinglist.domain

import com.example.krations.inventory.domain.ProductRepository
import com.example.krations.inventory.domain.model.needsRestock
import com.example.krations.inventory.domain.model.stockStatus
import com.example.krations.shoppinglist.domain.model.isAbout
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first

class AddNeedsRestockItemsUseCase(
    private val productRepository: ProductRepository,
    private val shoppingListRepository: ShoppingListRepository,
) {

    suspend operator fun invoke() {
        val missing = combine(
            productRepository.observeAllProducts(),
            shoppingListRepository.observeItems(),
        ) { products, items ->
            products
                .filter { it.stockStatus().needsRestock }
                .filterNot { product -> items.any { item -> item.isAbout(product.name, product.id) } }
        }
            .first()

        missing.forEach { product ->
            shoppingListRepository.addItem(
                name = product.name,
                quantityNeeded = RestockRules.quantity(product.minQuantity),
                unit = product.unit,
                productId = product.id,
            )
        }
    }
}
