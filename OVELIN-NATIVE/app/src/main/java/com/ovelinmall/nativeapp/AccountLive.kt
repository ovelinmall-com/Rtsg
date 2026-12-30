package com.ovelinmall.nativeapp

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.compose.runtime.*
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream

private fun <R> JSONArray?.items(f: (JSONObject) -> R): List<R> = if (this == null) emptyList() else List(length()) { f(getJSONObject(it)) }
private fun JSONObject.money(k: String) = optString(k).toDoubleOrNull() ?: 0.0

/** pages/account.tsx data: profile, referrals, earnings, leaderboard, recent orders. */
@Composable
fun AccountRoute(onNavigate: (String) -> Unit) {
    val u = Session.user
    if (u == null) { LoginScreen(onNavigate); return }
    var data by remember(u.optInt("id")) {
        mutableStateOf(AccountData(
            memberSince = u.optString("createdAt").take(10), spent = u.money("totalSpent"),
            displayId = if (u.isNull("displayId")) null else u.optString("displayId")
        ))
    }
    LaunchedEffect(u.optInt("id")) {
        // each block is independent: one failing request must not hide the others
        runCatching {
            val o = JSONObject(Session.get("/api/referrals/me"))
            data = data.copy(
                totalEarned = o.money("totalEarned"), totalReferrals = o.optInt("totalReferrals"),
                referralEnabled = o.optBoolean("referralEnabled", true), signupBonus = o.money("signupBonusTotal"),
                friends = o.optJSONArray("referrals").items { Friend(it.optString("username"), it.optString("joinedAt").take(10), it.money("earned")) }
            )
        }
        runCatching {
            val o = JSONObject(Session.get("/api/referrals/earnings"))
            data = data.copy(
                thisMonth = o.money("thisMonth"), lastMonth = o.money("lastMonth"), allTime = o.money("allTime"),
                commissions = o.optJSONArray("recent").items { Commission(it.optString("fromUsername"), it.optString("createdAt").take(10), it.money("amount")) }
            )
        }
        runCatching {
            data = data.copy(leaders = JSONArray(Session.get("/api/referrals/leaderboard")).items { Leader(it.optString("username"), it.money("earned"), it.optInt("count")) })
        }
        runCatching {
            data = data.copy(orders = loadOrders().take(5).map { RecentOrder(it.id, it.productName, it.createdAt.take(10), it.finalPrice ?: it.price, it.status) })
        }
    }
    AccountScreen(onNavigate, u.optString("username"), u.optString("referralCode"), data)
}

/** data: URL for POST /support/tickets/:id/attach (server limit 1.5M characters). Null if too big. */
fun attachmentDataUrl(context: Context, uri: Uri): String? {
    val resolver = context.contentResolver
    var mime = resolver.getType(uri) ?: "application/octet-stream"
    var bytes = resolver.openInputStream(uri)?.use { it.readBytes() } ?: return null
    if (mime.startsWith("image/") && bytes.size > 900_000) {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        val options = BitmapFactory.Options().apply { inSampleSize = maxOf(1, maxOf(bounds.outWidth, bounds.outHeight) / 900) }
        val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options) ?: return null
        bytes = ByteArrayOutputStream().also { bitmap.compress(Bitmap.CompressFormat.JPEG, 75, it) }.toByteArray()
        mime = "image/jpeg"
    }
    val url = "data:$mime;base64," + Base64.encodeToString(bytes, Base64.NO_WRAP)
    return url.takeIf { it.length <= 1_500_000 }
}
