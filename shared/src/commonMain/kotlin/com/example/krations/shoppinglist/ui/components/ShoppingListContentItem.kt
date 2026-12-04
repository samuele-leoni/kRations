package com.example.krations.shoppinglist.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.composables.icons.materialsymbols.MaterialSymbols
import com.composables.icons.materialsymbols.rounded.Delete
import com.composables.icons.materialsymbols.rounded.Remove_shopping_cart
import com.composables.icons.materialsymbols.rounded.Shopping_cart_checkout
import com.example.krations.core.ui.components.AppCard
import com.example.krations.core.ui.components.SquareActionButton
import com.example.krations.core.ui.utils.formatQuantity
import com.example.krations.inventory.ui.common.QuantityStepper
import com.example.krations.shoppinglist.domain.model.ShoppingListItem

@Composable
fun ShoppingListContentItem(
    item: ShoppingListItem,
    onIncrease: () -> Unit,
    onDecrease: () -> Unit,
    onDelete: () -> Unit,
    onItemBought: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AppCard(
        modifier = modifier.fillMaxWidth(),
        // the rows already bought open nothing: the editor would let the amount of a completed
        // purchase be changed, and the list keeps what was bought as a record
        onClick = if (item.isPurchased) null else onClick,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = item.name,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (item.unit.isNotBlank()) {
                        Text(
                            text = " (${item.unit})",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }

                if (item.isPurchased) {
                    // a bought item is a record of what was picked up: the amount is shown, not
                    // stepped, and the only thing left to do with the row is remove it
                    Text(
                        text = item.quantityNeeded.formatQuantity(),
                        style = MaterialTheme.typography.bodyLarge,
                    )
                } else {
                    QuantityStepper(
                        value = item.quantityNeeded.formatQuantity(),
                        onDecrease = onDecrease,
                        onIncrease = onIncrease,
                    )
                }
            }

            if (item.isPurchased) {
                SquareActionButton(
                    icon = MaterialSymbols.Rounded.Delete,
                    contentDescription = "Remove from shopping list",
                    onClick = onDelete,
                )
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SquareActionButton(
                        icon = MaterialSymbols.Rounded.Remove_shopping_cart,
                        contentDescription = "Remove from shopping list",
                        onClick = onDelete,
                    )
                    SquareActionButton(
                        icon = MaterialSymbols.Rounded.Shopping_cart_checkout,
                        contentDescription = "Set as bought",
                        onClick = onItemBought,
                    )
                }
            }
        }
    }
}
