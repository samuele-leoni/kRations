package com.example.krations.core.data

import com.example.krations.core.database.PendingSyncDao
import com.example.krations.inventory.data.local.dao.CategoryDao
import com.example.krations.inventory.data.local.dao.InventoryBatchDao
import com.example.krations.inventory.data.local.dao.ProductDao
import com.example.krations.inventory.data.local.entity.CategoryEntity
import com.example.krations.inventory.data.local.entity.InventoryBatchEntity
import com.example.krations.inventory.data.local.entity.ProductEntity
import com.example.krations.shoppinglist.data.local.dao.ShoppingListItemDao
import com.example.krations.shoppinglist.data.local.entity.ShoppingListItemEntity
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.realtime.selectAsFlow
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.time.Clock.System.now
import kotlin.time.Instant
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

class SupabaseSyncEngine(
    private val supabase: SupabaseClient,
    private val categoryDao: CategoryDao,
    private val productDao: ProductDao,
    private val inventoryBatchDao: InventoryBatchDao,
    private val shoppingListDao: ShoppingListItemDao,
    private val pendingSyncDao: PendingSyncDao,
) {
    private val mutex = Mutex()

    // Serialize full syncs and remove only queued revisions that stayed unchanged during reconciliation.
    suspend fun synchronize(ownerUserId: String) = mutex.withLock {
        require(ownerUserId.isNotBlank() && ownerUserId != LOCAL_USER_ID) {
            "A signed-in user is required to synchronize"
        }
        val pendingAtStart = pendingSyncDao.getPending(ownerUserId)
        runStage("categories") { syncCategories(ownerUserId) }
        runStage("products") { syncProducts(ownerUserId) }
        runStage("inventory_batches") { syncInventoryBatches(ownerUserId) }
        runStage("shopping_list_items") { syncShoppingListItems(ownerUserId) }
        pendingAtStart.forEach { operation ->
            pendingSyncDao.removeIfUnchanged(
                ownerUserId = operation.ownerUserId,
                entityType = operation.entityType,
                entityId = operation.entityId,
                revision = operation.revision,
            )
        }
    }

    /**
     * runs one table of the reconciliation and names the one that failed: without this a refused row
     * or a lost connection collapses into a single generic message in the UI and cannot be traced
     */
    private suspend fun runStage(name: String, block: suspend () -> Unit) {
        try {
            block()
        } catch (error: kotlinx.coroutines.CancellationException) {
            throw error
        } catch (error: Exception) {
            println("sync: stage $name failed: ${error::class.simpleName}: ${error.message}")
            throw error
        }
    }

    // Subscribe to this account's rows; snapshots and remote changes signal the caller to reconcile.
    @OptIn(io.github.jan.supabase.annotations.SupabaseExperimental::class)
    fun observeRemoteChanges(ownerUserId: String): Flow<Unit> = merge(
        supabase.from("categories").selectAsFlow(
            primaryKey = CategoryRecord::id,
            channelName = "krations-categories-$ownerUserId",
        ) { eq("owner_user_id", ownerUserId) }.map { Unit },
        supabase.from("products").selectAsFlow(
            primaryKey = ProductRecord::id,
            channelName = "krations-products-$ownerUserId",
        ) { eq("owner_user_id", ownerUserId) }.map { Unit },
        supabase.from("inventory_batches").selectAsFlow(
            primaryKey = InventoryBatchRecord::id,
            channelName = "krations-batches-$ownerUserId",
        ) { eq("owner_user_id", ownerUserId) }.map { Unit },
        supabase.from("shopping_list_items").selectAsFlow(
            primaryKey = ShoppingListItemRecord::id,
            channelName = "krations-shopping-$ownerUserId",
        ) { eq("owner_user_id", ownerUserId) }.map { Unit },
    )

    // Merge local and remote rows by ID, copying the newer updatedAt version to the other side.
    // Products, batches, and shopping list items use the same reconciliation rule below.
    private suspend fun syncCategories(ownerUserId: String) {
        val local = categoryDao.getRowsForSync(ownerUserId).associateBy { it.id }
        val remote = supabase.from("categories").select {
            filter { eq("owner_user_id", ownerUserId) }
        }.decodeList<CategoryRecord>().associateBy { it.id }
        val localWrites = mutableListOf<CategoryEntity>()
        val remoteWrites = mutableListOf<CategoryRecord>()

        (local.keys + remote.keys).forEach { id ->
            val localRow = local[id]
            val remoteRow = remote[id]
            when {
                localRow == null -> localWrites += remoteRow!!.toEntity()
                remoteRow == null -> remoteWrites += localRow.toRecord()
                isNewer(localRow.updatedAt, remoteRow.updatedAt) -> remoteWrites += localRow.toRecord()
                else -> localWrites += remoteRow.toEntity()
            }
        }
        if (localWrites.isNotEmpty()) categoryDao.upsertRowsForSync(localWrites)
        if (remoteWrites.isNotEmpty()) supabase.from("categories").upsert(remoteWrites)
    }

    private suspend fun syncProducts(ownerUserId: String) {
        val local = productDao.getRowsForSync(ownerUserId).associateBy { it.id }
        val remote = supabase.from("products").select {
            filter { eq("owner_user_id", ownerUserId) }
        }.decodeList<ProductRecord>().associateBy { it.id }
        val localWrites = mutableListOf<ProductEntity>()
        val remoteWrites = mutableListOf<ProductRecord>()

        (local.keys + remote.keys).forEach { id ->
            val localRow = local[id]
            val remoteRow = remote[id]
            when {
                localRow == null -> localWrites += remoteRow!!.toEntity()
                remoteRow == null -> remoteWrites += localRow.toRecord()
                isNewer(localRow.updatedAt, remoteRow.updatedAt) -> remoteWrites += localRow.toRecord()
                else -> localWrites += remoteRow.toEntity()
            }
        }
        if (localWrites.isNotEmpty()) productDao.upsertRowsForSync(localWrites)
        if (remoteWrites.isNotEmpty()) supabase.from("products").upsert(remoteWrites)
    }

    private suspend fun syncInventoryBatches(ownerUserId: String) {
        val local = inventoryBatchDao.getRowsForSync(ownerUserId).associateBy { it.id }
        val remote = supabase.from("inventory_batches").select {
            filter { eq("owner_user_id", ownerUserId) }
        }.decodeList<InventoryBatchRecord>().associateBy { it.id }
        val localWrites = mutableListOf<InventoryBatchEntity>()
        val remoteWrites = mutableListOf<InventoryBatchRecord>()

        (local.keys + remote.keys).forEach { id ->
            val localRow = local[id]
            val remoteRow = remote[id]
            when {
                localRow == null -> localWrites += remoteRow!!.toEntity()
                remoteRow == null -> remoteWrites += localRow.toRecord()
                isNewer(localRow.updatedAt, remoteRow.updatedAt) -> remoteWrites += localRow.toRecord()
                else -> localWrites += remoteRow.toEntity()
            }
        }
        if (localWrites.isNotEmpty()) inventoryBatchDao.upsertRowsForSync(localWrites)
        if (remoteWrites.isNotEmpty()) supabase.from("inventory_batches").upsert(remoteWrites)
    }

    private suspend fun syncShoppingListItems(ownerUserId: String) {
        // rows the server refuses are repaired before the table is compared: one item without a unit
        // or with nothing to buy makes the push of the whole table fail, on every pass, and the local
        // changes would never reach the account anymore
        val repairedAt = now().toString()
        shoppingListDao.fillMissingUnits(ownerUserId, repairedAt)
        shoppingListDao.raiseEmptyQuantities(ownerUserId, repairedAt)
        val local = shoppingListDao.getRowsForSync(ownerUserId).associateBy { it.id }
        val remote = supabase.from("shopping_list_items").select {
            filter { eq("owner_user_id", ownerUserId) }
        }.decodeList<ShoppingListItemRecord>().associateBy { it.id }
        val localWrites = mutableListOf<ShoppingListItemEntity>()
        val remoteWrites = mutableListOf<ShoppingListItemRecord>()

        (local.keys + remote.keys).forEach { id ->
            val localRow = local[id]
            val remoteRow = remote[id]
            when {
                localRow == null -> localWrites += remoteRow!!.toEntity()
                remoteRow == null -> remoteWrites += localRow.toRecord()
                isNewer(localRow.updatedAt, remoteRow.updatedAt) -> remoteWrites += localRow.toRecord()
                else -> localWrites += remoteRow.toEntity()
            }
        }
        if (localWrites.isNotEmpty()) shoppingListDao.upsertRowsForSync(localWrites)
        if (remoteWrites.isNotEmpty()) supabase.from("shopping_list_items").upsert(remoteWrites)
    }

    /**
     * decides which copy of a row is newer by comparing the moments, never the text: the stamps written
     * on this device end with Z and the ones coming back from Supabase end with +00:00, so a string
     * comparison would let the format decide the winner
     * @param localUpdatedAt the stamp of the stored row
     * @param remoteUpdatedAt the stamp of the remote row
     * @return true when the local row is newer, also when either stamp cannot be read: a value that
     * cannot be understood must not overwrite what is on the device
     */
    private fun isNewer(localUpdatedAt: String, remoteUpdatedAt: String): Boolean {
        val local = localUpdatedAt.toInstantOrNull()
        val remote = remoteUpdatedAt.toInstantOrNull()
        if (local == null || remote == null) return true
        return local > remote
    }

    /**
     * a stamp read as a moment, null when the text is not one
     */
    private fun String.toInstantOrNull(): Instant? = runCatching { Instant.parse(this) }.getOrNull()

    @Serializable
    private data class CategoryRecord(
        val id: String,
        @SerialName("owner_user_id") val ownerUserId: String,
        val name: String,
        @SerialName("icon_name") val iconName: String,
        @SerialName("created_at") val createdAt: String,
        @SerialName("updated_at") val updatedAt: String,
        @SerialName("deleted_at") val deletedAt: String?,
    ) {
        fun toEntity() = CategoryEntity(id, ownerUserId, name, iconName, createdAt, updatedAt, deletedAt)
    }

    @Serializable
    private data class ProductRecord(
        val id: String,
        @SerialName("owner_user_id") val ownerUserId: String,
        @SerialName("category_id") val categoryId: String?,
        val name: String,
        val description: String?,
        @SerialName("icon_name") val iconName: String?,
        val unit: String,
        @SerialName("min_quantity") val minQuantity: Double,
        @SerialName("expiry_alert_days") val expiryAlertDays: Int,
        @SerialName("created_at") val createdAt: String,
        @SerialName("updated_at") val updatedAt: String,
        @SerialName("deleted_at") val deletedAt: String?,
    ) {
        fun toEntity() = ProductEntity(
            id, ownerUserId, categoryId, name, description, iconName, unit, minQuantity,
            expiryAlertDays, createdAt, updatedAt, deletedAt,
        )
    }

    @Serializable
    private data class InventoryBatchRecord(
        val id: String,
        @SerialName("owner_user_id") val ownerUserId: String,
        @SerialName("product_id") val productId: String,
        val quantity: Double,
        @SerialName("expiration_date") val expirationDate: String?,
        @SerialName("created_at") val createdAt: String,
        @SerialName("updated_at") val updatedAt: String,
        @SerialName("deleted_at") val deletedAt: String?,
    ) {
        fun toEntity() = InventoryBatchEntity(
            id, ownerUserId, productId, quantity, expirationDate, createdAt, updatedAt, deletedAt,
        )
    }

    @Serializable
    private data class ShoppingListItemRecord(
        val id: String,
        @SerialName("owner_user_id") val ownerUserId: String,
        @SerialName("product_id") val productId: String?,
        val name: String,
        @SerialName("quantity_needed") val quantityNeeded: Double,
        val unit: String,
        @SerialName("is_purchased") val isPurchased: Boolean,
        @SerialName("purchased_quantity") val purchasedQuantity: Double,
        @SerialName("purchased_at") val purchasedAt: String?,
        @SerialName("created_at") val createdAt: String,
        @SerialName("updated_at") val updatedAt: String,
        @SerialName("deleted_at") val deletedAt: String?,
    ) {
        fun toEntity() = ShoppingListItemEntity(
            id, ownerUserId, productId, name, quantityNeeded, unit, isPurchased,
            purchasedQuantity, purchasedAt, createdAt, updatedAt, deletedAt,
        )
    }

    private fun CategoryEntity.toRecord() =
        CategoryRecord(id, ownerUserId, name, iconName, createdAt, updatedAt, deletedAt)

    private fun ProductEntity.toRecord() =
        ProductRecord(
            id, ownerUserId, categoryId, name, description, iconName, unit,
            minQuantity, expiryAlertDays, createdAt, updatedAt, deletedAt,
        )

    private fun InventoryBatchEntity.toRecord() =
        InventoryBatchRecord(
            id, ownerUserId, productId, quantity, expirationDate, createdAt, updatedAt, deletedAt,
        )

    private fun ShoppingListItemEntity.toRecord() =
        ShoppingListItemRecord(
            id, ownerUserId, productId, name, quantityNeeded, unit, isPurchased,
            purchasedQuantity, purchasedAt, createdAt, updatedAt, deletedAt,
        )
}
