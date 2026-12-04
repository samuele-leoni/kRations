package com.example.krations.inventory.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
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
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

/**
 * the inventory screen state: the filters the user picks and the products and categories that go
 * with them
 * @param productRepository source of the filtered products, each carrying its usable stock
 * @param categoryRepository source of the categories shown in the filter row
 */
@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
class InventoryViewModel(
    productRepository: ProductRepository,
    categoryRepository: CategoryRepository,
) : ViewModel() {

    private val searchQuery = MutableStateFlow("")
    private val selectedCategoryIds = MutableStateFlow<Set<String>>(emptySet())
    private val uncategorizedSelected = MutableStateFlow(false)
    private val unusableOnly = MutableStateFlow(false)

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
     * shows only the products holding a batch that went past its expiration date, the ones that are
     * not usable anymore even though the stock is still on the books
     */
    fun onUnusableToggled() {
        unusableOnly.update { current -> !current }
    }

    /**
     * drops every filter, the row goes back to All
     */
    fun onFiltersCleared() {
        selectedCategoryIds.value = emptySet()
        uncategorizedSelected.value = false
        unusableOnly.value = false
    }

    /**
     * the filters as one value, so the chips and the list read the same selection
     */
    private val filters = combine(
        searchQuery,
        selectedCategoryIds,
        uncategorizedSelected,
        unusableOnly,
    ) { query, categoryIds, uncategorized, unusable ->
        Filters(query.trim(), categoryIds, uncategorized, unusable)
    }

    /**
     * the products of the current selection, the text is debounced so typing does not restart the
     * query on every keystroke
     */
    private val products = filters
        .debounce(TEXT_DEBOUNCE)
        .flatMapLatest { filter ->
            productRepository.observeProducts(
                query = filter.query,
                categoryIds = filter.categoryIds,
                includeUncategorized = filter.includeUncategorized,
                unusableOnly = filter.unusable,
            )
        }

    /**
     * what the screen shows, rebuilt whenever a filter, a product or a category changes
     */
    val uiState: StateFlow<InventoryUiState> = combine(
        products,
        categoryRepository.observeCategories(),
        filters,
    ) { items, categories, filter ->
        InventoryUiState(
            products = items,
            categories = categories,
            searchQuery = filter.query,
            selectedCategoryIds = filter.categoryIds,
            uncategorizedSelected = filter.includeUncategorized,
            unusableOnly = filter.unusable,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT),
        initialValue = InventoryUiState(),
    )

    /**
     * the filters folded into one value, so they are debounced and queried together
     */
    private data class Filters(
        val query: String,
        val categoryIds: Set<String>,
        val includeUncategorized: Boolean,
        val unusable: Boolean,
    )

    companion object {
        private val TEXT_DEBOUNCE = 300.milliseconds
    }
}
