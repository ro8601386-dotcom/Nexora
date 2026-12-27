package com.nexora.inventory.data.repository

import androidx.room.withTransaction
import com.nexora.inventory.data.local.NexoraDatabase
import com.nexora.inventory.data.local.ProductDao
import com.nexora.inventory.data.local.ProductEntity
import com.nexora.inventory.data.local.SyncQueueDao
import com.nexora.inventory.data.local.SyncQueueEntity
import java.util.UUID
import kotlinx.coroutines.flow.Flow
import org.json.JSONObject

class InventoryRepository(
    private val database: NexoraDatabase,
    private val products: ProductDao,
    private val queue: SyncQueueDao
) {
    fun productList(): Flow<List<ProductEntity>> = products.observeProducts()
    fun productCount(): Flow<Int> = products.observeProductCount()
    fun unitCount(): Flow<Long> = products.observeUnitCount()
    fun stockValue(): Flow<Long> = products.observeStockValuePaise()
    fun lowStockCount(): Flow<Int> = products.observeLowStockCount()
    fun outOfStockCount(): Flow<Int> = products.observeOutOfStockCount()
    fun pendingSyncCount(): Flow<Int> = queue.observePendingCount()

    suspend fun addProduct(name: String, sku: String, buyPaise: Long, sellPaise: Long, stock: Long, minStock: Long) {
        require(name.isNotBlank() && sku.isNotBlank()) { "Product name and SKU are required" }
        require(buyPaise >= 0 && sellPaise >= 0 && stock >= 0 && minStock >= 0) { "Values cannot be negative" }
        val now = System.currentTimeMillis()
        val id = UUID.randomUUID().toString()
        val item = ProductEntity(id, name.trim(), sku.trim(), null, buyPaise, sellPaise, stock, minStock, now)
        val event = JSONObject().put("id", id).put("name", item.name).put("sku", item.sku)
            .put("purchase_price_paise", buyPaise).put("selling_price_paise", sellPaise)
            .put("current_stock", stock).put("minimum_stock", minStock)
        database.withTransaction {
            products.insert(item)
            queue.enqueue(SyncQueueEntity(UUID.randomUUID().toString(), "", "product.create", event.toString(), now))
        }
    }

    suspend fun adjustStock(productId: String, delta: Long, reason: String) {
        require(delta != 0L) { "Adjustment must be non-zero" }
        require(reason.isNotBlank()) { "A reason is required" }
        val current = products.findById(productId) ?: error("Product not found")
        val after = Math.addExact(current.currentStock, delta)
        require(after >= 0) { "Stock cannot go below zero" }
        val now = System.currentTimeMillis()
        val event = JSONObject().put("product_id", productId).put("delta", delta).put("reason", reason.trim())
            .put("idempotency_key", UUID.randomUUID().toString())
        database.withTransaction {
            val changed = products.updateStock(productId, after, now)
            check(changed == 1) { "Product changed or removed; refresh and retry" }
            queue.enqueue(SyncQueueEntity(UUID.randomUUID().toString(), "", "stock.adjust", event.toString(), now))
        }
    }
}
