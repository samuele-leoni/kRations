package com.example.krations.inventory.domain.model

/**
 * how much of a product is left, with the label shown on the inventory badges
 */
enum class StockStatus(val label: String) {
    InStock("In Stock"),
    LowStock("Low\nStock"),
    OutOfStock("Out of\nStock"),
}

/**
 * puts the product in one of the stock statuses
 * @return OutOfStock when nothing is left, LowStock when the stock is under the minimum,
 * InStock otherwise
 */
fun Product.stockStatus(): StockStatus = when {
    stock <= 0.0 -> StockStatus.OutOfStock
    stock < minQuantity -> StockStatus.LowStock
    else -> StockStatus.InStock
}

/**
 * true for the statuses that have to be bought again, i.e. everything but InStock
 */
val StockStatus.needsRestock: Boolean
    get() = this != StockStatus.InStock
