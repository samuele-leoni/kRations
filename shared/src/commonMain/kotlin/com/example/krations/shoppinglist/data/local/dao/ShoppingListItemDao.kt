package com.example.krations.shoppinglist.data.local.dao

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.Query
import androidx.room3.Upsert
import androidx.room3.Update
import com.example.krations.shoppinglist.data.local.entity.ShoppingListItemEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ShoppingListItemDao {
    @Query("SELECT * FROM ShoppingListItem WHERE ownerUserId = :ownerUserId AND deletedAt IS NULL ORDER BY createdAt DESC")
    fun getShoppingListItems(ownerUserId: String): Flow<List<ShoppingListItemEntity>>

    @Query("SELECT * FROM ShoppingListItem WHERE id = :id AND ownerUserId = :ownerUserId AND deletedAt IS NULL")
    suspend fun getItemById(id: String, ownerUserId: String): ShoppingListItemEntity?

    @Query("SELECT * FROM ShoppingListItem WHERE ownerUserId = :ownerUserId")
    suspend fun getRowsForSync(ownerUserId: String): List<ShoppingListItemEntity>

    /**
     * gives a unit to the stored items that have none: Supabase refuses those rows and one refused
     * row fails the push of the whole table, so they are repaired before the table is reconciled
     * @param ownerUserId the user owning the rows
     * @param updatedAt the time of the repair, the rows count as modified and are pushed along
     * @return how many rows were repaired
     */
    @Query(
        "UPDATE ShoppingListItem SET unit = 'unit', updatedAt = :updatedAt " +
            "WHERE ownerUserId = :ownerUserId AND (unit IS NULL OR TRIM(unit) = '')"
    )
    suspend fun fillMissingUnits(ownerUserId: String, updatedAt: String): Int

    /**
     * gives something to buy to the stored items whose needed quantity is zero or negative, which
     * Supabase refuses for the same reason
     * @param ownerUserId the user owning the rows
     * @param updatedAt the time of the repair, the rows count as modified and are pushed along
     * @return how many rows were repaired
     */
    @Query(
        "UPDATE ShoppingListItem SET quantityNeeded = 1.0, updatedAt = :updatedAt " +
            "WHERE ownerUserId = :ownerUserId AND quantityNeeded <= 0"
    )
    suspend fun raiseEmptyQuantities(ownerUserId: String, updatedAt: String): Int

    @Upsert
    suspend fun upsertRowsForSync(rows: List<ShoppingListItemEntity>)

    @Insert
    suspend fun insertItem(item: ShoppingListItemEntity)

    @Update
    suspend fun updateItem(item: ShoppingListItemEntity)

    @Query("UPDATE ShoppingListItem SET deletedAt = :deletedAt, updatedAt = :updatedAt WHERE id = :id AND ownerUserId = :ownerUserId")
    suspend fun deleteItem(deletedAt: String, updatedAt: String, id: String, ownerUserId: String)

    /**
     * hides the items of a confirmed bulk action, which are the ones on the screen and not the whole
     * list of the account
     * @param ids the items to hide
     * @param deletedAt the time of the deletion
     * @param updatedAt the same time, the rows count as modified too
     * @param ownerUserId the user owning the rows
     * @return how many rows were hidden
     */
    @Query(
        "UPDATE ShoppingListItem SET deletedAt = :deletedAt, updatedAt = :updatedAt " +
            "WHERE id IN (:ids) AND ownerUserId = :ownerUserId AND deletedAt IS NULL"
    )
    suspend fun deleteItems(
        ids: List<String>,
        deletedAt: String,
        updatedAt: String,
        ownerUserId: String,
    ): Int

    @Query("UPDATE ShoppingListItem SET isPurchased = 1, purchasedAt = :timestamp, updatedAt = :timestamp WHERE id = :id AND ownerUserId = :ownerUserId AND deletedAt IS NULL")
    suspend fun setPurchased(id: String, timestamp: String, ownerUserId: String)
}
