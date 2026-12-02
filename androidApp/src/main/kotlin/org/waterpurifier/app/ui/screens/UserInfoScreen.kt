package org.waterpurifier.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.waterpurifier.app.model.SavedAddress
import org.waterpurifier.app.ui.AppViewModel
import org.waterpurifier.app.ui.components.MapPickerDialog
import org.waterpurifier.app.ui.theme.LocalIsDarkTheme

@Composable
fun UserInfoScreen(
    vm: AppViewModel,
    onBack: () -> Unit
) {
    val user = vm.currentUser ?: return
    val scheme = MaterialTheme.colorScheme
    val isDark = LocalIsDarkTheme.current
    val initialChar = user.name.trim().firstOrNull()?.uppercase() ?: "U"
    val defaultAddressText = vm.selectedAddress?.toFormattedString()?.takeIf { it.isNotBlank() }
        ?: user.address.ifBlank { "No default address saved yet" }

    var isEditing by remember { mutableStateOf(false) }
    var editName by remember(user.name) { mutableStateOf(user.name) }
    var editPhone by remember(user.phone) { mutableStateOf(user.phone.filter { it.isDigit() }.takeLast(10)) }
    var formError by remember { mutableStateOf<String?>(null) }

    BackHandler {
        if (isEditing) {
            isEditing = false
            formError = null
        } else {
            onBack()
        }
    }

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
                Text(
                    "Personal Information",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = scheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .windowInsetsPadding(WindowInsets.ime.union(WindowInsets.navigationBars))
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Avatar + Identity Banner Card
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = scheme.surface,
                tonalElevation = 0.dp,
                shadowElevation = if (isDark) 0.dp else 1.dp,
                border = BorderStroke(1.dp, scheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(58.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    listOf(Color(0xFF0F2942), Color(0xFF164E63))
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            initialChar,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            user.name.ifBlank { "AquaPure User" },
                            fontSize = 17.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = scheme.onSurface
                        )
                        Text(
                            user.email,
                            fontSize = 12.5.sp,
                            color = scheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Surface(
                            color = scheme.primaryContainer,
                            shape = CircleShape,
                            tonalElevation = 0.dp
                        ) {
                            Text(
                                text = if (user.role == "dealer") {
                                    "Dealer • ${user.dealerStatus.replaceFirstChar { it.uppercase() }}"
                                } else {
                                    "Customer Account"
                                },
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = scheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }

            // Grouped Details Card
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = scheme.surface,
                tonalElevation = 0.dp,
                shadowElevation = if (isDark) 0.dp else 1.dp,
                border = BorderStroke(1.dp, scheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    ProfileDetailRow(
                        icon = Icons.Default.PersonOutline,
                        label = "Full Name",
                        value = user.name.ifBlank { "Not set" },
                        isDark = isDark
                    )
                    Box(Modifier.fillMaxWidth().height(1.dp).background(scheme.outline))

                    ProfileDetailRow(
                        icon = Icons.Default.MailOutline,
                        label = "Email Address",
                        value = user.email.ifBlank { "Not set" },
                        isDark = isDark
                    )
                    Box(Modifier.fillMaxWidth().height(1.dp).background(scheme.outline))

                    ProfileDetailRow(
                        icon = Icons.Default.Phone,
                        label = "Phone Number",
                        value = user.phone.ifBlank { "Not set" },
                        isDark = isDark
                    )
                    Box(Modifier.fillMaxWidth().height(1.dp).background(scheme.outline))

                    ProfileDetailRow(
                        icon = Icons.Default.Badge,
                        label = "Account Role",
                        value = user.role.replaceFirstChar { it.uppercase() },
                        isDark = isDark
                    )

                    if (user.role.equals("dealer", ignoreCase = true)) {
                        Box(Modifier.fillMaxWidth().height(1.dp).background(scheme.outline))
                        ProfileDetailRow(
                            icon = Icons.Default.Business,
                            label = "Business Name",
                            value = user.businessName.ifBlank { "Not provided" },
                            isDark = isDark
                        )
                        Box(Modifier.fillMaxWidth().height(1.dp).background(scheme.outline))
                        ProfileDetailRow(
                            icon = Icons.Default.Verified,
                            label = "Dealer Approval Status",
                            value = user.dealerStatus.replaceFirstChar { it.uppercase() },
                            isDark = isDark
                        )
                    }

                    Box(Modifier.fillMaxWidth().height(1.dp).background(scheme.outline))
                    ProfileDetailRow(
                        icon = Icons.Default.LocationOn,
                        label = "Default Address",
                        value = defaultAddressText,
                        isDark = isDark
                    )
                }
            }

            // Edit Details Section
            AnimatedVisibility(
                visible = isEditing,
                enter = expandVertically(spring(dampingRatio = 0.85f)) + fadeIn(),
                exit = shrinkVertically(spring(dampingRatio = 0.85f)) + fadeOut()
            ) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = scheme.surface,
                    tonalElevation = 0.dp,
                    border = BorderStroke(1.dp, scheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            "Edit Contact Details",
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = scheme.onSurface
                        )
                        InfoSoftField(
                            label = "Full Name *",
                            placeholder = "Your full name",
                            value = editName,
                            onValueChange = { editName = it; formError = null }
                        )
                        InfoSoftField(
                            label = "Phone Number (10 digits) *",
                            placeholder = "10-digit mobile number",
                            value = editPhone,
                            onValueChange = {
                                editPhone = it.filter { ch -> ch.isDigit() }.take(10)
                                formError = null
                            },
                            keyboardType = KeyboardType.Phone
                        )
                        formError?.let { err ->
                            Text(
                                err,
                                fontSize = 12.sp,
                                color = scheme.error,
                                fontWeight = FontWeight.Medium
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    isEditing = false
                                    editName = user.name
                                    editPhone = user.phone.filter { it.isDigit() }.takeLast(10)
                                    formError = null
                                },
                                shape = CircleShape,
                                border = BorderStroke(1.dp, scheme.outline),
                                modifier = Modifier.weight(1f).height(44.dp)
                            ) {
                                Text("Cancel", color = scheme.onSurface, fontWeight = FontWeight.SemiBold)
                            }
                            Button(
                                onClick = {
                                    when {
                                        editName.isBlank() -> formError = "Enter your full name"
                                        editPhone.length != 10 -> formError = "Enter a valid 10-digit phone number"
                                        else -> {
                                            vm.updateUserProfile(editName, editPhone) {
                                                isEditing = false
                                                formError = null
                                            }
                                        }
                                    }
                                },
                                enabled = !vm.isLoading,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = scheme.primary,
                                    contentColor = scheme.onPrimary
                                ),
                                shape = CircleShape,
                                modifier = Modifier.weight(1f).height(44.dp)
                            ) {
                                Text(
                                    if (vm.isLoading) "Saving..." else "Save Changes",
                                    fontWeight = FontWeight.Bold,
                                    color = scheme.onPrimary
                                )
                            }
                        }
                    }
                }
            }

            if (!isEditing) {
                Button(
                    onClick = { isEditing = true },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = scheme.primary,
                        contentColor = scheme.onPrimary
                    ),
                    shape = CircleShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Icon(Icons.Default.Edit, null, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(7.dp))
                    Text(
                        "Edit Details",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = scheme.onPrimary
                    )
                }
            }
        }
    }
}

@Composable
private fun ProfileDetailRow(
    icon: ImageVector,
    label: String,
    value: String,
    isDark: Boolean
) {
    val scheme = MaterialTheme.colorScheme
    val iconBoxBg = if (isDark) Color(0xFF13313B) else Color(0xFFECFEFF)
    val iconTint = if (isDark) Color(0xFF22D3EE) else Color(0xFF0E7490)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(iconBoxBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(17.dp))
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                label,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                color = scheme.onSurfaceVariant
            )
            Text(
                value,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = scheme.onSurface,
                lineHeight = 18.sp
            )
        }
    }
}

@Composable
fun SavedAddressesScreen(
    vm: AppViewModel,
    onBack: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val isDark = LocalIsDarkTheme.current
    val savedAddresses = vm.savedAddresses
    var showAddForm by remember { mutableStateOf(false) }
    var showMapPicker by remember { mutableStateOf(false) }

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

    BackHandler(enabled = !showMapPicker) {
        if (showAddForm) {
            showAddForm = false
            formError = null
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
                        onClick = {
                            if (showAddForm) showAddForm = false else onBack()
                        },
                        shape = CircleShape,
                        color = scheme.surfaceVariant,
                        tonalElevation = 0.dp,
                        border = BorderStroke(1.dp, scheme.outline),
                        modifier = Modifier.size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = scheme.onSurface, modifier = Modifier.size(18.dp))
                        }
                    }
                    Text(
                        if (showAddForm) "Add New Address" else "Saved Addresses",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = scheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    if (!showAddForm) {
                        Surface(
                            onClick = { showAddForm = true },
                            shape = CircleShape,
                            color = scheme.primary,
                            tonalElevation = 0.dp
                        ) {
                            Text(
                                "+ Add",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = scheme.onPrimary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .windowInsetsPadding(WindowInsets.ime.union(WindowInsets.navigationBars))
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (showAddForm || savedAddresses.isEmpty()) {
                    val tealBtn = if (isDark) Color(0xFF22D3EE) else Color(0xFF0E7490)
                    val tealText = if (isDark) Color(0xFF082F49) else Color.White
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = scheme.surface,
                        tonalElevation = 0.dp,
                        border = BorderStroke(1.dp, scheme.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = { showMapPicker = true },
                                colors = ButtonDefaults.buttonColors(containerColor = tealBtn, contentColor = tealText),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth().height(44.dp)
                            ) {
                                Icon(Icons.Default.MyLocation, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    if (pickedLat != 0.0) "Location Pinned • Change" else "Pick Location on Map",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                            }

                            InfoSoftField("Full Name *", "Recipient name", fullName, { fullName = it; formError = null })
                            InfoSoftField("Phone (10 digits) *", "Mobile number", phone, { phone = it.filter { c -> c.isDigit() }.take(10); formError = null }, KeyboardType.Phone)
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                InfoSoftField("Pincode *", "6 digits", pincode, { pincode = it.filter { c -> c.isDigit() }.take(6); formError = null }, KeyboardType.Number, Modifier.weight(0.9f))
                                InfoSoftField("City *", "City / Town", city, { city = it; formError = null }, KeyboardType.Text, Modifier.weight(1.1f))
                            }
                            InfoSoftField("State *", "State", state, { state = it; formError = null })
                            InfoSoftField("House / Flat No. *", "Flat, building", houseNo, { houseNo = it; formError = null })
                            InfoSoftField("Road / Area / Colony *", "Street, area", area, { area = it; formError = null })
                            InfoSoftField("Landmark (Optional)", "Nearby landmark", landmark, { landmark = it })

                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("Home", "Work", "Shop").forEach { itemLabel ->
                                    val selected = label == itemLabel
                                    Surface(
                                        onClick = { label = itemLabel },
                                        shape = CircleShape,
                                        color = if (selected) scheme.primary else scheme.surfaceVariant,
                                        border = if (selected) null else BorderStroke(1.dp, scheme.outline),
                                        modifier = Modifier.weight(1f).height(36.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                itemLabel,
                                                fontSize = 12.sp,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                color = if (selected) scheme.onPrimary else scheme.onSurface
                                            )
                                        }
                                    }
                                }
                            }

                            formError?.let { Text(it, fontSize = 12.sp, color = scheme.error) }

                            Button(
                                onClick = {
                                    val err = when {
                                        fullName.isBlank() -> "Enter full name"
                                        phone.length != 10 -> "Enter 10-digit phone"
                                        pincode.length != 6 -> "Enter 6-digit pincode"
                                        city.isBlank() || state.isBlank() -> "Enter city & state"
                                        houseNo.isBlank() || area.isBlank() -> "Enter house no. & area"
                                        else -> null
                                    }
                                    if (err != null) {
                                        formError = err
                                    } else {
                                        vm.saveAddress(
                                            SavedAddress(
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
                                        ) {
                                            showAddForm = false
                                            formError = null
                                        }
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = scheme.primary, contentColor = scheme.onPrimary),
                                shape = CircleShape,
                                modifier = Modifier.fillMaxWidth().height(46.dp)
                            ) {
                                Text("Save Address", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                } else {
                    savedAddresses.forEach { addr ->
                        val isDefault = vm.selectedAddress?.id == addr.id
                        Surface(
                            onClick = { vm.selectedAddressId = addr.id },
                            shape = RoundedCornerShape(16.dp),
                            color = scheme.surface,
                            tonalElevation = 0.dp,
                            border = BorderStroke(if (isDefault) 1.5.dp else 1.dp, if (isDefault) scheme.primary else scheme.outline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = if (isDefault) Icons.Default.RadioButtonChecked else Icons.Default.RadioButtonUnchecked,
                                    contentDescription = null,
                                    tint = if (isDefault) scheme.primary else scheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(addr.fullName, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = scheme.onSurface)
                                        Surface(color = scheme.primaryContainer, shape = RoundedCornerShape(6.dp)) {
                                            Text(
                                                addr.label,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = scheme.onPrimaryContainer,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    Text(addr.toFormattedString(), fontSize = 12.5.sp, color = scheme.onSurfaceVariant)
                                    Text("Phone: ${addr.phone}", fontSize = 11.5.sp, color = scheme.onSurface, fontWeight = FontWeight.Medium)
                                }
                                IconButton(onClick = { vm.deleteAddress(addr.id) }, modifier = Modifier.size(28.dp)) {
                                    Icon(Icons.Default.DeleteOutline, "Delete", tint = scheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(28.dp))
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
                    if (geo.area.isNotBlank()) area = geo.area
                    pickedLat = geo.lat
                    pickedLng = geo.lng
                    showMapPicker = false
                },
                onDismiss = { showMapPicker = false }
            )
        }
    }
}

@Composable
private fun InfoSoftField(
    label: String,
    placeholder: String,
    value: String,
    onValueChange: (String) -> Unit,
    keyboardType: KeyboardType = KeyboardType.Text,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    var focused by remember { mutableStateOf(false) }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = scheme.surfaceVariant,
        tonalElevation = 0.dp,
        border = BorderStroke(if (focused) 1.4.dp else 1.dp, if (focused) scheme.primary else scheme.outline),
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
                    Text(placeholder, fontSize = 13.sp, color = scheme.onSurfaceVariant.copy(alpha = 0.65f))
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
                    textStyle = TextStyle(color = scheme.onSurface, fontSize = 13.5.sp, fontWeight = FontWeight.Medium),
                    cursorBrush = SolidColor(scheme.primary),
                    modifier = Modifier.fillMaxWidth().onFocusChanged { focused = it.isFocused }
                )
            }
        }
    }
}
