package com.ovelinmall.nativeapp

import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

private fun JSONObject.str(k: String): String? = if (isNull(k)) null else optString(k).takeIf { it.isNotEmpty() }
private fun JSONObject.num(k: String) = str(k)?.toDoubleOrNull() ?: 0.0

private fun parseIso(s: String): Date? = runCatching {
    SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }.parse(s.take(19))
}.getOrNull()

/** GET /api/wallet + /wallet/transactions + /wallet/referral-balance */
suspend fun loadWallet(): Pair<WalletData, List<Tx>> {
    val w = JSONObject(Session.get("/api/wallet"))
    val list = JSONArray(Session.get("/api/wallet/transactions"))
    val txs = List(list.length()) { i ->
        val o = list.getJSONObject(i)
        val at = o.str("createdAt")?.let(::parseIso)
        Tx(
            o.optString("id"), o.optString("type"), o.num("amount"), o.optString("status"), o.str("method"), o.str("reference"),
            at?.let { SimpleDateFormat("yyyy/MM/dd", Locale.US).format(it) } ?: "—",
            at?.let { SimpleDateFormat("HH:mm", Locale.US).format(it) } ?: "—"
        )
    }
    // the referral card is optional: its failure must not hide the balance
    val referral = runCatching { JSONObject(Session.get("/api/wallet/referral-balance")).num("available") }.getOrDefault(0.0)
    val data = WalletData(
        balance = w.num("balance"), totalDeposits = w.num("totalDeposits"), totalSpent = w.num("totalSpent"),
        referralBalance = referral, pendingCount = txs.count { it.status == "pending" },
        updatedAt = SimpleDateFormat("HH:mm", Locale.US).format(Date())
    )
    return data to txs
}
