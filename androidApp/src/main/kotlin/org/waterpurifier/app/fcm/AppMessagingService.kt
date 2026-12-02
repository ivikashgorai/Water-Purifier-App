package org.waterpurifier.app.fcm

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import org.waterpurifier.app.MainActivity
import org.waterpurifier.app.R

class AppMessagingService : FirebaseMessagingService() {

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        if (token.isBlank()) return
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return
        FirebaseFirestore.getInstance()
            .collection("users")
            .document(uid)
            .set(mapOf("fcmToken" to token), SetOptions.merge())
            .addOnFailureListener { err ->
                Log.w(TAG, "Failed to update fcmToken for $uid: ${err.localizedMessage}")
            }
    }

    override fun onMessageReceived(message: RemoteMessage) {
        val title = message.notification?.title
            ?: message.data["title"]
            ?: "AquaPure Update"
        val body = message.notification?.body
            ?: message.data["body"]
            ?: "Your status has been updated."
        val routeTab = message.data["routeTab"]?.toIntOrNull() ?: inferRouteTab(title, body)
        showNotification(applicationContext, title, body, routeTab)
    }

    companion object {
        private const val TAG = "AquaPureFCM"
        const val CHANNEL_ID = "aquapure_alerts"
        const val EXTRA_NAV_TAB = "extra_nav_tab"
        private const val DEDUPE_WINDOW_MS = 8_000L

        private val recentNotifications = LinkedHashMap<String, Long>()

        @Synchronized
        private fun shouldSkipDuplicate(key: String, now: Long): Boolean {
            val prev = recentNotifications[key]
            if (prev != null && (now - prev) < DEDUPE_WINDOW_MS) {
                return true
            }
            recentNotifications[key] = now
            if (recentNotifications.size > 40) {
                val oldestKey = recentNotifications.keys.firstOrNull()
                if (oldestKey != null) recentNotifications.remove(oldestKey)
            }
            return false
        }

        private fun inferRouteTab(title: String, body: String): Int {
            val combined = "$title $body".lowercase()
            return when {
                combined.contains("order") || combined.contains("ord-") || combined.contains("payment") -> 2
                combined.contains("service") || combined.contains("srv-") || combined.contains("technician") -> 3
                combined.contains("dealer") || combined.contains("wholesale") -> 4
                else -> 0
            }
        }

        @JvmOverloads
        fun showNotification(
            context: Context,
            title: String,
            body: String,
            routeTab: Int = inferRouteTab(title, body)
        ) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val granted = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
                if (!granted) return
            }

            val now = System.currentTimeMillis()
            val dedupeKey = "${title.trim()}|${body.trim()}"
            if (shouldSkipDuplicate(dedupeKey, now)) return

            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "Order & Service Alerts",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Real-time updates for AquaPure orders, dealer status, and service visits"
                    enableLights(true)
                    enableVibration(true)
                    lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                }
                manager.createNotificationChannel(channel)
            }

            val tapIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                if (routeTab >= 0) {
                    putExtra(EXTRA_NAV_TAB, routeTab)
                }
            }
            val pendingIntent = PendingIntent.getActivity(
                context,
                (now and 0x7FFFFFFF).toInt(),
                tapIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setDefaults(NotificationCompat.DEFAULT_ALL)
                .setCategory(NotificationCompat.CATEGORY_STATUS)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setContentIntent(pendingIntent)
                .setAutoCancel(true)
                .build()

            manager.notify((now and 0x7FFFFFFF).toInt(), notification)
        }
    }
}
