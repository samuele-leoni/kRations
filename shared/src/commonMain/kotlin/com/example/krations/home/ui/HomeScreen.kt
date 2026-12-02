package com.example.krations.home.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun HomeScreen(
    onAddProduct: () -> Unit,
    onEditProduct: (String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    MaterialTheme {
        HomeContent(
            modifier = modifier,
            uiState = uiState,
            onAddProduct = onAddProduct,
            onEditProduct = onEditProduct,
            onAddToShoppingList = viewModel::onAddToShoppingList,
            onDeleteBatch = viewModel::onDeleteBatch,
        )
    }
}
