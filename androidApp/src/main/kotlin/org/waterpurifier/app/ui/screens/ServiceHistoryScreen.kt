package org.waterpurifier.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.waterpurifier.app.model.ServiceBooking
import org.waterpurifier.app.ui.AppViewModel
import org.waterpurifier.app.ui.components.EmptyStateUI
import org.waterpurifier.app.ui.theme.LocalIsDarkTheme

private val SERVICE_TIMELINE_STEPS = listOf(
    "Request\nReceived",
    "Technician\nAssigned",
    "Service\nCompleted"
)

internal fun serviceTypeIcon(serviceType: String): ImageVector {
    return when {
        serviceType.contains("Install", ignoreCase = true) -> Icons.Default.Handyman
        serviceType.contains("AMC", ignoreCase = true) -> Icons.Default.VerifiedUser
        serviceType.contains("Filter", ignoreCase = true) -> Icons.Default.FilterAlt
        serviceType.contains("Repair", ignoreCase = true) -> Icons.Default.Build
        else -> Icons.Default.SupportAgent
    }
}

private fun serviceStatusStep(status: String): Int {
    return when (status.trim().lowercase()) {
        "completed", "done", "closed" -> 2
        "assigned", "in progress", "scheduled" -> 1
        else -> 0
    }
}

@Composable
fun ServiceHistoryScreen(
    vm: AppViewModel,
    onBack: () -> Unit,
    onBookServiceClick: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val isDark = LocalIsDarkTheme.current

    val filterTabs = listOf("All", "Open", "Assigned", "Completed")
    var selectedFilter by remember { mutableStateOf("All") }

    val filteredBookings = remember(vm.bookings, selectedFilter) {
        when (selectedFilter) {
            "Open" -> vm.bookings.filter { serviceStatusStep(it.status) == 0 }
            "Assigned" -> vm.bookings.filter { serviceStatusStep(it.status) == 1 }
            "Completed" -> vm.bookings.filter { serviceStatusStep(it.status) == 2 }
            else -> vm.bookings
        }
    }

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
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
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
                            "Service History",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = scheme.onSurface
                        )
                        Text(
                            "Live technician & visit timeline",
                            fontSize = 11.5.sp,
                            color = scheme.onSurfaceVariant
                        )
                    }

                    Surface(
                        color = scheme.primaryContainer,
                        shape = CircleShape,
                        tonalElevation = 0.dp
                    ) {
                        Text(
                            "${vm.bookings.size}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = scheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                if (vm.bookings.isNotEmpty()) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(filterTabs, key = { it }) { filter ->
                            val selected = selectedFilter == filter
                            Surface(
                                onClick = { selectedFilter = filter },
                                shape = CircleShape,
                                color = if (selected) scheme.primary else scheme.surfaceVariant,
                                tonalElevation = 0.dp,
                                border = if (selected) null else BorderStroke(1.dp, scheme.outline)
                            ) {
                                Text(
                                    text = filter,
                                    fontSize = 12.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) scheme.onPrimary else scheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        if (vm.bookings.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .navigationBarsPadding()
            ) {
                EmptyStateUI(
                    icon = Icons.Default.Build,
                    title = "No service bookings yet",
                    subtitle = "Book installation, AMC, filter change, or repair visits by certified AquaPure technicians.",
                    onBrowseShop = onBookServiceClick,
                    ctaLabel = "Book a Technician",
                    showPills = false
                )
            }
            return@Column
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 14.dp,
                bottom = 28.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (filteredBookings.isEmpty()) {
                item(key = "filtered_empty_services") {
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
                                Icons.Default.Build,
                                contentDescription = null,
                                tint = scheme.secondary,
                                modifier = Modifier.size(30.dp)
                            )
                            Text(
                                "No ${selectedFilter.lowercase()} requests",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = scheme.onSurface
                            )
                            OutlinedButton(
                                onClick = { selectedFilter = "All" },
                                shape = CircleShape,
                                border = BorderStroke(1.dp, scheme.outline)
                            ) {
                                Text("Show All", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = scheme.primary)
                            }
                        }
                    }
                }
            } else {
                items(filteredBookings, key = { it.id }) { booking ->
                    ServiceHistoryTimelineCard(
                        booking = booking,
                        isDark = isDark
                    )
                }
            }
        }
    }
}

@Composable
private fun ServiceHistoryTimelineCard(
    booking: ServiceBooking,
    isDark: Boolean
) {
    val scheme = MaterialTheme.colorScheme
    var expanded by remember { mutableStateOf(true) }
    val chevronRot by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = tween(220),
        label = "serviceExpandChevron"
    )

    val step = serviceStatusStep(booking.status)
    val (statusBg, statusFg) = when (step) {
        2 -> {
            if (isDark) Color(0xFF10B981).copy(alpha = 0.2f) to Color(0xFF6EE7B7)
            else Color(0xFFECFDF5) to Color(0xFF0F766E)
        }
        1 -> {
            if (isDark) Color(0xFF0284C7).copy(alpha = 0.22f) to Color(0xFF7DD3FC)
            else Color(0xFFE0F2FE) to Color(0xFF0369A1)
        }
        else -> {
            if (isDark) Color(0xFFD97706).copy(alpha = 0.22f) to Color(0xFFFCD34D)
            else Color(0xFFFEF3C7) to Color(0xFFB45309)
        }
    }

    val tealColor = if (isDark) Color(0xFF22D3EE) else Color(0xFF0E7490)

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = scheme.surface,
        tonalElevation = 0.dp,
        shadowElevation = if (isDark) 0.dp else 1.dp,
        border = BorderStroke(1.dp, scheme.outline),
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { expanded = !expanded }
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top Row: Service Icon + Type + Booking ID + Status Pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(scheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = serviceTypeIcon(booking.serviceType),
                        contentDescription = null,
                        tint = scheme.onPrimaryContainer,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            booking.serviceType.ifBlank { "Service" },
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = scheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Surface(
                            color = scheme.surfaceVariant,
                            shape = RoundedCornerShape(6.dp),
                            border = BorderStroke(1.dp, scheme.outline),
                            tonalElevation = 0.dp
                        ) {
                            Text(
                                booking.bookingId,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = scheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Text(
                        "Booked: ${formatOrderDateTime(booking.createdAtMillis)}",
                        fontSize = 11.5.sp,
                        color = scheme.onSurfaceVariant
                    )
                }

                Surface(
                    color = statusBg,
                    shape = RoundedCornerShape(8.dp),
                    tonalElevation = 0.dp
                ) {
                    Text(
                        booking.status.ifBlank { "Open" },
                        color = statusFg,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }
            }

            // Live 3-Step Animated Timeline
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SERVICE_TIMELINE_STEPS.forEachIndexed { idx, _ ->
                        val done = idx <= step
                        val isCurrent = idx == step
                        val dotColor by animateColorAsState(
                            targetValue = if (done) tealColor else scheme.outline,
                            animationSpec = tween(300),
                            label = "svcDotColor"
                        )
                        val dotSize by animateDpAsState(
                            targetValue = if (isCurrent) 22.dp else 18.dp,
                            animationSpec = spring(dampingRatio = 0.65f),
                            label = "svcDotSize"
                        )

                        Box(
                            modifier = Modifier
                                .size(dotSize)
                                .clip(CircleShape)
                                .background(dotColor),
                            contentAlignment = Alignment.Center
                        ) {
                            if (done) {
                                Icon(
                                    Icons.Default.Check,
                                    contentDescription = null,
                                    tint = if (isDark) Color(0xFF082F49) else Color.White,
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                        }

                        if (idx < SERVICE_TIMELINE_STEPS.lastIndex) {
                            val connectorFilled = idx < step
                            val lineColor by animateColorAsState(
                                targetValue = if (connectorFilled) tealColor else scheme.outline,
                                animationSpec = tween(320),
                                label = "svcLineColor"
                            )
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(3.dp)
                                    .padding(horizontal = 4.dp)
                                    .clip(CircleShape)
                                    .background(lineColor)
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    SERVICE_TIMELINE_STEPS.forEachIndexed { idx, label ->
                        val reached = idx <= step
                        Text(
                            text = label,
                            fontSize = 10.5.sp,
                            lineHeight = 13.sp,
                            fontWeight = if (reached) FontWeight.Bold else FontWeight.Medium,
                            color = if (reached) scheme.onSurface else scheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Expandable Detail Header Toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    booking.purifierModel.ifBlank { "Water Purifier" },
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = scheme.secondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        if (expanded) "Hide details" else "Show details",
                        fontSize = 11.sp,
                        color = scheme.onSurfaceVariant,
                        fontWeight = FontWeight.Medium
                    )
                    Icon(
                        Icons.Default.KeyboardArrowDown,
                        contentDescription = null,
                        tint = scheme.onSurfaceVariant,
                        modifier = Modifier
                            .size(16.dp)
                            .rotate(chevronRot)
                    )
                }
            }

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically(spring(dampingRatio = 0.85f)) + fadeIn(),
                exit = shrinkVertically(spring(dampingRatio = 0.85f)) + fadeOut()
            ) {
                Surface(
                    color = scheme.surfaceVariant.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, scheme.outline),
                    tonalElevation = 0.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(11.dp),
                        verticalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        ServiceDetailRow("Purifier Model", booking.purifierModel.ifBlank { "Not specified" })
                        if (booking.issueReason.isNotBlank()) {
                            ServiceDetailRow("Issue / Reason", booking.issueReason)
                        }
                        val scheduleText = buildString {
                            append(booking.preferredDate.ifBlank { "Flexible date" })
                            if (booking.timeSlot.isNotBlank()) {
                                append(" · ${booking.timeSlot}")
                            }
                        }
                        ServiceDetailRow("Schedule", scheduleText)
                        ServiceDetailRow("Service Address", booking.address.ifBlank { "Not provided" })
                        if (booking.phone.isNotBlank()) {
                            ServiceDetailRow("Contact Phone", booking.phone)
                        }
                        ServiceDetailRow("Reference ID", booking.bookingId)
                    }
                }
            }
        }
    }
}

@Composable
private fun ServiceDetailRow(label: String, value: String) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(
            label,
            fontSize = 11.5.sp,
            color = scheme.onSurfaceVariant,
            modifier = Modifier.width(108.dp)
        )
        Text(
            value,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = scheme.onSurface,
            modifier = Modifier.weight(1f)
        )
    }
}
