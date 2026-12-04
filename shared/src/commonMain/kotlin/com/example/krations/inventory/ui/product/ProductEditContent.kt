package com.example.krations.inventory.ui.product

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.composables.icons.materialsymbols.MaterialSymbols
import com.composables.icons.materialsymbols.rounded.Add
import com.composables.icons.materialsymbols.rounded.Remove
import com.example.krations.alerts.domain.ExpirationRules
import com.example.krations.core.navigation.ui.DetailScaffold
import com.example.krations.core.ui.components.AppBottomSheet
import com.example.krations.core.ui.components.SectionTitle
import com.example.krations.core.ui.components.WideActionButton
import com.example.krations.core.ui.utils.formatDate
import com.example.krations.core.ui.utils.formatExpirationLabel
import com.example.krations.core.ui.utils.formatQuantity
import com.example.krations.core.ui.utils.formatQuantity
import com.example.krations.core.ui.utils.toTwoDecimals
import com.example.krations.inventory.domain.model.Category
import com.example.krations.inventory.ui.common.EditField
import com.example.krations.inventory.ui.common.EditHeader
import com.example.krations.inventory.ui.common.EditablePillValue
import com.example.krations.inventory.ui.common.Pill
import com.example.krations.inventory.ui.common.QuantityStepper
import com.example.krations.inventory.ui.common.SelectPill
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock.System.now

/**
 * the product editor: the fields of the product, the batches that make its stock, and the delete
 * confirmation
 * @param onCreateCategory opens the category editor to add a category from here
 * @param onSave stores the product and its batches
 * @param onDelete removes the product, asked for confirmation first
 */
@Composable
@Preview(name = "Product edit", showBackground = true)
fun ProductEditContent(
    modifier: Modifier = Modifier,
    uiState: ProductEditUiState = ProductEditUiState(
        name = "Dish Soap",
        categoryId = "cat-4",
        unit = "Liters",
        minQuantity = 5.0,
        categories = listOf(Category("cat-4", "Cleaning", "household_supplies")),
        batches = listOf(
            BatchDraft(expirationDate = "2026-12-15"),
            BatchDraft(quantity = 3.5),
        ),
    ),
    onBack: () -> Unit = {},
    onNameChange: (String) -> Unit = {},
    onUnitChange: (String) -> Unit = {},
    onCategoryChange: (String?) -> Unit = {},
    onCreateCategory: () -> Unit = {},
    onMinQuantityChange: (Double) -> Unit = {},
    onExpiryAlertDaysChange: (Int) -> Unit = {},
    onAddBatch: () -> Unit = {},
    onBatchQuantityChange: (Int, Int) -> Unit = { _, _ -> },
    onBatchExpirationChange: (Int, String?) -> Unit = { _, _ -> },
    onSave: () -> Unit = {},
    onDelete: () -> Unit = {},
) {
    var showDeleteDialog by remember { mutableStateOf(false) }
    var openedPicker by remember { mutableStateOf<String?>(null) }
    var batchBeingDated by remember { mutableStateOf<Int?>(null) }

    DetailScaffold(
        modifier = modifier,
        header = {
            EditHeader(
                title = if (uiState.isCreate) "Create product" else "Edit product",
                canDelete = !uiState.isCreate && !uiState.isLoading,
                onBack = onBack,
                onDelete = { showDeleteDialog = true },
            )
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 24.dp),
        ) {

            EditField(label = "Name") {
                Pill(modifier = Modifier.fillMaxWidth()) {
                    EditablePillValue(
                        value = uiState.name,
                        onValueChange = onNameChange,
                        placeholder = "Product name",
                    )
                }
            }

            EditField(label = "Category") {
                SelectPill(
                    text = uiState.categories.find { it.id == uiState.categoryId }?.name
                        ?: "No category",
                    onClick = { openedPicker = CATEGORY_PICKER },
                )
            }

            EditField(label = "Unit") {
                SelectPill(text = uiState.unit, onClick = { openedPicker = UNIT_PICKER })
            }

            MinimumStockField(value = uiState.minQuantity, onValueChange = onMinQuantityChange)

            EditField(label = "Expiry Alert Days") {
                QuantityStepper(
                    value = uiState.expiryAlertDays.toString(),
                    onDecrease = { onExpiryAlertDaysChange(uiState.expiryAlertDays - 1) },
                    onIncrease = { onExpiryAlertDaysChange(uiState.expiryAlertDays + 1) },
                )
            }

            BatchesSection(
                batches = uiState.batches,
                onAdd = onAddBatch,
                onQuantityChange = onBatchQuantityChange,
                onExpirationClick = { index -> batchBeingDated = index },
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedButton(onClick = onBack, modifier = Modifier.weight(1f)) {
                    Text("Cancel")
                }
                Button(
                    onClick = onSave,
                    enabled = uiState.canSave,
                    modifier = Modifier.weight(1f),
                ) {
                    Text(if (uiState.isCreate) "Create" else "Save")
                }
            }
        }
    }

    openedPicker?.let { which ->
        val options: List<Pair<String, String?>> = when (which) {
            CATEGORY_PICKER -> buildList {
                add("No category" to null)
                uiState.categories.forEach { add(it.name to it.id) }
                add("New category" to NEW_CATEGORY)
            }

            else -> productUnits.map { it to it }
        }

        OptionPickerSheet(
            title = if (which == CATEGORY_PICKER) "Category" else "Unit",
            options = options,
            onDismiss = { openedPicker = null },
            onSelect = { value ->
                when {
                    value == NEW_CATEGORY -> onCreateCategory()

                    which == CATEGORY_PICKER -> onCategoryChange(value)

                    else -> value?.let(onUnitChange)
                }
                openedPicker = null
            },
        )
    }

    batchBeingDated?.let { index ->
        BatchExpirationDialog(
            onDismiss = { batchBeingDated = null },
            onPick = { date ->
                onBatchExpirationChange(index, date)
                batchBeingDated = null
            },
            onClear = {
                onBatchExpirationChange(index, null)
                batchBeingDated = null
            },
        )
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Delete this product?") },
            text = { Text("${uiState.name} will be removed from your inventory.") },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteDialog = false
                        onDelete()
                    },
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showDeleteDialog = false }) { Text("Cancel") }
            },
        )
    }
}

/**
 * the minimum quantity under which the product counts as low, picked on a slider; a value larger
 * than the end of the slider is kept, the thumb only stops at the end
 */
@Composable
private fun MinimumStockField(
    value: Double,
    onValueChange: (Double) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .background(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(20.dp),
            )
            .padding(start = 20.dp, end = 20.dp, top = 10.dp, bottom = 2.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Minimum Stock",
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.weight(1f),
            )
            Pill(modifier = Modifier.width(72.dp)) {
                Text(text = value.formatQuantity(), style = MaterialTheme.typography.bodyLarge)
            }
        }
        Slider(
            value = value.toFloat().coerceIn(0f, MAX_MIN_QUANTITY),
            onValueChange = { onValueChange(it.toDouble().toTwoDecimals()) },
            valueRange = 0f..MAX_MIN_QUANTITY,
            modifier = Modifier.fillMaxWidth(),
            colors = SliderDefaults.colors(
                thumbColor = MaterialTheme.colorScheme.primary,
                activeTrackColor = MaterialTheme.colorScheme.primary,
                inactiveTrackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            ),
        )
    }
}

/**
 * the batches of the product: an expiration label and a stepper each, an expired label is drawn in
 * the error color; what is edited here is a draft, nothing is stored before Save
 * @param batches the batches as they are in the form, in the order shown
 * @param onQuantityChange receives the row index and the step to apply
 * @param onExpirationClick opens the date picker for the row
 */
@Composable
private fun BatchesSection(
    batches: List<BatchDraft>,
    onAdd: () -> Unit,
    onQuantityChange: (Int, Int) -> Unit,
    onExpirationClick: (Int) -> Unit,
) {
    val today = remember { now().toLocalDateTime(TimeZone.currentSystemDefault()).date }
    SectionTitle("Batches")

    batches.forEachIndexed { index, batch ->
        val expired = batch.expirationDate?.let {
            ExpirationRules.isExpired(
                LocalDate.parse(it),
                today
            )
        } == true

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp)
                .background(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(20.dp),
                )
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = batch.expirationDate?.formatExpirationLabel() ?: "Add expiration date",
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = if (expired) FontWeight.Bold else FontWeight.Normal,
                color = if (expired) MaterialTheme.colorScheme.error else Color.Unspecified,
                modifier = Modifier
                    .weight(1f)
                    .clickable { onExpirationClick(index) },
            )
            QuantityStepper(
                value = batch.quantity.formatQuantity(),
                onDecrease = { onQuantityChange(index, -1) },
                onIncrease = { onQuantityChange(index, 1) },
            )
        }
    }

    WideActionButton(
        text = "Add New Batch",
        onClick = onAdd,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
    )
}

/**
 * the sheet behind the unit and category pickers
 * @param options the text shown and the value it selects, null for the no category entry
 */
@Composable
private fun OptionPickerSheet(
    title: String,
    options: List<Pair<String, String?>>,
    onDismiss: () -> Unit,
    onSelect: (String?) -> Unit,
) {
    AppBottomSheet(title = title, onDismiss = onDismiss) {
        options.forEach { (text, value) ->
            TextButton(
                onClick = { onSelect(value) },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(text, modifier = Modifier.fillMaxWidth())
            }
        }
    }
}

/**
 * the date picker of one batch, No expiry clears the date of the batch
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BatchExpirationDialog(
    onDismiss: () -> Unit,
    onPick: (String) -> Unit,
    onClear: () -> Unit,
) {
    val state = rememberDatePickerState()

    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    state.selectedDateMillis?.let { millis ->
                        onPick(millis.formatDate())
                    } ?: onDismiss()
                },
            ) { Text("OK") }
        },
        dismissButton = { TextButton(onClick = onClear) { Text("No expiry") } },
    ) {
        DatePicker(state = state)
    }
}

// the end of the minimum stock slider, the value itself is not limited to it
private const val MAX_MIN_QUANTITY = 50f
// which of the two option sheets is open, null when neither is
private const val CATEGORY_PICKER = "category"
private const val UNIT_PICKER = "unit"

// the value of the "New category" entry: it opens the category editor instead of picking one
private const val NEW_CATEGORY = "new-category"
