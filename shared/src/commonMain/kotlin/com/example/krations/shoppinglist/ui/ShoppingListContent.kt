package com.example.krations.shoppinglist.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeContentPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.composables.icons.materialsymbols.MaterialSymbols
import com.composables.icons.materialsymbols.rounded.Add
import com.composables.icons.materialsymbols.rounded.Alarm
import com.example.krations.core.ui.components.AppChip
import com.example.krations.core.ui.components.EmptyMessage
import com.example.krations.core.ui.components.SearchField
import com.example.krations.core.ui.components.SquareActionButton
import com.example.krations.core.ui.components.WideActionButton
import com.example.krations.shoppinglist.domain.model.ShoppingListItem
import com.example.krations.shoppinglist.ui.components.ShoppingListContentItem
import com.example.krations.shoppinglist.ui.state.ShoppingListTab
import com.example.krations.shoppinglist.ui.state.ShoppingListUiState

@Composable
fun ShoppingListContent(
    uiState: ShoppingListUiState,
    onTabSelected: (ShoppingListTab) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onIncrease: (ShoppingListItem) -> Unit,
    onDecrease: (ShoppingListItem) -> Unit,
    onDelete: (String) -> Unit,
    onItemBought: (ShoppingListItem) -> Unit,
    onItemClick: (ShoppingListItem) -> Unit,
    onAddClick: () -> Unit,
    onDeleteAllPurchased: () -> Unit,
    onPurchaseAll: () -> Unit,
    onReminderClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val emptyMessage = when {
        uiState.searchQuery.isNotBlank() -> "No items found"
        uiState.selectedTab == ShoppingListTab.Purchased -> "No purchased items"
        else -> "Add some items to your shopping list"
    }
    val hasItems = uiState.items.isNotEmpty()

    Column(
        modifier = modifier
            .fillMaxSize()
            .safeContentPadding()
            .imePadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        ) {
            ShoppingListTab.entries.forEach { tab ->
                AppChip(
                    label = tab.label,
                    selected = uiState.selectedTab == tab,
                    onClick = { onTabSelected(tab) },
                )
            }
        }

        SearchField(
            query = uiState.searchQuery,
            onQueryChange = onSearchQueryChange,
            placeholder = "Search Shopping List",
            modifier = Modifier.padding(horizontal = 16.dp),
        )

        if (hasItems) {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(uiState.items, key = { item -> item.id }) { item ->
                    ShoppingListContentItem(
                        item = item,
                        onIncrease = { onIncrease(item) },
                        onDecrease = { onDecrease(item) },
                        onDelete = { onDelete(item.id) },
                        onItemBought = { onItemBought(item) },
                        onClick = { onItemClick(item) },
                    )
                }
            }
        } else {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                EmptyMessage(emptyMessage)
            }
        }

        ShoppingListActions(
            tab = uiState.selectedTab,
            hasItems = hasItems,
            onAddClick = onAddClick,
            onReminderClick = onReminderClick,
            onPurchaseAll = onPurchaseAll,
            onDeleteAllPurchased = onDeleteAllPurchased,
        )
    }
}

@Composable
private fun ShoppingListActions(
    tab: ShoppingListTab,
    hasItems: Boolean,
    onAddClick: () -> Unit,
    onReminderClick: () -> Unit,
    onPurchaseAll: () -> Unit,
    onDeleteAllPurchased: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (tab == ShoppingListTab.ToBuy) {
            SquareActionButton(
                icon = MaterialSymbols.Rounded.Add,
                contentDescription = "Add new item to the list",
                onClick = onAddClick,
            )

            if (hasItems) {
                SquareActionButton(
                    icon = MaterialSymbols.Rounded.Alarm,
                    contentDescription = "Set a shopping reminder",
                    onClick = onReminderClick,
                )
            }

            WideActionButton(
                text = "Purchase All",
                onClick = onPurchaseAll,
                modifier = Modifier.weight(1f),
                enabled = hasItems,
            )
        } else if (hasItems) {
            WideActionButton(
                text = "Delete All",
                onClick = onDeleteAllPurchased,
                modifier = Modifier.weight(1f),
            )
        }
    }
}
