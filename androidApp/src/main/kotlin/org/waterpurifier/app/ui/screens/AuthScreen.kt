package org.waterpurifier.app.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.waterpurifier.app.ui.AppViewModel
import org.waterpurifier.app.ui.components.LeafletMapPicker
import kotlin.math.sin

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuthScreen(vm: AppViewModel) {
    var isSignUp by remember { mutableStateOf(false) }
    var role by remember { mutableStateOf("customer") }
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passVisible by remember { mutableStateOf(false) }
    var businessName by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var showMap by remember { mutableStateOf(false) }

    val scrollState = rememberScrollState()
    val configuration = LocalConfiguration.current

    // Shake animation for error
    val shakeOffset = remember { Animatable(0f) }
    LaunchedEffect(vm.errorMessage) {
        if (vm.errorMessage != null) {
            repeat(5) {
                shakeOffset.animateTo(12f, tween(40))
                shakeOffset.animateTo(-12f, tween(40))
            }
            shakeOffset.animateTo(0f, tween(40))
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0F2942)) // Nordic Mineral Deep Navy base
    ) {
        // 1. Subtle Nordic Mineral Hero Header (#0F2942 -> #164E63)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.42f)
        ) {
            // Animated Water Orbs/Waves
            val infiniteTransition = rememberInfiniteTransition(label = "waterWaves")
            val wave1 by infiniteTransition.animateFloat(
                initialValue = 0f, targetValue = 2f * Math.PI.toFloat(),
                animationSpec = infiniteRepeatable(tween(8000, easing = LinearEasing), RepeatMode.Restart), label = ""
            )
            val wave2 by infiniteTransition.animateFloat(
                initialValue = 0f, targetValue = 2f * Math.PI.toFloat(),
                animationSpec = infiniteRepeatable(tween(12000, easing = LinearEasing), RepeatMode.Restart), label = ""
            )

            Canvas(modifier = Modifier.fillMaxSize()) {
                val baseGradient = Brush.verticalGradient(
                    listOf(Color(0xFF0F2942), Color(0xFF164E63))
                )
                drawRect(brush = baseGradient)

                // Subtle Mineral Orbs
                drawCircle(
                    color = Color(0xFF0E7490).copy(alpha = 0.22f),
                    radius = 150.dp.toPx(),
                    center = Offset(
                        size.width * 0.2f + (sin(wave1.toDouble()) * 40).toFloat(),
                        size.height * 0.4f + (sin(wave2.toDouble()) * 30).toFloat()
                    )
                )
                drawCircle(
                    color = Color(0xFF22D3EE).copy(alpha = 0.08f),
                    radius = 200.dp.toPx(),
                    center = Offset(
                        size.width * 0.8f + (sin(wave2.toDouble()) * 60).toFloat(),
                        size.height * 0.2f + (sin(wave1.toDouble()) * 40).toFloat()
                    )
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .padding(top = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Frosted Glass Badge
                val breathingScale by infiniteTransition.animateFloat(
                    initialValue = 1f, targetValue = 1.05f,
                    animationSpec = infiniteRepeatable(tween(2000, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "breathing"
                )

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(90.dp)
                        .scale(breathingScale)
                        .background(Color.White.copy(alpha = 0.12f), RoundedCornerShape(24.dp))
                        .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(24.dp))
                ) {
                    Icon(
                        Icons.Default.WaterDrop,
                        contentDescription = null,
                        tint = Color(0xFFECFEFF),
                        modifier = Modifier.size(46.dp)
                    )
                }

                Spacer(Modifier.height(24.dp))
                Text(
                    "AquaPure • Smart Water Systems",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.8f),
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 0.5.sp
                )
                
                AnimatedContent(
                    targetState = isSignUp,
                    transitionSpec = {
                        (fadeIn(tween(400)) + scaleIn(initialScale = 0.92f)) togetherWith 
                        (fadeOut(tween(400)) + scaleOut(targetScale = 0.92f))
                    }, label = "headline"
                ) { signingUp ->
                    Text(
                        if (signingUp) "Create account" else "Welcome back",
                        style = MaterialTheme.typography.displaySmall.copy(fontSize = 34.sp),
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }
        }

        // 2. Curved Bottom Sheet Surface
        Box(
            modifier = Modifier.fillMaxSize()
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.65f)
                    .align(Alignment.BottomCenter)
                    .animateContentSize(spring(stiffness = Spring.StiffnessMediumLow)),
                shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 0.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(scrollState)
                        .padding(horizontal = 28.dp, vertical = 32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Sliding Pill Switch
                    BoxWithConstraints(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .clip(RoundedCornerShape(50))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .padding(4.dp)
                    ) {
                        val width = maxWidth
                        val pillWidth = width / 2
                        val pillOffset by animateDpAsState(
                            targetValue = if (isSignUp) pillWidth else 0.dp,
                            animationSpec = spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = Spring.DampingRatioLowBouncy),
                            label = "pillSlide"
                        )

                        // The Sliding Pill Indicator
                        Box(
                            modifier = Modifier
                                .width(pillWidth)
                                .fillMaxHeight()
                                .offset(x = pillOffset)
                                .shadow(1.dp, RoundedCornerShape(50))
                                .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(50))
                                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(50))
                        )

                        Row(modifier = Modifier.fillMaxSize()) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null
                                    ) { isSignUp = false; vm.errorMessage = null },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    "Sign In",
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (!isSignUp) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null
                                    ) { isSignUp = true; vm.errorMessage = null },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    "Create Account",
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isSignUp) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(32.dp))

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .graphicsLayer { translationX = shakeOffset.value }
                    ) {
                        // 3. Form Inputs
                        AnimatedVisibility(
                            visible = isSignUp,
                            enter = expandVertically() + fadeIn(),
                            exit = shrinkVertically() + fadeOut()
                        ) {
                            Column {
                                // Role Selection
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    RoleCard(
                                        title = "Customer",
                                        icon = Icons.Default.Person,
                                        selected = role == "customer",
                                        onClick = { role = "customer" }
                                    )
                                    RoleCard(
                                        title = "Dealer",
                                        icon = Icons.Default.Storefront,
                                        selected = role == "dealer",
                                        onClick = { role = "dealer" }
                                    )
                                }
                                Spacer(Modifier.height(20.dp))

                                AuthTextField(
                                    value = name,
                                    onValueChange = { name = it },
                                    label = "Full Name",
                                    icon = Icons.Outlined.Person
                                )
                                Spacer(Modifier.height(16.dp))
                                AuthTextField(
                                    value = phone,
                                    onValueChange = { phone = it },
                                    label = "Phone Number",
                                    icon = Icons.Outlined.Phone,
                                    keyboardType = KeyboardType.Phone
                                )
                                Spacer(Modifier.height(16.dp))

                                if (role == "dealer") {
                                    AuthTextField(
                                        value = businessName,
                                        onValueChange = { businessName = it },
                                        label = "Business Name",
                                        icon = Icons.Outlined.Business
                                    )
                                    Spacer(Modifier.height(16.dp))
                                }

                                // Address Picker
                                if (showMap) {
                                    LeafletMapPicker(
                                        onClose = { showMap = false }
                                    ) { _, lat, lon ->
                                        vm.reverseGeocode(lat, lon) { address = it }
                                        showMap = false
                                    }
                                } else {
                                    AuthTextField(
                                        value = address,
                                        onValueChange = { address = it; vm.searchAddress(it) },
                                        label = "Delivery Address",
                                        icon = Icons.Outlined.LocationOn,
                                        trailingIcon = {
                                            IconButton(onClick = { showMap = true }) {
                                                Icon(Icons.Default.Map, null, tint = MaterialTheme.colorScheme.secondary)
                                            }
                                        }
                                    )
                                    vm.addressSuggestions.take(2).forEach { suggestion ->
                                        Text(
                                            text = suggestion,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.secondary,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable { address = suggestion; vm.clearAddressSuggestions() }
                                                .padding(8.dp, 4.dp)
                                        )
                                    }
                                }
                                Spacer(Modifier.height(16.dp))
                            }
                        }

                        AuthTextField(
                            value = email,
                            onValueChange = { email = it },
                            label = "Email",
                            icon = Icons.Outlined.Email,
                            keyboardType = KeyboardType.Email
                        )
                        Spacer(Modifier.height(16.dp))
                        AuthTextField(
                            value = password,
                            onValueChange = { password = it },
                            label = "Password",
                            icon = Icons.Outlined.Lock,
                            isPassword = true,
                            passVisible = passVisible,
                            onToggleVisible = { passVisible = !passVisible },
                            imeAction = ImeAction.Done
                        )

                        if (!isSignUp) {
                            Text(
                                "Forgot password?",
                                color = MaterialTheme.colorScheme.secondary,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier
                                    .align(Alignment.End)
                                    .padding(top = 12.dp)
                                    .clickable { /* Handle reset */ }
                            )
                        }

                        // Error Banner
                        vm.errorMessage?.let { msg ->
                            Spacer(Modifier.height(20.dp))
                            Surface(
                                color = MaterialTheme.colorScheme.errorContainer,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.ErrorOutline, null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(msg, color = MaterialTheme.colorScheme.onErrorContainer, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(32.dp))

                    // 4. Primary Solid Nordic CTA Button
                    val interactionSource = remember { MutableInteractionSource() }
                    val isPressed by interactionSource.collectIsPressedAsState()
                    val buttonScale by animateFloatAsState(if (isPressed) 0.97f else 1f, label = "buttonPress")

                    Button(
                        onClick = {
                            if (isSignUp) {
                                vm.signUp(name, email, phone, password, role, businessName, address)
                            } else {
                                vm.signIn(email, password)
                            }
                        },
                        enabled = !vm.isLoading,
                        interactionSource = interactionSource,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .scale(buttonScale)
                    ) {
                        AnimatedContent(targetState = vm.isLoading, label = "buttonLoading") { loading ->
                            if (loading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(22.dp),
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Text(
                                    if (isSignUp) "Create Account" else "Sign In",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(24.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.LocalOffer, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(14.dp))
                        Text(
                            "Retail • Wholesale • 24/7 Service",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.height(32.dp))
                }
            }
        }
    }
}

@Composable
fun RowScope.RoleCard(title: String, icon: androidx.compose.ui.graphics.vector.ImageVector, selected: Boolean, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        modifier = Modifier.weight(1f),
        shape = RoundedCornerShape(14.dp),
        color = if (selected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surface,
        tonalElevation = 0.dp,
        border = androidx.compose.foundation.BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
        )
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                icon, null,
                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp)
            )
            Spacer(Modifier.height(4.dp))
            Text(
                title,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuthTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    isPassword: Boolean = false,
    passVisible: Boolean = false,
    onToggleVisible: () -> Unit = {},
    keyboardType: KeyboardType = KeyboardType.Text,
    imeAction: ImeAction = ImeAction.Next,
    trailingIcon: @Composable (() -> Unit)? = null
) {
    TextField(
        value = value,
        onValueChange = onValueChange,
        placeholder = { Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant) },
        leadingIcon = { Icon(icon, null, tint = MaterialTheme.colorScheme.onSurfaceVariant) },
        trailingIcon = if (isPassword) {
            {
                IconButton(onClick = onToggleVisible) {
                    Icon(
                        if (passVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                        null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else trailingIcon,
        visualTransformation = if (isPassword && !passVisible) PasswordVisualTransformation() else VisualTransformation.None,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType, imeAction = imeAction),
        shape = RoundedCornerShape(14.dp),
        colors = TextFieldDefaults.colors(
            focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
            focusedTextColor = MaterialTheme.colorScheme.onSurface,
            unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
            disabledIndicatorColor = Color.Transparent
        ),
        modifier = Modifier.fillMaxWidth()
    )
}
