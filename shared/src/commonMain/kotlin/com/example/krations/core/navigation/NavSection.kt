package com.example.krations.core.navigation

import androidx.compose.ui.graphics.vector.ImageVector
import com.composables.icons.materialsymbols.MaterialSymbols
import com.composables.icons.materialsymbols.rounded.Home
import com.composables.icons.materialsymbols.rounded.Inventory
import com.composables.icons.materialsymbols.rounded.Shopping_cart

/**
 * the sections of the app, one per entry of the bottom navigation: the route each tab opens and the
 * words drawn for it
 * @param label the words shown under the tab icon
 * @param icon the icon of the tab
 * @param rootRoute the first route of the stack of the section
 * @param headerTitle the title drawn in the header, which is the label unless the section wants a
 * different one
 */
enum class NavSection(
    val label: String,
    val icon: ImageVector,
    val rootRoute: AppRoute,
    val headerTitle: String = label,
) {
    Home("Home", MaterialSymbols.Rounded.Home, AppRoute.Home, "kRations"),
    Inventory("Inventory", MaterialSymbols.Rounded.Inventory, AppRoute.Inventory),
    ShoppingList("Shopping list", MaterialSymbols.Rounded.Shopping_cart, AppRoute.ShoppingList),
}
