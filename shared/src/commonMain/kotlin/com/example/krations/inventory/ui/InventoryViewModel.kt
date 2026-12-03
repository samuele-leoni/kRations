package com.example.krations.inventory.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.krations.alerts.domain.ExpirationRules
import com.example.krations.alerts.domain.ExpiringItemsRepository
import com.example.krations.core.state.STOP_TIMEOUT
import com.example.krations.inventory.domain.CategoryRepository
import com.example.krations.inventory.domain.ProductRepository
import com.example.krations.inventory.ui.state.InventoryUiState
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock.System.now

/**
 * the inventory screen state: the filters the user picks and the products, categories and expired
 * quantities that go with them
 * @param productRepository source of the filtered products
 * @param categoryRepository source of the categories shown in the filter row
 * @param expiringItemsRepository source of the expired quantities
 */
@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
class InventoryViewModel(
    productRepository: ProductRepository,
    categoryRepository: CategoryRepository,
    expiringItemsRepository: ExpiringItemsRepository,
) : ViewModel() {

    private val searchQuery = MutableStateFlow("")
    private val selectedCategoryIds = MutableStateFlow<Set<String>>(emptySet())
    private val uncategorizedSelected = MutableStateFlow(false)

    /**
     * expired quantity of each product, by product id
     */
    private val expiredQuantities = expiringItemsRepository.observeItems().map { items ->
        val today = now().toLocalDateTime(TimeZone.currentSystemDefault()).date
        items.filter {
            ExpirationRules.isExpired(it.expirationDate, today)
        }.groupBy { it.productId }
            .mapValues { (_, batches) -> batches.sumOf { it.quantity } }
    }

    /**
     * changes the text of the search field
     * @param query what was typed, trimmed before it reaches the query
     */
    fun onSearchQueryChange(query: String) {
        searchQuery.value = query
    }

    /**
     * adds or removes a category in the filter row, an empty selection means no category filter
     * @param categoryId the category tapped
     */
    fun onCategoryToggled(categoryId: String) {
        selectedCategoryIds.update { current ->
            if (categoryId in current) current - categoryId else current + categoryId
        }
    }

    /**
     * includes or drops the products that have no category
     */
    fun onUncategorizedToggled() {
        uncategorizedSelected.update { current -> !current }
    }

    /**
     * drops every filter, the row goes back to All
     */
    fun onFiltersCleared() {
        selectedCategoryIds.value = emptySet()
        uncategorizedSelected.value = false
    }

    /**
     * the products of the current selection, the text is debounced so typing does not restart the
     * query on every keystroke
     */
    private val products =
        combine(
            searchQuery,
            selectedCategoryIds,
            uncategorizedSelected
        ) { query, categoryIds, uncategorized ->
            Filters(query.trim(), categoryIds, uncategorized)
        }
            .debounce(TEXT_DEBOUNCE)
            .flatMapLatest { (query, categoryIds, uncategorized) ->
                productRepository.observeProducts(query, categoryIds, uncategorized)
            }

    /**
     * what the screen shows, rebuilt whenever a filter, a product, a category or an expired
     * quantity changes
     */
    val uiState: StateFlow<InventoryUiState> = combine(
        products,
        categoryRepository.observeCategories(),
        searchQuery,
        selectedCategoryIds,
        uncategorizedSelected,
    ) { items, categories, query, categoryIds, uncategorized ->
        InventoryUiState(
            products = items,
            categories = categories,
            searchQuery = query,
            selectedCategoryIds = categoryIds,
            uncategorizedSelected = uncategorized,
        )
    }.combine(expiredQuantities) { state, quantities ->
        state.copy(expiredQuantities = quantities)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT),
        initialValue = InventoryUiState(),
    )

    /**
     * the three filters folded into one value, so they are debounced and queried together
     */
    private data class Filters(
        val query: String,
        val categoryIds: Set<String>,
        val includeUncategorized: Boolean,
    )

    companion object {
        private val TEXT_DEBOUNCE = 300.milliseconds
    }
}
