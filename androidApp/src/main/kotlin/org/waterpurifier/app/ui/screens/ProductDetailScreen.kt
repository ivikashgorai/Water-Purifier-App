package org.waterpurifier.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import org.waterpurifier.app.model.Product
import org.waterpurifier.app.ui.AppViewModel
import java.text.NumberFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductDetailScreen(
    product: Product,
    vm: AppViewModel,
    onBack: () -> Unit,
    onGoToCart: () -> Unit
) {
    var qty by remember { mutableIntStateOf(if (vm.isApprovedDealer) product.minBulkQty else 1) }
    var showZoom by remember { mutableStateOf(false) }
    val currencyFormat = remember { NumberFormat.getCurrencyInstance(Locale("en", "IN")).apply { maximumFractionDigits = 0 } }

    BackHandler(onBack = onBack)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(product.category, fontSize = 18.sp, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, null)
                    }
                },
                actions = {
                    IconButton(onClick = onGoToCart) {
                        BadgedBox(badge = { if (vm.cart.isNotEmpty()) Badge { Text("${vm.cart.size}") } }) {
                            Icon(Icons.Default.ShoppingCart, null)
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White)
            )
        },
        bottomBar = {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                tonalElevation = 8.dp,
                shadowElevation = 16.dp,
                color = Color.White
            ) {
                Row(
                    Modifier.padding(16.dp).navigationBarsPadding(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = { vm.addToCart(product, qty) },
                        modifier = Modifier.weight(1f).height(54.dp),
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(2.dp, Color(0xFF0284C7))
                    ) {
                        Text("Add to Cart", color = Color(0xFF0284C7), fontWeight = FontWeight.Bold)
                    }

                    Button(
                        onClick = {
                            vm.addToCart(product, qty)
                            onGoToCart()
                        },
                        modifier = Modifier.weight(1f).height(54.dp),
                        shape = RoundedCornerShape(50),
                        contentPadding = PaddingValues(0.dp)
                    ) {
                        Box(
                            modifier = Modifier.fillMaxSize().background(
                                Brush.horizontalGradient(listOf(Color(0xFF0C4A6E), Color(0xFF0284C7), Color(0xFF38BDF8)))
                            ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("Buy Now", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .background(Color(0xFFF8FAFC))
        ) {
            // Hero Image Card
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
                    .height(300.dp)
                    .shadow(4.dp, RoundedCornerShape(24.dp))
                    .clip(RoundedCornerShape(24.dp))
                    .background(Color.White)
            ) {
                AsyncImage(
                    model = product.imageUrl,
                    contentDescription = product.name,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize().padding(24.dp).clickable { showZoom = true }
                )

                // Rating Pill
                Surface(
                    color = Color(0xFF0F172A).copy(alpha = 0.8f),
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.align(Alignment.TopEnd).padding(16.dp)
                ) {
                    Row(Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Star, null, tint = Color(0xFFFFB800), modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(" ${product.rating}", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    }
                }

                // Zoom Pill
                Surface(
                    color = Color.White.copy(alpha = 0.9f),
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                    modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp)
                ) {
                    Row(Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.ZoomIn, null, tint = Color(0xFF64748B), modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Tap to zoom", color = Color(0xFF64748B), fontSize = 12.sp)
                    }
                }
            }

            Column(Modifier.padding(horizontal = 20.dp)) {
                // Brand & Category Tags
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(color = Color(0xFFE0F2FE), shape = RoundedCornerShape(6.dp)) {
                        Text(product.brand ?: "Generic", color = Color(0xFF0369A1), modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    Surface(color = Color(0xFFF1F5F9), shape = RoundedCornerShape(6.dp)) {
                        Text(product.category, color = Color(0xFF475569), modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp), fontSize = 12.sp, fontWeight = FontWeight.Medium)
                    }
                    Spacer(Modifier.weight(1f))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(8.dp).background(Color(0xFF22C55E), CircleShape))
                        Spacer(Modifier.width(6.dp))
                        Text("In Stock (${product.stock})", color = Color(0xFF15803D), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }

                Spacer(Modifier.height(16.dp))
                Text(product.name, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF0F172A), lineHeight = 28.sp)
                
                Spacer(Modifier.height(12.dp))
                
                // Pricing
                if (vm.isApprovedDealer) {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Wholesale", fontSize = 14.sp, color = Color(0xFF0284C7), fontWeight = FontWeight.Bold)
                            Spacer(Modifier.width(8.dp))
                            Text(currencyFormat.format(product.wholesalePrice), fontSize = 28.sp, fontWeight = FontWeight.Black, color = Color(0xFF0F172A))
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(currencyFormat.format(product.retailPrice), fontSize = 16.sp, color = Color.Gray, textDecoration = TextDecoration.LineThrough)
                            Spacer(Modifier.width(8.dp))
                            val savings = ((product.retailPrice - product.wholesalePrice).toFloat() / product.retailPrice * 100).toInt()
                            Text("$savings% OFF", color = Color(0xFF15803D), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        }
                        Text("Min Bulk Qty: ${product.minBulkQty} units", color = Color(0xFF0284C7), fontSize = 13.sp, modifier = Modifier.padding(top = 4.dp))
                    }
                } else {
                    Column {
                        Text(currencyFormat.format(product.retailPrice), fontSize = 28.sp, fontWeight = FontWeight.Black, color = Color(0xFF0F172A))
                        Text("Inclusive of all taxes", fontSize = 12.sp, color = Color.Gray)
                    }
                }

                Spacer(Modifier.height(24.dp))
                
                // Qty Stepper
                Text("Select Quantity", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val minAllowed = if (vm.isApprovedDealer) product.minBulkQty else 1
                    IconButton(
                        onClick = { if (qty > minAllowed) qty-- },
                        modifier = Modifier.size(40.dp).background(Color(0xFFE2E8F0), CircleShape)
                    ) {
                        Icon(Icons.Default.Remove, null, tint = Color(0xFF0F172A))
                    }
                    Text("$qty", modifier = Modifier.padding(horizontal = 24.dp), fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    IconButton(
                        onClick = { qty++ },
                        modifier = Modifier.size(40.dp).background(Color(0xFF0284C7), CircleShape)
                    ) {
                        Icon(Icons.Default.Add, null, tint = Color.White)
                    }
                }

                Spacer(Modifier.height(32.dp))
                Text("About this product", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Text(
                    product.description ?: "High-quality water purification system designed for reliability and health.",
                    color = Color(0xFF475569),
                    fontSize = 15.sp,
                    lineHeight = 22.sp,
                    modifier = Modifier.padding(top = 8.dp)
                )

                // Specifications Grid (Safe implementation)
                val specs = product.specs ?: emptyMap()
                if (specs.isNotEmpty()) {
                    Spacer(Modifier.height(32.dp))
                    Text("Specifications", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Spacer(Modifier.height(12.dp))
                    
                    val specList = specs.entries.toList()
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        specList.chunked(2).forEach { rowSpecs ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                rowSpecs.forEach { (key, value) ->
                                    Surface(
                                        modifier = Modifier.weight(1f),
                                        color = Color.White,
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.dp, Color(0xFFE2E8F0))
                                    ) {
                                        Column(Modifier.padding(12.dp)) {
                                            val readableKey = key.replaceFirstChar { it.uppercase() }
                                                .replace(Regex("([A-Z])"), " $1").trim()
                                            Text(readableKey, fontSize = 11.sp, color = Color(0xFF94A3B8), fontWeight = FontWeight.Medium)
                                            Text(value, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color(0xFF334155))
                                        }
                                    }
                                }
                                if (rowSpecs.size == 1) Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }

                // Trust Strip
                Spacer(Modifier.height(40.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().background(Color(0xFFF1F5F9), RoundedCornerShape(16.dp)).padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    TrustItem(Icons.Default.Verified, "Genuine")
                    TrustItem(Icons.Default.LocalShipping, "Fast Delivery")
                    TrustItem(Icons.Default.SupportAgent, "24/7 Support")
                }
                Spacer(Modifier.height(32.dp))
            }
        }
    }

    if (showZoom) {
        Dialog(
            onDismissRequest = { showZoom = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(Modifier.fillMaxSize().background(Color.Black).clickable { showZoom = false }) {
                AsyncImage(
                    model = product.imageUrl,
                    contentDescription = "Zoom",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize().padding(16.dp)
                )
                IconButton(onClick = { showZoom = false }, modifier = Modifier.align(Alignment.TopEnd).padding(16.dp)) {
                    Icon(Icons.Default.Close, null, tint = Color.White, modifier = Modifier.size(32.dp))
                }
            }
        }
    }
}

@Composable
private fun TrustItem(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(icon, null, tint = Color(0xFF64748B), modifier = Modifier.size(24.dp))
        Spacer(Modifier.height(4.dp))
        Text(text, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xFF64748B))
    }
}
