package com.example.krations.core.navigation

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Modifier
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.ui.NavDisplay
import com.example.krations.core.data.SyncStatus
import com.example.krations.core.navigation.ui.SectionScaffold
import com.example.krations.home.ui.HomeScreen
import com.example.krations.inventory.ui.InventoryScreen
import com.example.krations.inventory.ui.category.CategoryEditScreen
import com.example.krations.inventory.ui.category.CategoryListScreen
import com.example.krations.inventory.ui.product.ProductEditScreen
import com.example.krations.shoppinglist.ui.ShoppingListScreen

/**
 * draws the section the user is on and whatever was opened on top of it: the three sections share
 * the [SectionScaffold] frame, with the tab bar and the header, while the editors of a product and
 * of a category are full screen routes of their own
 * @param state the section that is shown and the routes opened on top of it
 * @param onProfileClick opens the account menu, or the sign in screen when there is no account
 * @param onSyncClick asks for a synchronization now
 * @param isSyncing true while a synchronization is running
 * @param syncStatus how the synchronization stands, shown under the title
 * @param pendingChanges how many local changes are still waiting for Supabase
 * @param syncError the message of a synchronization that did not go through
 */
@Composable
fun AppNavigation(
    state: AppNavigationState,
    onProfileClick: () -> Unit,
    onSyncClick: () -> Unit,
    isSyncing: State<Boolean>,
    syncStatus: SyncStatus,
    pendingChanges: Int,
    syncError: String?,
    modifier: Modifier = Modifier,
) {
    NavDisplay(
        modifier = modifier,
        backStack = state.backStack,
        // the screens change at once: a section swap or an editor opening is not animated
        transitionSpec = { EnterTransition.None togetherWith ExitTransition.None },
        popTransitionSpec = { EnterTransition.None togetherWith ExitTransition.None },
        predictivePopTransitionSpec = { EnterTransition.None togetherWith ExitTransition.None },
        onBack = { state.pop() },
        entryProvider = { key ->
            when (key) {
                AppRoute.Home -> NavEntry(key) {
                    SectionScaffold(
                        section = NavSection.Home,
                        onSelectSection = state::select,
                        onProfileClick = onProfileClick,
                        onSyncClick = onSyncClick,
                        isSyncing = isSyncing,
                        syncStatus = syncStatus,
                        pendingChanges = pendingChanges,
                        syncError = syncError,
                    ) {
                        HomeScreen(
                            onAddProduct = { state.push(AppRoute.AddProduct) },
                            onEditProduct = { productId -> state.push(AppRoute.EditProduct(productId)) },
                        )
                    }
                }

                AppRoute.Inventory -> NavEntry(key) {
                    SectionScaffold(
                        section = NavSection.Inventory,
                        onSelectSection = state::select,
                        onProfileClick = onProfileClick,
                        onSyncClick = onSyncClick,
                        isSyncing = isSyncing,
                        syncStatus = syncStatus,
                        pendingChanges = pendingChanges,
                        syncError = syncError,
                    ) {
                        InventoryScreen(
                            onAddProduct = { state.push(AppRoute.AddProduct) },
                            onEditProduct = { productId -> state.push(AppRoute.EditProduct(productId)) },
                            onManageCategories = { state.push(AppRoute.Categories) },
                        )
                    }
                }

                AppRoute.ShoppingList -> NavEntry(key) {
                    SectionScaffold(
                        section = NavSection.ShoppingList,
                        onSelectSection = state::select,
                        onProfileClick = onProfileClick,
                        onSyncClick = onSyncClick,
                        isSyncing = isSyncing,
                        syncStatus = syncStatus,
                        pendingChanges = pendingChanges,
                        syncError = syncError,
                    ) {
                        ShoppingListScreen(modifier = Modifier.fillMaxSize())
                    }
                }

                AppRoute.AddProduct -> NavEntry(key) {
                    ProductEditScreen(
                        productId = null,
                        onCreateCategory = { state.push(AppRoute.NewCategory) },
                        onDone = { state.pop() },
                    )
                }

                is AppRoute.EditProduct -> NavEntry(key) {
                    ProductEditScreen(
                        productId = key.productId,
                        onCreateCategory = { state.push(AppRoute.NewCategory) },
                        onDone = { state.pop() },
                    )
                }

                AppRoute.Categories -> NavEntry(key) {
                    CategoryListScreen(
                        onBack = { state.pop() },
                        onNewCategory = { state.push(AppRoute.NewCategory) },
                        onEditCategory = { categoryId -> state.push(AppRoute.EditCategory(categoryId)) },
                    )
                }

                AppRoute.NewCategory -> NavEntry(key) {
                    CategoryEditScreen(
                        categoryId = null,
                        onDone = { state.pop() },
                    )
                }

                is AppRoute.EditCategory -> NavEntry(key) {
                    CategoryEditScreen(
                        categoryId = key.categoryId,
                        onDone = { state.pop() },
                    )
                }
            }
        },
    )
}
