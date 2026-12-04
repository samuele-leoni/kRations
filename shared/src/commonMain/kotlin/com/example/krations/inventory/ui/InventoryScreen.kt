package com.example.krations.inventory.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.koin.compose.viewmodel.koinViewModel

/**
 * the inventory tab, hosts [InventoryContent] with the filters held by [InventoryViewModel]
 */
@Composable
fun InventoryScreen(
    onAddProduct: () -> Unit,
    onEditProduct: (String) -> Unit,
    onManageCategories: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: InventoryViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    MaterialTheme {
        InventoryContent(
            modifier = modifier,
            uiState = uiState,
            onSearchQueryChange = viewModel::onSearchQueryChange,
            onCategoryToggled = viewModel::onCategoryToggled,
            onUncategorizedToggled = viewModel::onUncategorizedToggled,
            onUnusableToggled = viewModel::onUnusableToggled,
            onFiltersCleared = viewModel::onFiltersCleared,
            onAddProduct = onAddProduct,
            onEditProduct = onEditProduct,
            onManageCategories = onManageCategories,
        )
    }
}
