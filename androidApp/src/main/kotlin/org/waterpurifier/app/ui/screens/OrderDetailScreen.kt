package org.waterpurifier.app.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import org.waterpurifier.app.model.Order
import org.waterpurifier.app.model.OrderItem
import org.waterpurifier.app.model.Product
import org.waterpurifier.app.ui.AppViewModel
import org.waterpurifier.app.ui.theme.LocalIsDarkTheme
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

internal val ORDER_STEPS = listOf("Placed", "Confirmed", "Shipped", "Delivered")

internal fun formatOrderDateTime(millis: Long): String {
    if (millis <= 0L) return "Just placed"
    val sdf = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.ENGLISH)
    return sdf.format(Date(millis))
}

internal fun orderStepIndex(status: String): Int {
    return when (status.trim().lowercase()) {
        "placed" -> 0
        "confirmed", "processing" -> 1
        "shipped", "out for delivery", "dispatched" -> 2
        "delivered", "completed" -> 3
        else -> 0
    }
}

internal fun isOrderCancelled(status: String): Boolean =
    status.trim().lowercase() in listOf("cancelled", "canceled")

internal fun isOrderDelivered(status: String): Boolean =
    status.trim().lowercase() in listOf("delivered", "completed")

@Composable
internal fun OrderStatusBadge(status: String, isDark: Boolean) {
    val scheme = MaterialTheme.colorScheme
    val normalized = status.trim().lowercase()
    val (bg, fg) = when (normalized) {
        "delivered", "completed" -> {
            if (isDark) Color(0xFF10B981).copy(alpha = 0.2f) to Color(0xFF6EE7B7)
            else Color(0xFFECFDF5) to Color(0xFF0F766E)
        }
        "cancelled", "canceled" -> scheme.errorContainer to scheme.error
        "shipped", "out for delivery", "dispatched" -> {
            if (isDark) Color(0xFF38BDF8).copy(alpha = 0.18f) to Color(0xFF7DD3FC)
            else Color(0xFFE0F2FE) to Color(0xFF0F2942)
        }
        "confirmed", "processing" -> {
            if (isDark) Color(0xFF13313B) to Color(0xFF22D3EE)
            else Color(0xFFECFEFF) to Color(0xFF0E7490)
        }
        else -> scheme.surfaceVariant to scheme.onSurface
    }

    Surface(
        color = bg,
        shape = RoundedCornerShape(8.dp),
        tonalElevation = 0.dp
    ) {
        Text(
            text = status.ifBlank { "Placed" },
            color = fg,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
        )
    }
}

@Composable
internal fun OrderStepProgressBar(
    status: String,
    isDark: Boolean,
    showLabels: Boolean
) {
    val scheme = MaterialTheme.colorScheme
    if (isOrderCancelled(status)) {
        Surface(
            color = scheme.errorContainer.copy(alpha = if (isDark) 0.35f else 0.7f),
            shape = RoundedCornerShape(10.dp),
            tonalElevation = 0.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.Default.Cancel, null, tint = scheme.error, modifier = Modifier.size(15.dp))
                Text(
                    "This order was cancelled",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = scheme.error
                )
            }
        }
        return
    }

    val currentStep = orderStepIndex(status)
    val tealColor = if (isDark) Color(0xFF22D3EE) else Color(0xFF0E7490)

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ORDER_STEPS.forEachIndexed { idx, _ ->
                val done = idx <= currentStep
                val isCurrent = idx == currentStep
                val dotColor by animateColorAsState(
                    targetValue = if (done) tealColor else scheme.outline,
                    animationSpec = tween(280),
                    label = "stepDotColor"
                )
                val dotSize by animateDpAsState(
                    targetValue = if (isCurrent && showLabels) 18.dp else if (showLabels) 14.dp else if (isCurrent) 11.dp else 9.dp,
                    animationSpec = spring(dampingRatio = 0.7f),
                    label = "stepDotSize"
                )

                Box(
                    modifier = Modifier
                        .size(dotSize)
                        .clip(CircleShape)
                        .background(dotColor),
                    contentAlignment = Alignment.Center
                ) {
                    if (done && showLabels) {
                        Icon(
                            Icons.Default.Check,
                            contentDescription = null,
                            tint = if (isDark) Color(0xFF082F49) else Color.White,
                            modifier = Modifier.size(10.dp)
                        )
                    }
                }

                if (idx < ORDER_STEPS.lastIndex) {
                    val lineFilled = idx < currentStep
                    val lineColor by animateColorAsState(
                        targetValue = if (lineFilled) tealColor else scheme.outline,
                        animationSpec = tween(300),
                        label = "stepLineColor"
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(2.5.dp)
                            .padding(horizontal = 3.dp)
                            .clip(CircleShape)
                            .background(lineColor)
                    )
                }
            }
        }

        if (showLabels) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                ORDER_STEPS.forEachIndexed { idx, stepName ->
                    val reached = idx <= currentStep
                    Text(
                        text = stepName,
                        fontSize = 10.5.sp,
                        fontWeight = if (reached) FontWeight.Bold else FontWeight.Medium,
                        color = if (reached) scheme.onSurface else scheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
fun OrderDetailScreen(
    order: Order,
    vm: AppViewModel,
    onBack: () -> Unit,
    onProductClick: (Product) -> Unit
) {
    val context = LocalContext.current
    val scheme = MaterialTheme.colorScheme
    val isDark = LocalIsDarkTheme.current
    val currency = remember {
        NumberFormat.getCurrencyInstance(Locale("en", "IN")).apply { maximumFractionDigits = 0 }
    }

    val formattedDate = remember(order.createdAtMillis) { formatOrderDateTime(order.createdAtMillis) }
    val itemsSubtotal = remember(order.items, order.totalAmount) {
        order.items.sumOf { it.unitPrice * it.qty }.takeIf { it > 0L } ?: order.totalAmount
    }
    val totalUnits = remember(order.items) { order.items.sumOf { it.qty }.coerceAtLeast(1) }
    val isDealerOrder = order.userRole.equals("dealer", ignoreCase = true)

    BackHandler(onBack = onBack)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(scheme.background)
    ) {
        // Nordic Mineral Top Header
        Surface(
            color = scheme.surface,
            tonalElevation = 0.dp,
            shadowElevation = if (isDark) 0.dp else 1.dp,
            border = BorderStroke(1.dp, scheme.outline)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    onClick = onBack,
                    shape = CircleShape,
                    color = scheme.surfaceVariant,
                    tonalElevation = 0.dp,
                    border = BorderStroke(1.dp, scheme.outline),
                    modifier = Modifier.size(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = scheme.onSurface,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "Order Details",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = scheme.onSurface
                    )
                    Text(
                        order.orderId,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = scheme.secondary
                    )
                }
                OrderStatusBadge(status = order.orderStatus, isDark = isDark)
            }
        }

        // Main Scrollable Content
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. Order Status & Date Card
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = scheme.surface,
                tonalElevation = 0.dp,
                shadowElevation = if (isDark) 0.dp else 1.dp,
                border = BorderStroke(1.dp, scheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                Icons.Default.Schedule,
                                contentDescription = null,
                                tint = scheme.secondary,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                formattedDate,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = scheme.onSurfaceVariant
                            )
                        }

                        Surface(
                            color = if (isDealerOrder) scheme.secondaryContainer else scheme.primaryContainer,
                            shape = RoundedCornerShape(6.dp),
                            tonalElevation = 0.dp
                        ) {
                            Text(
                                if (isDealerOrder) "Dealer Bulk" else "Customer",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isDealerOrder) scheme.onSecondaryContainer else scheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }

                    Box(Modifier.fillMaxWidth().height(1.dp).background(scheme.outline))

                    OrderStepProgressBar(
                        status = order.orderStatus,
                        isDark = isDark,
                        showLabels = true
                    )
                }
            }

            // 2. Ordered Items Card (Clickable to ProductDetailScreen)
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = scheme.surface,
                tonalElevation = 0.dp,
                shadowElevation = if (isDark) 0.dp else 1.dp,
                border = BorderStroke(1.dp, scheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Ordered Items",
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = scheme.onSurface
                        )
                        Text(
                            "$totalUnits ${if (totalUnits == 1) "unit" else "units"}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = scheme.onSurfaceVariant
                        )
                    }

                    order.items.forEachIndexed { idx, item ->
                        OrderDetailItemRow(
                            item = item,
                            currency = currency,
                            onClick = {
                                val matched = vm.products.find { it.id == item.productId }
                                if (matched != null) {
                                    onProductClick(matched)
                                } else {
                                    vm.errorMessage = "Product details are currently unavailable in catalog."
                                }
                            }
                        )
                        if (idx < order.items.lastIndex) {
                            Box(Modifier.fillMaxWidth().height(1.dp).background(scheme.outline))
                        }
                    }
                }
            }

            // 3. Delivery Details Card
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = scheme.surface,
                tonalElevation = 0.dp,
                shadowElevation = if (isDark) 0.dp else 1.dp,
                border = BorderStroke(1.dp, scheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "Delivery Details",
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = scheme.onSurface
                    )
                    Row(
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(scheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Default.LocationOn,
                                contentDescription = null,
                                tint = scheme.onPrimaryContainer,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                order.userName.ifBlank { "Recipient" },
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = scheme.onSurface
                            )
                            if (order.userPhone.isNotBlank()) {
                                Text(
                                    "Phone: ${order.userPhone}",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = scheme.onSurface
                                )
                            }
                            Text(
                                order.deliveryAddress.ifBlank { "Address not specified" },
                                fontSize = 12.5.sp,
                                color = scheme.onSurfaceVariant,
                                lineHeight = 18.sp
                            )
                        }
                    }
                }
            }

            // 4. Invoice & Payment Details Card
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = scheme.surface,
                tonalElevation = 0.dp,
                shadowElevation = if (isDark) 0.dp else 1.dp,
                border = BorderStroke(1.dp, scheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Invoice & Payment",
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = scheme.onSurface
                        )
                        Surface(
                            color = if (isDark) Color(0xFF10B981).copy(alpha = 0.2f) else Color(0xFFECFDF5),
                            shape = RoundedCornerShape(6.dp),
                            tonalElevation = 0.dp
                        ) {
                            Text(
                                order.paymentStatus.ifBlank { "Paid" },
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isDark) Color(0xFF6EE7B7) else Color(0xFF0F766E),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }

                    InvoiceKeyValueRow(
                        label = "Payment Method",
                        value = order.paymentMethod.ifBlank { "Online Payment (Razorpay)" }
                    )
                    if (order.paymentId.isNotBlank()) {
                        InvoiceKeyValueRow(
                            label = "Transaction ID",
                            value = order.paymentId
                        )
                    }

                    Box(Modifier.fillMaxWidth().height(1.dp).background(scheme.outline))

                    InvoiceKeyValueRow(
                        label = "Items Subtotal",
                        value = currency.format(itemsSubtotal)
                    )
                    if (order.walletCreditUsed > 0L) {
                        InvoiceKeyValueRow(
                            label = "Referral Wallet Discount",
                            value = "-${currency.format(order.walletCreditUsed)}",
                            valueColor = if (isDark) Color(0xFF6EE7B7) else Color(0xFF0F766E)
                        )
                    }
                    InvoiceKeyValueRow(
                        label = "Delivery",
                        value = "FREE",
                        valueColor = if (isDark) Color(0xFF6EE7B7) else Color(0xFF0F766E)
                    )
                    InvoiceKeyValueRow(
                        label = "Taxes",
                        value = "Included"
                    )

                    Box(Modifier.fillMaxWidth().height(1.dp).background(scheme.outline))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Total Paid",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = scheme.onSurface
                        )
                        Text(
                            currency.format(order.totalAmount),
                            fontSize = 17.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = scheme.onSurface
                        )
                    }

                    Spacer(Modifier.height(2.dp))

                    Button(
                        onClick = {
                            val invoiceText = buildPlainTextInvoice(
                                order = order,
                                formattedDate = formattedDate,
                                itemsSubtotal = itemsSubtotal,
                                currency = currency
                            )
                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, "AquaPure Store Invoice - ${order.orderId}")
                                putExtra(Intent.EXTRA_TEXT, invoiceText)
                            }
                            context.startActivity(Intent.createChooser(sendIntent, "Share Invoice"))
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = scheme.primary,
                            contentColor = scheme.onPrimary
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp)
                    ) {
                        Icon(Icons.Default.Share, null, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "Share Invoice",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.5.sp
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
        }
    }
}

@Composable
private fun OrderDetailItemRow(
    item: OrderItem,
    currency: NumberFormat,
    onClick: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Color.White)
                .border(1.dp, scheme.outline, RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center
        ) {
            if (item.imageUrl.isNotBlank()) {
                AsyncImage(
                    model = item.imageUrl,
                    contentDescription = item.name,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(6.dp)
                )
            } else {
                Icon(
                    Icons.Default.WaterDrop,
                    contentDescription = null,
                    tint = Color(0xFF0E7490),
                    modifier = Modifier.size(26.dp)
                )
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                item.name,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Bold,
                color = scheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                "Qty: ${item.qty} · ${currency.format(item.unitPrice)} each",
                fontSize = 11.5.sp,
                color = scheme.onSurfaceVariant,
                fontWeight = FontWeight.Medium
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "View Product",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = scheme.secondary
                )
                Icon(
                    Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = scheme.secondary,
                    modifier = Modifier.size(15.dp)
                )
            }
        }

        Text(
            currency.format(item.unitPrice * item.qty),
            fontSize = 14.sp,
            fontWeight = FontWeight.ExtraBold,
            color = scheme.onSurface
        )
    }
}

@Composable
private fun InvoiceKeyValueRow(
    label: String,
    value: String,
    valueColor: Color = MaterialTheme.colorScheme.onSurface
) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            label,
            fontSize = 12.5.sp,
            color = scheme.onSurfaceVariant,
            modifier = Modifier.padding(end = 12.dp)
        )
        Text(
            value,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = valueColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private fun buildPlainTextInvoice(
    order: Order,
    formattedDate: String,
    itemsSubtotal: Long,
    currency: NumberFormat
): String = buildString {
    appendLine("AQUAPURE STORE - ORDER INVOICE")
    appendLine("================================")
    appendLine("Order ID: ${order.orderId}")
    appendLine("Date: $formattedDate")
    appendLine("Status: ${order.orderStatus}")
    appendLine()
    appendLine("ITEMS:")
    order.items.forEachIndexed { idx, item ->
        appendLine("${idx + 1}. ${item.name}")
        appendLine("   Qty ${item.qty} x ${currency.format(item.unitPrice)} = ${currency.format(item.unitPrice * item.qty)}")
    }
    appendLine()
    appendLine("DELIVERY DETAILS:")
    if (order.userName.isNotBlank()) appendLine("Name: ${order.userName}")
    if (order.userPhone.isNotBlank()) appendLine("Phone: ${order.userPhone}")
    appendLine("Address: ${order.deliveryAddress}")
    appendLine()
    appendLine("PAYMENT SUMMARY:")
    appendLine("Method: ${order.paymentMethod.ifBlank { "Online Payment (Razorpay)" }}")
    appendLine("Status: ${order.paymentStatus.ifBlank { "Paid" }}")
    if (order.paymentId.isNotBlank()) appendLine("Transaction ID: ${order.paymentId}")
    appendLine("Subtotal: ${currency.format(itemsSubtotal)}")
    appendLine("Delivery: FREE")
    appendLine("Taxes: Included")
    appendLine("Total Paid: ${currency.format(order.totalAmount)}")
}
