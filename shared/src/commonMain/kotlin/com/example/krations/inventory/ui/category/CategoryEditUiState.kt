package com.example.krations.inventory.ui.category

import com.example.krations.inventory.ui.common.defaultIconName

/**
 * the category editor form
 * @param iconName the name of the icon, one of the selectable ones
 * @param deleteBlockedCount how many products still use the category after a delete was refused,
 * null when nothing is blocking it
 */
data class CategoryEditUiState(
    val isCreate: Boolean = true,
    val isLoading: Boolean = false,
    val name: String = "",
    val iconName: String = defaultIconName,
    val deleteBlockedCount: Int? = null,
) {
    /**
     * a category needs a name to be saved
     */
    val canSave: Boolean get() = name.isNotBlank() && !isLoading
}
