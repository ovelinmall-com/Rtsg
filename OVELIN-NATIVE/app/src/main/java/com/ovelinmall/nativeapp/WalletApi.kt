package com.ovelinmall.nativeapp

import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.ByteArrayOutputStream

data class PayAccount(val number: String, val name: String)

/** Payment accounts, rate, minimum and referral balances, all from the server. Null = not loaded. */
object WalletConfig {
    var accounts by mutableStateOf<Map<String, PayAccount>?>(null)
    var rate by mutableStateOf<Double?>(null)
    var minWithdraw by mutableStateOf<Double?>(null)
    var referral by mutableStateOf<JSONObject?>(null)
    /** bumped after a successful request so the wallet reloads */
    var version by mutableStateOf(0)

    fun methodId(icon: String) = when (icon) { "bankak" -> "Bankak"; "cashi" -> "MyCashi"; "ocash" -> "OCash"; else -> "BinancePay" }

    suspend fun load() {
        runCatching {
            val o = JSONObject(Session.get("/api/wallet/payment-methods"))
            val map = mutableMapOf<String, PayAccount>()
            for (key in listOf("regularMethods", "cryptoManualMethods")) {
                val a = o.optJSONArray(key) ?: continue
                for (i in 0 until a.length()) a.getJSONObject(i).let { map[it.getString("id")] = PayAccount(it.getString("accountNumber"), it.getString("accountName")) }
            }
            accounts = map
        }
        runCatching {
            val o = JSONObject(Session.get("/api/settings/public-rich"))
            rate = o.optString("usdToSdg").toDoubleOrNull()?.takeIf { it >= 1 }
            minWithdraw = o.optString("minReferralWithdraw").toDoubleOrNull()?.takeIf { it > 0 }
        }
        runCatching { referral = JSONObject(Session.get("/api/wallet/referral-balance")) }
    }
}

/** Downscales the picked image and encodes it as JPEG. */
suspend fun receiptJpeg(context: Context, uri: Uri): ByteArray = withContext(Dispatchers.IO) {
    val bitmap: Bitmap = if (Build.VERSION.SDK_INT >= 28)
        ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri)) { d, info, _ ->
            d.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            val longest = maxOf(info.size.width, info.size.height)
            if (longest > 1600) d.setTargetSize(info.size.width * 1600 / longest, info.size.height * 1600 / longest)
        }
    else @Suppress("DEPRECATION") MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
    ByteArrayOutputStream().also { bitmap.compress(Bitmap.CompressFormat.JPEG, 85, it) }.toByteArray()
}
