package org.waterpurifier.app.data

import android.util.Log
import android.util.Patterns
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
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

    suspend fun sendPasswordResetEmail(email: String): Result<Unit> = runCatching {
        auth.sendPasswordResetEmail(email.trim().lowercase()).await()
    }

    suspend fun validateEmailForSignUp(rawEmail: String): Result<String> = withContext(Dispatchers.IO) {
        val cleaned = rawEmail.trim().lowercase()
        val strictEmailRegex = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")
        if (cleaned.isBlank() ||
            cleaned.contains("..") ||
            !Patterns.EMAIL_ADDRESS.matcher(cleaned).matches() ||
            !strictEmailRegex.matches(cleaned)
        ) {
            return@withContext Result.failure(
                IllegalArgumentException("Please enter a valid email address (e.g. name@gmail.com).")
            )
        }

        val parts = cleaned.split("@")
        if (parts.size != 2 || parts[0].isBlank() || parts[1].isBlank()) {
            return@withContext Result.failure(
                IllegalArgumentException("Please enter a valid email address.")
            )
        }
        val localPart = parts[0]
        val domain = parts[1]

        val commonTypos = mapOf(
            "gmial.com" to "gmail.com",
            "gamil.com" to "gmail.com",
            "gmai.com" to "gmail.com",
            "gmal.com" to "gmail.com",
            "gnail.com" to "gmail.com",
            "gmail.co" to "gmail.com",
            "gmail.con" to "gmail.com",
            "yaho.com" to "yahoo.com",
            "yahooo.com" to "yahoo.com",
            "yhoo.com" to "yahoo.com",
            "outlok.com" to "outlook.com",
            "outllok.com" to "outlook.com",
            "hotmal.com" to "hotmail.com",
            "hotmial.com" to "hotmail.com",
            "iclod.com" to "icloud.com"
        )
        commonTypos[domain]?.let { suggested ->
            return@withContext Result.failure(
                IllegalArgumentException("Did you mean $localPart@$suggested?")
            )
        }

        val blockedDisposableDomains = setOf(
            "mailinator.com", "guerrillamail.com", "guerrillamailblock.com",
            "10minutemail.com", "yopmail.com", "temp-mail.org", "tempmail.com",
            "trashmail.com", "sharklasers.com", "getnada.com", "dispostable.com",
            "fakeinbox.com", "throwawaymail.com", "maildrop.cc"
        )
        if (domain in blockedDisposableDomains) {
            return@withContext Result.failure(
                IllegalArgumentException("Temporary or disposable email addresses are not allowed.")
            )
        }

        // Primary free verification API (Disify: checks format, DNS & disposable)
        val disifyResult = runCatching {
            val encodedEmail = URLEncoder.encode(cleaned, "UTF-8")
            val url = URL("https://www.disify.com/api/email/$encodedEmail")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                setRequestProperty("Accept", "application/json")
                connectTimeout = 5000
                readTimeout = 5000
            }
            try {
                if (conn.responseCode in 200..299) {
                    val body = conn.inputStream.bufferedReader().readText()
                    JSONObject(body)
                } else null
            } finally {
                conn.disconnect()
            }
        }.getOrNull()

        if (disifyResult != null) {
            if (!disifyResult.optBoolean("format", true)) {
                return@withContext Result.failure(
                    IllegalArgumentException("Please enter a valid email format.")
                )
            }
            if (disifyResult.optBoolean("disposable", false)) {
                return@withContext Result.failure(
                    IllegalArgumentException("Disposable emails are not allowed. Please use a real email.")
                )
            }
            if (!disifyResult.optBoolean("dns", true)) {
                return@withContext Result.failure(
                    IllegalArgumentException("Email domain '@$domain' cannot receive emails. Check for typos.")
                )
            }
            return@withContext Result.success(cleaned)
        }

        // Fallback free API: Google Public DNS-over-HTTPS MX record lookup
        val mxValid = runCatching {
            val encodedDomain = URLEncoder.encode(domain, "UTF-8")
            val url = URL("https://dns.google/resolve?name=$encodedDomain&type=MX")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                setRequestProperty("Accept", "application/dns-json")
                connectTimeout = 5000
                readTimeout = 5000
            }
            try {
                if (conn.responseCode in 200..299) {
                    val obj = JSONObject(conn.inputStream.bufferedReader().readText())
                    val status = obj.optInt("Status", -1)
                    val answers = obj.optJSONArray("Answer")
                    status == 0 && answers != null && answers.length() > 0
                } else null
            } finally {
                conn.disconnect()
            }
        }.getOrNull()

        if (mxValid == false) {
            return@withContext Result.failure(
                IllegalArgumentException("Email domain '@$domain' cannot receive emails. Please check your email.")
            )
        }

        Result.success(cleaned)
    }

    companion object {
        const val REFERRER_BONUS = 200L
        const val REFEREE_BONUS = 100L
    }

    private fun generateReferralCode(name: String, uid: String): String {
        val letters = name.uppercase().filter { it.isLetter() }.take(3).padEnd(3, 'X')
        val uidPart = uid.filter { it.isLetterOrDigit() }.take(4).uppercase().padEnd(4, '0')
        return "AQUA-$letters$uidPart"
    }

    suspend fun signUp(
        name: String,
        email: String,
        phone: String,
        password: String,
        role: String,
        businessName: String = "",
        address: String = "",
        referralCodeInput: String = ""
    ): Result<UserProfile> = runCatching {
        val cleanEmail = email.trim().lowercase()
        val cleanRefInput = referralCodeInput.trim().uppercase()

        val res = auth.createUserWithEmailAndPassword(cleanEmail, password).await()
        val uid = res.user?.uid ?: error("Account creation failed")

        var referrerUid = ""
        var referrerName = ""
        if (cleanRefInput.isNotBlank()) {
            val refDoc = runCatching {
                db.collection("users")
                    .whereEqualTo("referralCode", cleanRefInput)
                    .limit(1)
                    .get()
                    .await()
                    .documents
                    .firstOrNull()
            }.getOrNull()
            if (refDoc == null) {
                runCatching { res.user?.delete()?.await() }
                error("Invalid referral code '$cleanRefInput'. Check the code or leave it blank.")
            }
            referrerUid = refDoc.id
            referrerName = refDoc.getString("name") ?: "AquaPure Member"
        }

        val dealerStatus = if (role == "dealer") "pending" else "none"
        val ownCode = generateReferralCode(name, uid)
        val welcomeBonus = if (referrerUid.isNotBlank() && referrerUid != uid) REFEREE_BONUS else 0L

        val profile = hashMapOf(
            "uid" to uid,
            "name" to name.trim(),
            "email" to cleanEmail,
            "phone" to phone.trim(),
            "role" to role,
            "dealerStatus" to dealerStatus,
            "businessName" to businessName.trim(),
            "address" to address.trim(),
            "referralCode" to ownCode,
            "referredBy" to referrerUid,
            "referredByCode" to if (referrerUid.isNotBlank()) cleanRefInput else "",
            "referralCredits" to welcomeBonus,
            "createdAt" to FieldValue.serverTimestamp()
        )
        db.collection("users").document(uid).set(profile).await()

        if (referrerUid.isNotBlank() && referrerUid != uid) {
            runCatching {
                db.collection("users").document(referrerUid)
                    .update("referralCredits", FieldValue.increment(REFERRER_BONUS))
                    .await()

                db.collection("referrals").add(
                    hashMapOf(
                        "referrerUid" to referrerUid,
                        "referrerName" to referrerName,
                        "refereeUid" to uid,
                        "refereeName" to name.trim(),
                        "codeUsed" to cleanRefInput,
                        "referrerReward" to REFERRER_BONUS,
                        "refereeReward" to REFEREE_BONUS,
                        "status" to "Credited",
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()

                db.collection("users").document(referrerUid).collection("notifications").add(
                    hashMapOf(
                        "title" to "Referral Bonus! +₹$REFERRER_BONUS",
                        "body" to "${name.trim()} joined AquaPure with your code ($cleanRefInput). ₹$REFERRER_BONUS wallet credit added!",
                        "type" to "referral_bonus",
                        "refId" to cleanRefInput,
                        "routeTab" to 4,
                        "pushedToDevice" to false,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }.onFailure { err ->
                Log.w("AquaPureReferral", "Referral credit error: ${err.localizedMessage}")
            }
        }

        syncFcmToken(uid)
        UserProfile(
            uid = uid,
            name = name.trim(),
            email = cleanEmail,
            phone = phone.trim(),
            role = role,
            dealerStatus = dealerStatus,
            businessName = businessName.trim(),
            address = address.trim(),
            referralCode = ownCode,
            referredBy = referrerUid,
            referredByCode = if (referrerUid.isNotBlank()) cleanRefInput else "",
            referralCredits = welcomeBonus
        )
    }

    suspend fun fetchUserProfile(uid: String): UserProfile {
        val snap = db.collection("users").document(uid).get().await()
        syncFcmToken(uid)
        val name = snap.getString("name") ?: ""
        val storedCode = snap.getString("referralCode").orEmpty().ifBlank {
            generateReferralCode(name, uid).also { code ->
                db.collection("users").document(uid).set(mapOf("referralCode" to code), SetOptions.merge())
            }
        }
        return UserProfile(
            uid = uid,
            name = name,
            email = snap.getString("email") ?: "",
            phone = snap.getString("phone") ?: "",
            role = snap.getString("role") ?: "customer",
            dealerStatus = snap.getString("dealerStatus") ?: "none",
            businessName = snap.getString("businessName") ?: "",
            address = snap.getString("address") ?: "",
            fcmToken = snap.getString("fcmToken") ?: "",
            referralCode = storedCode,
            referredBy = snap.getString("referredBy") ?: "",
            referredByCode = snap.getString("referredByCode") ?: "",
            referralCredits = snap.getLong("referralCredits") ?: 0L
        )
    }

    fun syncFcmToken(uid: String) {
        FirebaseMessaging.getInstance().token.addOnSuccessListener { token ->
            if (!token.isNullOrBlank()) {
                db.collection("users").document(uid)
                    .set(mapOf("fcmToken" to token), SetOptions.merge())
            }
        }
    }

    fun listenUserProfile(uid: String, onUpdate: (UserProfile) -> Unit): ListenerRegistration {
        return db.collection("users").document(uid).addSnapshotListener { snap, _ ->
            if (snap != null && snap.exists()) {
                val name = snap.getString("name") ?: ""
                val storedCode = snap.getString("referralCode").orEmpty().ifBlank {
                    generateReferralCode(name, uid).also { code ->
                        db.collection("users").document(uid).set(mapOf("referralCode" to code), SetOptions.merge())
                    }
                }
                onUpdate(
                    UserProfile(
                        uid = uid,
                        name = name,
                        email = snap.getString("email") ?: "",
                        phone = snap.getString("phone") ?: "",
                        role = snap.getString("role") ?: "customer",
                        dealerStatus = snap.getString("dealerStatus") ?: "none",
                        businessName = snap.getString("businessName") ?: "",
                        address = snap.getString("address") ?: "",
                        fcmToken = snap.getString("fcmToken") ?: "",
                        referralCode = storedCode,
                        referredBy = snap.getString("referredBy") ?: "",
                        referredByCode = snap.getString("referredByCode") ?: "",
                        referralCredits = snap.getLong("referralCredits") ?: 0L
                    )
                )
            }
        }
    }

    fun listenUserReferrals(uid: String, onUpdate: (List<ReferralRecord>) -> Unit): ListenerRegistration {
        return db.collection("referrals")
            .whereEqualTo("referrerUid", uid)
            .addSnapshotListener { snap, _ ->
                if (snap == null) return@addSnapshotListener
                val list = snap.documents.map { doc ->
                    ReferralRecord(
                        id = doc.id,
                        referrerUid = doc.getString("referrerUid") ?: "",
                        referrerName = doc.getString("referrerName") ?: "",
                        refereeUid = doc.getString("refereeUid") ?: "",
                        refereeName = doc.getString("refereeName") ?: "AquaPure Member",
                        codeUsed = doc.getString("codeUsed") ?: "",
                        referrerReward = doc.getLong("referrerReward") ?: REFERRER_BONUS,
                        refereeReward = doc.getLong("refereeReward") ?: REFEREE_BONUS,
                        status = doc.getString("status") ?: "Credited",
                        createdAtMillis = doc.getTimestamp("createdAt")?.toDate()?.time ?: 0L
                    )
                }.sortedByDescending { it.createdAtMillis }
                onUpdate(list)
            }
    }

    fun listenUserNotifications(
        uid: String,
        onNewNotifications: (List<AdminPushNotification>) -> Unit
    ): ListenerRegistration {
        return db.collection("users")
            .document(uid)
            .collection("notifications")
            .whereEqualTo("pushedToDevice", false)
            .addSnapshotListener { snap, _ ->
                if (snap == null || snap.isEmpty) return@addSnapshotListener
                val items = snap.documents.map { doc ->
                    AdminPushNotification(
                        id = doc.id,
                        title = doc.getString("title") ?: "AquaPure Update",
                        body = doc.getString("body") ?: "Your account has a new update.",
                        type = doc.getString("type") ?: "",
                        refId = doc.getString("refId") ?: "",
                        routeTab = (doc.getLong("routeTab") ?: -1L).toInt()
                    )
                }
                if (items.isNotEmpty()) {
                    onNewNotifications(items)
                }
            }
    }

    suspend fun markNotificationsDelivered(uid: String, ids: List<String>) {
        if (ids.isEmpty()) return
        runCatching {
            val batch = db.batch()
            val col = db.collection("users").document(uid).collection("notifications")
            ids.forEach { id ->
                batch.update(col.document(id), "pushedToDevice", true)
            }
            batch.commit().await()
        }
    }

    fun listenWishlistIds(uid: String, onUpdate: (Set<String>) -> Unit): ListenerRegistration {
        return db.collection("users").document(uid).addSnapshotListener { snap, _ ->
            if (snap != null && snap.exists()) {
                val raw = snap.get("wishlistIds") as? List<*> ?: emptyList<Any>()
                onUpdate(raw.mapNotNull { it?.toString()?.takeIf(String::isNotBlank) }.toSet())
            }
        }
    }

    suspend fun saveWishlistIds(uid: String, ids: Set<String>) {
        runCatching {
            db.collection("users").document(uid).update("wishlistIds", ids.toList()).await()
        }
    }

    suspend fun updateUserProfile(uid: String, name: String, phone: String): Result<Unit> = runCatching {
        db.collection("users").document(uid).update(
            mapOf(
                "name" to name.trim(),
                "phone" to phone.trim()
            )
        ).await()
    }

    fun listenSavedAddresses(uid: String, onUpdate: (List<SavedAddress>) -> Unit): ListenerRegistration {
        return db.collection("users").document(uid).collection("addresses")
            .orderBy("updatedAt", Query.Direction.DESCENDING)
            .addSnapshotListener { snap, _ ->
                if (snap == null) return@addSnapshotListener
                val list = snap.documents.map { doc ->
                    SavedAddress(
                        id = doc.id,
                        fullName = doc.getString("fullName") ?: "",
                        phone = doc.getString("phone") ?: "",
                        houseNo = doc.getString("houseNo") ?: "",
                        area = doc.getString("area") ?: "",
                        landmark = doc.getString("landmark") ?: "",
                        city = doc.getString("city") ?: "",
                        state = doc.getString("state") ?: "",
                        pincode = doc.getString("pincode") ?: "",
                        label = doc.getString("label") ?: "Home",
                        lat = doc.getDouble("lat") ?: 0.0,
                        lng = doc.getDouble("lng") ?: 0.0
                    )
                }
                onUpdate(list)
            }
    }

    suspend fun saveAddress(uid: String, address: SavedAddress): Result<String> = runCatching {
        val col = db.collection("users").document(uid).collection("addresses")
        val ref = if (address.id.isNotBlank()) col.document(address.id) else col.document()
        val data = hashMapOf(
            "fullName" to address.fullName.trim(),
            "phone" to address.phone.trim(),
            "houseNo" to address.houseNo.trim(),
            "area" to address.area.trim(),
            "landmark" to address.landmark.trim(),
            "city" to address.city.trim(),
            "state" to address.state.trim(),
            "pincode" to address.pincode.trim(),
            "label" to address.label,
            "lat" to address.lat,
            "lng" to address.lng,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        ref.set(data).await()
        ref.id
    }

    suspend fun deleteAddress(uid: String, addressId: String): Result<Unit> = runCatching {
        db.collection("users").document(uid).collection("addresses").document(addressId).delete().await()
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
        paymentId: String,
        lat: Double = 0.0,
        lng: Double = 0.0,
        walletCreditUsed: Long = 0L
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
        val subtotal = cart.sumOf { c ->
            val unitPrice = if (isApprovedDealer) c.product.wholesalePrice else c.product.retailPrice
            unitPrice * c.qty
        }
        val appliedCredit = walletCreditUsed.coerceIn(0L, (subtotal - 1L).coerceAtLeast(0L))
        val total = (subtotal - appliedCredit).coerceAtLeast(1L)
        val orderDoc = hashMapOf(
            "orderId" to shortId,
            "userId" to user.uid,
            "userName" to user.name,
            "userPhone" to user.phone,
            "userRole" to user.role,
            "items" to items,
            "totalAmount" to total,
            "walletCreditUsed" to appliedCredit,
            "paymentId" to paymentId,
            "paymentMethod" to "Online Payment (Razorpay)",
            "paymentStatus" to "Paid",
            "orderStatus" to "Placed",
            "deliveryAddress" to address,
            "lat" to lat,
            "lng" to lng,
            "createdAt" to FieldValue.serverTimestamp()
        )
        ref.set(orderDoc).await()
        if (appliedCredit > 0L) {
            runCatching {
                db.collection("users").document(user.uid)
                    .update("referralCredits", FieldValue.increment(-appliedCredit))
                    .await()
            }
        }
        val recipientEmail = user.email.ifBlank { auth.currentUser?.email.orEmpty() }.trim()
        val itemsSummary = cart.joinToString(", ") { "${it.product.name} x${it.qty}" }
        val emailWarning = if (recipientEmail.isNotBlank()) {
            sendOrderEmail(
                toEmail = recipientEmail,
                toName = user.name,
                orderId = shortId,
                totalAmount = total,
                paymentId = paymentId,
                address = address,
                itemsSummary = itemsSummary
            )
        } else {
            Log.w("AquaPureEmailJS", "Skipping order email: recipient email is blank for uid=${user.uid}")
            "No email address on account"
        }
        sendOrderSms(user.phone, shortId, total)
        if (emailWarning != null) "$shortId|$emailWarning" else shortId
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
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                setRequestProperty("x-api-key", "txb_56IDenXqINSPq8abIMhNcwqITX7NpGPX")
                connectTimeout = 7000
                readTimeout = 7000
            }

            try {
                val recipientsArr = JSONArray().apply { put(formattedPhone) }
                val payload = JSONObject().apply {
                    put("recipients", recipientsArr)
                    put("message", "AquaPure Store: Order $orderId for Rs. $totalAmount is confirmed! Track live updates in the app.")
                }

                conn.outputStream.use { it.write(payload.toString().toByteArray(Charsets.UTF_8)) }
                val code = conn.responseCode
                if (code !in 200..299) {
                    val err = runCatching { conn.errorStream?.bufferedReader()?.readText() }.getOrNull().orEmpty()
                    Log.e("AquaPureSMS", "SMS failed HTTP $code: $err")
                }
            } finally {
                conn.disconnect()
            }
        }.onFailure {
            Log.e("AquaPureSMS", "SMS exception: ${it.localizedMessage}", it)
        }
    }

    private suspend fun sendOrderEmail(
        toEmail: String,
        toName: String,
        orderId: String,
        totalAmount: Long,
        paymentId: String,
        address: String,
        itemsSummary: String
    ): String? = withContext(Dispatchers.IO) {
        val attempt = runCatching {
            val url = URL("https://api.emailjs.com/api/v1.0/email/send")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                setRequestProperty("Accept", "application/json")
                setRequestProperty("Origin", "https://localhost")
                setRequestProperty("Referer", "https://localhost/")
                setRequestProperty(
                    "User-Agent",
                    "Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Mobile Safari/537.36"
                )
                connectTimeout = 8000
                readTimeout = 8000
            }

            try {
                val resolvedName = if (toName.isBlank()) "Customer" else toName
                val templateParams = JSONObject().apply {
                    put("to_email", toEmail)
                    put("email", toEmail)
                    put("user_email", toEmail)
                    put("recipient_email", toEmail)
                    put("customer_email", toEmail)
                    put("reply_to", toEmail)
                    put("to_name", resolvedName)
                    put("name", resolvedName)
                    put("customer_name", resolvedName)
                    put("order_id", orderId)
                    put("total_amount", totalAmount.toString())
                    put("payment_id", paymentId)
                    put("address", address)
                    put("items_summary", itemsSummary)
                }

                val payload = JSONObject().apply {
                    put("service_id", "service_3d9cnif")
                    put("template_id", "template_vzguptg")
                    put("user_id", "BkfGzgiBKuq60CAYr")
                    put("accessToken", "olzYPRsPnqPdqkfD4VAyQ")
                    put("template_params", templateParams)
                }

                conn.outputStream.use { it.write(payload.toString().toByteArray(Charsets.UTF_8)) }
                val code = conn.responseCode
                if (code in 200..299) {
                    Log.d("AquaPureEmailJS", "Order email sent ($code) to $toEmail for $orderId")
                    null
                } else {
                    val err = runCatching { conn.errorStream?.bufferedReader()?.readText() }.getOrNull().orEmpty()
                    Log.e("AquaPureEmailJS", "EmailJS rejected ($code): $err")
                    "EmailJS HTTP $code: ${err.ifBlank { "Rejected by server" }}"
                }
            } finally {
                conn.disconnect()
            }
        }
        attempt.getOrElse { ex ->
            Log.e("AquaPureEmailJS", "EmailJS exception: ${ex.localizedMessage}", ex)
            "Email error: ${ex.localizedMessage ?: "Network failure"}"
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
                        paymentMethod = doc.getString("paymentMethod")?.takeIf { it.isNotBlank() } ?: "Online Payment (Razorpay)",
                        paymentStatus = doc.getString("paymentStatus")?.takeIf { it.isNotBlank() } ?: "Paid",
                        orderStatus = doc.getString("orderStatus") ?: "Placed",
                        deliveryAddress = doc.getString("deliveryAddress") ?: "",
                        lat = doc.getDouble("lat") ?: 0.0,
                        lng = doc.getDouble("lng") ?: 0.0,
                        walletCreditUsed = doc.getLong("walletCreditUsed") ?: 0L,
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
        address: String,
        timeSlot: String = "",
        issueReason: String = "",
        lat: Double = 0.0,
        lng: Double = 0.0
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
            "timeSlot" to timeSlot,
            "issueReason" to issueReason,
            "address" to address,
            "lat" to lat,
            "lng" to lng,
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
                        timeSlot = doc.getString("timeSlot") ?: "",
                        issueReason = doc.getString("issueReason") ?: "",
                        address = doc.getString("address") ?: "",
                        lat = doc.getDouble("lat") ?: 0.0,
                        lng = doc.getDouble("lng") ?: 0.0,
                        status = doc.getString("status") ?: "Open",
                        createdAtMillis = doc.getTimestamp("createdAt")?.toDate()?.time ?: 0L
                    )
                }.sortedByDescending { it.createdAtMillis }
                onUpdate(list)
            }
    }

    private val mapTilerApiKey = "q1TWnW3srz2HhkQ56Dc8"

    // Free OpenStreetMap Nominatim address search with MapTiler Geocoding fallback
    suspend fun searchAddress(query: String): List<String> = withContext(Dispatchers.IO) {
        searchLocations(query).map { it.displayName }.filter { it.isNotBlank() }
    }

    suspend fun searchLocations(query: String): List<GeocodedAddress> = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        if (trimmed.length < 3) return@withContext emptyList()
        val encoded = URLEncoder.encode(trimmed, "UTF-8")

        val nominatimResults = runCatching {
            val url = URL("https://nominatim.openstreetmap.org/search?q=$encoded&format=json&addressdetails=1&limit=5&countrycodes=in")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                setRequestProperty("User-Agent", "AquaPureAndroidApp/1.0")
                connectTimeout = 6000
                readTimeout = 6000
            }
            try {
                val text = conn.inputStream.bufferedReader().readText()
                val arr = JSONArray(text)
                (0 until arr.length()).map { i ->
                    val obj = arr.getJSONObject(i)
                    parseNominatimObject(
                        obj = obj,
                        fallbackLat = obj.optString("lat").toDoubleOrNull() ?: 0.0,
                        fallbackLng = obj.optString("lon").toDoubleOrNull() ?: 0.0
                    )
                }
            } finally {
                conn.disconnect()
            }
        }.getOrDefault(emptyList())

        if (nominatimResults.isNotEmpty()) return@withContext nominatimResults

        // Fallback to MapTiler Geocoding API
        runCatching {
            val url = URL("https://api.maptiler.com/geocoding/$encoded.json?key=$mapTilerApiKey&country=in&limit=5")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                connectTimeout = 6000
                readTimeout = 6000
            }
            try {
                val text = conn.inputStream.bufferedReader().readText()
                val features = JSONObject(text).optJSONArray("features") ?: JSONArray()
                (0 until features.length()).map { i ->
                    parseMapTilerFeature(features.getJSONObject(i), 0.0, 0.0)
                }
            } finally {
                conn.disconnect()
            }
        }.getOrDefault(emptyList())
    }

    suspend fun reverseGeocode(lat: Double, lon: Double): String? =
        reverseGeocodeDetailed(lat, lon)?.displayName?.takeIf { it.isNotBlank() }

    suspend fun reverseGeocodeDetailed(lat: Double, lng: Double): GeocodedAddress? = withContext(Dispatchers.IO) {
        val nominatim = runCatching {
            val url = URL("https://nominatim.openstreetmap.org/reverse?format=json&lat=$lat&lon=$lng&addressdetails=1")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                setRequestProperty("User-Agent", "AquaPureAndroidApp/1.0")
                connectTimeout = 6000
                readTimeout = 6000
            }
            try {
                val text = conn.inputStream.bufferedReader().readText()
                val obj = JSONObject(text)
                parseNominatimObject(obj = obj, fallbackLat = lat, fallbackLng = lng)
            } finally {
                conn.disconnect()
            }
        }.getOrNull()

        val needsFallback = nominatim == null ||
            nominatim.pincode.isBlank() ||
            nominatim.city.isBlank() ||
            nominatim.state.isBlank()

        if (!needsFallback) return@withContext nominatim

        val mapTiler = runCatching {
            val url = URL("https://api.maptiler.com/geocoding/$lng,$lat.json?key=$mapTilerApiKey")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                connectTimeout = 6000
                readTimeout = 6000
            }
            try {
                val text = conn.inputStream.bufferedReader().readText()
                val features = JSONObject(text).optJSONArray("features")
                if (features != null && features.length() > 0) {
                    parseMapTilerFeature(features.getJSONObject(0), lat, lng).copy(lat = lat, lng = lng)
                } else null
            } finally {
                conn.disconnect()
            }
        }.getOrNull()

        when {
            nominatim == null -> mapTiler
            mapTiler == null -> nominatim
            else -> GeocodedAddress(
                displayName = nominatim.displayName.ifBlank { mapTiler.displayName },
                area = nominatim.area.ifBlank { mapTiler.area },
                city = nominatim.city.ifBlank { mapTiler.city },
                state = nominatim.state.ifBlank { mapTiler.state },
                pincode = nominatim.pincode.ifBlank { mapTiler.pincode },
                lat = nominatim.lat,
                lng = nominatim.lng
            )
        }
    }

    private fun parseMapTilerFeature(
        feature: JSONObject,
        fallbackLat: Double,
        fallbackLng: Double
    ): GeocodedAddress {
        val center = feature.optJSONArray("center")
        val parsedLng = center?.optDouble(0, fallbackLng) ?: fallbackLng
        val parsedLat = center?.optDouble(1, fallbackLat) ?: fallbackLat

        var pincode = ""
        var city = ""
        var state = ""
        val areaParts = mutableListOf<String>()

        val primaryText = feature.optString("text").trim()
        val placeType = feature.optJSONArray("place_type")?.optString(0).orEmpty()
        when {
            placeType == "postal_code" && primaryText.isNotBlank() -> pincode = primaryText
            (placeType == "municipality" || placeType == "place") && primaryText.isNotBlank() -> city = primaryText
            placeType == "region" && primaryText.isNotBlank() -> state = primaryText
            primaryText.isNotBlank() -> areaParts.add(primaryText)
        }

        val context = feature.optJSONArray("context")
        if (context != null) {
            for (i in 0 until context.length()) {
                val item = context.getJSONObject(i)
                val id = item.optString("id")
                val text = item.optString("text").trim()
                if (text.isBlank()) continue
                when {
                    id.startsWith("postal_code") && pincode.isBlank() -> pincode = text
                    id.startsWith("region") && state.isBlank() -> state = text
                    (id.startsWith("municipality") || id.startsWith("place") || id.startsWith("county")) && city.isBlank() -> city = text
                    (id.startsWith("neighbourhood") || id.startsWith("locality") || id.startsWith("sublocality")) -> areaParts.add(text)
                }
            }
        }

        return GeocodedAddress(
            displayName = feature.optString("place_name"),
            area = areaParts.distinct().take(2).joinToString(", "),
            city = city,
            state = state,
            pincode = pincode,
            lat = parsedLat,
            lng = parsedLng
        )
    }

    private fun parseNominatimObject(
        obj: JSONObject,
        fallbackLat: Double,
        fallbackLng: Double
    ): GeocodedAddress {
        val addr = obj.optJSONObject("address")
        val pincode = addr?.optString("postcode")?.trim().orEmpty()
        val city = listOfNotNull(
            addr?.optString("city")?.takeIf { it.isNotBlank() },
            addr?.optString("town")?.takeIf { it.isNotBlank() },
            addr?.optString("village")?.takeIf { it.isNotBlank() },
            addr?.optString("city_district")?.takeIf { it.isNotBlank() },
            addr?.optString("county")?.takeIf { it.isNotBlank() },
            addr?.optString("state_district")?.takeIf { it.isNotBlank() }
        ).firstOrNull().orEmpty()
        val state = addr?.optString("state")?.trim().orEmpty()
        val road = addr?.optString("road")?.trim().orEmpty()
        val suburbOrNeighbourhood = listOfNotNull(
            addr?.optString("suburb")?.takeIf { it.isNotBlank() },
            addr?.optString("neighbourhood")?.takeIf { it.isNotBlank() },
            addr?.optString("residential")?.takeIf { it.isNotBlank() },
            addr?.optString("quarter")?.takeIf { it.isNotBlank() }
        ).firstOrNull().orEmpty()
        val area = listOf(road, suburbOrNeighbourhood)
            .filter { it.isNotBlank() }
            .distinct()
            .joinToString(", ")
        val parsedLat = obj.optString("lat").toDoubleOrNull() ?: fallbackLat
        val parsedLng = obj.optString("lon").toDoubleOrNull() ?: fallbackLng

        return GeocodedAddress(
            displayName = obj.optString("display_name"),
            area = area,
            city = city,
            state = state,
            pincode = pincode,
            lat = parsedLat,
            lng = parsedLng
        )
    }
}
