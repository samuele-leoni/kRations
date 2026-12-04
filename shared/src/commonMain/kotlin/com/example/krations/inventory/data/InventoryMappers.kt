package com.example.krations.inventory.data

import com.example.krations.inventory.data.local.entity.CategoryEntity
import com.example.krations.inventory.data.local.entity.CategoryWithCount
import com.example.krations.inventory.data.local.entity.InventoryBatchEntity
import com.example.krations.inventory.data.local.entity.ProductWithStock
import com.example.krations.inventory.domain.model.Category
import com.example.krations.inventory.domain.model.CategorySummary
import com.example.krations.inventory.domain.model.InventoryBatch
import com.example.krations.inventory.domain.model.Product

/**
 * maps a product row and its aggregated quantities to the domain model: the stock is what the live
 * batches hold minus the batches that went past their expiration date, so an expired batch stops
 * counting as soon as the day arrives and the product falls to Low Stock or Out of Stock on its own
 */
fun ProductWithStock.toProduct(): Product = Product(
    id = product.id,
    name = product.name,
    description = product.description,
    unit = product.unit,
    iconName = product.iconName,
    categoryId = product.categoryId,
    minQuantity = product.minQuantity,
    expiryAlertDays = product.expiryAlertDays,
    stock = totalQuantity - expiredQuantity,
    expiredStock = expiredQuantity,
)

/**
 * maps a category row to the domain model, dropping ownership and audit columns
 */
fun CategoryEntity.toCategory(): Category = Category(
    id = id,
    name = name,
    iconName = iconName,
)

/**
 * maps a category row and the number of its live products to the domain model
 */
fun CategoryWithCount.toSummary(): CategorySummary =
    CategorySummary(
        category = category.toCategory(),
        productCount = productCount.toInt(),
    )

/**
 * maps a batch row to the domain model, dropping ownership and audit columns
 */
fun InventoryBatchEntity.toBatch(): InventoryBatch = InventoryBatch(
    id = id,
    productId = productId,
    quantity = quantity,
    expirationDate = expirationDate,
)
