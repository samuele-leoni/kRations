package com.example.krations.inventory.data

import com.example.krations.core.data.CurrentUserProvider
import com.example.krations.core.database.PendingSyncDao
import com.example.krations.core.database.SyncEntityType
import com.example.krations.inventory.data.local.dao.CategoryDao
import com.example.krations.inventory.data.local.entity.CategoryEntity
import com.example.krations.inventory.data.local.entity.CategoryWithCount
import com.example.krations.inventory.domain.CategoryRepository
import com.example.krations.inventory.domain.DeleteCategoryResult
import com.example.krations.inventory.domain.model.Category
import com.example.krations.inventory.domain.model.CategorySummary
import kotlin.time.Clock.System.now
import kotlin.uuid.Uuid
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map

/**
 * CategoryRepository on top of the local database, every read and write is scoped to the current
 * user and soft deleted rows stay invisible
 */
class CategoryRepositoryImpl(
    private val categoryDao: CategoryDao,
    private val currentUserProvider: CurrentUserProvider,
    private val pendingSyncDao: PendingSyncDao,
) : CategoryRepository {

    override fun observeCategories(): Flow<List<Category>> =
        currentUserProvider.userId.flatMapLatest { userId ->
            categoryDao.getCategories(userId).map { rows -> rows.map(CategoryEntity::toCategory) }
        }

    override fun observeCategoriesWithCount(): Flow<List<CategorySummary>> =
        currentUserProvider.userId.flatMapLatest { userId ->
            categoryDao.getCategoriesWithCount(userId).map { rows -> rows.map(CategoryWithCount::toSummary) }
        }

    override suspend fun getCategory(id: String): Category? =
        categoryDao.getCategoryById(id, currentUserProvider.userId.value)?.toCategory()

    override suspend fun addCategory(name: String, iconName: String) =
        now().toString().let { timestamp ->
            val userId = currentUserProvider.userId.value
            val category = CategoryEntity(
                id = Uuid.random().toString(),
                ownerUserId = userId,
                name = name,
                iconName = iconName,
                createdAt = timestamp,
                updatedAt = timestamp,
                deletedAt = null,
            )
            categoryDao.insertCategory(category)
            // Queue the locally saved category for remote synchronization.
            pendingSyncDao.enqueue(userId, SyncEntityType.CATEGORY, category.id, timestamp)
        }

    override suspend fun updateCategory(category: Category) {
        val userId = currentUserProvider.userId.value
        val existing = categoryDao.getCategoryById(category.id, userId) ?: return
        val timestamp = now().toString()
        categoryDao.updateCategory(
            existing.copy(
                name = category.name,
                iconName = category.iconName,
                updatedAt = timestamp,
            ),
        )
        // Queue the updated category so its latest values reach Supabase.
        pendingSyncDao.enqueue(userId, SyncEntityType.CATEGORY, category.id, timestamp)
    }

    /**
     * the dao deletes only an empty category and otherwise reports how many products are still
     * assigned to it
     */
    override suspend fun deleteCategory(id: String): DeleteCategoryResult {
        val userId = currentUserProvider.userId.value
        val existing = categoryDao.getCategoryById(id, userId)
        val timestamp = now().toString()
        val attached = categoryDao.softDeleteIfUnused(
            deletedAt = timestamp,
            id = id,
            ownerUserId = userId,
        )
        if (attached == 0 && existing != null) {
            // Queue the soft delete only after confirming the category can be removed.
            pendingSyncDao.enqueue(userId, SyncEntityType.CATEGORY, id, timestamp)
        }

        return if (attached > 0) {
            DeleteCategoryResult.Blocked(attached)
        } else {
            DeleteCategoryResult.Deleted
        }
    }
}
