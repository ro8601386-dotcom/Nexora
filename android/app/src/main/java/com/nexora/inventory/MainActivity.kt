package com.nexora.inventory

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.darkColorScheme
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.room.Room
import com.nexora.inventory.data.local.NexoraDatabase
import com.nexora.inventory.data.repository.InventoryRepository
import com.nexora.inventory.ui.NexoraApp
import com.nexora.inventory.ui.InventoryViewModel
import com.nexora.inventory.ui.InventoryViewModelFactory

class MainActivity : ComponentActivity() {
    private val database by lazy {
        Room.databaseBuilder(applicationContext, NexoraDatabase::class.java, "nexora_inventory.db")
            .fallbackToDestructiveMigration()
            .build()
    }
    private val repository by lazy { InventoryRepository(database, database.productDao(), database.syncQueueDao()) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                Surface(modifier = Modifier.fillMaxSize()) {
                    val vm: InventoryViewModel = viewModel(factory = InventoryViewModelFactory(repository))
                    NexoraApp(vm)
                }
            }
        }
    }
}
