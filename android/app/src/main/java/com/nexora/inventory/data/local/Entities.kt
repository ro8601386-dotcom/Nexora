package com.nexora.inventory.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "products")
data class ProductEntity(
    @PrimaryKey val id: String,
    val name: String,
    val sku: String,
    val barcode: String?,
    val purchasePricePaise: Long,
    val sellingPricePaise: Long,
    val currentStock: Long,
    val minimumStock: Long,
    val updatedAtEpochMs: Long,
    val deleted: Boolean = false
)

@Entity(tableName = "sync_queue")
data class SyncQueueEntity(
    @PrimaryKey val id: String,
    val organizationId: String,
    val operation: String,
    val payloadJson: String,
    val createdAtEpochMs: Long,
    val attempts: Int = 0,
    val status: String = "PENDING"
)
