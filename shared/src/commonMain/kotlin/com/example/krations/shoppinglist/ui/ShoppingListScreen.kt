package com.example.krations.shoppinglist.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.krations.shoppinglist.domain.model.ShoppingListItem
import com.example.krations.shoppinglist.ui.components.ShoppingListItemDetail
import com.example.krations.shoppinglist.ui.components.ShoppingListItemPurchase
import com.example.krations.shoppinglist.ui.components.ShoppingListReminder
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun ShoppingListScreen(
    modifier: Modifier = Modifier,
    viewModel: ShoppingListViewModel = koinViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var showSheet by remember { mutableStateOf(false) }
    var editingItem by remember { mutableStateOf<ShoppingListItem?>(null) }
    var purchasingItem by remember { mutableStateOf<ShoppingListItem?>(null) }
    var showReminderSheet by remember { mutableStateOf(false) }

    ShoppingListContent(
        modifier = modifier,
        uiState = uiState,
        onTabSelected = viewModel::onTabSelected,
        onSearchQueryChange = viewModel::onSearchQueryChange,
        onIncrease = viewModel::increaseQuantity,
        onDecrease = viewModel::decreaseQuantity,
        onDelete = viewModel::deleteItem,
        onAddClick = { editingItem = null; showSheet = true },
        onItemClick = { editingItem = it; showSheet = true },
        onItemBought = { purchasingItem = it },
        onDeleteAllPurchased = viewModel::deletePurchasedItems,
        onPurchaseAll = viewModel::setAllItemsPurchased,
        onReminderClick = { showReminderSheet = true }
    )
    if (showSheet) {
        ShoppingListItemDetail(
            initialItem = editingItem,
            onDismiss = { showSheet = false },
            onSave = { name, quantity, unit ->
                editingItem?.let {
                    viewModel.updateItem(it.copy(name = name, quantityNeeded = quantity, unit = unit))
                } ?: viewModel.addItem(name, quantity, unit)
                showSheet = false
            },
        )
    }
    purchasingItem?.let { item ->
        ShoppingListItemPurchase(
            item = item,
            onDismiss = { purchasingItem = null },
            onConfirm = { quantity, expirationDate ->
                viewModel.setItemPurchased(item, quantity, expirationDate)
                purchasingItem = null
            },
        )
    }
    if (showReminderSheet) {
        ShoppingListReminder(
            items = uiState.reminderItems,
            onDismiss = { showReminderSheet = false },
            onConfirm = { itemNames, reminderDate ->
                viewModel.setReminder(itemNames, reminderDate)
                showReminderSheet = false
            },
        )
    }
}