package org.waterpurifier.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import org.waterpurifier.app.model.SavedAddress
import org.waterpurifier.app.ui.AppViewModel
import org.waterpurifier.app.ui.components.MapPickerDialog
import org.waterpurifier.app.ui.components.RazorpayLaunchRequest
import org.waterpurifier.app.ui.theme.LocalIsDarkTheme
import java.text.NumberFormat
import java.util.Locale

@Composable
fun CheckoutScreen(
    vm: AppViewModel,
    onBack: () -> Unit,
    onStartRazorpay: (RazorpayLaunchRequest) -> Unit,
    onOrderPlaced: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val isDark = LocalIsDarkTheme.current
    val currency = remember {
        NumberFormat.getCurrencyInstance(Locale("en", "IN")).apply { maximumFractionDigits = 0 }
    }

    val savedAddresses = vm.savedAddresses
    var showAddForm by remember { mutableStateOf(false) }
    var showMapPicker by remember { mutableStateOf(false) }

    // Form state
    var fullName by remember(vm.currentUser?.name) { mutableStateOf(vm.currentUser?.name ?: "") }
    var phone by remember(vm.currentUser?.phone) {
        mutableStateOf((vm.currentUser?.phone ?: "").filter { it.isDigit() }.takeLast(10))
    }
    var pincode by remember { mutableStateOf("") }
    var city by remember { mutableStateOf("") }
    var state by remember { mutableStateOf("") }
    var houseNo by remember { mutableStateOf("") }
    var area by remember { mutableStateOf("") }
    var landmark by remember { mutableStateOf("") }
    var label by remember { mutableStateOf("Home") }
    var pickedLat by remember { mutableDoubleStateOf(0.0) }
    var pickedLng by remember { mutableDoubleStateOf(0.0) }
    var formError by remember { mutableStateOf<String?>(null) }

    val isAddingAddress = savedAddresses.isEmpty() || showAddForm
    val total = vm.cart.sumOf { vm.unitPrice(it.product) * it.qty }
    val totalUnits = vm.cart.sumOf { it.qty }
    val selectedAddress = vm.selectedAddress
    val isImeVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0
    var useWalletCredit by remember { mutableStateOf(false) }
    val availableCredit = vm.currentUser?.referralCredits ?: 0L
    val maxUsableCredit = if (total > 1L) minOf(availableCredit, total - 1L) else 0L
    val appliedCredit = if (useWalletCredit && maxUsableCredit > 0L && !isAddingAddress) maxUsableCredit else 0L
    val payableTotal = (total - appliedCredit).coerceAtLeast(if (total > 0L) 1L else 0L)

    LaunchedEffect(area) {
        if (isAddingAddress && area.trim().length >= 3) {
            delay(350)
            vm.searchAddress(area)
        } else {
            vm.clearAddressSuggestions()
        }
    }

    BackHandler(enabled = !showMapPicker) {
        if (showAddForm && savedAddresses.isNotEmpty()) {
            showAddForm = false
            formError = null
            vm.clearAddressSuggestions()
        } else {
            onBack()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(scheme.background)
        ) {
        // Top Bar + 3-Step Indicator (Cart ✓ -> Address -> Payment)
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
                        onClick = {
                            if (showAddForm && savedAddresses.isNotEmpty()) {
                                showAddForm = false
                                formError = null
                            } else {
                                onBack()
                            }
                        },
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
                    Text(
                        "Checkout",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = scheme.onSurface
                    )
                }

                // Clean 3-Step Indicator
                CheckoutStepper(
                    activeStep = if (selectedAddress != null && !isAddingAddress) 2 else 1
                )
            }
        }

        // Scrollable Body
        Column(
            modifier = Modifier
                .weight(1f)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            AnimatedContent(
                targetState = isAddingAddress,
                transitionSpec = {
                    (fadeIn(tween(220)) + slideInVertically { 24 }) togetherWith
                        (fadeOut(tween(160)) + slideOutVertically { -16 })
                },
                label = "checkoutAddressMode"
            ) { adding ->
                if (!adding) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            "Select Delivery Address",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = scheme.onBackground
                        )

                        savedAddresses.forEach { addr ->
                            val isSelected = selectedAddress?.id == addr.id
                            SavedAddressCard(
                                address = addr,
                                isSelected = isSelected,
                                isDark = isDark,
                                onSelect = { vm.selectedAddressId = addr.id },
                                onDelete = { vm.deleteAddress(addr.id) }
                            )
                        }

                        OutlinedButton(
                            onClick = {
                                formError = null
                                showAddForm = true
                            },
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.3.dp, scheme.primary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                        ) {
                            Icon(
                                Icons.Default.AddLocationAlt,
                                contentDescription = null,
                                tint = scheme.primary,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                "+ Add New Address",
                                fontWeight = FontWeight.Bold,
                                color = scheme.primary,
                                fontSize = 13.5.sp
                            )
                        }
                    }
                } else {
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
                                    "Add Delivery Address",
                                    fontSize = 15.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = scheme.onSurface
                                )
                                if (savedAddresses.isNotEmpty()) {
                                    Text(
                                        "Saved (${savedAddresses.size})",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = scheme.secondary,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable {
                                                showAddForm = false
                                                formError = null
                                            }
                                            .padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }

                            // Highlighted Mineral Teal "Pick Location on Map" Button
                            val mapBtnColor = if (isDark) Color(0xFF22D3EE) else Color(0xFF0E7490)
                            val mapBtnTextColor = if (isDark) Color(0xFF082F49) else Color.White
                            Button(
                                onClick = { showMapPicker = true },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = mapBtnColor,
                                    contentColor = mapBtnTextColor
                                ),
                                shape = RoundedCornerShape(13.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(44.dp)
                            ) {
                                Icon(
                                    Icons.Default.MyLocation,
                                    contentDescription = null,
                                    tint = mapBtnTextColor,
                                    modifier = Modifier.size(17.dp)
                                )
                                Spacer(Modifier.width(7.dp))
                                Text(
                                    if (pickedLat != 0.0) "Location Pinned • Change on Map" else "Pick Location on Map",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = mapBtnTextColor
                                )
                            }

                            CheckoutTextField(
                                label = "Full Name *",
                                placeholder = "Recipient full name",
                                value = fullName,
                                onValueChange = { fullName = it; formError = null }
                            )

                            CheckoutTextField(
                                label = "Phone Number (10 digits) *",
                                placeholder = "10-digit mobile number",
                                value = phone,
                                onValueChange = {
                                    phone = it.filter { ch -> ch.isDigit() }.take(10)
                                    formError = null
                                },
                                keyboardType = KeyboardType.Phone
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CheckoutTextField(
                                    label = "Pincode *",
                                    placeholder = "6 digits",
                                    value = pincode,
                                    onValueChange = {
                                        pincode = it.filter { ch -> ch.isDigit() }.take(6)
                                        formError = null
                                    },
                                    keyboardType = KeyboardType.Number,
                                    modifier = Modifier.weight(0.9f)
                                )
                                CheckoutTextField(
                                    label = "City *",
                                    placeholder = "City / Town",
                                    value = city,
                                    onValueChange = { city = it; formError = null },
                                    modifier = Modifier.weight(1.1f)
                                )
                            }

                            CheckoutTextField(
                                label = "State *",
                                placeholder = "State",
                                value = state,
                                onValueChange = { state = it; formError = null }
                            )

                            CheckoutTextField(
                                label = "House / Flat / Building No. *",
                                placeholder = "e.g. Flat 302, Green Residency",
                                value = houseNo,
                                onValueChange = { houseNo = it; formError = null }
                            )

                            CheckoutTextField(
                                label = "Road / Area / Colony *",
                                placeholder = "Street, Sector, Area",
                                value = area,
                                onValueChange = { area = it; formError = null }
                            )

                            if (vm.addressSuggestions.isNotEmpty()) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = scheme.surfaceVariant,
                                    tonalElevation = 0.dp,
                                    border = BorderStroke(1.dp, scheme.outline),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column {
                                        vm.addressSuggestions.take(3).forEachIndexed { idx, suggestion ->
                                            Text(
                                                text = suggestion,
                                                fontSize = 11.5.sp,
                                                color = scheme.onSurface,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clickable {
                                                        area = suggestion.split(",").take(2).joinToString(", ").trim()
                                                        vm.clearAddressSuggestions()
                                                    }
                                                    .padding(horizontal = 10.dp, vertical = 8.dp)
                                            )
                                            if (idx < vm.addressSuggestions.take(3).lastIndex) {
                                                Box(Modifier.fillMaxWidth().height(1.dp).background(scheme.outline))
                                            }
                                        }
                                    }
                                }
                            }

                            CheckoutTextField(
                                label = "Landmark (Optional)",
                                placeholder = "Near temple, park, school...",
                                value = landmark,
                                onValueChange = { landmark = it }
                            )

                            // Address Label Pills (Home / Work / Shop)
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    "Address Type",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = scheme.onSurfaceVariant
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    listOf(
                                        "Home" to Icons.Default.Home,
                                        "Work" to Icons.Default.Work,
                                        "Shop" to Icons.Default.Storefront
                                    ).forEach { (typeLabel, icon) ->
                                        val selected = label == typeLabel
                                        Surface(
                                            onClick = { label = typeLabel },
                                            shape = RoundedCornerShape(12.dp),
                                            color = if (selected) scheme.primary else scheme.surfaceVariant,
                                            tonalElevation = 0.dp,
                                            border = if (selected) null else BorderStroke(1.dp, scheme.outline),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(38.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxSize(),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.Center
                                            ) {
                                                Icon(
                                                    icon,
                                                    contentDescription = null,
                                                    tint = if (selected) scheme.onPrimary else scheme.secondary,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                                Spacer(Modifier.width(5.dp))
                                                Text(
                                                    typeLabel,
                                                    fontSize = 12.sp,
                                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                    color = if (selected) scheme.onPrimary else scheme.onSurface
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            formError?.let { err ->
                                Surface(
                                    color = scheme.errorContainer,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(Icons.Default.ErrorOutline, null, tint = scheme.error, modifier = Modifier.size(16.dp))
                                        Text(err, color = scheme.error, fontSize = 11.5.sp, fontWeight = FontWeight.Medium)
                                    }
                                }
                            }

                            Button(
                                onClick = {
                                    val err = when {
                                        fullName.isBlank() -> "Enter recipient full name"
                                        phone.length != 10 -> "Enter a valid 10-digit phone number"
                                        pincode.length != 6 -> "Enter a valid 6-digit pincode"
                                        city.isBlank() -> "Enter city or town"
                                        state.isBlank() -> "Enter state"
                                        houseNo.isBlank() -> "Enter house / flat / building number"
                                        area.isBlank() -> "Enter road / area / colony"
                                        else -> null
                                    }
                                    if (err != null) {
                                        formError = err
                                    } else {
                                        val newAddress = SavedAddress(
                                            fullName = fullName.trim(),
                                            phone = phone.trim(),
                                            houseNo = houseNo.trim(),
                                            area = area.trim(),
                                            landmark = landmark.trim(),
                                            city = city.trim(),
                                            state = state.trim(),
                                            pincode = pincode.trim(),
                                            label = label,
                                            lat = pickedLat,
                                            lng = pickedLng
                                        )
                                        vm.saveAddress(newAddress) {
                                            showAddForm = false
                                            formError = null
                                            vm.clearAddressSuggestions()
                                        }
                                    }
                                },
                                enabled = !vm.isLoading,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = scheme.primary,
                                    contentColor = scheme.onPrimary
                                ),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(46.dp)
                            ) {
                                Text(
                                    "Save & Deliver Here",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = scheme.onPrimary
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(24.dp))
        }

        // Bottom Payment Summary Card (slides out while keyboard is open so form fields stay clear)
        AnimatedVisibility(visible = !isImeVisible) {
        Surface(
            color = scheme.surface,
            tonalElevation = 0.dp,
            shadowElevation = if (isDark) 0.dp else 4.dp,
            border = BorderStroke(1.dp, scheme.outline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        Icons.Default.LocalShipping,
                        contentDescription = null,
                        tint = scheme.secondary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = if (selectedAddress != null) {
                            "Deliver to ${selectedAddress.fullName} (${selectedAddress.label}) • ${selectedAddress.city} - ${selectedAddress.pincode}"
                        } else {
                            "Save or select a delivery address to continue"
                        },
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (selectedAddress != null) scheme.onSurface else scheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }

                if (maxUsableCredit > 0L && !isAddingAddress) {
                    Surface(
                        onClick = { useWalletCredit = !useWalletCredit },
                        shape = RoundedCornerShape(12.dp),
                        color = if (useWalletCredit) {
                            if (isDark) Color(0xFF13313B) else Color(0xFFECFEFF)
                        } else {
                            scheme.surfaceVariant
                        },
                        border = BorderStroke(
                            1.dp,
                            if (useWalletCredit) scheme.secondary else scheme.outline
                        ),
                        tonalElevation = 0.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                Icons.Default.CardGiftcard,
                                contentDescription = null,
                                tint = scheme.secondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "Use Referral Wallet (${currency.format(maxUsableCredit)} off)",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = scheme.onSurface
                                )
                                Text(
                                    "Balance: ${currency.format(availableCredit)}",
                                    fontSize = 10.5.sp,
                                    color = scheme.onSurfaceVariant
                                )
                            }
                            Checkbox(
                                checked = useWalletCredit,
                                onCheckedChange = { useWalletCredit = it }
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            if (appliedCredit > 0L) {
                                "$totalUnits ${if (totalUnits == 1) "unit" else "units"} · Wallet -${currency.format(appliedCredit)}"
                            } else {
                                "$totalUnits ${if (totalUnits == 1) "unit" else "units"} · Free Delivery"
                            },
                            fontSize = 11.sp,
                            color = if (appliedCredit > 0L) scheme.secondary else scheme.onSurfaceVariant
                        )
                        Text(
                            "Total ${currency.format(payableTotal)}",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = scheme.onSurface
                        )
                    }

                    val canPay = selectedAddress != null && !isAddingAddress && !vm.isLoading
                    Button(
                        onClick = {
                            val addr = selectedAddress ?: return@Button
                            onStartRazorpay(
                                RazorpayLaunchRequest(
                                    amountPaise = (payableTotal * 100).toInt(),
                                    customerName = addr.fullName,
                                    email = vm.currentUser?.email ?: "",
                                    phone = addr.phone.ifBlank { vm.currentUser?.phone ?: "" },
                                    orderDescription = "$totalUnits Water Purifier ${if (totalUnits == 1) "item" else "items"}",
                                    deliverySummary = addr.toFormattedString(),
                                    onSuccess = { paymentId ->
                                        vm.completeOrder(
                                            address = addr.toFormattedString(),
                                            paymentId = paymentId,
                                            lat = addr.lat,
                                            lng = addr.lng,
                                            walletCreditUsed = appliedCredit,
                                            onDone = onOrderPlaced
                                        )
                                    }
                                )
                            )
                        },
                        enabled = canPay,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = scheme.primary,
                            contentColor = scheme.onPrimary,
                            disabledContainerColor = scheme.outline,
                            disabledContentColor = scheme.onSurfaceVariant
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .alpha(if (canPay) 1f else 0.7f)
                    ) {
                        if (vm.isLoading) {
                            CircularProgressIndicator(
                                color = scheme.onPrimary,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(7.dp))
                            Text(
                                "Placing Order...",
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.5.sp,
                                maxLines = 1
                            )
                        } else {
                            Text(
                                "Pay ${currency.format(payableTotal)}",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
        }
        }

        if (showMapPicker) {
            MapPickerDialog(
                initialLat = pickedLat,
                initialLng = pickedLng,
                vm = vm,
                onConfirm = { geo ->
                    if (geo.pincode.isNotBlank()) pincode = geo.pincode.filter { it.isDigit() }.take(6)
                    if (geo.city.isNotBlank()) city = geo.city
                    if (geo.state.isNotBlank()) state = geo.state
                    if (geo.area.isNotBlank()) {
                        area = geo.area
                    } else if (geo.displayName.isNotBlank()) {
                        area = geo.displayName.split(",").take(2).joinToString(", ").trim()
                    }
                    pickedLat = geo.lat
                    pickedLng = geo.lng
                    formError = null
                    showMapPicker = false
                },
                onDismiss = { showMapPicker = false }
            )
        }
    }
}

@Composable
private fun CheckoutStepper(activeStep: Int) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        StepChip("Cart", done = true, active = false)
        Box(Modifier.weight(1f).height(1.dp).padding(horizontal = 6.dp).background(scheme.secondary))
        StepChip("Address", done = activeStep > 1, active = activeStep == 1)
        Box(
            Modifier
                .weight(1f)
                .height(1.dp)
                .padding(horizontal = 6.dp)
                .background(if (activeStep >= 2) scheme.secondary else scheme.outline)
        )
        StepChip("Payment", done = false, active = activeStep == 2)
    }
}

@Composable
private fun StepChip(label: String, done: Boolean, active: Boolean) {
    val scheme = MaterialTheme.colorScheme
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(18.dp)
                .clip(CircleShape)
                .background(
                    when {
                        done -> scheme.secondary
                        active -> scheme.primary
                        else -> scheme.surfaceVariant
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            if (done) {
                Icon(Icons.Default.Check, null, tint = Color.White, modifier = Modifier.size(11.dp))
            } else {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .background(if (active) scheme.onPrimary else scheme.onSurfaceVariant, CircleShape)
                )
            }
        }
        Text(
            label,
            fontSize = 11.5.sp,
            fontWeight = if (active || done) FontWeight.Bold else FontWeight.Medium,
            color = if (active || done) scheme.onSurface else scheme.onSurfaceVariant
        )
    }
}

@Composable
private fun SavedAddressCard(
    address: SavedAddress,
    isSelected: Boolean,
    isDark: Boolean,
    onSelect: () -> Unit,
    onDelete: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        onClick = onSelect,
        shape = RoundedCornerShape(16.dp),
        color = scheme.surface,
        tonalElevation = 0.dp,
        shadowElevation = if (isDark) 0.dp else 1.dp,
        border = BorderStroke(
            width = if (isSelected) 1.5.dp else 1.dp,
            color = if (isSelected) scheme.primary else scheme.outline
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Radio Circle
            Box(
                modifier = Modifier
                    .padding(top = 2.dp)
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(if (isSelected) scheme.primary else Color.Transparent)
                    .then(
                        if (!isSelected) {
                            Modifier.background(scheme.surfaceVariant, CircleShape)
                        } else Modifier
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (isSelected) {
                    Box(Modifier.size(8.dp).background(scheme.onPrimary, CircleShape))
                } else {
                    Box(Modifier.size(16.dp).background(scheme.surface, CircleShape))
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        address.fullName,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = scheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Surface(
                        color = scheme.primaryContainer,
                        shape = RoundedCornerShape(6.dp),
                        tonalElevation = 0.dp
                    ) {
                        Text(
                            address.label,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = scheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }

                Text(
                    address.toFormattedString(),
                    fontSize = 12.5.sp,
                    color = scheme.onSurfaceVariant,
                    maxLines = 2,
                    lineHeight = 17.sp,
                    overflow = TextOverflow.Ellipsis
                )

                Text(
                    "Phone: ${address.phone}",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = scheme.onSurface
                )
            }

            IconButton(
                onClick = onDelete,
                modifier = Modifier.size(28.dp)
            ) {
                Icon(
                    Icons.Default.DeleteOutline,
                    contentDescription = "Delete address",
                    tint = scheme.onSurfaceVariant,
                    modifier = Modifier.size(17.dp)
                )
            }
        }
    }
}

@Composable
private fun CheckoutTextField(
    label: String,
    placeholder: String,
    value: String,
    onValueChange: (String) -> Unit,
    keyboardType: KeyboardType = KeyboardType.Text,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    var focused by remember { mutableStateOf(false) }
    val borderColor by animateColorAsState(
        targetValue = if (focused) scheme.primary else scheme.outline,
        animationSpec = tween(180),
        label = "fieldBorder"
    )

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = scheme.surfaceVariant,
        tonalElevation = 0.dp,
        border = BorderStroke(if (focused) 1.4.dp else 1.dp, borderColor),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)) {
            Text(
                label,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (focused) scheme.secondary else scheme.onSurfaceVariant
            )
            Spacer(Modifier.height(2.dp))
            Box(contentAlignment = Alignment.CenterStart) {
                if (value.isEmpty()) {
                    Text(
                        placeholder,
                        fontSize = 13.5.sp,
                        color = scheme.onSurfaceVariant.copy(alpha = 0.65f)
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
                    textStyle = TextStyle(
                        color = scheme.onSurface,
                        fontSize = 13.5.sp,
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
