package com.example.krations.inventory.data.local.dao

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.Query
import androidx.room3.Upsert
import androidx.room3.Transaction
import androidx.room3.Update
import com.example.krations.inventory.data.local.entity.CategoryEntity
import com.example.krations.inventory.data.local.entity.CategoryWithCount
import kotlinx.coroutines.flow.Flow

@Dao
interface CategoryDao {
    /**
     * the categories of one user ordered by name ignoring case
     * @param ownerUserId the user owning the categories
     * @return a flow of the categories that are not deleted
     */
    @Query(
        "SELECT * FROM CategoryEntity " +
            "WHERE deletedAt IS NULL AND ownerUserId = :ownerUserId " +
            "ORDER BY name COLLATE NOCASE ASC",
    )
    fun getCategories(ownerUserId: String): Flow<List<CategoryEntity>>

    /**
     * a single category
     * @param id the category id
     * @param ownerUserId the user owning the category
     * @return the category, or null if it is deleted or owned by someone else
     */
    @Query("SELECT * FROM CategoryEntity WHERE id = :id AND ownerUserId = :ownerUserId AND deletedAt IS NULL")
    suspend fun getCategoryById(id: String, ownerUserId: String): CategoryEntity?

    /**
     * every category row of a user, deleted ones included, used to replicate the table
     * @param ownerUserId the user whose rows are read
     * @return all the rows of the user, soft deleted ones included
     */
    @Query("SELECT * FROM CategoryEntity WHERE ownerUserId = :ownerUserId")
    suspend fun getRowsForSync(ownerUserId: String): List<CategoryEntity>

    /**
     * writes back rows coming from a replica, their deletion stamps are kept as they are
     */
    @Upsert
    suspend fun upsertRowsForSync(rows: List<CategoryEntity>)

    @Insert
    suspend fun insertCategory(category: CategoryEntity)

    @Update
    suspend fun updateCategory(category: CategoryEntity)

    /**
     * the categories of one user with how many not deleted products each one holds
     * @param ownerUserId the user owning the categories
     * @return a flow of categories with their product count ordered by name ignoring case
     */
    @Query(
        "SELECT c.*, COUNT(p.id) AS productCount FROM CategoryEntity c " +
            "LEFT JOIN ProductEntity p ON p.categoryId = c.id AND p.ownerUserId = c.ownerUserId " +
            "AND p.deletedAt IS NULL " +
            "WHERE c.deletedAt IS NULL AND c.ownerUserId = :ownerUserId " +
            "GROUP BY c.id " +
            "ORDER BY c.name COLLATE NOCASE ASC",
    )
    fun getCategoriesWithCount(ownerUserId: String): Flow<List<CategoryWithCount>>

    /**
     * how many not deleted products are assigned to a category
     * @param categoryId the category id
     * @param ownerUserId the user owning the products
     * @return the number of products the category still holds
     */
    @Query(
        "SELECT COUNT(*) FROM ProductEntity " +
            "WHERE categoryId = :categoryId AND ownerUserId = :ownerUserId AND deletedAt IS NULL",
    )
    suspend fun countActiveProducts(categoryId: String, ownerUserId: String): Int

    /**
     * soft deletes a category only when it holds no products, a category in use is left untouched
     * @param deletedAt the time to stamp when the category gets deleted
     * @param id the category id
     * @param ownerUserId the user owning the category
     * @return 0 when the category was deleted, otherwise the number of products blocking the deletion
     */
    @Transaction
    suspend fun softDeleteIfUnused(deletedAt: String, id: String, ownerUserId: String): Int {
        val attached = countActiveProducts(id, ownerUserId)
        if (attached > 0) return attached

        deleteCategory(deletedAt = deletedAt, updatedAt = deletedAt, id = id, ownerUserId = ownerUserId)
        return 0
    }

    /**
     * soft deletes a category by stamping its deletion time, the row is kept
     * @param deletedAt the time of the deletion
     * @param updatedAt the time of the modification
     * @param id the category id
     * @param ownerUserId the user owning the category
     */
    @Query(
        "UPDATE CategoryEntity SET deletedAt = :deletedAt, updatedAt = :updatedAt " +
            "WHERE id = :id AND ownerUserId = :ownerUserId",
    )
    suspend fun deleteCategory(deletedAt: String, updatedAt: String, id: String, ownerUserId: String)
}
