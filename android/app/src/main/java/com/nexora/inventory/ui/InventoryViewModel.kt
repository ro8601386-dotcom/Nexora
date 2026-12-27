package com.nexora.inventory.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.nexora.inventory.data.local.ProductEntity
import com.nexora.inventory.data.repository.InventoryRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class InventoryViewModel(private val repository: InventoryRepository) : ViewModel() {
    val products = repository.productList().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val productCount = repository.productCount().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)
    val unitCount = repository.unitCount().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0L)
    val stockValuePaise = repository.stockValue().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0L)
    val lowCount = repository.lowStockCount().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)
    val outCount = repository.outOfStockCount().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)
    val pendingSync = repository.pendingSyncCount().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)
    var errorMessage: String? = null
        private set

    fun addProduct(name: String, sku: String, buyPaise: Long, sellPaise: Long, stock: Long, minStock: Long, done: () -> Unit) {
        viewModelScope.launch {
            runCatching { repository.addProduct(name, sku, buyPaise, sellPaise, stock, minStock) }
                .onSuccess { errorMessage = null; done() }
                .onFailure { errorMessage = it.message ?: "Could not save product" }
        }
    }

    fun adjust(product: ProductEntity, delta: Long) {
        viewModelScope.launch {
            runCatching { repository.adjustStock(product.id, delta, "Manual adjustment") }
                .onFailure { errorMessage = it.message ?: "Could not adjust stock" }
        }
    }
}

class InventoryViewModelFactory(private val repository: InventoryRepository) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(InventoryViewModel::class.java)) return InventoryViewModel(repository) as T
        throw IllegalArgumentException("Unknown ViewModel")
    }
}
