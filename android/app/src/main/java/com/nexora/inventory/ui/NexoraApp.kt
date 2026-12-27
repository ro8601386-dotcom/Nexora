package com.nexora.inventory.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.QueryStats
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.nexora.inventory.data.local.ProductEntity
import java.text.NumberFormat
import java.util.Locale

private val Canvas = Color(0xFF08111F)
private val Panel = Color(0xFF111D2D)
private val Cyan = Color(0xFF45D8FF)
private val Purple = Color(0xFF9C7CFF)
private val Green = Color(0xFF48D597)

@Composable
fun NexoraApp(vm: InventoryViewModel) {
    val nav = rememberNavController()
    Scaffold(
        containerColor = Canvas,
        topBar = { NexoraTopBar() },
        bottomBar = {
            NavigationBar(containerColor = Panel) {
                NavigationBarItem(selected = nav.currentDestination?.route == "dashboard", onClick = { nav.navigate("dashboard") }, icon = { androidx.compose.material3.Icon(Icons.Default.QueryStats, null) }, label = { Text("Overview") })
                NavigationBarItem(selected = nav.currentDestination?.route == "products", onClick = { nav.navigate("products") }, icon = { androidx.compose.material3.Icon(Icons.Default.Inventory2, null) }, label = { Text("Products") })
            }
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { nav.navigate("products") }, containerColor = Cyan, contentColor = Canvas) {
                androidx.compose.material3.Icon(Icons.Default.Add, contentDescription = "Add product")
            }
        }
    ) { inset ->
        NavHost(navController = nav, startDestination = "dashboard", modifier = Modifier.padding(inset)) {
            composable("dashboard") { DashboardScreen(vm) }
            composable("products") { ProductScreen(vm) }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NexoraTopBar() {
    TopAppBar(title = {
        Column {
            Text("NEXORA", color = Color.White, fontWeight = FontWeight.Black)
            Text("INVENTORY PRO  •  LOCAL MODE", color = Cyan, style = MaterialTheme.typography.labelSmall)
        }
    })
}

@Composable
private fun DashboardScreen(vm: InventoryViewModel) {
    val count by vm.productCount.collectAsState()
    val units by vm.unitCount.collectAsState()
    val value by vm.stockValuePaise.collectAsState()
    val low by vm.lowCount.collectAsState()
    val out by vm.outCount.collectAsState()
    val pending by vm.pendingSync.collectAsState()
    val products by vm.products.collectAsState()
    LazyColumn(modifier = Modifier.fillMaxSize().background(Canvas).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Text("Inventory overview", style = MaterialTheme.typography.headlineSmall, color = Color.White, fontWeight = FontWeight.Bold)
            Text("Live totals from this device's Room database", color = Color.LightGray)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricCard("Products", count.toString(), Cyan, Modifier.weight(1f))
                MetricCard("Units on hand", units.toString(), Purple, Modifier.weight(1f))
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricCard("Stock value", formatRupees(value), Green, Modifier.weight(1f))
                MetricCard("Low / zero", "$low / $out", Color(0xFFFFBB6E), Modifier.weight(1f))
            }
            Spacer(Modifier.height(10.dp))
            Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(18.dp)) {
                Column(Modifier.padding(16.dp)) {
                    Text("Sync queue", color = Color.White, fontWeight = FontWeight.SemiBold)
                    Text("$pending pending operation(s) · queued locally; remote sync needs signed-in session wiring", color = Color.LightGray)
                }
            }
            Spacer(Modifier.height(8.dp))
            Text("Recent products", style = MaterialTheme.typography.titleMedium, color = Color.White)
        }
        if (products.isEmpty()) item { EmptyCard("Your local catalog is empty. Tap + to add the first product.") }
        items(products.take(5), key = { it.id }) { ProductRow(it, onPlus = { vm.adjust(it, 1) }, onMinus = { vm.adjust(it, -1) }) }
    }
}

@Composable
private fun ProductScreen(vm: InventoryViewModel) {
    val products by vm.products.collectAsState()
    var showAdd by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().background(Canvas).padding(horizontal = 16.dp)) {
        Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            Column {
                Text("Products", style = MaterialTheme.typography.headlineSmall, color = Color.White, fontWeight = FontWeight.Bold)
                Text("Stored locally on this device", color = Color.LightGray)
            }
            Button(onClick = { showAdd = true }) { Text("Add") }
        }
        if (products.isEmpty()) EmptyCard("No products yet. Add one to begin local inventory tracking.")
        else LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(products, key = { it.id }) { ProductRow(it, onPlus = { vm.adjust(it, 1) }, onMinus = { vm.adjust(it, -1) }) }
        }
    }
    if (showAdd) AddProductDialog(vm, onDismiss = { showAdd = false })
}

@Composable
private fun MetricCard(title: String, value: String, accent: Color, modifier: Modifier = Modifier) {
    Card(modifier = modifier, colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(18.dp)) {
        Column(Modifier.padding(16.dp)) {
            Text(title, color = Color.LightGray, style = MaterialTheme.typography.labelMedium)
            Spacer(Modifier.height(8.dp))
            Text(value, color = accent, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun ProductRow(product: ProductEntity, onPlus: () -> Unit, onMinus: () -> Unit) {
    Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            Column(Modifier.weight(1f)) {
                Text(product.name, color = Color.White, fontWeight = FontWeight.SemiBold)
                Text("SKU ${product.sku} · ${formatRupees(product.sellingPricePaise)}", color = Color.LightGray, style = MaterialTheme.typography.bodySmall)
                Text("On hand: ${product.currentStock}  |  Min: ${product.minimumStock}", color = if (product.currentStock <= product.minimumStock) Color(0xFFFFBB6E) else Green, style = MaterialTheme.typography.bodySmall)
            }
            Column {
                OutlinedButton(onClick = onPlus) { Text("+1") }
                OutlinedButton(onClick = onMinus, enabled = product.currentStock > 0) { Text("−1") }
            }
        }
    }
}

@Composable
private fun EmptyCard(text: String) {
    Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
        Text(text, Modifier.padding(18.dp), color = Color.LightGray)
    }
}

@Composable
private fun AddProductDialog(vm: InventoryViewModel, onDismiss: () -> Unit) {
    var name by remember { mutableStateOf("") }
    var sku by remember { mutableStateOf("") }
    var purchase by remember { mutableStateOf("") }
    var sell by remember { mutableStateOf("") }
    var stock by remember { mutableStateOf("0") }
    var minimum by remember { mutableStateOf("0") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add product") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedTextField(name, { name = it }, label = { Text("Product name") }, singleLine = true)
                OutlinedTextField(sku, { sku = it }, label = { Text("SKU") }, singleLine = true)
                OutlinedTextField(purchase, { purchase = it }, label = { Text("Purchase price (₹)") }, singleLine = true)
                OutlinedTextField(sell, { sell = it }, label = { Text("Selling price (₹)") }, singleLine = true)
                OutlinedTextField(stock, { stock = it }, label = { Text("Opening stock") }, singleLine = true)
                OutlinedTextField(minimum, { minimum = it }, label = { Text("Minimum stock") }, singleLine = true)
                vm.errorMessage?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val buyPaise = rupeesToPaise(purchase)
                val sellPaise = rupeesToPaise(sell)
                val qty = stock.toLongOrNull()
                val minQty = minimum.toLongOrNull()
                if (buyPaise != null && sellPaise != null && qty != null && minQty != null) {
                    vm.addProduct(name, sku, buyPaise, sellPaise, qty, minQty) { onDismiss() }
                }
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

private fun rupeesToPaise(input: String): Long? = runCatching {
    val amount = input.trim().toBigDecimal()
    require(amount >= java.math.BigDecimal.ZERO)
    amount.movePointRight(2).setScale(0, java.math.RoundingMode.HALF_UP).longValueExact()
}.getOrNull()

private fun formatRupees(paise: Long): String = NumberFormat.getCurrencyInstance(Locale("en", "IN")).format(paise / 100.0)
