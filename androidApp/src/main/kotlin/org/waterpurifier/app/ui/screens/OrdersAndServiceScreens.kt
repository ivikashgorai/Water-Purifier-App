package org.waterpurifier.app.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.ReceiptLong
import org.waterpurifier.app.ui.AppViewModel
import org.waterpurifier.app.ui.components.EmptyStateUI
import org.waterpurifier.app.ui.components.LeafletMapPicker

@Composable
fun OrdersScreen(vm: AppViewModel, onBrowseShop: () -> Unit) {
    if (vm.orders.isEmpty()) {
        EmptyStateUI(
            icon = Icons.Default.ReceiptLong,
            title = "No orders yet",
            subtitle = "Add genuine RO purifiers, dispensers, pumps or spares to get started.",
            onBrowseShop = onBrowseShop,
            showPills = false
        )
        return
    }
    LazyColumn(
        Modifier.fillMaxSize().padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(vm.orders, key = { it.id }) { order ->
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(order.orderId, fontWeight = FontWeight.Bold)
                        AssistChip(onClick = {}, label = { Text(order.orderStatus) })
                    }
                    Text("Total: ₹${order.totalAmount} · ${order.items.size} item(s)", fontWeight = FontWeight.Medium)
                    Text("Address: ${order.deliveryAddress}", style = MaterialTheme.typography.bodySmall)
                    if (order.paymentId.isNotBlank()) {
                        Text("Payment: ${order.paymentId}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
    }
}

@Composable
fun ServiceScreen(vm: AppViewModel) {
    val types = listOf("Installation", "AMC", "Filter Change", "Repair")
    var selectedType by remember { mutableStateOf("Installation") }
    var model by remember { mutableStateOf("") }
    var date by remember { mutableStateOf("") }
    var address by remember(vm.currentUser?.address) { mutableStateOf(vm.currentUser?.address ?: "") }
    var showMap by remember { mutableStateOf(false) }

    LazyColumn(
        Modifier.fillMaxSize().padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text("Book Technician Visit", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                types.forEach { t ->
                    FilterChip(selected = selectedType == t, onClick = { selectedType = t }, label = { Text(t) })
                }
            }
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(value = model, onValueChange = { model = it }, label = { Text("Purifier Model") }, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(value = date, onValueChange = { date = it }, label = { Text("Preferred Date (e.g. 05 Dec)") }, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(6.dp))
            
            if (showMap) {
                LeafletMapPicker { _, lat, lon ->
                    vm.reverseGeocode(lat, lon) { addr ->
                        address = addr
                    }
                    showMap = false
                }
                TextButton(onClick = { showMap = false }) { Text("Cancel Map") }
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Service Address") }, modifier = Modifier.weight(1f))
                    IconButton(onClick = { showMap = true }) {
                        Icon(Icons.Default.LocationOn, contentDescription = "Pick on Map")
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
            Button(
                onClick = {
                    vm.bookService(selectedType, model, date, address)
                    model = ""
                    date = ""
                },
                enabled = model.isNotBlank() && address.isNotBlank(),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Submit Service Request")
            }
            Spacer(Modifier.height(12.dp))
            Text("Your Service Requests", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }

        items(vm.bookings, key = { it.id }) { b ->
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${b.serviceType} (${b.bookingId})", fontWeight = FontWeight.SemiBold)
                        AssistChip(onClick = {}, label = { Text(b.status) })
                    }
                    Text("Model: ${b.purifierModel} · Date: ${b.preferredDate}", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@Composable
fun ProfileScreen(vm: AppViewModel) {
    val user = vm.currentUser ?: return
    Column(Modifier.fillMaxSize().padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(user.name, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text("Email: ${user.email}")
        Text("Phone: ${user.phone}")
        Text("Role: ${user.role.replaceFirstChar { it.uppercase() }}")
        if (user.role == "dealer") {
            Text("Business: ${user.businessName}")
            Text("Dealer Approval: ${user.dealerStatus}", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Dark Mode")
            Switch(checked = vm.darkMode, onCheckedChange = { vm.darkMode = it })
        }
        Spacer(Modifier.weight(1f))
        OutlinedButton(onClick = { vm.signOut() }, modifier = Modifier.fillMaxWidth()) {
            Text("Sign Out")
        }
    }
}
