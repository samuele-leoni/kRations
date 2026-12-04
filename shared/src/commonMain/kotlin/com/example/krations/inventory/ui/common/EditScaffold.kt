package com.example.krations.inventory.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import com.example.krations.core.navigation.ui.AppHeader
import com.composables.icons.materialsymbols.MaterialSymbols
import com.composables.icons.materialsymbols.rounded.Arrow_back
import com.composables.icons.materialsymbols.rounded.Arrow_drop_down
import com.composables.icons.materialsymbols.rounded.Delete

/**
 * the header of an editor: back on the left, delete on the right, and an empty box of the same
 * size when there is nothing to delete so the title keeps its place
 * @param canDelete whether the loaded record can be deleted
 * @param deleteContentDescription what the delete button says to accessibility services
 */
@Composable
fun EditHeader(
    title: String,
    canDelete: Boolean,
    onBack: () -> Unit,
    onDelete: () -> Unit = {},
    deleteContentDescription: String = "Delete",
) {
    AppHeader(
        title = title,
        navigationIcon = {
            IconButton(onClick = onBack) {
                Icon(MaterialSymbols.Rounded.Arrow_back, contentDescription = "Back")
            }
        },
        actions = {
            if (canDelete) {
                IconButton(onClick = onDelete) {
                    Icon(MaterialSymbols.Rounded.Delete, contentDescription = deleteContentDescription)
                }
            } else {
                Box(modifier = Modifier.size(48.dp))
            }
        },
    )
}

/**
 * a label with its value on the same line, the rounded row the editors are built from
 * @param label the name of the field
 * @param value the widget holding the value, aligned to the right
 */
@Composable
fun EditField(
    label: String,
    value: @Composable () -> Unit,
) {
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
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f),
        )
        Box(modifier = Modifier.weight(1.1f), contentAlignment = Alignment.CenterEnd) {
            value()
        }
    }
}

/**
 * the raised rounded surface the values of the editor rows sit on
 */
@Composable
fun Pill(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
    content: @Composable () -> Unit,
) {
    Box(
        modifier = modifier
            .background(
                color = MaterialTheme.colorScheme.surfaceContainerHighest,
                shape = RoundedCornerShape(12.dp),
            )
            .padding(contentPadding),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

/**
 * a value typed straight inside the pill, with no box around it, the placeholder stands in while
 * the value is empty
 */
@Composable
fun EditablePillValue(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
) {
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
        textStyle = TextStyle(
            color = MaterialTheme.colorScheme.onSurface,
            fontSize = MaterialTheme.typography.bodyLarge.fontSize,
        ),
        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
        decorationBox = { inner ->
            if (value.isEmpty()) {
                Text(
                    text = placeholder,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
            inner()
        },
    )
}

/**
 * a value that is picked instead of typed, the arrow says it opens something
 * @param text the current value
 * @param onClick opens the picker
 */
@Composable
fun SelectPill(
    text: String,
    onClick: () -> Unit,
) {
    Pill(modifier = Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.weight(1f),
                maxLines = 1,
            )
            Icon(
                imageVector = MaterialSymbols.Rounded.Arrow_drop_down,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}
