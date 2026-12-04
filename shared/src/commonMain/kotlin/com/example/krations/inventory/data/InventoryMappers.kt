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
 * maps a product row and its aggregated quantity to the domain model, stock comes from the sum of
 * the live batches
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
    stock = totalQuantity,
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
