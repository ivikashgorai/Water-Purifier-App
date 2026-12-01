package org.waterpurifier.app.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.ShoppingCart
import org.waterpurifier.app.ui.AppViewModel
import org.waterpurifier.app.ui.components.EmptyStateUI
import org.waterpurifier.app.ui.components.LeafletMapPicker

@Composable
fun CartCheckoutScreen(
    vm: AppViewModel,
    onStartRazorpay: (amountPaise: Int, onPaymentSuccess: (String) -> Unit) -> Unit,
    onOrderPlaced: () -> Unit,
    onBrowseShop: () -> Unit
) {
    var address by remember(vm.currentUser?.address) { mutableStateOf(vm.currentUser?.address ?: "") }
    var showMap by remember { mutableStateOf(false) }
    val total = vm.cart.sumOf { vm.unitPrice(it.product) * it.qty }

    if (vm.cart.isEmpty()) {
        EmptyStateUI(
            icon = Icons.Default.ShoppingCart,
            title = "Your cart is empty",
            subtitle = "Add genuine RO purifiers, dispensers, pumps or spares to get started.",
            onBrowseShop = onBrowseShop,
            showPills = true
        )
        return
    }

    Column(Modifier.fillMaxSize().padding(14.dp)) {
        LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(vm.cart, key = { it.product.id }) { item ->
                val price = vm.unitPrice(item.product)
                Card(Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(item.product.name, fontWeight = FontWeight.SemiBold)
                            Text("₹$price × ${item.qty} = ₹${price * item.qty}", style = MaterialTheme.typography.bodySmall)
                        }
                        IconButton(onClick = { vm.updateCartQty(item.product.id, -1) }) {
                            Icon(Icons.Default.Remove, contentDescription = "Decrease")
                        }
                        Text("${item.qty}", fontWeight = FontWeight.Bold)
                        IconButton(onClick = { vm.updateCartQty(item.product.id, 1) }) {
                            Icon(Icons.Default.Add, contentDescription = "Increase")
                        }
                        IconButton(onClick = { vm.removeFromCart(item.product.id) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Remove")
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        
        if (showMap) {
            LeafletMapPicker { pickedAddress, lat, lon ->
                vm.reverseGeocode(lat, lon) { addr ->
                    address = addr
                }
                showMap = false
            }
            TextButton(onClick = { showMap = false }) { Text("Cancel Map") }
        } else {
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = address,
                    onValueChange = {
                        address = it
                        vm.searchAddress(it)
                    },
                    label = { Text("Delivery Address") },
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = { showMap = true }) {
                    Icon(Icons.Default.LocationOn, contentDescription = "Pick on Map")
                }
            }
            vm.addressSuggestions.take(3).forEach { suggestion ->
                Text(
                    text = suggestion,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            address = suggestion
                            vm.clearAddressSuggestions()
                        }
                        .padding(vertical = 4.dp)
                )
            }
        }

        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Total Payable", style = MaterialTheme.typography.titleMedium)
            Text("₹$total", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(10.dp))
        Button(
            onClick = {
                onStartRazorpay((total * 100).toInt()) { paymentId ->
                    vm.completeOrder(address.ifBlank { "Default Address" }, paymentId, onOrderPlaced)
                }
            },
            enabled = !vm.isLoading && address.isNotBlank(),
            modifier = Modifier.fillMaxWidth().height(50.dp)
        ) {
            Text("Pay ₹$total (Razorpay Test Mode)")
        }
    }
}
