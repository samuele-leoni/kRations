package com.example.krations.home.ui

import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.paddingFromBaseline
import androidx.compose.foundation.layout.safeContentPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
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

@Composable
private fun ExpiringCard(
    productName: String,
    expirationLabel: String,
    daysLeftLabel: String,
    expired: Boolean,
    onOpenProduct: () -> Unit,
    onDelete: () -> Unit,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth(CARD_WIDTH_FRACTION)
            .height(EXPIRING_CARD_HEIGHT)
            .clickable(onClick = onOpenProduct),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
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
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .clickable { onEditProduct(item.productId) },
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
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
                        modifier = Modifier.size(28.dp),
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
                    FilledIconButton(
                        onClick = { onAddToShoppingList(item) },
                        modifier = Modifier.size(40.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        ),
                    ) {
                        Icon(
                            imageVector = MaterialSymbols.Rounded.Add_shopping_cart,
                            contentDescription = "Add ${item.productName} to the shopping list",
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleLarge,
        modifier = Modifier
            .fillMaxWidth()
            .paddingFromBaseline(top = 40.dp, bottom = 12.dp)
            .padding(horizontal = 16.dp),
    )
}

@Composable
private fun EmptySectionMessage(text: String, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        )
    }
}

@Composable
@Preview(name = "Home, nothing to show", showBackground = true)
private fun HomeContentEmptyPreview() {
    HomeContent(uiState = HomeUiState())
}

private fun daysLeft(expiration: LocalDate, today: LocalDate): Long =
    expiration.toEpochDays() - today.toEpochDays()

private fun daysLeftLabel(daysLeft: Long): String = when {
    daysLeft < 0L -> "Expired"
    daysLeft == 0L -> "Today"
    daysLeft == 1L -> "1 day left"
    else -> "$daysLeft days left"
}

private const val CARD_WIDTH_FRACTION = 0.62f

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
