package com.example.krations.core.navigation

import androidx.navigation3.runtime.NavKey

/**
 * a screen the app can be taken to, which is also the key of an entry in a navigation stack; the
 * routes holding an id open the editor of a record that is already stored
 */
sealed interface AppRoute : NavKey {
    /** the section the home tab shows */
    data object Home : AppRoute

    /** the section the inventory tab shows */
    data object Inventory : AppRoute

    /** the section the shopping list tab shows */
    data object ShoppingList : AppRoute

    /** the editor of a product that does not exist yet */
    data object AddProduct : AppRoute

    /**
     * the editor of a stored product
     * @param productId the product to edit
     */
    data class EditProduct(val productId: String) : AppRoute

    /** the list of the categories with how many products each one holds */
    data object Categories : AppRoute

    /** the editor of a category that does not exist yet */
    data object NewCategory : AppRoute

    /**
     * the editor of a stored category
     * @param categoryId the category to edit
     */
    data class EditCategory(val categoryId: String) : AppRoute
}
