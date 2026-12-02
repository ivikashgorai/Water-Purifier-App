package org.waterpurifier.app.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.waterpurifier.app.data.FirebaseRepository
import org.waterpurifier.app.ui.AppViewModel
import org.waterpurifier.app.ui.theme.LocalIsDarkTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ReferralScreen(
    vm: AppViewModel,
    onBack: () -> Unit
) {
    val user = vm.currentUser ?: return
    val scheme = MaterialTheme.colorScheme
    val isDark = LocalIsDarkTheme.current
    val context = LocalContext.current
    @Suppress("DEPRECATION")
    val clipboard = LocalClipboardManager.current
    val tealAccent = if (isDark) Color(0xFF22D3EE) else Color(0xFF0E7490)
    val dateFmt = remember { SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH) }

    val totalEarned = vm.referrals.sumOf { it.referrerReward }

    BackHandler(onBack = onBack)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(scheme.background)
    ) {
        // Nordic Mineral Top Bar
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
                    "Refer & Earn",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = scheme.onSurface,
                    modifier = Modifier.weight(1f)
                )

                Surface(
                    shape = CircleShape,
                    color = if (isDark) Color(0xFF13313B) else Color(0xFFECFEFF),
                    border = BorderStroke(1.dp, tealAccent.copy(alpha = 0.3f)),
                    tonalElevation = 0.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            Icons.Default.AccountBalanceWallet,
                            contentDescription = null,
                            tint = tealAccent,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            "₹${user.referralCredits}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = tealAccent
                        )
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Hero Invite Card
            Surface(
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
                                listOf(Color(0xFF0F2942), Color(0xFF164E63))
                            )
                        )
                        .padding(18.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color.White.copy(alpha = 0.14f))
                                    .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(14.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Default.CardGiftcard,
                                    contentDescription = null,
                                    tint = Color(0xFFECFEFF),
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "Earn ₹${FirebaseRepository.REFERRER_BONUS} per friend",
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White
                                )
                                Text(
                                    "Friends get ₹${FirebaseRepository.REFEREE_BONUS} wallet credit when they sign up with your code.",
                                    fontSize = 12.sp,
                                    color = Color.White.copy(alpha = 0.82f),
                                    lineHeight = 16.sp
                                )
                            }
                        }

                        // Referral Code Box + Full-Width Action Buttons
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color.White.copy(alpha = 0.12f))
                                    .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(14.dp))
                                    .padding(horizontal = 14.dp, vertical = 12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            "YOUR INVITE CODE",
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFFA5F3FC),
                                            letterSpacing = 1.sp
                                        )
                                        Spacer(Modifier.height(3.dp))
                                        Text(
                                            text = user.referralCode.ifBlank { "AQUA-MEMBER" },
                                            fontSize = 20.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontFamily = FontFamily.Monospace,
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    Surface(
                                        onClick = {
                                            clipboard.setText(AnnotatedString(user.referralCode))
                                            vm.successMessage = "Referral code ${user.referralCode} copied!"
                                        },
                                        shape = CircleShape,
                                        color = Color.White.copy(alpha = 0.16f),
                                        tonalElevation = 0.dp
                                    ) {
                                        Box(
                                            modifier = Modifier.padding(9.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                Icons.Default.ContentCopy,
                                                contentDescription = "Copy code",
                                                tint = Color.White,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    onClick = {
                                        clipboard.setText(AnnotatedString(user.referralCode))
                                        vm.successMessage = "Referral code ${user.referralCode} copied!"
                                    },
                                    shape = CircleShape,
                                    color = Color.White.copy(alpha = 0.16f),
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
                                    tonalElevation = 0.dp,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(44.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxSize(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        Icon(
                                            Icons.Default.ContentCopy,
                                            contentDescription = "Copy code",
                                            tint = Color.White,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            "Copy Code",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }

                                Surface(
                                    onClick = {
                                        val shareText = "Join AquaPure Smart Water Systems! Use my referral code ${user.referralCode} during Sign Up to get ₹${FirebaseRepository.REFEREE_BONUS} wallet credit on your first purifier or filter order."
                                        val intent = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_SUBJECT, "AquaPure Referral Invite")
                                            putExtra(Intent.EXTRA_TEXT, shareText)
                                        }
                                        context.startActivity(Intent.createChooser(intent, "Share Referral Code"))
                                    },
                                    shape = CircleShape,
                                    color = Color.White,
                                    tonalElevation = 0.dp,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(44.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxSize(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        Icon(
                                            Icons.Default.Share,
                                            contentDescription = "Share code",
                                            tint = Color(0xFF0F2942),
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            "Share",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = Color(0xFF0F2942),
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Wallet Stats Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ReferralStatBox(
                    value = "₹${user.referralCredits}",
                    label = "Wallet Balance",
                    isDark = isDark,
                    modifier = Modifier.weight(1f)
                )
                ReferralStatBox(
                    value = "${vm.referrals.size}",
                    label = "Friends Joined",
                    isDark = isDark,
                    modifier = Modifier.weight(1f)
                )
                ReferralStatBox(
                    value = "₹$totalEarned",
                    label = "Total Earned",
                    isDark = isDark,
                    modifier = Modifier.weight(1f)
                )
            }

            // How It Works Card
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
                    Text(
                        "HOW IT WORKS",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = scheme.onSurfaceVariant,
                        letterSpacing = 1.sp
                    )
                    ReferralStepRow(
                        icon = Icons.Default.Share,
                        step = "1. Share your unique code",
                        detail = "Send your invite code to friends, family, or dealers.",
                        isDark = isDark
                    )
                    ReferralStepRow(
                        icon = Icons.Default.PersonAddAlt1,
                        step = "2. Friend gets ₹${FirebaseRepository.REFEREE_BONUS} bonus",
                        detail = "They enter your code on Sign Up and get instant wallet credit.",
                        isDark = isDark
                    )
                    ReferralStepRow(
                        icon = Icons.Default.Savings,
                        step = "3. You earn ₹${FirebaseRepository.REFERRER_BONUS} credit",
                        detail = "Apply your wallet balance directly during Checkout.",
                        isDark = isDark
                    )
                }
            }

            // Referral History Section
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "REFERRAL ACTIVITY (${vm.referrals.size})",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = scheme.onSurfaceVariant,
                    letterSpacing = 1.sp,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )

                if (vm.referrals.isEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = scheme.surface,
                        border = BorderStroke(1.dp, scheme.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                Icons.Default.GroupAdd,
                                contentDescription = null,
                                tint = tealAccent,
                                modifier = Modifier.size(28.dp)
                            )
                            Text(
                                "No referrals yet",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = scheme.onSurface
                            )
                            Text(
                                "Share ${user.referralCode} with friends to start earning ₹${FirebaseRepository.REFERRER_BONUS} credits!",
                                fontSize = 12.sp,
                                color = scheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    vm.referrals.forEach { rec ->
                        val dateText = if (rec.createdAtMillis > 0L) {
                            dateFmt.format(Date(rec.createdAtMillis))
                        } else {
                            "Recent"
                        }
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = scheme.surface,
                            border = BorderStroke(1.dp, scheme.outline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(if (isDark) Color(0xFF13313B) else Color(0xFFECFEFF)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Default.Verified,
                                        contentDescription = null,
                                        tint = tealAccent,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        rec.refereeName.ifBlank { "AquaPure Member" },
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = scheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        "Joined $dateText · ${rec.codeUsed}",
                                        fontSize = 11.5.sp,
                                        color = scheme.onSurfaceVariant
                                    )
                                }
                                Surface(
                                    color = if (isDark) Color(0xFF10B981).copy(alpha = 0.2f) else Color(0xFFECFDF5),
                                    shape = CircleShape
                                ) {
                                    Text(
                                        "+₹${rec.referrerReward}",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = if (isDark) Color(0xFF6EE7B7) else Color(0xFF0F766E),
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun ReferralStatBox(
    value: String,
    label: String,
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = scheme.surface,
        tonalElevation = 0.dp,
        shadowElevation = if (isDark) 0.dp else 1.dp,
        border = BorderStroke(1.dp, scheme.outline),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                value,
                fontSize = 16.sp,
                fontWeight = FontWeight.ExtraBold,
                color = scheme.onSurface,
                maxLines = 1
            )
            Text(
                label,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = scheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun ReferralStepRow(
    icon: ImageVector,
    step: String,
    detail: String,
    isDark: Boolean
) {
    val scheme = MaterialTheme.colorScheme
    val teal = if (isDark) Color(0xFF22D3EE) else Color(0xFF0E7490)
    Row(
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(if (isDark) Color(0xFF13313B) else Color(0xFFECFEFF)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = teal, modifier = Modifier.size(16.dp))
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(step, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = scheme.onSurface)
            Text(detail, fontSize = 11.5.sp, color = scheme.onSurfaceVariant, lineHeight = 15.sp)
        }
    }
}
