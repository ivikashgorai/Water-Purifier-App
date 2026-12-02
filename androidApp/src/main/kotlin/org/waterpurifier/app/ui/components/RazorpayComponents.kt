package org.waterpurifier.app.ui.components

import android.app.Activity
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.util.Base64
import com.razorpay.Checkout
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream

data class RazorpayLaunchRequest(
    val amountPaise: Int,
    val customerName: String = "",
    val email: String = "",
    val phone: String = "",
    val orderDescription: String = "Water Purifier Order",
    val deliverySummary: String = "",
    val onSuccess: (String) -> Unit
)

private fun extractAppLogoDataUri(context: Context): String {
    return runCatching {
        val drawable = context.packageManager.getApplicationIcon(context.applicationInfo)
        val size = 192
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, size, size)
        drawable.draw(canvas)
        val out = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        bitmap.recycle()
        val encoded = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
        "data:image/png;base64,$encoded"
    }.getOrDefault("")
}

fun launchRazorpaySdkCheckout(
    activity: Activity,
    keyId: String,
    request: RazorpayLaunchRequest,
    onSdkStartError: (String) -> Unit
) {
    try {
        val checkout = Checkout()
        checkout.setKeyID(keyId)

        val logoDataUri = extractAppLogoDataUri(activity)

        val options = JSONObject().apply {
            put("name", "AquaPure Store")
            put("description", request.orderDescription.ifBlank { "Water Purifier Order" })
            put("currency", "INR")
            put("amount", request.amountPaise)
            if (logoDataUri.isNotBlank()) {
                put("image", logoDataUri)
            }
            put("theme", JSONObject().apply {
                put("color", "#0F2942")
            })
            put("retry", JSONObject().apply {
                put("enabled", true)
                put("max_count", 4)
            })
            put("prefill", JSONObject().apply {
                if (request.customerName.isNotBlank()) put("name", request.customerName)
                if (request.email.isNotBlank()) put("email", request.email)
                if (request.phone.isNotBlank()) put("contact", request.phone)
            })
            if (request.deliverySummary.isNotBlank()) {
                put("notes", JSONObject().apply {
                    put("delivery_address", request.deliverySummary)
                })
            }
            put("config", JSONObject().apply {
                put("display", JSONObject().apply {
                    put("blocks", JSONObject().apply {
                        put("upi", JSONObject().apply {
                            put("name", "Pay via UPI")
                            put("instruments", JSONArray().apply {
                                put(JSONObject().apply {
                                    put("method", "upi")
                                    put("flows", JSONArray().apply {
                                        put("intent")
                                        put("collect")
                                        put("qr")
                                    })
                                })
                            })
                        })
                    })
                    put("sequence", JSONArray().apply {
                        put("block.upi")
                    })
                    put("preferences", JSONObject().apply {
                        put("show_default_blocks", true)
                    })
                })
            })
        }

        checkout.open(activity, options)
    } catch (e: Exception) {
        onSdkStartError(e.localizedMessage ?: "Unable to launch Razorpay Checkout")
    }
}

fun parseRazorpayError(code: Int, response: String?): String {
    if (code == Checkout.PAYMENT_CANCELED) {
        return "Payment cancelled"
    }
    if (!response.isNullOrBlank()) {
        runCatching {
            val root = JSONObject(response)
            val errObj = root.optJSONObject("error") ?: root
            val desc = errObj.optString("description").takeIf { it.isNotBlank() }
                ?: errObj.optString("reason").takeIf { it.isNotBlank() }
            if (!desc.isNullOrBlank()) return desc
        }
        return response
    }
    return "Payment failed (code $code). Please try again."
}
