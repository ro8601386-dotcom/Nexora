package com.nexora.inventory.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(entities = [ProductEntity::class, SyncQueueEntity::class], version = 1, exportSchema = true)
abstract class NexoraDatabase : RoomDatabase() {
    abstract fun productDao(): ProductDao
    abstract fun syncQueueDao(): SyncQueueDao
}
