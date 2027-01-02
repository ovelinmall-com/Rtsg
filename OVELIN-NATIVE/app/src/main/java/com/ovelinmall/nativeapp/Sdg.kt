package com.ovelinmall.nativeapp

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONObject
import java.text.NumberFormat
import java.util.Locale

/**
 * The store shows every amount in Sudanese pounds (ج.س). The server keeps USD, so amounts are
 * converted with the admin's rate (usdToSdg). Inputs typed in ج.س go back through [toUsd].
 */
object Sdg {
    const val UNIT = "ج.س"
    private const val FALLBACK_RATE = 2500.0

    /** SDG per 1 USD */
    val rate: Double get() = WalletConfig.rate ?: FALLBACK_RATE

    fun sdg(usd: Double): Long = Math.round(usd * rate)

    /** "155,000" */
    fun fmt(usd: Double): String = "\u200E" + NumberFormat.getNumberInstance(Locale.US).format(sdg(usd))

    /** "155,000 ج.س" */
    fun withUnit(usd: Double): String = fmt(usd) + " " + UNIT

    /** a number typed by the user in ج.س -> USD for the server/local maths */
    fun toUsd(sdg: Double): Double = sdg / rate

    /** the value to show inside an edit box (ج.س), empty when there is no value */
    fun editText(usd: Double?): String = if (usd == null) "" else Math.round(usd * rate).toString()

    /** a raw server string like "9.99" -> "25,000 ج.س" (unchanged when it is not a number) */
    fun str(raw: String): String = raw.trim().toDoubleOrNull()?.let { withUnit(it) } ?: raw

    /** a ج.س string typed by an admin -> USD string for the server */
    fun usdStr(sdgText: String): String = sdgText.trim().toDoubleOrNull()?.let { String.format(Locale.US, "%.4f", toUsd(it)) } ?: sdgText

    /** admin fields whose server value is USD but which admins edit in ج.س */
    val MONEY_KEYS = setOf("price", "oldPrice", "amount", "prizeValue", "cashCost", "ticketsPerSpend")

    suspend fun load() {
        runCatching {
            val o = JSONObject(Session.get("/api/settings/public-rich"))
            WalletConfig.rate = o.optString("usdToSdg").toDoubleOrNull()?.takeIf { it >= 1 }
        }
    }
}
