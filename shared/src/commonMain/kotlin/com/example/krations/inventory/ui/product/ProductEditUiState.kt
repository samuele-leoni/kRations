package com.example.krations.inventory.ui.product

import com.example.krations.inventory.domain.model.Category

/**
 * the units a product can be measured in, the first one is the default of a new product
 */
val productUnits = listOf(
    "Liters",
    "Milliliters",
    "Grams",
    "Kilograms",
    "Pieces",
    "Boxes",
    "Bottles",
    "Cans",
    "Packs",
    "Dozen",
)

/**
 * a batch while it is being edited: batchId is null until the batch has been saved, and the
 * quantity is a whole number because the editor only steps by one
 */
data class BatchDraft(
    val batchId: String? = null,
    // a Double like the stored quantity, so a batch that already holds fractions is not rounded away
    // when the product is saved; the stepper still moves it by one
    val quantity: Double = 1.0,
    val expirationDate: String? = null,
)

/**
 * the product editor form, the batches listed here are the stock of the product
 * @param isCreate true while adding a product, false while editing one
 * @param expiryAlertDays how many days before expiration the batch starts alerting
 * @param batches the batches as they are being edited, not necessarily saved yet
 */
data class ProductEditUiState(
    val isCreate: Boolean = true,
    val name: String = "",
    val unit: String = productUnits.first(),
    val categoryId: String? = null,
    val minQuantity: Double = 0.0,
    val expiryAlertDays: Int = 7,
    val categories: List<Category> = emptyList(),
    val batches: List<BatchDraft> = emptyList(),
    val isLoading: Boolean = false,
) {
    /**
     * the name is the only field a product cannot be saved without
     */
    val canSave: Boolean get() = name.isNotBlank() && !isLoading
}
