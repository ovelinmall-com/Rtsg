package com.ovelinmall.nativeapp

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale

/** Offline demo mode: every request is answered from memory, nothing leaves the phone. */
object Demo {
    var enabled by mutableStateOf(false)
        private set

    private var prefs: android.content.SharedPreferences? = null
    private var balance = 250.0
    private var deposits = 0.0
    private var spent = 0.0
    private val txs = ArrayList<JSONObject>()

    fun init(context: Context) {
        prefs = context.applicationContext.getSharedPreferences("demo", Context.MODE_PRIVATE)
        enabled = prefs?.getBoolean("on", false) ?: false
        balance = (prefs?.getString("balance", null) ?: "250.0").toDoubleOrNull() ?: 250.0
    }

    fun enable() {
        enabled = true
        prefs?.edit()?.putBoolean("on", true)?.apply()
    }

    fun disable() {
        enabled = false
        prefs?.edit()?.putBoolean("on", false)?.apply()
    }

    fun userJson(): JSONObject = JSONObject().put("id", 1).put("username", "demo").put("email", "demo@ovelin.test")
        .put("role", "admin").put("isAdmin", true).put("fullName", "حساب تجريبي")

    private fun save() { prefs?.edit()?.putString("balance", balance.toString())?.apply() }

    private fun ok(o: Any): Pair<Int, String> = 200 to o.toString()
    private fun fail(): Pair<Int, String> = 404 to JSONObject().put("error", "غير متاح في الوضع التجريبي").toString()

    private fun product(id: Int, platform: String, qty: Int, price: Double): JSONObject = JSONObject()
        .put("id", id).put("name", "$qty $platform").put("description", "منتج تجريبي").put("price", String.format(Locale.US, "%.2f", price))
        .put("oldPrice", JSONObject.NULL).put("platform", platform).put("quantity", qty.toString()).put("deliveryTime", "فوري")
        .put("imageUrl", "").put("badge", JSONObject.NULL).put("ratingAvg", "4.8").put("ratingCount", 120).put("salesCount", 560).put("available", 25)

    private fun query(path: String, key: String): String =
        path.substringAfter("?", "").split("&").map { it.split("=", limit = 2) }.firstOrNull { it[0] == key }?.getOrNull(1)
            ?.let { java.net.URLDecoder.decode(it, "UTF-8") } ?: "Demo"

    fun handle(method: String, fullPath: String, body: JSONObject?): Pair<Int, String> {
        val path = fullPath.substringBefore("?")
        if (method == "POST") {
            when (path) {
                "/api/auth/login" -> return ok(JSONObject().put("user", userJson()))
                "/api/auth/logout", "/api/push/fcm-token", "/api/admin/auto-login", "/api/notifications/read-all" -> return ok(JSONObject())
                "/api/wallet/deposit" -> {
                    val amount = body?.optString("amount")?.toDoubleOrNull() ?: 0.0
                    balance += amount; deposits += amount; save()
                    txs.add(0, JSONObject().put("id", "D" + (txs.size + 1)).put("type", "deposit").put("amount", String.format(Locale.US, "%.2f", amount))
                        .put("status", "completed").put("method", body?.optString("method") ?: "").put("reference", "demo")
                        .put("createdAt", java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).apply { timeZone = java.util.TimeZone.getTimeZone("UTC") }.format(java.util.Date())))
                    return ok(JSONObject())
                }
            }
            return fail()
        }
        if (method != "GET") return fail()
        return when {
            path == "/api/auth/me" -> ok(userJson())
            path == "/api/wallet" -> ok(JSONObject().put("balance", String.format(Locale.US, "%.2f", balance))
                .put("totalDeposits", String.format(Locale.US, "%.2f", deposits)).put("totalSpent", String.format(Locale.US, "%.2f", spent)))
            path == "/api/wallet/transactions" -> ok(JSONArray(txs))
            path == "/api/wallet/referral-balance" -> ok(JSONObject().put("available", "12.50"))
            path == "/api/wallet/payment-methods" -> ok(JSONObject()
                .put("regularMethods", JSONArray()
                    .put(JSONObject().put("id", "Bankak").put("accountNumber", "1234-5678-90").put("accountName", "حساب تجريبي"))
                    .put(JSONObject().put("id", "MyCashi").put("accountNumber", "0912345678").put("accountName", "حساب تجريبي"))
                    .put(JSONObject().put("id", "OCash").put("accountNumber", "0998765432").put("accountName", "حساب تجريبي")))
                .put("cryptoManualMethods", JSONArray()
                    .put(JSONObject().put("id", "BinancePay").put("accountNumber", "123456789").put("accountName", "Demo Binance"))))
            path == "/api/settings/public-rich" -> ok(JSONObject().put("usdToSdg", "2500").put("minReferralWithdraw", "10"))
            path == "/api/settings/service-maintenance" -> ok(JSONObject())
            path == "/api/categories" -> ok(JSONArray()
                .put(JSONObject().put("slug", "games").put("name", "ألعاب").put("description", "شحن الألعاب").put("productCount", 6))
                .put(JSONObject().put("slug", "gift-cards").put("name", "بطاقات").put("description", "بطاقات رقمية").put("productCount", 4)))
            path == "/api/products" -> {
                val platform = query(fullPath, if (fullPath.contains("category=")) "category" else "platform")
                ok(JSONArray().put(product(101, platform, 100, 1.5)).put(product(102, platform, 500, 7.0)).put(product(103, platform, 1000, 13.5)).put(product(104, platform, 2500, 32.0)))
            }
            path.startsWith("/api/products/") -> ok(product(path.substringAfterLast("/").toIntOrNull() ?: 101, "Demo", 500, 7.0).put("category", "games"))
            path == "/api/subscription-plans" -> ok(JSONArray()
                .put(JSONObject().put("id", 1).put("name", "شهري").put("productName", "اشتراك تجريبي").put("intervalDays", 30).put("price", "9.99").put("imageUrl", "").put("description", "خطة تجريبية"))
                .put(JSONObject().put("id", 2).put("name", "سنوي").put("productName", "اشتراك تجريبي").put("intervalDays", 365).put("price", "89.99").put("imageUrl", "").put("description", "خطة تجريبية")))
            path == "/api/freefire-accounts" -> ok(JSONArray()
                .put(JSONObject().put("account_name", "حساب تجريبي 1").put("price", "40").put("status", "available").put("level", "65").put("skins_count", "120")
                    .put("rank", "Heroic").put("server", "ME").put("cover_image", "").put("images", JSONArray()).put("features", JSONArray()).put("description", "حساب تجريبي")))
            path in listOf("/api/notifications", "/api/orders/me", "/api/posts", "/api/faq", "/api/my-codes", "/api/subscriptions/my",
                "/api/support/tickets", "/api/prize-draws", "/api/spin/prizes") -> ok(JSONArray())
            else -> fail()
        }
    }
}
