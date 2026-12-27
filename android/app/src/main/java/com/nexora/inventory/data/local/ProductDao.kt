package com.nexora.inventory.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface ProductDao {
    @Query("SELECT * FROM products WHERE deleted = 0 ORDER BY name COLLATE NOCASE")
    fun observeProducts(): Flow<List<ProductEntity>>

    @Query("SELECT COUNT(*) FROM products WHERE deleted = 0")
    fun observeProductCount(): Flow<Int>

    @Query("SELECT COALESCE(SUM(currentStock), 0) FROM products WHERE deleted = 0")
    fun observeUnitCount(): Flow<Long>

    @Query("SELECT COALESCE(SUM(currentStock * sellingPricePaise), 0) FROM products WHERE deleted = 0")
    fun observeStockValuePaise(): Flow<Long>

    @Query("SELECT COUNT(*) FROM products WHERE deleted = 0 AND currentStock <= minimumStock AND currentStock > 0")
    fun observeLowStockCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM products WHERE deleted = 0 AND currentStock = 0")
    fun observeOutOfStockCount(): Flow<Int>

    @Query("SELECT * FROM products WHERE id = :id LIMIT 1")
    suspend fun findById(id: String): ProductEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(product: ProductEntity)

    @Query("UPDATE products SET currentStock = :newStock, updatedAtEpochMs = :updatedAt WHERE id = :productId AND deleted = 0")
    suspend fun updateStock(productId: String, newStock: Long, updatedAt: Long): Int
}

@Dao
interface SyncQueueDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun enqueue(item: SyncQueueEntity)

    @Query("SELECT * FROM sync_queue WHERE status = 'PENDING' ORDER BY createdAtEpochMs LIMIT 100")
    suspend fun pending(): List<SyncQueueEntity>

    @Query("SELECT COUNT(*) FROM sync_queue WHERE status = 'PENDING'")
    fun observePendingCount(): Flow<Int>
}
