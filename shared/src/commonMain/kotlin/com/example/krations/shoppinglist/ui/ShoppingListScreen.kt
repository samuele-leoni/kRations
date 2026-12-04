package com.example.krations.shoppinglist.ui

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
    // which bulk action is waiting for a confirmation, null when neither is
    var pendingBulkAction by remember { mutableStateOf<String?>(null) }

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
        onDeleteAllPurchased = { pendingBulkAction = BULK_DELETE },
        onPurchaseAll = { pendingBulkAction = BULK_PURCHASE },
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
    pendingBulkAction?.let { action ->
        val affected = if (action == BULK_PURCHASE) {
            uiState.items.count { !it.isPurchased }
        } else {
            uiState.items.count { it.isPurchased }
        }
        BulkActionDialog(
            title = if (action == BULK_PURCHASE) {
                "Mark the items on this list as bought?"
            } else {
                "Remove the bought items from this list?"
            },
            message = if (action == BULK_PURCHASE) {
                "$affected ${if (affected == 1) "item" else "items"} will be marked bought, and their " +
                    "quantity added back to the stock."
            } else {
                "$affected ${if (affected == 1) "item" else "items"} will be removed from the list."
            },
            confirmLabel = if (action == BULK_PURCHASE) "Mark as bought" else "Remove",
            onDismiss = { pendingBulkAction = null },
            onConfirm = {
                pendingBulkAction = null
                if (action == BULK_PURCHASE) {
                    viewModel.setAllItemsPurchased()
                } else {
                    viewModel.deletePurchasedItems()
                }
            },
        )
    }
}

/**
 * the confirmation asked before a bulk action on the list, which changes more than one row at a time
 * @param title the question
 * @param message how many rows are affected and what happens to them
 * @param confirmLabel the verb of the action being confirmed
 * @param onDismiss closes the dialog without doing anything
 * @param onConfirm runs the bulk action
 */
@Composable
private fun BulkActionDialog(
    title: String,
    message: String,
    confirmLabel: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(message) },
        confirmButton = { TextButton(onClick = onConfirm) { Text(confirmLabel) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

// which bulk action the dialog is confirming
private const val BULK_PURCHASE = "purchase"
private const val BULK_DELETE = "delete"