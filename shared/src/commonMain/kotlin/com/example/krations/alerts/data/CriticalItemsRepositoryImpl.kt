package com.example.krations.alerts.data

import com.example.krations.alerts.domain.CriticalItemsRepository
import com.example.krations.alerts.domain.ExpirationRules
import com.example.krations.alerts.domain.ExpiringItemsRepository
import com.example.krations.alerts.domain.model.CriticalItem
import com.example.krations.alerts.domain.model.CriticalReason
import com.example.krations.inventory.domain.ProductRepository
import com.example.krations.inventory.domain.model.StockStatus
import com.example.krations.inventory.domain.model.stockStatus
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock.System.now

/**
 * critical items repository based on the expiring items and the products
 */
class CriticalItemsRepositoryImpl(
    private val expiringItemsRepository: ExpiringItemsRepository,
    private val productRepository: ProductRepository,
) : CriticalItemsRepository {
    /**
     * observes the expired and the out-of-stock items
     * @return the list of critical items, without duplicates
     */
    override fun observeItems(): Flow<List<CriticalItem>> = combine(
        expiringItemsRepository.observeItems(),
        productRepository.observeAllProducts()
    ) { expiringItems, products ->
        val today = now().toLocalDateTime(TimeZone.currentSystemDefault()).date
        val expired = expiringItems
            .filter { ExpirationRules.isExpired(it.expirationDate, today) }
            .map { CriticalItem(it.productName, CriticalReason.Expired) }
        val outOfStock = products
            .filter { it.stockStatus() == StockStatus.OutOfStock }
            .map { CriticalItem(it.name, CriticalReason.OutOfStock) }
        (expired + outOfStock).distinct()
    }
}