package org.waterpurifier.app.data

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import org.waterpurifier.app.model.*
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

class FirebaseRepository {
    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()

    fun currentUid(): String? = auth.currentUser?.uid

    fun signOut() = auth.signOut()

    suspend fun signIn(email: String, password: String): Result<UserProfile> = runCatching {
        val res = auth.signInWithEmailAndPassword(email.trim(), password).await()
        val uid = res.user?.uid ?: error("Authentication failed")
        fetchUserProfile(uid)
    }

    suspend fun signUp(
        name: String,
        email: String,
        phone: String,
        password: String,
        role: String,
        businessName: String,
        address: String
    ): Result<UserProfile> = runCatching {
        val res = auth.createUserWithEmailAndPassword(email.trim(), password).await()
        val uid = res.user?.uid ?: error("Account creation failed")
        val dealerStatus = if (role == "dealer") "pending" else "none"
        val profile = hashMapOf(
            "uid" to uid,
            "name" to name.trim(),
            "email" to email.trim(),
            "phone" to phone.trim(),
            "role" to role,
            "dealerStatus" to dealerStatus,
            "businessName" to businessName.trim(),
            "address" to address.trim(),
            "createdAt" to FieldValue.serverTimestamp()
        )
        db.collection("users").document(uid).set(profile).await()
        syncFcmToken(uid)
        UserProfile(uid, name, email, phone, role, dealerStatus, businessName, address)
    }

    suspend fun fetchUserProfile(uid: String): UserProfile {
        val snap = db.collection("users").document(uid).get().await()
        syncFcmToken(uid)
        return UserProfile(
            uid = uid,
            name = snap.getString("name") ?: "",
            email = snap.getString("email") ?: "",
            phone = snap.getString("phone") ?: "",
            role = snap.getString("role") ?: "customer",
            dealerStatus = snap.getString("dealerStatus") ?: "none",
            businessName = snap.getString("businessName") ?: "",
            address = snap.getString("address") ?: ""
        )
    }

    private fun syncFcmToken(uid: String) {
        FirebaseMessaging.getInstance().token.addOnSuccessListener { token ->
            db.collection("users").document(uid).update("fcmToken", token)
        }
    }

    fun listenUserProfile(uid: String, onUpdate: (UserProfile) -> Unit): ListenerRegistration {
        return db.collection("users").document(uid).addSnapshotListener { snap, _ ->
            if (snap != null && snap.exists()) {
                onUpdate(
                    UserProfile(
                        uid = uid,
                        name = snap.getString("name") ?: "",
                        email = snap.getString("email") ?: "",
                        phone = snap.getString("phone") ?: "",
                        role = snap.getString("role") ?: "customer",
                        dealerStatus = snap.getString("dealerStatus") ?: "none",
                        businessName = snap.getString("businessName") ?: "",
                        address = snap.getString("address") ?: ""
                    )
                )
            }
        }
    }

    fun listenProducts(onUpdate: (List<Product>) -> Unit): ListenerRegistration {
        return db.collection("products").addSnapshotListener { snap, _ ->
            if (snap == null) return@addSnapshotListener
            val list = snap.documents.mapNotNull { doc ->
                val rawSpecs = doc.get("specs") as? Map<*, *> ?: emptyMap<Any, Any>()
                val specs = rawSpecs.entries.associate { it.key.toString() to it.value.toString() }
                Product(
                    id = doc.getString("id") ?: doc.id,
                    name = doc.getString("name") ?: "",
                    category = doc.getString("category") ?: "Purifiers",
                    brand = doc.getString("brand") ?: "",
                    description = doc.getString("description") ?: "",
                    specs = specs,
                    retailPrice = doc.getLong("retailPrice") ?: 0L,
                    wholesalePrice = doc.getLong("wholesalePrice") ?: 0L,
                    minBulkQty = (doc.getLong("minBulkQty") ?: 5L).toInt(),
                    stock = (doc.getLong("stock") ?: 0L).toInt(),
                    imageUrl = doc.getString("imageUrl") ?: "",
                    rating = doc.getDouble("rating") ?: 4.5,
                    isActive = doc.getBoolean("isActive") ?: true
                )
            }
            onUpdate(list)
        }
    }

    suspend fun placeOrder(
        user: UserProfile,
        cart: List<CartItem>,
        isApprovedDealer: Boolean,
        address: String,
        paymentId: String
    ): Result<String> = runCatching {
        val ref = db.collection("orders").document()
        val shortId = "ORD-${ref.id.take(6).uppercase()}"
        val items = cart.map { c ->
            val unitPrice = if (isApprovedDealer) c.product.wholesalePrice else c.product.retailPrice
            hashMapOf(
                "productId" to c.product.id,
                "name" to c.product.name,
                "qty" to c.qty,
                "unitPrice" to unitPrice,
                "imageUrl" to c.product.imageUrl
            )
        }
        val total = cart.sumOf { c ->
            val unitPrice = if (isApprovedDealer) c.product.wholesalePrice else c.product.retailPrice
            unitPrice * c.qty
        }
        val orderDoc = hashMapOf(
            "orderId" to shortId,
            "userId" to user.uid,
            "userName" to user.name,
            "userPhone" to user.phone,
            "userRole" to user.role,
            "items" to items,
            "totalAmount" to total,
            "paymentId" to paymentId,
            "paymentStatus" to "Paid (Test)",
            "orderStatus" to "Placed",
            "deliveryAddress" to address,
            "createdAt" to FieldValue.serverTimestamp()
        )
        ref.set(orderDoc).await()
        sendOrderEmail(user.email, user.name, shortId, total, paymentId, address)
        sendOrderSms(user.phone, shortId, total)
        shortId
    }

    private suspend fun sendOrderSms(
        phone: String,
        orderId: String,
        totalAmount: Long
    ) = withContext(Dispatchers.IO) {
        runCatching {
            var formattedPhone = phone.replace(Regex("[\\s-]"), "")
            if (formattedPhone.isBlank()) return@runCatching
            if (formattedPhone.length == 10 && formattedPhone.all { it.isDigit() }) {
                formattedPhone = "+91$formattedPhone"
            }

            val url = URL("https://api.textbee.dev/api/v1/gateway/send-sms")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                setRequestProperty("Content-Type", "application/json")
                setRequestProperty("x-api-key", "txb_56IDenXqINSPq8abIMhNcwqITX7NpGPX")
                connectTimeout = 5000
                readTimeout = 5000
            }

            val recipientsArr = JSONArray().apply { put(formattedPhone) }
            val payload = JSONObject().apply {
                put("recipients", recipientsArr)
                put("message", "AquaPure Store: Order $orderId for Rs. $totalAmount is confirmed! Track live updates in the app.")
            }

            conn.outputStream.use { it.write(payload.toString().toByteArray()) }
            conn.responseCode
        }
    }

    private suspend fun sendOrderEmail(
        toEmail: String,
        toName: String,
        orderId: String,
        totalAmount: Long,
        paymentId: String,
        address: String
    ) = withContext(Dispatchers.IO) {
        runCatching {
            val url = URL("https://api.emailjs.com/api/v1.0/email/send")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                setRequestProperty("Content-Type", "application/json")
                setRequestProperty("Origin", "https://localhost")
                connectTimeout = 5000
                readTimeout = 5000
            }

            val templateParams = JSONObject().apply {
                put("to_email", toEmail)
                put("to_name", if (toName.isBlank()) "Customer" else toName)
                put("order_id", orderId)
                put("total_amount", totalAmount.toString())
                put("payment_id", paymentId)
                put("address", address)
            }

            val payload = JSONObject().apply {
                put("service_id", "service_3d9cnif")
                put("template_id", "template_a5rznld")
                put("user_id", "BkfGzgiBKuq60CAYr")
                put("template_params", templateParams)
            }

            conn.outputStream.use { it.write(payload.toString().toByteArray()) }
            conn.responseCode
        }
    }

    fun listenUserOrders(uid: String, onUpdate: (List<Order>) -> Unit): ListenerRegistration {
        return db.collection("orders")
            .whereEqualTo("userId", uid)
            .addSnapshotListener { snap, _ ->
                if (snap == null) return@addSnapshotListener
                val list = snap.documents.map { doc ->
                    val rawItems = doc.get("items") as? List<Map<String, Any>> ?: emptyList()
                    val items = rawItems.map { m ->
                        OrderItem(
                            productId = m["productId"]?.toString() ?: "",
                            name = m["name"]?.toString() ?: "",
                            qty = (m["qty"] as? Number)?.toInt() ?: 1,
                            unitPrice = (m["unitPrice"] as? Number)?.toLong() ?: 0L,
                            imageUrl = m["imageUrl"]?.toString() ?: ""
                        )
                    }
                    Order(
                        id = doc.id,
                        orderId = doc.getString("orderId") ?: doc.id.take(8),
                        userId = doc.getString("userId") ?: "",
                        userName = doc.getString("userName") ?: "",
                        userPhone = doc.getString("userPhone") ?: "",
                        userRole = doc.getString("userRole") ?: "customer",
                        items = items,
                        totalAmount = doc.getLong("totalAmount") ?: 0L,
                        paymentId = doc.getString("paymentId") ?: "",
                        paymentStatus = doc.getString("paymentStatus") ?: "",
                        orderStatus = doc.getString("orderStatus") ?: "Placed",
                        deliveryAddress = doc.getString("deliveryAddress") ?: "",
                        createdAtMillis = doc.getTimestamp("createdAt")?.toDate()?.time ?: 0L
                    )
                }.sortedByDescending { it.createdAtMillis }
                onUpdate(list)
            }
    }

    suspend fun bookService(
        user: UserProfile,
        serviceType: String,
        purifierModel: String,
        preferredDate: String,
        address: String
    ): Result<String> = runCatching {
        val ref = db.collection("service_bookings").document()
        val shortId = "SRV-${ref.id.take(6).uppercase()}"
        val doc = hashMapOf(
            "bookingId" to shortId,
            "userId" to user.uid,
            "userName" to user.name,
            "phone" to user.phone,
            "serviceType" to serviceType,
            "purifierModel" to purifierModel,
            "preferredDate" to preferredDate,
            "address" to address,
            "status" to "Open",
            "createdAt" to FieldValue.serverTimestamp()
        )
        ref.set(doc).await()
        shortId
    }

    fun listenUserBookings(uid: String, onUpdate: (List<ServiceBooking>) -> Unit): ListenerRegistration {
        return db.collection("service_bookings")
            .whereEqualTo("userId", uid)
            .addSnapshotListener { snap, _ ->
                if (snap == null) return@addSnapshotListener
                val list = snap.documents.map { doc ->
                    ServiceBooking(
                        id = doc.id,
                        bookingId = doc.getString("bookingId") ?: doc.id.take(8),
                        userId = doc.getString("userId") ?: "",
                        userName = doc.getString("userName") ?: "",
                        phone = doc.getString("phone") ?: "",
                        serviceType = doc.getString("serviceType") ?: "",
                        purifierModel = doc.getString("purifierModel") ?: "",
                        preferredDate = doc.getString("preferredDate") ?: "",
                        address = doc.getString("address") ?: "",
                        status = doc.getString("status") ?: "Open",
                        createdAtMillis = doc.getTimestamp("createdAt")?.toDate()?.time ?: 0L
                    )
                }.sortedByDescending { it.createdAtMillis }
                onUpdate(list)
            }
    }

    // Free OpenStreetMap Nominatim address search (no API key / credit card needed)
    suspend fun searchAddress(query: String): List<String> = withContext(Dispatchers.IO) {
        if (query.trim().length < 3) return@withContext emptyList()
        runCatching {
            val encoded = URLEncoder.encode(query.trim(), "UTF-8")
            val url = URL("https://nominatim.openstreetmap.org/search?q=$encoded&format=json&limit=5&countrycodes=in")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                setRequestProperty("User-Agent", "AquaPureAndroidApp/1.0")
                connectTimeout = 5000
                readTimeout = 5000
            }
            val text = conn.inputStream.bufferedReader().readText()
            val arr = JSONArray(text)
            (0 until arr.length()).map { i -> arr.getJSONObject(i).getString("display_name") }
        }.getOrDefault(emptyList())
    }

    suspend fun reverseGeocode(lat: Double, lon: Double): String? = withContext(Dispatchers.IO) {
        runCatching {
            val url = URL("https://nominatim.openstreetmap.org/reverse?format=json&lat=$lat&lon=$lon")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                setRequestProperty("User-Agent", "AquaPureAndroidApp/1.0")
                connectTimeout = 5000
                readTimeout = 5000
            }
            val text = conn.inputStream.bufferedReader().readText()
            JSONObject(text).getString("display_name")
        }.getOrNull()
    }
}
