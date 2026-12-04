package com.example.krations.inventory.ui.product

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.krations.core.state.STOP_TIMEOUT
import com.example.krations.inventory.domain.CategoryRepository
import com.example.krations.inventory.domain.InventoryBatchRepository
import com.example.krations.inventory.domain.ProductRepository
import com.example.krations.inventory.domain.model.InventoryBatch
import com.example.krations.inventory.domain.model.Product
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * the product editor: one form for a new product and for an existing one, plus the batches that
 * make up its stock
 * @param productRepository reads and writes the product itself
 * @param batchRepository reads and writes the batches of the product
 * @param categoryRepository source of the categories offered by the picker
 */
class ProductEditViewModel(
    private val productRepository: ProductRepository,
    private val batchRepository: InventoryBatchRepository,
    categoryRepository: CategoryRepository,
) : ViewModel() {

    private val draft = MutableStateFlow(ProductEditUiState())

    private var loadedProduct: Product? = null
    private var storedQuantities: Map<String, Double> = emptyMap()
    private var storedExpirationDates: Map<String, String?> = emptyMap()

    private val backEvents = Channel<Unit>(Channel.CONFLATED)

    /**
     * tells the screen to go back, sent after a save or a delete went through
     */
    val navigateBackEvent = backEvents.receiveAsFlow()

    /**
     * what the editor shows: the draft of the product with the categories to choose from
     */
    val uiState: StateFlow<ProductEditUiState> =
        combine(draft, categoryRepository.observeCategories()) { state, categories ->
            state.copy(categories = categories)
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT),
            initialValue = ProductEditUiState(),
        )

    /**
     * fills the form with a product, or with an empty one when there is no id
     * @param productId the product to edit, null when adding a product
     */
    fun load(productId: String?) {
        // opening the category editor on top of the product editor and coming back calls this again
        // on the same view model: the product already loaded keeps the form as the user left it. The
        // create route is never skipped, it always starts from an empty form.
        if (productId != null && loadedProduct?.id == productId) {
            // the form stays as it is, but what is stored is read again: after a first visit that
            // ended with a save, the values kept here are the ones of the opening, and comparing the
            // next writes against them makes the second edit of the same field look like no change
            // and drop it
            refreshStoredValues(productId)
            return
        }

        while (backEvents.tryReceive().isSuccess) {
            // A back event queued but never consumed must not pop the screen we are opening now.
        }

        // One view model backs both the AddProduct and the EditProduct route, and the fields render
        // before the reads below complete: without dropping the previous product here, Save or
        // Delete pressed during that window would write to the product of the screen that was open
        // before instead of the one the user is looking at now.
        loadedProduct = null
        storedQuantities = emptyMap()
        storedExpirationDates = emptyMap()
        draft.value = ProductEditUiState(isCreate = productId == null, isLoading = true)

        viewModelScope.launch {
            val product = productId?.let { productRepository.getProduct(it) }
            val batches = productId?.let { batchRepository.observeBatches(it).first() }.orEmpty()
            storedExpirationDates = batches.associate { it.id to it.expirationDate }

            loadedProduct = product
            storedQuantities = batches.associate { it.id to it.quantity }

            draft.value = if (product == null) {
                ProductEditUiState(isCreate = true)
            } else {
                ProductEditUiState(
                    isCreate = false,
                    name = product.name,
                    unit = product.unit,
                    categoryId = product.categoryId,
                    minQuantity = product.minQuantity,
                    expiryAlertDays = product.expiryAlertDays,
                    batches = batches.map { it.asDraft() },
                )
            }
        }
    }

    /**
     * re-reads what is stored for the product shown in the form without touching the form itself
     * @param productId the product open on the screen
     */
    private fun refreshStoredValues(productId: String) {
        viewModelScope.launch {
            val batches = batchRepository.observeBatches(productId).first()
            storedQuantities = batches.associate { it.id to it.quantity }
            storedExpirationDates = batches.associate { it.id to it.expirationDate }
            loadedProduct = productRepository.getProduct(productId) ?: loadedProduct
        }
    }

    fun onNameChange(value: String) {
        draft.value = draft.value.copy(name = value)
    }

    fun onUnitChange(value: String) {
        draft.value = draft.value.copy(unit = value)
    }

    fun onCategoryChange(value: String?) {
        draft.value = draft.value.copy(categoryId = value)
    }

    /**
     * changes the quantity under which the product counts as low, never below zero
     * @param value the new minimum
     */
    fun onMinQuantityChange(value: Double) {
        draft.value = draft.value.copy(minQuantity = value.coerceAtLeast(0.0))
    }

    /**
     * changes how many days before expiration a batch starts alerting, never below zero
     * @param value the new number of days
     */
    fun onExpiryAlertDaysChange(value: Int) {
        draft.value = draft.value.copy(expiryAlertDays = value.coerceAtLeast(0))
    }

    /**
     * appends an empty batch row to the form
     */
    fun addBatch() {
        draft.value = draft.value.copy(batches = draft.value.batches + BatchDraft())
    }

    /**
     * steps the quantity of one batch, never below zero
     * @param index the row in the form, not the stored batch
     * @param delta how much to add or remove
     */
    fun onBatchQuantityChange(index: Int, delta: Int) {
        updateBatchAt(index) { it.copy(quantity = (it.quantity + delta).coerceAtLeast(0.0)) }
    }

    fun onBatchExpirationChange(index: Int, expirationDate: String?) {
        updateBatchAt(index) { it.copy(expirationDate = expirationDate) }
    }

    /**
     * writes the product and then its batches, a new product needs its id before the batches can
     * be attached to it
     */
    fun save() {
        val state = draft.value
        if (!state.canSave) return
        val name = state.name.trim()

        viewModelScope.launch {
            val existing = loadedProduct
            val productId = if (existing == null) {
                productRepository.addProduct(
                    name = name,
                    description = null,
                    unit = state.unit,
                    categoryId = state.categoryId,
                    minQuantity = state.minQuantity,
                    expiryAlertDays = state.expiryAlertDays,
                )
            } else {
                productRepository.updateProduct(
                    existing.copy(
                        name = name,
                        unit = state.unit,
                        categoryId = state.categoryId,
                        minQuantity = state.minQuantity,
                        expiryAlertDays = state.expiryAlertDays,
                    ),
                )
                existing.id
            }

            state.batches.forEach { batch -> applyBatch(productId, batch) }

            backEvents.trySend(Unit)
        }
    }

    /**
     * soft deletes the product; its batches are left in the database, they stop showing because
     * the product they belong to is gone
     */
    fun delete() {
        val id = loadedProduct?.id ?: return
        viewModelScope.launch {
            productRepository.deleteProduct(id)
            backEvents.trySend(Unit)
        }
    }

    /**
     * writes one form batch into the stock: a new batch only if it holds quantity, a stored batch
     * emptied to zero is deleted, and an existing one changes only the field that moved
     * @param productId the product owning the batch
     * @param batch the batch as it is in the form
     */
    private suspend fun applyBatch(productId: String, batch: BatchDraft) {
        val storedId = batch.batchId
        if (storedId == null) {
            if (batch.quantity > 0.0) {
                batchRepository.addBatch(productId, batch.quantity, batch.expirationDate)
            }
            return
        }

        if (batch.quantity == 0.0) {
            batchRepository.deleteBatch(storedId)
            return
        }

        if (storedQuantities[storedId] != batch.quantity) {
            batchRepository.setQuantity(storedId, batch.quantity)
        }

        if (storedExpirationDates[storedId] != batch.expirationDate) {
            batchRepository.updateBatchExpirationDate(storedId, batch.expirationDate)
        }
    }

    private inline fun updateBatchAt(index: Int, change: (BatchDraft) -> BatchDraft) {
        val batches = draft.value.batches
        if (index !in batches.indices) return
        draft.value = draft.value.copy(batches = batches.toMutableList().also { it[index] = change(it[index]) })
    }

    /**
     * reads a stored batch as a row of the form, keeping its fractions so opening a product and
     * saving it again does not rewrite its stock
     */
    private fun InventoryBatch.asDraft(): BatchDraft =
        BatchDraft(batchId = id, quantity = quantity, expirationDate = expirationDate)
}
