package com.example.krations.shoppinglist.ui.components

import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import com.example.krations.core.ui.components.FilledField

fun String.toQuantityOrNull(): Double? =
    replace(',', '.').toDoubleOrNull()?.takeIf { it > 0 }

@Composable
fun QuantityField(value: String, onValueChange: (String) -> Unit, modifier: Modifier = Modifier) {
    FilledField(
        value = value,
        onValueChange = onValueChange,
        label = "Quantity",
        error = if (value.toQuantityOrNull() == null) "Enter a quantity" else null,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = modifier,
    )
}
