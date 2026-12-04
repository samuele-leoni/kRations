package com.example.krations.home.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeContentPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.composables.icons.materialsymbols.MaterialSymbols
import com.composables.icons.materialsymbols.rounded.Add_shopping_cart
import com.example.krations.alerts.domain.ExpirationRules
import com.example.krations.alerts.domain.model.ExpiringItem
import com.example.krations.alerts.domain.model.LowStockItem
import com.example.krations.core.ui.components.AppCard
import com.example.krations.core.ui.components.EmptyMessage
import com.example.krations.core.ui.components.SectionTitle
import com.example.krations.core.ui.components.SquareActionButton
import com.example.krations.core.ui.utils.formatExpirationLabel
import com.example.krations.core.ui.utils.formatQuantity
import com.example.krations.home.ui.state.HomeUiState
import com.example.krations.inventory.ui.common.AddProductButton
import com.example.krations.inventory.ui.common.inventoryIcon
import kotlin.time.Clock
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.todayIn

/**
 * the home screen: a carousel of the batches that need replacing, then the products running low,
 * and a button to add a product; deleting an expired batch is always confirmed first
 * @param onEditProduct opens the product editor, receives the product id of the tapped card
 * @param onDeleteBatch deletes an expired batch once confirmed in the dialog
 */
@Composable
@Preview(name = "Home", showBackground = true)
fun HomeContent(
    modifier: Modifier = Modifier,
    uiState: HomeUiState = previewHomeUiState(),
    onAddProduct: () -> Unit = {},
    onEditProduct: (String) -> Unit = {},
    onAddToShoppingList: (LowStockItem) -> Unit = {},
    onDeleteBatch: (String) -> Unit = {},
) {
    var batchToDelete by remember { mutableStateOf<ExpiringItem?>(null) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .safeContentPadding()
            .imePadding(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 88.dp),
        ) {
            ExpiringSoonSection(
                items = uiState.expiringItems,
                onEditProduct = onEditProduct,
                onDelete = { item -> batchToDelete = item },
            )

            LowStockSection(
                items = uiState.lowStockItems,
                onEditProduct = onEditProduct,
                onAddToShoppingList = onAddToShoppingList,
            )
        }

        AddProductButton(
            onClick = onAddProduct,
            modifier = Modifier.align(Alignment.BottomEnd).padding(24.dp),
        )
    }

    batchToDelete?.let { item ->
        AlertDialog(
            onDismissRequest = { batchToDelete = null },
            title = { Text("Delete this batch?") },
            text = {
                Text(
                    "${item.quantity.formatQuantity()} ${item.unit} of ${item.productName} will be removed " +
                        "from your inventory.",
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        batchToDelete = null
                        onDeleteBatch(item.batchId)
                    },
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { batchToDelete = null }) {
                    Text("Cancel")
                }
            },
        )
    }
}

/**
 * the expiring carousel; only batches that are already expired or expiring within their alert window
 * reach here, already sorted by expiration date, and only the expired ones offer a delete button
 * @param items the batches to show, most urgent first
 */
@Composable
private fun ExpiringSoonSection(
    items: List<ExpiringItem>,
    onEditProduct: (String) -> Unit,
    onDelete: (ExpiringItem) -> Unit,
) {
    val today = Clock.System.todayIn(TimeZone.currentSystemDefault())

    SectionTitle("Expiring Soon")

    if (items.isEmpty()) {
        EmptySectionMessage("Nothing is expiring soon", Modifier.height(EXPIRING_CARD_HEIGHT))
        return
    }

    LazyRow(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(items, key = { item -> item.batchId }) { item ->
            val daysLeft = daysLeft(item.expirationDate, today)

            ExpiringCard(
                productName = item.productName,
                expirationLabel = item.expirationDate.toString().formatExpirationLabel(),
                daysLeftLabel = daysLeftLabel(daysLeft),
                expired = ExpirationRules.isExpired(item.expirationDate, today),
                onOpenProduct = { onEditProduct(item.productId) },
                onDelete = { onDelete(item) },
            )
        }
    }
}

/**
 * one card of the expiring carousel: icon, product name, how long is left, and the delete button
 * when the batch is already expired
 */
@Composable
private fun ExpiringCard(
    productName: String,
    expirationLabel: String,
    daysLeftLabel: String,
    expired: Boolean,
    onOpenProduct: () -> Unit,
    onDelete: () -> Unit,
) {
    AppCard(
        modifier = Modifier
            .fillMaxWidth(CARD_WIDTH_FRACTION)
            .height(EXPIRING_CARD_HEIGHT),
        onClick = onOpenProduct,
    ) {
        Column(
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = productName,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = expirationLabel,
                style = MaterialTheme.typography.bodyMedium,
                color = if (expired) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                fontWeight = if (expired) FontWeight.Bold else FontWeight.Normal,
            )
            Text(
                text = daysLeftLabel.uppercase(),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            if (expired) {
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = onDelete,
                    colors = ButtonDefaults.filledTonalButtonColors(),
                ) {
                    Text("Delete batch")
                }
            }
        }
    }
}

/**
 * the list of the products under their minimum quantity, each with a shortcut to restock it
 */
@Composable
private fun LowStockSection(
    items: List<LowStockItem>,
    onEditProduct: (String) -> Unit,
    onAddToShoppingList: (LowStockItem) -> Unit,
) {
    SectionTitle("Low Stock Warning")

    if (items.isEmpty()) {
        EmptySectionMessage("No products are running low")
        return
    }

    Column {
        items.forEach { item ->
            AppCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                onClick = { onEditProduct(item.productId) },
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Icon(
                        imageVector = inventoryIcon(item.iconName),
                        contentDescription = null,
                        modifier = Modifier.size(32.dp),
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = item.productName,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "(${item.stock.formatQuantity()} ${item.unit} left)",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    SquareActionButton(
                        icon = MaterialSymbols.Rounded.Add_shopping_cart,
                        contentDescription = "Add ${item.productName} to the shopping list",
                        onClick = { onAddToShoppingList(item) },
                    )
                }
            }
        }
    }
}

/**
 * placeholder centered in place of a section that has nothing to list
 * @param text the message to display
 * @param modifier pass a fixed height to keep the space of the content it replaces
 */
@Composable
private fun EmptySectionMessage(text: String, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center,
    ) {
        EmptyMessage(text)
    }
}

@Composable
@Preview(name = "Home, nothing to show", showBackground = true)
private fun HomeContentEmptyPreview() {
    HomeContent(uiState = HomeUiState())
}

/**
 * returns the distance in days between today and the expiration, negative once the batch is expired
 * @param expiration the expiration date of the batch
 * @param today the current date
 * @return the day difference, 0 when the batch expires today
 */
private fun daysLeft(expiration: LocalDate, today: LocalDate): Long =
    expiration.toEpochDays() - today.toEpochDays()

/**
 * returns the caption shown under an expiring card, derived from the day difference
 * @param daysLeft the day difference from [daysLeft]
 * @return Expired, Today, 1 day left or n days left
 */
private fun daysLeftLabel(daysLeft: Long): String = when {
    daysLeft < 0L -> "Expired"
    daysLeft == 0L -> "Today"
    daysLeft == 1L -> "1 day left"
    else -> "$daysLeft days left"
}

/**
 * width of an expiring card as a fraction of the screen, small enough that the next card peeks in
 * at the right edge to hint that the carousel scrolls
 */
private const val CARD_WIDTH_FRACTION = 0.62f

/**
 * height shared by every expiring card and by the empty placeholder, so the section does not jump
 * when there is nothing expiring
 */
private val EXPIRING_CARD_HEIGHT = 176.dp

private fun previewHomeUiState(): HomeUiState {
    val today = Clock.System.todayIn(TimeZone.currentSystemDefault())

    return HomeUiState(
        expiringItems = listOf(
            ExpiringItem(
                batchId = "batch-1",
                productId = "product-rice",
                productName = "Rice",
                unit = "kg",
                quantity = 2.0,
                expirationDate = today.plus(1, DateTimeUnit.DAY),
                expiryAlertDays = 7,
            ),
            ExpiringItem(
                batchId = "batch-2",
                productId = "product-yogurt",
                productName = "Greek Yogurt",
                unit = "g",
                quantity = 400.0,
                expirationDate = today.plus(3, DateTimeUnit.DAY),
                expiryAlertDays = 7,
            ),
            ExpiringItem(
                batchId = "batch-3",
                productId = "product-milk",
                productName = "Milk",
                unit = "l",
                quantity = 0.5,
                expirationDate = today.minus(2, DateTimeUnit.DAY),
                expiryAlertDays = 7,
            ),
        ),
        lowStockItems = listOf(
            LowStockItem(
                productId = "product-coffee",
                productName = "Coffee Beans",
                unit = "kg",
                stock = 1.0,
                minQuantity = 2.0,
                iconName = "coffee_maker",
            ),
            LowStockItem(
                productId = "product-oil",
                productName = "Olive Oil",
                unit = "bottle",
                stock = 1.0,
                minQuantity = 3.0,
                iconName = "water_drop",
            ),
            LowStockItem(
                productId = "product-rice",
                productName = "Brown Rice",
                unit = "kg",
                stock = 0.5,
                minQuantity = 2.0,
                iconName = "rice_bowl",
            ),
        ),
    )
}
