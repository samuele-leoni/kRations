package com.example.krations.core.ui.components

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.composables.icons.materialsymbols.MaterialSymbols
import com.composables.icons.materialsymbols.rounded.Search

@Composable
fun SearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
) {
    FilledField(
        value = query,
        onValueChange = onQueryChange,
        placeholder = placeholder,
        trailingIcon = MaterialSymbols.Rounded.Search,
        shape = CircleShape,
        modifier = modifier,
    )
}
