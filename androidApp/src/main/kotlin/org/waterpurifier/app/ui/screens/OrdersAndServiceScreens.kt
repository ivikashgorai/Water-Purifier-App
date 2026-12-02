package org.waterpurifier.app.ui.screens

import android.app.DatePickerDialog
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import org.waterpurifier.app.model.Order
import org.waterpurifier.app.ui.AppViewModel
import org.waterpurifier.app.ui.components.EmptyStateUI
import org.waterpurifier.app.ui.components.LeafletMapPicker
import org.waterpurifier.app.ui.theme.LocalIsDarkTheme
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@Composable
fun OrdersScreen(
    vm: AppViewModel,
    onBrowseShop: () -> Unit,
    onOrderClick: (Order) -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val isDark = LocalIsDarkTheme.current
    val currency = remember {
        NumberFormat.getCurrencyInstance(Locale("en", "IN")).apply { maximumFractionDigits = 0 }
    }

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

    val filterTabs = listOf("All", "Active", "Delivered", "Cancelled")
    var selectedFilter by remember { mutableStateOf("All") }

    val filteredOrders = remember(vm.orders, selectedFilter) {
        when (selectedFilter) {
            "Active" -> vm.orders.filter { !isOrderDelivered(it.orderStatus) && !isOrderCancelled(it.orderStatus) }
            "Delivered" -> vm.orders.filter { isOrderDelivered(it.orderStatus) }
            "Cancelled" -> vm.orders.filter { isOrderCancelled(it.orderStatus) }
            else -> vm.orders
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(scheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(11.dp)
    ) {
        item(key = "orders_header") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "Your Orders",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = scheme.onBackground
                    )
                    Surface(
                        color = scheme.primaryContainer,
                        shape = CircleShape,
                        tonalElevation = 0.dp
                    ) {
                        Text(
                            "${vm.orders.size}",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = scheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                        )
                    }
                }

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(filterTabs, key = { it }) { filter ->
                        val selected = selectedFilter == filter
                        Surface(
                            onClick = { selectedFilter = filter },
                            shape = CircleShape,
                            color = if (selected) scheme.primary else scheme.surface,
                            tonalElevation = 0.dp,
                            border = if (selected) null else BorderStroke(1.dp, scheme.outline)
                        ) {
                            Text(
                                text = filter,
                                fontSize = 12.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) scheme.onPrimary else scheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                            )
                        }
                    }
                }
            }
        }

        if (filteredOrders.isEmpty()) {
            item(key = "orders_filtered_empty") {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = scheme.surface,
                    tonalElevation = 0.dp,
                    border = BorderStroke(1.dp, scheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            Icons.Default.ReceiptLong,
                            contentDescription = null,
                            tint = scheme.secondary,
                            modifier = Modifier.size(32.dp)
                        )
                        Text(
                            "No ${selectedFilter.lowercase()} orders",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = scheme.onSurface
                        )
                        OutlinedButton(
                            onClick = { selectedFilter = "All" },
                            shape = CircleShape,
                            border = BorderStroke(1.dp, scheme.outline)
                        ) {
                            Text("Show All Orders", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = scheme.primary)
                        }
                    }
                }
            }
        } else {
            items(filteredOrders, key = { it.id }) { order ->
                OrderListCard(
                    order = order,
                    currency = currency,
                    isDark = isDark,
                    onClick = { onOrderClick(order) }
                )
            }
        }
    }
}

@Composable
private fun OrderListCard(
    order: Order,
    currency: NumberFormat,
    isDark: Boolean,
    onClick: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val firstItem = order.items.firstOrNull()
    val extraCount = (order.items.size - 1).coerceAtLeast(0)
    val tealLink = if (isDark) Color(0xFF22D3EE) else Color(0xFF0E7490)

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = scheme.surface,
        tonalElevation = 0.dp,
        shadowElevation = if (isDark) 0.dp else 1.dp,
        border = BorderStroke(1.dp, scheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(11.dp)
        ) {
            // Header Row: Order ID, Formatted Timestamp, Status Badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        order.orderId,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 14.5.sp,
                        color = scheme.onSurface
                    )
                    Text(
                        formatOrderDateTime(order.createdAtMillis),
                        fontSize = 11.5.sp,
                        color = scheme.onSurfaceVariant,
                        fontWeight = FontWeight.Medium
                    )
                }
                OrderStatusBadge(status = order.orderStatus, isDark = isDark)
            }

            // Product Preview Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(11.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.White)
                        .border(1.dp, scheme.outline, RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    if (!firstItem?.imageUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = firstItem?.imageUrl,
                            contentDescription = firstItem?.name,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(5.dp)
                        )
                    } else {
                        Icon(
                            Icons.Default.WaterDrop,
                            contentDescription = null,
                            tint = Color(0xFF0E7490),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = firstItem?.name ?: "Water Purifier Order",
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = scheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (firstItem != null) {
                        Text(
                            text = "${currency.format(firstItem.unitPrice)} × ${firstItem.qty}",
                            fontSize = 11.5.sp,
                            color = scheme.onSurfaceVariant,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    if (extraCount > 0) {
                        Text(
                            text = "+ $extraCount more item${if (extraCount > 1) "s" else ""}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = tealLink
                        )
                    }
                }

                Text(
                    text = currency.format(order.totalAmount),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = scheme.onSurface
                )
            }

            // Compact 4-Step Live Progress Bar
            OrderStepProgressBar(
                status = order.orderStatus,
                isDark = isDark,
                showLabels = true
            )

            Box(Modifier.fillMaxWidth().height(1.dp).background(scheme.outline))

            // Footer Row: Address & CTA
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        Icons.Default.LocationOn,
                        contentDescription = null,
                        tint = scheme.onSurfaceVariant,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = order.deliveryAddress.ifBlank { "Delivery address saved" },
                        fontSize = 11.5.sp,
                        color = scheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(Modifier.width(8.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "View Details & Invoice",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = tealLink
                    )
                    Icon(
                        Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = tealLink,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

private data class ServiceTypeMeta(
    val name: String,
    val icon: ImageVector
)

private val SERVICE_TYPE_OPTIONS = listOf(
    ServiceTypeMeta("Installation", Icons.Default.Handyman),
    ServiceTypeMeta("AMC", Icons.Default.VerifiedUser),
    ServiceTypeMeta("Filter Change", Icons.Default.FilterAlt),
    ServiceTypeMeta("Repair", Icons.Default.Build),
    ServiceTypeMeta("Other", Icons.Default.SupportAgent)
)

private val SERVICE_TIME_SLOTS = listOf(
    "9 AM – 12 PM",
    "12 PM – 4 PM",
    "4 PM – 7 PM"
)

private const val OTHER_MODEL_OPTION = "Other Model (Enter manually)"

@Composable
fun ServiceScreen(
    vm: AppViewModel,
    onOpenHistory: () -> Unit = {}
) {
    val context = LocalContext.current
    val scheme = MaterialTheme.colorScheme
    val isDark = LocalIsDarkTheme.current
    val tealAccent = if (isDark) Color(0xFF22D3EE) else Color(0xFF0E7490)

    var selectedType by remember { mutableStateOf("Installation") }
    var otherReason by remember { mutableStateOf("") }
    var issueNotes by remember { mutableStateOf("") }

    var modelDropdownExpanded by remember { mutableStateOf(false) }
    var selectedModelOption by remember { mutableStateOf("") }
    var customModel by remember { mutableStateOf("") }

    var preferredDate by remember { mutableStateOf("") }
    var selectedTimeSlot by remember { mutableStateOf(SERVICE_TIME_SLOTS.first()) }

    val initialAddress = remember(vm.selectedAddress?.id, vm.currentUser?.address) {
        vm.selectedAddress?.toFormattedString()?.takeIf { it.isNotBlank() }
            ?: vm.currentUser?.address.orEmpty()
    }
    var address by remember(initialAddress) { mutableStateOf(initialAddress) }
    var pickedLat by remember { mutableDoubleStateOf(vm.selectedAddress?.lat ?: 0.0) }
    var pickedLng by remember { mutableDoubleStateOf(vm.selectedAddress?.lng ?: 0.0) }
    var showMap by remember { mutableStateOf(false) }

    var formError by remember { mutableStateOf<String?>(null) }
    var confirmedBookingId by remember { mutableStateOf<String?>(null) }

    val applianceProducts = remember(vm.products) {
        val primary = vm.products.filter {
            it.category.equals("Purifiers", ignoreCase = true) ||
                it.category.equals("Dispensers", ignoreCase = true)
        }
        primary.ifEmpty { vm.products }
    }

    val dropdownArrowRot by animateFloatAsState(
        targetValue = if (modelDropdownExpanded) 180f else 0f,
        animationSpec = tween(220),
        label = "modelDropdownChevron"
    )

    val resolvedModel = if (selectedModelOption == OTHER_MODEL_OPTION) {
        customModel.trim()
    } else {
        selectedModelOption.trim()
    }

    fun openMaterialDatePicker() {
        val cal = Calendar.getInstance()
        val dialog = DatePickerDialog(
            context,
            { _, year, month, dayOfMonth ->
                val chosen = Calendar.getInstance().apply {
                    set(year, month, dayOfMonth, 0, 0, 0)
                }
                preferredDate = SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH).format(chosen.time)
                formError = null
            },
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH)
        )
        dialog.datePicker.minDate = System.currentTimeMillis() - 1000L
        dialog.show()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(scheme.background)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Enterprise Header Row + History Pill
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "Book Service",
                    fontSize = 21.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = scheme.onBackground
                )
                Text(
                    "Certified AquaPure Technicians",
                    fontSize = 12.sp,
                    color = scheme.onSurfaceVariant
                )
            }

            Surface(
                onClick = onOpenHistory,
                shape = CircleShape,
                color = scheme.secondaryContainer,
                tonalElevation = 0.dp,
                border = BorderStroke(1.dp, scheme.outline)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        Icons.Default.History,
                        contentDescription = null,
                        tint = scheme.onSecondaryContainer,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        "History (${vm.bookings.size})",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = scheme.onSecondaryContainer
                    )
                }
            }
        }

        // Sleek Booking Confirmed Banner
        AnimatedVisibility(
            visible = confirmedBookingId != null,
            enter = expandVertically(spring(dampingRatio = 0.85f)) + fadeIn(),
            exit = shrinkVertically(spring(dampingRatio = 0.85f)) + fadeOut()
        ) {
            val bid = confirmedBookingId ?: ""
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (isDark) Color(0xFF10B981).copy(alpha = 0.16f) else Color(0xFFECFDF5),
                border = BorderStroke(1.dp, if (isDark) Color(0xFF10B981).copy(alpha = 0.4f) else Color(0xFF99F6E4)),
                tonalElevation = 0.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = if (isDark) Color(0xFF6EE7B7) else Color(0xFF0F766E),
                        modifier = Modifier.size(22.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "Booking Confirmed ($bid)",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = scheme.onSurface
                        )
                        Text(
                            "A certified technician will be assigned shortly.",
                            fontSize = 11.sp,
                            color = scheme.onSurfaceVariant
                        )
                    }
                    Surface(
                        onClick = {
                            confirmedBookingId = null
                            onOpenHistory()
                        },
                        shape = CircleShape,
                        color = scheme.primary,
                        tonalElevation = 0.dp
                    ) {
                        Text(
                            "View Timeline",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = scheme.onPrimary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        // Main Booking Form Card
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = scheme.surface,
            tonalElevation = 0.dp,
            shadowElevation = if (isDark) 0.dp else 1.dp,
            border = BorderStroke(1.dp, scheme.outline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // 1. Service Type Animated Grid
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Service Type",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = scheme.onSurface
                    )
                    SERVICE_TYPE_OPTIONS.chunked(2).forEach { rowOptions ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowOptions.forEach { opt ->
                                val selected = selectedType == opt.name
                                Surface(
                                    onClick = {
                                        selectedType = opt.name
                                        formError = null
                                        confirmedBookingId = null
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (selected) scheme.primary else scheme.surfaceVariant,
                                    tonalElevation = 0.dp,
                                    border = if (selected) null else BorderStroke(1.dp, scheme.outline),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(44.dp)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(horizontal = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        Icon(
                                            imageVector = opt.icon,
                                            contentDescription = null,
                                            tint = if (selected) scheme.onPrimary else tealAccent,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = opt.name,
                                            fontSize = 12.sp,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                                            color = if (selected) scheme.onPrimary else scheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                            if (rowOptions.size == 1) {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }

                    AnimatedVisibility(
                        visible = selectedType == "Other",
                        enter = expandVertically(spring(dampingRatio = 0.85f)) + fadeIn(),
                        exit = shrinkVertically(spring(dampingRatio = 0.85f)) + fadeOut()
                    ) {
                        ServiceSoftField(
                            label = "Specify Service / Reason *",
                            placeholder = "e.g. Uninstallation, TDS check, Leakage fix",
                            value = otherReason,
                            onValueChange = { otherReason = it; formError = null },
                            leadingIcon = Icons.Default.EditNote
                        )
                    }

                    ServiceSoftField(
                        label = "Issue / Notes (Optional)",
                        placeholder = "Describe any issue, low flow, noise or instructions...",
                        value = issueNotes,
                        onValueChange = { issueNotes = it },
                        leadingIcon = Icons.Default.Description,
                        singleLine = false,
                        minLines = 2
                    )
                }

                // 2. Purifier / Appliance Model Dropdown (Soft-filled inline animated selector)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        "Purifier / Appliance Model *",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = scheme.onSurface
                    )

                    Surface(
                        onClick = { modelDropdownExpanded = !modelDropdownExpanded },
                        shape = RoundedCornerShape(14.dp),
                        color = scheme.surfaceVariant,
                        tonalElevation = 0.dp,
                        border = BorderStroke(
                            width = if (modelDropdownExpanded) 1.4.dp else 1.dp,
                            color = if (modelDropdownExpanded) scheme.primary else scheme.outline
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                Icons.Default.WaterDrop,
                                contentDescription = null,
                                tint = tealAccent,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = selectedModelOption.ifBlank { "Select Purifier or Dispenser" },
                                fontSize = 13.sp,
                                fontWeight = if (selectedModelOption.isNotBlank()) FontWeight.SemiBold else FontWeight.Medium,
                                color = if (selectedModelOption.isNotBlank()) scheme.onSurface else scheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(
                                Icons.Default.KeyboardArrowDown,
                                contentDescription = "Select model",
                                tint = scheme.onSurfaceVariant,
                                modifier = Modifier
                                    .size(19.dp)
                                    .rotate(dropdownArrowRot)
                            )
                        }
                    }

                    AnimatedVisibility(
                        visible = modelDropdownExpanded,
                        enter = expandVertically(spring(dampingRatio = 0.85f)) + fadeIn(),
                        exit = shrinkVertically(spring(dampingRatio = 0.85f)) + fadeOut()
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = scheme.surface,
                            tonalElevation = 0.dp,
                            shadowElevation = if (isDark) 0.dp else 3.dp,
                            border = BorderStroke(1.dp, scheme.outline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 230.dp)
                                    .verticalScroll(rememberScrollState())
                                    .padding(vertical = 4.dp)
                            ) {
                                applianceProducts.forEachIndexed { idx, prod ->
                                    val isChosen = selectedModelOption == prod.name
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                selectedModelOption = prod.name
                                                modelDropdownExpanded = false
                                                formError = null
                                            }
                                            .background(if (isChosen) scheme.primaryContainer.copy(alpha = 0.5f) else Color.Transparent)
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.WaterDrop,
                                            contentDescription = null,
                                            tint = if (isChosen) scheme.primary else tealAccent,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                prod.name,
                                                fontSize = 12.5.sp,
                                                fontWeight = if (isChosen) FontWeight.Bold else FontWeight.Medium,
                                                color = scheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (prod.category.isNotBlank()) {
                                                Text(
                                                    prod.category,
                                                    fontSize = 10.5.sp,
                                                    color = scheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                        if (isChosen) {
                                            Icon(
                                                Icons.Default.Check,
                                                contentDescription = null,
                                                tint = scheme.primary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                    Box(Modifier.fillMaxWidth().height(1.dp).background(scheme.outline))
                                }

                                val isOtherModel = selectedModelOption == OTHER_MODEL_OPTION
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            selectedModelOption = OTHER_MODEL_OPTION
                                            modelDropdownExpanded = false
                                            formError = null
                                        }
                                        .background(if (isOtherModel) scheme.primaryContainer.copy(alpha = 0.5f) else Color.Transparent)
                                        .padding(horizontal = 12.dp, vertical = 11.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        Icons.Default.Edit,
                                        contentDescription = null,
                                        tint = tealAccent,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        OTHER_MODEL_OPTION,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = scheme.primary,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (isOtherModel) {
                                        Icon(Icons.Default.Check, null, tint = scheme.primary, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }

                    AnimatedVisibility(
                        visible = selectedModelOption == OTHER_MODEL_OPTION,
                        enter = expandVertically(spring(dampingRatio = 0.85f)) + fadeIn(),
                        exit = shrinkVertically(spring(dampingRatio = 0.85f)) + fadeOut()
                    ) {
                        ServiceSoftField(
                            label = "Enter Custom Purifier Model *",
                            placeholder = "e.g. Kent Grand+ / Aquaguard Marvel / Commercial 50 LPH",
                            value = customModel,
                            onValueChange = { customModel = it; formError = null },
                            leadingIcon = Icons.Default.PrecisionManufacturing
                        )
                    }
                }

                // 3. Date Picker & Time Slot Pills
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Preferred Visit Date & Time *",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = scheme.onSurface
                    )

                    Surface(
                        onClick = { openMaterialDatePicker() },
                        shape = RoundedCornerShape(14.dp),
                        color = scheme.surfaceVariant,
                        tonalElevation = 0.dp,
                        border = BorderStroke(1.dp, scheme.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                Icons.Default.CalendarMonth,
                                contentDescription = "Pick Date",
                                tint = tealAccent,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = preferredDate.ifBlank { "Tap to choose preferred date" },
                                fontSize = 13.sp,
                                fontWeight = if (preferredDate.isNotBlank()) FontWeight.SemiBold else FontWeight.Medium,
                                color = if (preferredDate.isNotBlank()) scheme.onSurface else scheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                if (preferredDate.isBlank()) "Select" else "Change",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = tealAccent
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        SERVICE_TIME_SLOTS.forEach { slot ->
                            val selected = selectedTimeSlot == slot
                            Surface(
                                onClick = { selectedTimeSlot = slot },
                                shape = CircleShape,
                                color = if (selected) scheme.primary else scheme.surfaceVariant,
                                tonalElevation = 0.dp,
                                border = if (selected) null else BorderStroke(1.dp, scheme.outline),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(36.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        slot,
                                        fontSize = 10.5.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) scheme.onPrimary else scheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                // 4. Service Address & Inline Map Picker
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Service Address *",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = scheme.onSurface
                        )

                        Surface(
                            onClick = { showMap = !showMap },
                            shape = CircleShape,
                            color = if (isDark) Color(0xFF13313B) else Color(0xFFECFEFF),
                            border = BorderStroke(1.dp, tealAccent.copy(alpha = 0.35f)),
                            tonalElevation = 0.dp
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    Icons.Default.MyLocation,
                                    contentDescription = null,
                                    tint = tealAccent,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    if (showMap) "Hide Map" else "Pick on Map",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = tealAccent
                                )
                            }
                        }
                    }

                    AnimatedVisibility(
                        visible = showMap,
                        enter = expandVertically(spring(dampingRatio = 0.85f)) + fadeIn(),
                        exit = shrinkVertically(spring(dampingRatio = 0.85f)) + fadeOut()
                    ) {
                        LeafletMapPicker(
                            initialLat = if (pickedLat != 0.0) pickedLat else 22.8046,
                            initialLon = if (pickedLng != 0.0) pickedLng else 86.2029,
                            onClose = { showMap = false }
                        ) { _, lat, lon ->
                            pickedLat = lat
                            pickedLng = lon
                            vm.reverseGeocode(lat, lon) { resolvedAddr ->
                                address = resolvedAddr
                                formError = null
                            }
                            showMap = false
                        }
                    }

                    ServiceSoftField(
                        label = "House / Street / Area",
                        placeholder = "Enter full address or pick pin on map",
                        value = address,
                        onValueChange = { address = it; formError = null },
                        leadingIcon = Icons.Default.LocationOn,
                        singleLine = false,
                        minLines = 2
                    )
                }

                formError?.let { err ->
                    Surface(
                        color = scheme.errorContainer,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Default.ErrorOutline, null, tint = scheme.error, modifier = Modifier.size(16.dp))
                            Text(err, color = scheme.error, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                        }
                    }
                }

                // 5. Submit CTA Button
                Button(
                    onClick = {
                        val validationErr = when {
                            selectedType == "Other" && otherReason.isBlank() -> "Please specify your service reason"
                            resolvedModel.isBlank() -> "Please select or enter your purifier model"
                            preferredDate.isBlank() -> "Please pick a preferred visit date"
                            address.isBlank() -> "Please enter or pin your service address"
                            else -> null
                        }
                        if (validationErr != null) {
                            formError = validationErr
                        } else {
                            val combinedReason = if (selectedType == "Other") {
                                listOf(otherReason.trim(), issueNotes.trim())
                                    .filter { it.isNotBlank() }
                                    .joinToString(" — ")
                            } else {
                                issueNotes.trim()
                            }
                            vm.bookService(
                                type = selectedType,
                                model = resolvedModel,
                                date = preferredDate,
                                address = address.trim(),
                                timeSlot = selectedTimeSlot,
                                issueReason = combinedReason,
                                lat = pickedLat,
                                lng = pickedLng
                            ) { bookingId ->
                                confirmedBookingId = bookingId
                                otherReason = ""
                                issueNotes = ""
                                customModel = ""
                                selectedModelOption = ""
                                preferredDate = ""
                                formError = null
                            }
                        }
                    },
                    enabled = !vm.isLoading,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = scheme.primary,
                        contentColor = scheme.onPrimary
                    ),
                    shape = CircleShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    if (vm.isLoading) {
                        CircularProgressIndicator(
                            color = scheme.onPrimary,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "Submitting Request...",
                            fontWeight = FontWeight.Bold,
                            color = scheme.onPrimary
                        )
                    } else {
                        Icon(Icons.Default.CheckCircle, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "Confirm Service Booking",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = scheme.onPrimary
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(28.dp))
    }
}

@Composable
private fun ServiceSoftField(
    label: String,
    placeholder: String,
    value: String,
    onValueChange: (String) -> Unit,
    leadingIcon: ImageVector,
    singleLine: Boolean = true,
    minLines: Int = 1
) {
    val scheme = MaterialTheme.colorScheme
    var focused by remember { mutableStateOf(false) }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = scheme.surfaceVariant,
        tonalElevation = 0.dp,
        border = BorderStroke(
            width = if (focused) 1.4.dp else 1.dp,
            color = if (focused) scheme.primary else scheme.outline
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = if (singleLine) Alignment.CenterVertically else Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = if (focused) scheme.primary else scheme.secondary,
                modifier = Modifier
                    .padding(top = if (singleLine) 0.dp else 2.dp)
                    .size(18.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    label,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (focused) scheme.secondary else scheme.onSurfaceVariant
                )
                Spacer(Modifier.height(2.dp))
                Box(contentAlignment = Alignment.TopStart) {
                    if (value.isEmpty()) {
                        Text(
                            placeholder,
                            fontSize = 12.5.sp,
                            color = scheme.onSurfaceVariant.copy(alpha = 0.65f)
                        )
                    }
                    BasicTextField(
                        value = value,
                        onValueChange = onValueChange,
                        singleLine = singleLine,
                        minLines = minLines,
                        maxLines = if (singleLine) 1 else 4,
                        textStyle = TextStyle(
                            color = scheme.onSurface,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        cursorBrush = SolidColor(scheme.primary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .onFocusChanged { focused = it.isFocused }
                    )
                }
            }
        }
    }
}

@Composable
fun ProfileScreen(
    vm: AppViewModel,
    onOpenOrders: () -> Unit = {},
    onOpenWishlist: () -> Unit = {},
    onOpenServiceHistory: () -> Unit = {},
    onOpenUserInfo: () -> Unit = {},
    onOpenSavedAddresses: () -> Unit = {},
    onOpenReferral: () -> Unit = {}
) {
    val user = vm.currentUser ?: return
    val scheme = MaterialTheme.colorScheme
    val isDark = LocalIsDarkTheme.current
    val initialChar = user.name.trim().firstOrNull()?.uppercase() ?: "U"

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(scheme.background)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Compact Profile Hero Header Card
        Surface(
            onClick = onOpenUserInfo,
            shape = RoundedCornerShape(20.dp),
            color = Color.Transparent,
            tonalElevation = 0.dp,
            shadowElevation = if (isDark) 0.dp else 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(Color(0xFF0F2942), Color(0xFF164E63))
                        )
                    )
                    .padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.16f))
                            .border(1.dp, Color.White.copy(alpha = 0.3f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = initialChar,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = user.name.ifBlank { "AquaPure User" },
                            fontSize = 17.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = user.email,
                            fontSize = 12.sp,
                            color = Color.White.copy(alpha = 0.8f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(1.dp))
                        Surface(
                            color = Color.White.copy(alpha = 0.16f),
                            shape = CircleShape,
                            tonalElevation = 0.dp
                        ) {
                            Text(
                                text = if (user.role == "dealer") {
                                    "Dealer • ${user.dealerStatus}"
                                } else {
                                    "Customer"
                                },
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 2.dp)
                            )
                        }
                    }

                    Surface(
                        onClick = onOpenUserInfo,
                        color = Color.White.copy(alpha = 0.18f),
                        shape = CircleShape,
                        tonalElevation = 0.dp
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Profile",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Icon(
                                Icons.Default.ChevronRight,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }
            }
        }

        // 2. Quick Stats Row (3 Equal White Cards)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ProfileQuickStatCard(
                count = vm.orders.size,
                label = "Orders",
                isDark = isDark,
                onClick = onOpenOrders,
                modifier = Modifier.weight(1f)
            )
            ProfileQuickStatCard(
                count = vm.bookings.size,
                label = "Services",
                isDark = isDark,
                onClick = onOpenServiceHistory,
                modifier = Modifier.weight(1f)
            )
            ProfileQuickStatCard(
                count = vm.wishlistIds.size,
                label = "Wishlist",
                isDark = isDark,
                onClick = onOpenWishlist,
                modifier = Modifier.weight(1f)
            )
        }

        // 3. Concise Grouped ACCOUNT Menu Card
        Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Text(
                text = "ACCOUNT",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = if (isDark) scheme.onSurfaceVariant else Color(0xFF64748B),
                letterSpacing = 1.sp,
                modifier = Modifier.padding(horizontal = 4.dp)
            )

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = scheme.surface,
                tonalElevation = 0.dp,
                shadowElevation = if (isDark) 0.dp else 1.dp,
                border = BorderStroke(1.dp, scheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    ProfileMenuRow(
                        icon = Icons.Default.PersonOutline,
                        title = "Personal Information",
                        subtitle = "Name, phone, email & account role",
                        isDark = isDark,
                        onClick = onOpenUserInfo
                    )
                    Box(Modifier.fillMaxWidth().height(1.dp).background(scheme.outline))

                    ProfileMenuRow(
                        icon = Icons.Default.Build,
                        title = "Service History",
                        subtitle = "${vm.bookings.size} technician ${if (vm.bookings.size == 1) "visit" else "visits"}",
                        isDark = isDark,
                        onClick = onOpenServiceHistory
                    )
                    Box(Modifier.fillMaxWidth().height(1.dp).background(scheme.outline))

                    ProfileMenuRow(
                        icon = Icons.Default.FavoriteBorder,
                        title = "My Wishlist",
                        subtitle = "${vm.wishlistIds.size} saved ${if (vm.wishlistIds.size == 1) "item" else "items"}",
                        isDark = isDark,
                        onClick = onOpenWishlist
                    )
                    Box(Modifier.fillMaxWidth().height(1.dp).background(scheme.outline))

                    ProfileMenuRow(
                        icon = Icons.Default.LocationOn,
                        title = "Saved Addresses",
                        subtitle = "${vm.savedAddresses.size} saved ${if (vm.savedAddresses.size == 1) "address" else "addresses"}",
                        isDark = isDark,
                        onClick = onOpenSavedAddresses
                    )
                    Box(Modifier.fillMaxWidth().height(1.dp).background(scheme.outline))

                    ProfileMenuRow(
                        icon = Icons.Default.CardGiftcard,
                        title = "Refer & Earn",
                        subtitle = "Wallet: ₹${user.referralCredits} · Earn ₹200 per friend",
                        isDark = isDark,
                        onClick = onOpenReferral
                    )
                }
            }
        }

        // 4. PREFERENCES Section + Custom Animated Light / Dark Segmented Pill Toggle
        Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Text(
                text = "PREFERENCES",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = if (isDark) scheme.onSurfaceVariant else Color(0xFF64748B),
                letterSpacing = 1.sp,
                modifier = Modifier.padding(horizontal = 4.dp)
            )

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = scheme.surface,
                tonalElevation = 0.dp,
                shadowElevation = if (isDark) 0.dp else 1.dp,
                border = BorderStroke(1.dp, scheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isDark) Color(0xFF13313B) else Color(0xFFECFEFF)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (vm.darkMode) Icons.Default.DarkMode else Icons.Default.LightMode,
                                contentDescription = null,
                                tint = if (isDark) Color(0xFF22D3EE) else Color(0xFF0E7490),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Column {
                            Text(
                                "Appearance",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = scheme.onSurface
                            )
                            Text(
                                "Theme",
                                fontSize = 11.5.sp,
                                color = scheme.onSurfaceVariant
                            )
                        }
                    }

                    ThemeSegmentedToggle(
                        darkMode = vm.darkMode,
                        isDarkTheme = isDark,
                        onSelect = { vm.darkMode = it }
                    )
                }
            }
        }

        Spacer(Modifier.height(4.dp))

        // 5. Polished Soft-Red Sign Out Pill Button
        val signOutBg = if (isDark) scheme.errorContainer.copy(alpha = 0.28f) else Color(0xFFFEF2F2)
        val signOutBorder = if (isDark) scheme.error.copy(alpha = 0.45f) else Color(0xFFFECACA)
        val signOutTint = if (isDark) scheme.error else Color(0xFFDC2626)

        Surface(
            onClick = { vm.signOut() },
            shape = CircleShape,
            color = signOutBg,
            tonalElevation = 0.dp,
            border = BorderStroke(1.dp, signOutBorder),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.Logout,
                    contentDescription = null,
                    tint = signOutTint,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    "Sign Out",
                    color = signOutTint,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 2.dp, bottom = 6.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                "AquaPure Store • v1.0",
                fontSize = 11.sp,
                color = scheme.onSurfaceVariant,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
private fun ProfileQuickStatCard(
    count: Int,
    label: String,
    isDark: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = scheme.surface,
        tonalElevation = 0.dp,
        shadowElevation = if (isDark) 0.dp else 1.dp,
        border = BorderStroke(1.dp, scheme.outline),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = "$count",
                fontSize = 18.sp,
                fontWeight = FontWeight.ExtraBold,
                color = scheme.onSurface
            )
            Text(
                text = label,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = scheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ProfileMenuRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    isDark: Boolean,
    onClick: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val iconBg = if (isDark) Color(0xFF13313B) else Color(0xFFECFEFF)
    val iconTint = if (isDark) Color(0xFF22D3EE) else Color(0xFF0E7490)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(iconBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(18.dp))
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(
                title,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = scheme.onSurface
            )
            Text(
                subtitle,
                fontSize = 11.5.sp,
                color = scheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Icon(
            Icons.Default.ChevronRight,
            contentDescription = null,
            tint = scheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun ThemeSegmentedToggle(
    darkMode: Boolean,
    isDarkTheme: Boolean,
    onSelect: (Boolean) -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val trackBg = if (isDarkTheme) Color(0xFF1E2936) else Color(0xFFEFF3F7)
    val activeBg = if (isDarkTheme) Color(0xFF38BDF8) else Color(0xFF0F2942)
    val activeText = if (isDarkTheme) Color(0xFF082F49) else Color.White

    Surface(
        shape = CircleShape,
        color = trackBg,
        border = BorderStroke(1.dp, scheme.outline),
        tonalElevation = 0.dp
    ) {
        Row(
            modifier = Modifier.padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            listOf(
                Triple(false, "Light", Icons.Default.LightMode),
                Triple(true, "Dark", Icons.Default.DarkMode)
            ).forEach { (isDarkOption, label, icon) ->
                val selected = darkMode == isDarkOption
                val pillColor by animateColorAsState(
                    targetValue = if (selected) activeBg else Color.Transparent,
                    animationSpec = tween(220),
                    label = "themePillBg"
                )
                val contentColor by animateColorAsState(
                    targetValue = if (selected) activeText else scheme.onSurfaceVariant,
                    animationSpec = tween(220),
                    label = "themePillFg"
                )

                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(pillColor)
                        .clickable { onSelect(isDarkOption) }
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(icon, contentDescription = null, tint = contentColor, modifier = Modifier.size(13.dp))
                    Text(
                        label,
                        fontSize = 11.5.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                        color = contentColor
                    )
                }
            }
        }
    }
}
