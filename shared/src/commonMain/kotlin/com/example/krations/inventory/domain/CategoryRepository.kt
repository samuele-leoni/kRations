package com.example.krations.inventory.domain

import com.example.krations.inventory.domain.model.Category
import com.example.krations.inventory.domain.model.CategorySummary
import kotlinx.coroutines.flow.Flow

interface CategoryRepository {
    /**
     * observes the categories of the current user
     * @return a flow of the not deleted categories ordered by name ignoring case
     */
    fun observeCategories(): Flow<List<Category>>

    /**
     * observes the categories together with the size of each one
     * @return a flow of the not deleted categories ordered by name, each with the number of its
     * not deleted products
     */
    fun observeCategoriesWithCount(): Flow<List<CategorySummary>>

    /**
     * reads a single category
     * @param id the category id
     * @return the category, or null if it is deleted or not owned by the current user
     */
    suspend fun getCategory(id: String): Category?

    /**
     * creates a category owned by the current user, and queues it for the Supabase sync
     * @param name the category name
     * @param iconName the name of the icon drawn for the category
     */
    suspend fun addCategory(name: String, iconName: String)

    /**
     * overwrites the stored category with the same id; nothing happens when the category is gone or
     * owned by someone else
     * @param category the category to save
     */
    suspend fun updateCategory(category: Category)

    /**
     * soft deletes a category, deletion is blocked while products stored on this device use it, and
     * an accepted deletion is queued for the Supabase sync
     * @param id the category id
     * @return Deleted when the category was removed, including when it was already gone or owned by
     * someone else and nothing was changed; Blocked with the number of products holding it back
     */
    suspend fun deleteCategory(id: String): DeleteCategoryResult
}

/**
 * outcome of a category deletion
 */
sealed interface DeleteCategoryResult {
    /**
     * the category had no products and was soft deleted
     */
    data object Deleted : DeleteCategoryResult

    /**
     * the category was left untouched because products are still assigned to it
     * @param productCount how many products assigned to the category are stored on this device,
     * which is not necessarily the whole inventory of the account
     */
    data class Blocked(val productCount: Int) : DeleteCategoryResult
}
