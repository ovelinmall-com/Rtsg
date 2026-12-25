package com.ovelinmall.nativeapp

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max
import kotlin.math.min

private val WalletBg = Color(0xFFFFF8FA)
private val WalletWhite = Color(0xFFFFFFFF)
private val WalletInk = Color(0xFF24131A)
private val WalletMuted = Color(0xFF89747C)
private val WalletRed = Color(0xFFB4232E)
private val WalletPink = Color(0xFFEC4899)
private val WalletLine = Color(0xFFF4DCE4)
private val WalletRose50 = Color(0xFFFFF1F4)
private val WalletGreen = Color(0xFF059669)
private val WalletAmber = Color(0xFFD97706)

private data class DepositMethod(
    val id: String,
    val label: String,
    val subtitle: String,
    val accountNumber: String,
    val accountName: String,
    val image: String,
    val badge: String,
    val colors: List<Color>
)

private data class WithdrawMethod(val id: String, val label: String, val image: String)

private val withdrawMethods = listOf(
    WithdrawMethod("sudanese", "سوداني", "payment/sudani.jpg"),
    WithdrawMethod("zain", "زين", "payment/zain.jpg"),
    WithdrawMethod("mtn", "MTN", "payment/mtn.jpg"),
    WithdrawMethod("okash", "أوكاش", "payment/ocash.jpg"),
    WithdrawMethod("mycash", "ماي كاشي", "payment/cashi.jpg"),
    WithdrawMethod("binance", "باينانس", "payment/binance.jpg")
)

private val transactionFilters = listOf(
    "all" to "الكل", "deposit" to "شحن", "withdraw" to "سحوبات",
    "order" to "طلبات", "transfer_out" to "حوالات", "gift_in" to "هدايا", "referral" to "عمولات"
)

private val transactionLabels = mapOf(
    "deposit" to "شحن", "order" to "طلب", "refund" to "استرجاع", "referral" to "عمولة إحالة",
    "withdraw" to "سحب", "transfer_in" to "حوالة واردة", "transfer_out" to "حوالة صادرة",
    "gift_in" to "بطاقة هدية مُستلمة", "gift_out" to "بطاقة هدية مُرسلة",
    "pot_deposit" to "إيداع جرّة ادخار", "pot_withdraw" to "سحب من جرّة ادخار",
    "prize" to "جائزة", "spin" to "عجلة الحظ", "crypto_in" to "إيداع كريبتو",
    "installment" to "قسط", "subscription" to "اشتراك", "fee" to "رسوم", "bonus" to "مكافأة"
)

private fun jNum(o: JSONObject?, key: String, fallback: Double = 0.0): Double {
    if (o == null || o.isNull(key)) return fallback
    val raw = o.opt(key)
    return when (raw) {
        is Number -> raw.toDouble()
        else -> raw.toString().toDoubleOrNull() ?: fallback
    }
}

private fun money(value: Double): String = "$" + String.format(Locale.US, "%,.2f", value)
private fun sdg(value: Double): String = String.format(Locale.US, "%,.0f", value)
private fun assetPath(path: String) = "file:///android_asset/$path"

/**
 * Native conversion of artifacts/ovelin/src/pages/wallet.tsx.
 * Uses the original wallet endpoints and preserves the web page's order:
 * balance/health → deposit or referral withdrawal → transaction history.
 */
@Composable
fun WalletScreen(onNavigate: (String) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current

    var wallet by remember { mutableStateOf<JSONObject?>(null) }
    var health by remember { mutableStateOf<JSONObject?>(null) }
    var transactions by remember { mutableStateOf<List<JSONObject>>(emptyList()) }
    var settings by remember { mutableStateOf<JSONObject?>(null) }
    var paymentMethods by remember { mutableStateOf<JSONObject?>(null) }
    var referralBalance by remember { mutableStateOf(0.0) }
    var firstLoad by remember { mutableStateOf(true) }
    var needsLogin by remember { mutableStateOf(false) }
    var pageError by remember { mutableStateOf("") }
    var selectedTab by remember { mutableStateOf("deposit") }
    var transactionFilter by remember { mutableStateOf("all") }
    var selectedTransaction by remember { mutableStateOf<JSONObject?>(null) }
    var showBalance by remember { mutableStateOf(true) }
    var successDialog by remember { mutableStateOf(false) }

    val usdToSdg = max(1.0, jNum(settings, "usdToSdg", 800.0))
    val minDepositSdg = max(0.0, jNum(settings, "regularDepositMinimumSdg", 0.0))
    val minReferralWithdraw = max(1.0, jNum(settings, "minReferralWithdraw", 2000.0))
    val txPendingCount = transactions.count { it.optString("status") == "pending" }

    fun setApiFailure(error: Throwable) {
        val apiError = error as? Api.ApiException
        if (apiError?.status == 401 || apiError?.status == 403) {
            needsLogin = true
            pageError = ""
        } else {
            pageError = error.message ?: "تعذر تحميل بيانات المحفظة"
        }
    }

    suspend fun loadWallet() {
        try {
            wallet = Api.getJson("/api/wallet")
            needsLogin = false
            pageError = ""
        } catch (e: Throwable) {
            setApiFailure(e)
        } finally {
            firstLoad = false
        }
    }

    LaunchedEffect(Unit) {
        launch {
            while (true) {
                loadWallet()
                delay(3000)
            }
        }
        launch {
            while (true) {
                try { transactions = Api.getArray("/api/wallet/transactions").toJsonObjects() }
                catch (e: Throwable) { setApiFailure(e) }
                delay(20_000)
            }
        }
        launch {
            while (true) {
                try { health = Api.getJson("/api/wallet/health") }
                catch (e: Throwable) { if ((e as? Api.ApiException)?.status == 401) setApiFailure(e) }
                delay(30_000)
            }
        }
        launch {
            while (true) {
                try { settings = Api.getJson("/api/settings/public-rich") } catch (_: Throwable) { }
                try { paymentMethods = Api.getJson("/api/wallet/payment-methods") } catch (_: Throwable) { }
                delay(30_000)
            }
        }
    }

    LaunchedEffect(selectedTab, needsLogin) {
        if (selectedTab == "withdraw" && !needsLogin) {
            while (true) {
                try {
                    referralBalance = jNum(Api.getJson("/api/wallet/referral-balance"), "available")
                } catch (e: Throwable) {
                    if ((e as? Api.ApiException)?.status == 401) setApiFailure(e)
                }
                delay(10_000)
            }
        }
    }

    val regularMethods = remember(paymentMethods) {
        val arr = paymentMethods?.optJSONArray("regularMethods") ?: JSONArray()
        arr.toJsonObjects().mapNotNull { item ->
            val id = item.optString("id")
            val meta = when (id) {
                "Bankak" -> Triple("بنكك", "تحويل عبر بنك الخرطوم", "payment/bankak.jpg")
                "MyCashi" -> Triple("ماي كاشي", "دفع إلكتروني سريع", "payment/cashi.jpg")
                "OCash" -> Triple("أوكاش", "لكل الناس", "payment/ocash.jpg")
                else -> return@mapNotNull null
            }
            val visual = when (id) {
                "Bankak" -> listOf(Color(0xFF8F1D25), Color(0xFFB4232E), Color(0xFFD3444F))
                "MyCashi" -> listOf(Color(0xFF6D28D9), Color(0xFF9333EA), Color(0xFFC084FC))
                else -> listOf(Color(0xFF047857), Color(0xFF059669), Color(0xFF34D399))
            }
            val badge = when (id) { "Bankak" -> "بنك الخرطوم"; "MyCashi" -> "دفع إلكتروني"; else -> "لكل الناس" }
            DepositMethod(id, meta.first, meta.second, item.optString("accountNumber"), item.optString("accountName"), meta.third, badge, visual)
        }
    }

    val binanceMethod = remember(paymentMethods) {
        val arr = paymentMethods?.optJSONArray("cryptoManualMethods") ?: JSONArray()
        val item = arr.toJsonObjects().firstOrNull { it.optString("id") == "BinancePay" }
        item?.let {
            DepositMethod(
                "BinancePay", "Binance Pay", "دفع رقمي دولي", it.optString("accountNumber"),
                it.optString("accountName"), "payment/binance.jpg", "دفع دولي",
                listOf(Color(0xFFB45309), Color(0xFFD97706), Color(0xFFFBBF24))
            )
        }
    }

    var depositStep by remember { mutableIntStateOf(1) }
    var depositMethod by remember { mutableStateOf("") }
    var depositAmount by remember { mutableStateOf("") }
    var receiptUri by remember { mutableStateOf<Uri?>(null) }
    var receiptBytes by remember { mutableStateOf<ByteArray?>(null) }
    var receiptBusy by remember { mutableStateOf(false) }
    var depositBusy by remember { mutableStateOf(false) }
    var depositError by remember { mutableStateOf("") }
    var lastMethod by remember {
        mutableStateOf(context.getSharedPreferences("ovelin_wallet", 0).getString("ov_last_pm", "") ?: "")
    }
    var copied by remember { mutableStateOf(false) }
    var currentReceiptJob by remember { mutableIntStateOf(0) }

    val receiptPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            receiptUri = uri
            receiptBytes = null
            depositError = ""
            val requestId = currentReceiptJob + 1
            currentReceiptJob = requestId
            receiptBusy = true
            scope.launch {
                try {
                    val compressed = compressReceipt(context, uri)
                    if (currentReceiptJob == requestId) receiptBytes = compressed
                } catch (e: Throwable) {
                    if (currentReceiptJob == requestId) depositError = e.message ?: "فشل قراءة الملف، حاول مرة أخرى"
                } finally {
                    if (currentReceiptJob == requestId) receiptBusy = false
                }
            }
        }
    }

    fun currentDepositMethod(): DepositMethod? = when (depositMethod) {
        "BinancePay" -> binanceMethod
        else -> regularMethods.firstOrNull { it.id == depositMethod }
    }

    fun refreshAll() {
        scope.launch {
            loadWallet()
            try { transactions = Api.getArray("/api/wallet/transactions").toJsonObjects() } catch (e: Throwable) { setApiFailure(e) }
            try { health = Api.getJson("/api/wallet/health") } catch (_: Throwable) { }
        }
    }

    fun selectDepositMethod(method: DepositMethod) {
        if (depositMethod != method.id) {
            depositAmount = ""
            receiptUri = null
            receiptBytes = null
            currentReceiptJob++
        }
        depositMethod = method.id
        lastMethod = method.id
        context.getSharedPreferences("ovelin_wallet", 0).edit().putString("ov_last_pm", method.id).apply()
        depositError = ""
        depositStep = 2
    }

    fun submitDeposit() {
        val method = currentDepositMethod()
        val amountValue = depositAmount.toDoubleOrNull() ?: 0.0
        val bytes = receiptBytes
        if (method == null || amountValue <= 0 || bytes == null || depositBusy) return
        depositBusy = true
        depositError = ""
        scope.launch {
            try {
                val receiptPath = Api.uploadReceipt(bytes)
                val body = JSONObject()
                    .put("method", method.id)
                    .put("amount", String.format(Locale.US, "%.2f", amountValue))
                    .put("receiptPath", receiptPath)
                Api.postJson("/api/wallet/deposit", body)
                depositStep = 1
                depositMethod = ""
                depositAmount = ""
                receiptUri = null
                receiptBytes = null
                successDialog = true
                refreshAll()
            } catch (e: Throwable) {
                if ((e as? Api.ApiException)?.status == 401) setApiFailure(e)
                else depositError = e.message ?: "تعذر إرسال الطلب"
            } finally {
                depositBusy = false
            }
        }
    }

    var withdrawStep by remember { mutableIntStateOf(1) }
    var withdrawMethod by remember { mutableStateOf("") }
    var withdrawPhone by remember { mutableStateOf("") }
    var withdrawAccount by remember { mutableStateOf("") }
    var withdrawName by remember { mutableStateOf("") }
    var withdrawAmount by remember { mutableStateOf("") }
    var withdrawConfirmed by remember { mutableStateOf(false) }
    var withdrawBusy by remember { mutableStateOf(false) }
    var withdrawError by remember { mutableStateOf("") }
    var withdrawSuccess by remember { mutableStateOf(false) }

    fun submitReferralWithdraw() {
        val amount = withdrawAmount.toDoubleOrNull() ?: 0.0
        val mobile = withdrawMethod in listOf("sudanese", "zain", "mtn")
        when {
            amount < minReferralWithdraw -> withdrawError = "الحد الأدنى للسحب ${money(minReferralWithdraw)} USD"
            amount > referralBalance -> withdrawError = "رصيد الإحالة غير كافٍ"
            !withdrawConfirmed -> withdrawError = "يرجى تأكيد صحة البيانات أولاً"
            mobile && withdrawPhone.isBlank() -> withdrawError = "أدخل رقم الهاتف"
            !mobile && withdrawAccount.isBlank() -> withdrawError = "أدخل رقم الحساب"
            !mobile && withdrawName.isBlank() -> withdrawError = "أدخل اسم الحساب"
            else -> {
                withdrawError = ""
                withdrawBusy = true
                scope.launch {
                    try {
                        val body = JSONObject()
                            .put("method", withdrawMethod)
                            .put("amount", String.format(Locale.US, "%.2f", amount))
                        if (mobile) body.put("phoneNumber", withdrawPhone.trim())
                        else body.put("accountNumber", withdrawAccount.trim()).put("accountName", withdrawName.trim())
                        Api.postJson("/api/wallet/referral-withdraw", body)
                        withdrawSuccess = true
                        withdrawStep = 1
                        withdrawMethod = ""
                        withdrawPhone = ""
                        withdrawAccount = ""
                        withdrawName = ""
                        withdrawAmount = ""
                        withdrawConfirmed = false
                        try { referralBalance = jNum(Api.getJson("/api/wallet/referral-balance"), "available") } catch (_: Throwable) { }
                        refreshAll()
                    } catch (e: Throwable) {
                        if ((e as? Api.ApiException)?.status == 401) setApiFailure(e)
                        else withdrawError = e.message ?: "تعذر إرسال الطلب"
                    } finally { withdrawBusy = false }
                }
            }
        }
    }

    val filteredTransactions = remember(transactions, transactionFilter) {
        if (transactionFilter == "all") transactions
        else transactions.filter { it.optString("type") == transactionFilter }
    }

    Box(Modifier.fillMaxSize().background(WalletBg)) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            WalletPageHeader(onBack = { onNavigate("/account") })
            when {
                needsLogin -> LoginRequiredCard(onLogin = { onNavigate("/login") })
                firstLoad && wallet == null -> WalletLoadingCard()
                wallet == null -> WalletErrorCard(pageError.ifBlank { "تعذر تحميل المحفظة" }, onRetry = { refreshAll() })
                else -> {
                    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                        val balance = jNum(wallet, "balance")
                        val totalDeposits = jNum(wallet, "totalDeposits")
                        val totalSpent = jNum(wallet, "totalSpent")
                        val cashback = jNum(wallet, "cashbackBalance")
                        WalletBalanceCard(
                            balance = balance, usdToSdg = usdToSdg, referralBalance = cashback,
                            totalDeposits = totalDeposits, totalSpent = totalSpent, pendingCount = txPendingCount,
                            vipTier = health?.optJSONObject("vip")?.optString("current"),
                            showBalance = showBalance,
                            onToggleBalance = { showBalance = !showBalance }, onRefresh = { refreshAll() }
                        )
                        Spacer(Modifier.height(12.dp))
                        if (health != null) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                WalletHealthCard(health!!, Modifier.weight(1f))
                                WalletForecastCard(health!!, balance, usdToSdg, Modifier.weight(1f))
                            }
                            val dist = health!!.optJSONArray("distribution")
                            if (jNum(health, "totalFunds") > 0 && dist != null) {
                                Spacer(Modifier.height(10.dp))
                                WalletDistributionCard(health!!, usdToSdg)
                            }
                        }
                        Spacer(Modifier.height(14.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            WalletTabButton("شحن", "deposit", selectedTab, { selectedTab = it }, Modifier.weight(1f))
                            WalletTabButton("سحب", "withdraw", selectedTab, { selectedTab = it }, Modifier.weight(1f))
                        }
                        Spacer(Modifier.height(12.dp))
                        if (selectedTab == "deposit") {
                            DepositWizard(
                                methods = regularMethods + listOfNotNull(binanceMethod),
                                methodsLoaded = paymentMethods != null,
                                lastMethod = lastMethod,
                                step = depositStep,
                                selectedMethod = currentDepositMethod(),
                                selectedMethodId = depositMethod,
                                amount = depositAmount,
                                usdToSdg = usdToSdg,
                                minimumSdg = minDepositSdg,
                                currentBalance = balance,
                                receiptUri = receiptUri,
                                receiptReady = receiptBytes != null,
                                receiptBusy = receiptBusy,
                                loading = depositBusy,
                                error = depositError,
                                copied = copied,
                                onSelectMethod = ::selectDepositMethod,
                                onBack = { depositStep = max(1, depositStep - 1) },
                                onAmountChange = { depositAmount = it.filter { ch -> ch.isDigit() || ch == '.' }.take(10) },
                                onNext = { depositStep = 3 },
                                onPickReceipt = { receiptPicker.launch("image/*") },
                                onRemoveReceipt = { receiptUri = null; receiptBytes = null; currentReceiptJob++ },
                                onSubmit = ::submitDeposit,
                                onCopy = { text -> clipboard.setText(AnnotatedString(text)); copied = true; Toast.makeText(context, "تم النسخ", Toast.LENGTH_SHORT).show(); scope.launch { delay(1500); copied = false } }
                            )
                        } else {
                            ReferralWithdrawWizard(
                                available = referralBalance,
                                minimum = minReferralWithdraw,
                                usdToSdg = usdToSdg,
                                step = withdrawStep,
                                methodId = withdrawMethod,
                                phone = withdrawPhone,
                                accountNumber = withdrawAccount,
                                accountName = withdrawName,
                                amount = withdrawAmount,
                                confirmed = withdrawConfirmed,
                                loading = withdrawBusy,
                                error = withdrawError,
                                success = withdrawSuccess,
                                onMethod = { withdrawMethod = it; withdrawError = "" },
                                onPhone = { withdrawPhone = it },
                                onAccount = { withdrawAccount = it },
                                onName = { withdrawName = it },
                                onAmount = { withdrawAmount = it.filter { ch -> ch.isDigit() || ch == '.' }.take(10) },
                                onConfirmed = { withdrawConfirmed = it },
                                onStep = { withdrawStep = it; withdrawError = "" },
                                onSubmit = ::submitReferralWithdraw
                            )
                        }
                        Spacer(Modifier.height(18.dp))
                        TransactionHistory(
                            transactions = filteredTransactions,
                            totalCount = filteredTransactions.size,
                            selectedFilter = transactionFilter,
                            onFilter = { transactionFilter = it },
                            onSelect = { selectedTransaction = it }
                        )
                        if (pageError.isNotBlank()) {
                            Spacer(Modifier.height(8.dp))
                            WalletInlineMessage(pageError, isError = true)
                        }
                        Spacer(Modifier.height(112.dp))
                    }
                }
            }
        }
        BottomNav("/wallet", onNavigate, Modifier.align(Alignment.BottomCenter))
        Chatbot(Modifier.align(Alignment.BottomEnd))
    }

    if (successDialog) {
        WalletMessageDialog(
            title = "طلبك قيد المراجعة",
            message = "تم استلام طلب الشحن. سنراجع بيانات التحويل ونحدّث حالة الطلب، ولن يُضاف الرصيد قبل اعتماد الشحن.",
            button = "متابعة",
            onClose = { successDialog = false }
        )
    }
    if (withdrawSuccess) {
        WalletMessageDialog(
            title = "تم استلام طلب السحب",
            message = "سيتم مراجعة طلب سحب رصيد الإحالة ومعالجته خلال 24 ساعة.",
            button = "حسناً",
            onClose = { withdrawSuccess = false }
        )
    }
    selectedTransaction?.let { tx ->
        TransactionDetailDialog(tx, usdToSdg, onClose = { selectedTransaction = null }, onSupport = {
            selectedTransaction = null
            onNavigate("/support/new?subject=wallet-transaction-${tx.optInt("id")}")
        })
    }
}

private fun JSONArray.toJsonObjects(): List<JSONObject> = buildList {
    for (i in 0 until length()) optJSONObject(i)?.let(::add)
}


private suspend fun compressReceipt(context: android.content.Context, uri: Uri): ByteArray =
    withContext(Dispatchers.IO) {
        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: throw IllegalStateException("تعذر قراءة الصورة")
        if (bytes.size > 20 * 1024 * 1024) throw IllegalStateException("حجم الصورة أكبر من 20 ميجابايت")
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) throw IllegalStateException("الملف المحدد ليس صورة صالحة")
        var sample = 1
        while (max(bounds.outWidth, bounds.outHeight) / sample > 3200) sample *= 2
        val options = BitmapFactory.Options().apply { inSampleSize = sample }
        val source = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
            ?: throw IllegalStateException("فشل فتح الصورة")
        try {
            val factor = min(1f, 1600f / max(source.width, source.height).toFloat())
            val width = max(1, (source.width * factor).toInt())
            val height = max(1, (source.height * factor).toInt())
            val bitmap = if (width != source.width || height != source.height)
                Bitmap.createScaledBitmap(source, width, height, true) else source
            try {
                var quality = 88
                var output: ByteArray
                do {
                    val stream = ByteArrayOutputStream()
                    bitmap.compress(Bitmap.CompressFormat.JPEG, quality, stream)
                    output = stream.toByteArray()
                    quality -= 10
                } while (output.size > 400 * 1024 && quality >= 10)
                output
            } finally {
                if (bitmap !== source) bitmap.recycle()
            }
        } finally {
            source.recycle()
        }
    }

@Composable
private fun WalletPageHeader(onBack: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().background(WalletWhite).border(1.dp, WalletLine)
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            T("المحفظة", 20f, 900, WalletInk, lh = 1.2f)
            T("رصيدك ومعاملاتك", 11f, 500, WalletMuted)
        }
        Box(
            Modifier.size(40.dp).clip(RoundedCornerShape(14.dp)).background(WalletRose50)
                .border(1.dp, WalletLine, RoundedCornerShape(14.dp)).clickable { onBack() },
            contentAlignment = Alignment.Center
        ) { T("‹", 28f, 500, WalletRed, Modifier.offset(y = (-2).dp)) }
    }
}

@Composable
private fun LoginRequiredCard(onLogin: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().padding(20.dp).clip(RoundedCornerShape(26.dp)).background(WalletWhite)
            .border(1.dp, WalletLine, RoundedCornerShape(26.dp)).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        WalletIconTile("wallet", WalletRed)
        Spacer(Modifier.height(12.dp))
        T("سجّل دخولك لرؤية محفظتك", 16f, 800, WalletInk)
        T("يلزم تسجيل الدخول لعرض الرصيد وتنفيذ عمليات الشحن والسحب.", 12f, 400, WalletMuted, Modifier.padding(top = 6.dp), align = TextAlign.Center)
        Spacer(Modifier.height(16.dp))
        WalletPrimaryButton("تسجيل الدخول", onLogin)
        T("ملاحظة: واجهة تسجيل الدخول الأصلية لم تُنقل إلى Android بعد.", 10f, 500, WalletMuted, Modifier.padding(top = 12.dp), align = TextAlign.Center)
    }
}

@Composable
private fun WalletLoadingCard() {
    Column(Modifier.fillMaxWidth().padding(20.dp).clip(RoundedCornerShape(26.dp)).background(WalletWhite).padding(25.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        T("◌", 30f, 700, WalletPink)
        T("جارِ تحميل المحفظة...", 13f, 700, WalletRed, Modifier.padding(top = 8.dp))
    }
}

@Composable
private fun WalletErrorCard(error: String, onRetry: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(20.dp).clip(RoundedCornerShape(26.dp)).background(WalletWhite).padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        T("تعذر تحميل المحفظة", 15f, 800, WalletRed)
        T(error, 11f, 500, WalletMuted, Modifier.padding(top = 8.dp), align = TextAlign.Center)
        Spacer(Modifier.height(14.dp))
        WalletPrimaryButton("إعادة المحاولة", onRetry)
    }
}

@Composable
private fun WalletBalanceCard(
    balance: Double, usdToSdg: Double, referralBalance: Double, totalDeposits: Double, totalSpent: Double,
    pendingCount: Int, vipTier: String?, showBalance: Boolean, onToggleBalance: () -> Unit, onRefresh: () -> Unit
) {
    val spentPercent = if (totalDeposits > 0) min(100.0, totalSpent / totalDeposits * 100.0) else 0.0
    val vipColor = when (vipTier) {
        "Bronze" -> Color(0xFFCD7F32); "Silver" -> Color(0xFFA8A9AD); "Gold" -> Color(0xFFFFD700)
        "Platinum" -> Color(0xFF00B4D8); "Diamond" -> Color(0xFFE040FB); else -> Color(0xFFFFD700)
    }
    Box(
        Modifier.fillMaxWidth().heightIn(min = 220.dp).clip(RoundedCornerShape(32.dp))
            .cssShadow(16f, 34f, -8f, WalletPink.copy(alpha = 0.35f), 32f)
    ) {
        AsyncImage(model = assetPath("wallet/ovelin-bag.jpg"), contentDescription = null, modifier = Modifier.matchParentSize(), contentScale = androidx.compose.ui.layout.ContentScale.Crop)
        Box(Modifier.matchParentSize().background(Brush.linearGradient(listOf(Color(0xB8DC1432), Color(0x809E0A28), Color(0x33800020)))))
        Column(Modifier.fillMaxWidth().padding(18.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                    Box(Modifier.size(36.dp, 28.dp).clip(RoundedCornerShape(7.dp)).background(Brush.linearGradient(listOf(Color(0xFFE8B84E), Color(0xFFAE7725)))), contentAlignment = Alignment.Center) {
                        T("▦", 18f, 900, Color(0xFF6B4314))
                    }
                    Column {
                        T("OVELIN", 9f, 700, Color.White.copy(alpha = .72f), spacing = .12f)
                        T("محفظتي", 13f, 900, Color.White)
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    if (!vipTier.isNullOrBlank()) {
                        Box(Modifier.clip(CircleShape).background(vipColor.copy(alpha = .18f)).border(1.dp, vipColor.copy(alpha = .6f), CircleShape).padding(horizontal = 8.dp, vertical = 4.dp)) {
                            T("♛ $vipTier", 9f, 900, vipColor)
                        }
                    }
                    Box(Modifier.size(7.dp).background(Color(0xFFFFD5E3), CircleShape))
                    T("مباشر", 9f, 700, Color.White.copy(alpha = .8f))
                    Box(Modifier.size(27.dp).clip(RoundedCornerShape(9.dp)).background(Color.White.copy(alpha = .14f)).clickable { onRefresh() }, contentAlignment = Alignment.Center) {
                        T("↻", 20f, 700, Color.White)
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                T("الرصيد المتاح", 10f, 600, Color.White.copy(alpha = .72f), spacing = .06f)
                Box(Modifier.clip(RoundedCornerShape(8.dp)).background(Color.White.copy(alpha = .14f)).clickable { onToggleBalance() }.padding(horizontal = 8.dp, vertical = 3.dp)) {
                    T(if (showBalance) "إخفاء  ◉" else "إظهار  ○", 9f, 700, Color.White)
                }
            }
            T(if (showBalance) "${money(balance)} USD" else "•••••• USD", 29f, 900, Color.White, Modifier.padding(top = 2.dp), spacing = -.02f, lh = 1.15f)
            T("جميع أرصدة المحفظة معروضة بالدولار الأمريكي", 9f, 500, Color.White.copy(alpha = .65f))
            if (pendingCount > 0) {
                T("$pendingCount معاملة معلّقة", 9f, 700, Color(0xFFFFE7A3), Modifier.padding(top = 3.dp))
            }
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                WalletGlassStat("نسبة الإنفاق", if (showBalance) "${spentPercent.toInt()}%" else "••%", spentPercent.toFloat(), Modifier.weight(1f))
                if (totalDeposits > 0) WalletGlassStat("المتبقي", if (showBalance) "${(100 - spentPercent).coerceAtLeast(0.0).toInt()}%" else "••%", (100 - spentPercent).toFloat(), Modifier.weight(1f))
            }
            Spacer(Modifier.height(9.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                WalletGlassAmount("إجمالي الإيداع", if (showBalance) money(totalDeposits) else "••••••", "↓", Modifier.weight(1f))
                WalletGlassAmount("إجمالي المصروف", if (showBalance) money(totalSpent) else "••••••", "↑", Modifier.weight(1f))
            }
            if (referralBalance > 0) {
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color(0xE60D101C)).border(1.dp, Color(0x66FFD700), RoundedCornerShape(16.dp)).padding(horizontal = 11.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    T("👑 رصيد الإحالة", 10f, 900, Color(0xFFFFD700))
                    T(if (showBalance) money(referralBalance) else "••••••", 12f, 900, Color.White)
                }
            }
        }
    }
}

@Composable
private fun WalletGlassStat(label: String, value: String, progress: Float, modifier: Modifier) {
    Column(modifier.clip(RoundedCornerShape(13.dp)).background(Color.White.copy(alpha = .12f)).border(1.dp, Color.White.copy(alpha = .14f), RoundedCornerShape(13.dp)).padding(horizontal = 10.dp, vertical = 7.dp)) {
        T(label, 8f, 600, Color.White.copy(alpha = .63f))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            Box(Modifier.weight(1f).height(4.dp).clip(CircleShape).background(Color.White.copy(alpha = .18f))) {
                Box(Modifier.fillMaxWidth(progress.coerceIn(0f, 100f) / 100f).fillMaxHeight().background(Brush.horizontalGradient(listOf(Color(0xFF86EFAC), Color(0xFF4ADE80))), CircleShape))
            }
            T(value, 10f, 900, Color.White)
        }
    }
}

@Composable
private fun WalletGlassAmount(title: String, amount: String, icon: String, modifier: Modifier) {
    Row(modifier.clip(RoundedCornerShape(15.dp)).background(Color.White.copy(alpha = .12f)).border(1.dp, Color.White.copy(alpha = .14f), RoundedCornerShape(15.dp)).padding(10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(Modifier.size(29.dp).clip(RoundedCornerShape(10.dp)).background(Color.White.copy(alpha = .16f)), contentAlignment = Alignment.Center) { T(icon, 17f, 900, Color.White) }
        Column(Modifier.weight(1f)) {
            T(title, 8f, 600, Color.White.copy(alpha = .62f))
            T(amount, 10f, 900, Color.White, maxLines = 1)
        }
    }
}

@Composable
private fun WalletHealthCard(data: JSONObject, modifier: Modifier = Modifier) {
    val score = jNum(data, "score").toInt().coerceIn(0, 100)
    val grade = data.optString("grade", "—")
    val tint = when { score >= 70 -> WalletGreen; score >= 50 -> WalletAmber; else -> Color(0xFFC2185B) }
    Column(modifier.heightIn(min = 190.dp).clip(RoundedCornerShape(26.dp)).background(Brush.linearGradient(listOf(Color.White, Color(0xFFFFF0F5), Color.White))).border(1.dp, Color(0xFFFCE1E9), RoundedCornerShape(26.dp)).padding(13.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            WalletIconTile("activity", WalletRed, 28)
            T("صحة المحفظة", 11f, 900, Color(0xFF65152D))
        }
        Spacer(Modifier.height(10.dp))
        Box(Modifier.size(92.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                drawArc(Color(0xFFFCE7EF), -90f, 360f, false, style = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round))
                drawArc(tint, -90f, score * 3.6f, false, style = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round))
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                T(score.toString(), 26f, 900, Color(0xFF1F2937), lh = 1f)
                T("من 100", 9f, 700, WalletMuted)
            }
        }
        Spacer(Modifier.height(9.dp))
        Box(Modifier.clip(CircleShape).background(Color.White).border(1.dp, Color(0xFFFCE1E9), CircleShape).padding(horizontal = 11.dp, vertical = 5.dp)) {
            T("●  $grade", 10f, 900, Color(0xFF8A2344))
        }
        T("مؤشر نشاط وإدارة رصيدك", 9f, 500, WalletMuted, Modifier.padding(top = 7.dp))
    }
}

@Composable
private fun WalletForecastCard(data: JSONObject, balance: Double, usdToSdg: Double, modifier: Modifier = Modifier) {
    val f = data.optJSONObject("forecast") ?: JSONObject()
    val next30 = jNum(f, "next30")
    val daily = jNum(f, "dailyAvg")
    val spent30 = jNum(f, "spent30")
    val orders30 = jNum(f, "orders30").toInt()
    val burnDays = if (f.isNull("burnDays")) null else jNum(f, "burnDays").toInt()
    Column(modifier.heightIn(min = 190.dp).clip(RoundedCornerShape(26.dp)).background(Brush.linearGradient(listOf(Color.White, Color(0xFFFFF7FA), Color(0xFFFFF0F5)))).border(1.dp, Color(0xFFFCE1E9), RoundedCornerShape(26.dp)).padding(13.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            WalletIconTile("trending-up", WalletRed, 28)
            T("توقّع 30 يوم", 11f, 900, Color(0xFF65152D))
        }
        Spacer(Modifier.height(11.dp))
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(15.dp)).background(Color.White).border(1.dp, Color(0xFFFCE1E9), RoundedCornerShape(15.dp)).padding(10.dp)) {
            T("التقدير المتوقع", 9f, 700, WalletMuted)
            T(money(next30), 18f, 900, WalletInk, Modifier.padding(top = 2.dp))
            T("USD", 8f, 600, WalletRed)
        }
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            T("متوسط يومي", 9f, 500, WalletMuted)
            T(money(daily), 9f, 900, Color(0xFF8B1E3B))
        }
        Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            T("آخر 30 يوم · $orders30 طلب", 9f, 500, WalletMuted)
            T(money(spent30), 9f, 900, Color(0xFF8B1E3B))
        }
        if (burnDays != null && burnDays > 0) {
            Spacer(Modifier.height(7.dp))
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(Color(0xFFFFF1F4)).padding(horizontal = 8.dp, vertical = 5.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                T("الرصيد يكفي لـ", 8f, 600, WalletMuted)
                T("$burnDays يوم", 9f, 900, if (burnDays >= 30) WalletGreen else if (burnDays >= 14) WalletAmber else WalletRed)
            }
        }
    }
}

@Composable
private fun WalletDistributionCard(data: JSONObject, usdToSdg: Double) {
    val arr = data.optJSONArray("distribution") ?: JSONArray()
    val rows = arr.toJsonObjects().filter { jNum(it, "value") > 0 }
    if (rows.isEmpty()) return
    val total = jNum(data, "totalFunds")
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(25.dp)).background(WalletWhite).border(1.dp, WalletLine, RoundedCornerShape(25.dp)).padding(15.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            T("◉  توزيع أموالي", 13f, 900, Color(0xFF65152D))
            Column(horizontalAlignment = Alignment.End) {
                T("الإجمالي", 8f, 500, WalletMuted)
                T(money(total), 10f, 900, WalletInk)
            }
        }
        Spacer(Modifier.height(13.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(15.dp)) {
            Box(Modifier.size(116.dp), contentAlignment = Alignment.Center) {
                Canvas(Modifier.fillMaxSize()) {
                    var start = -90f
                    val palette = rows.map { runCatching { Color(android.graphics.Color.parseColor(it.optString("color", "#EC4899"))) }.getOrDefault(WalletPink) }
                    rows.forEachIndexed { index, item ->
                        val sweep = if (total > 0) (jNum(item, "value") / total * 360f).toFloat() else 0f
                        drawArc(palette[index], start, sweep, false, style = Stroke(width = 18.dp.toPx(), cap = StrokeCap.Butt))
                        start += sweep
                    }
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    T("الأموال", 8f, 600, WalletMuted)
                    T(money(total), 10f, 900, WalletInk)
                }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                rows.forEach { item ->
                    val value = jNum(item, "value")
                    val color = runCatching { Color(android.graphics.Color.parseColor(item.optString("color", "#EC4899"))) }.getOrDefault(WalletPink)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(Modifier.size(9.dp).background(color, RoundedCornerShape(2.dp)))
                        T(item.optString("label"), 9f, 700, Color(0xFF7A2745), Modifier.weight(1f), maxLines = 1)
                        T("${if (total > 0) (value / total * 100).toInt() else 0}%", 9f, 900, WalletInk)
                    }
                }
            }
        }
    }
}

@Composable
private fun WalletIconTile(icon: String, tint: Color, size: Int = 32) {
    Box(Modifier.size(size.dp).clip(RoundedCornerShape(10.dp)).background(WalletRose50).border(1.dp, WalletLine, RoundedCornerShape(10.dp)), contentAlignment = Alignment.Center) {
        if (icon == "wallet") Lucide("wallet", 18.dp, tint)
        else if (icon == "activity") T("◈", 17f, 900, tint)
        else if (icon == "trending-up") Lucide("trending-up", 17.dp, tint)
    }
}

@Composable
private fun WalletTabButton(label: String, id: String, selected: String, onSelect: (String) -> Unit, modifier: Modifier = Modifier) {
    val active = id == selected
    Row(modifier.height(44.dp).clip(RoundedCornerShape(16.dp)).background(if (active) Brush.horizontalGradient(listOf(Color(0xFFEC4899), Color(0xFFE11D48))) else Brush.horizontalGradient(listOf(Color.White, Color.White))).border(1.dp, if (active) Color.Transparent else Color(0xFFF2C8D6), RoundedCornerShape(16.dp)).clickable { onSelect(id) }, horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
        T(if (id == "deposit") "↓" else "▤", 16f, 900, if (active) Color.White else WalletRed)
        Spacer(Modifier.width(7.dp))
        T(label, 13f, 800, if (active) Color.White else Color(0xFF9E2450))
    }
}

@Composable
private fun DepositWizard(
    methods: List<DepositMethod>, methodsLoaded: Boolean, lastMethod: String, step: Int, selectedMethod: DepositMethod?, selectedMethodId: String,
    amount: String, usdToSdg: Double, minimumSdg: Double, currentBalance: Double, receiptUri: Uri?, receiptReady: Boolean,
    receiptBusy: Boolean, loading: Boolean, error: String, copied: Boolean,
    onSelectMethod: (DepositMethod) -> Unit, onBack: () -> Unit, onAmountChange: (String) -> Unit,
    onNext: () -> Unit, onPickReceipt: () -> Unit, onRemoveReceipt: () -> Unit, onSubmit: () -> Unit, onCopy: (String) -> Unit
) {
    val amountValue = amount.toDoubleOrNull() ?: 0.0
    val isBinance = selectedMethodId == "BinancePay"
    val belowMinimum = !isBinance && minimumSdg > 0 && amountValue < minimumSdg
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(27.dp)).background(WalletWhite).border(1.dp, Color(0xFFF4C5CF), RoundedCornerShape(27.dp))) {
        Column(Modifier.fillMaxWidth().background(Color.White).padding(horizontal = 17.dp, vertical = 15.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    T("↓  شحن المحفظة", 16f, 900, Color(0xFF9E2450))
                    T(when (step) { 1 -> "اختر طريقة الدفع المناسبة"; 2 -> "أدخل المبلغ المُحوَّل"; else -> "أرسل صورة الإيصال" }, 10f, 500, Color(0xFFCC7D91))
                }
                Box(Modifier.clip(CircleShape).border(1.dp, Color(0xFFF4C5CF), CircleShape).padding(horizontal = 11.dp, vertical = 5.dp)) {
                    T("$step / 3", 10f, 900, WalletRed)
                }
            }
            Spacer(Modifier.height(13.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                listOf("الطريقة", "المبلغ", "الإيصال").forEachIndexed { index, label ->
                    val s = index + 1
                    val done = step > s
                    val active = step == s
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(Modifier.size(34.dp).clip(CircleShape).background(if (done || active) Brush.linearGradient(listOf(Color(0xFFEF4444), Color(0xFF991B1B))) else Brush.linearGradient(listOf(Color.White, Color.White))).border(1.dp, if (done || active) Color(0xFFB4232E) else Color(0xFFE5E7EB), CircleShape), contentAlignment = Alignment.Center) {
                            T(if (done) "✓" else s.toString(), 12f, 900, if (done || active) Color.White else Color(0xFF9CA3AF))
                        }
                        T(label, 9f, 800, if (done || active) WalletRed else Color(0xFF9CA3AF), Modifier.padding(top = 5.dp))
                        Spacer(Modifier.height(6.dp))
                        Box(Modifier.fillMaxWidth().height(5.dp).clip(CircleShape).background(Color(0xFFFEE2E2))) {
                            if (done || active) Box(Modifier.fillMaxSize().background(Brush.horizontalGradient(listOf(Color(0xFFEF4444), Color(0xFF991B1B)))))
                        }
                    }
                }
            }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0xFFF4C5CF)))
        Column(Modifier.fillMaxWidth().padding(16.dp)) {
            when (step) {
                1 -> {
                    T("اختر طريقة الدفع", 10f, 900, Color(0xFFCC536C), Modifier.fillMaxWidth(), align = TextAlign.Center, spacing = .08f)
                    Spacer(Modifier.height(10.dp))
                    if (!methodsLoaded) {
                        T("جارٍ تحميل طرق الدفع…", 11f, 600, WalletMuted, Modifier.fillMaxWidth().padding(vertical = 14.dp), align = TextAlign.Center)
                    } else if (methods.isEmpty()) {
                        WalletInlineMessage("لا توجد طرق دفع مفعّلة حالياً.", true)
                    }
                    methods.sortedByDescending { it.id == lastMethod }.forEach { method ->
                        DepositMethodCard(method, isLast = method.id == lastMethod) { onSelectMethod(method) }
                        Spacer(Modifier.height(9.dp))
                    }
                }
                2 -> {
                    WalletTextButton("‹ رجوع إلى طرق الدفع", onBack)
                    Spacer(Modifier.height(9.dp))
                    if (selectedMethod != null) {
                        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(Brush.linearGradient(selectedMethod.colors)).padding(15.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Box(Modifier.clip(CircleShape).background(Color.White.copy(alpha = .2f)).padding(horizontal = 10.dp, vertical = 5.dp)) { T(selectedMethod.badge, 9f, 900, Color.White) }
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                                    Column(horizontalAlignment = Alignment.End) {
                                        T(selectedMethod.label, 15f, 900, Color.White)
                                        T("حوّل المبلغ لهذا الحساب", 9f, 500, Color.White.copy(alpha = .72f))
                                    }
                                    AsyncImage(model = assetPath(selectedMethod.image), contentDescription = selectedMethod.label, modifier = Modifier.size(43.dp).clip(RoundedCornerShape(12.dp)))
                                }
                            }
                            Spacer(Modifier.height(13.dp))
                            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color.White.copy(alpha = .14f)).border(1.dp, Color.White.copy(alpha = .2f), RoundedCornerShape(14.dp)).padding(11.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                T(selectedMethod.accountName, 11f, 800, Color.White, Modifier.weight(1f), maxLines = 2)
                                T("اسم الحساب", 9f, 600, Color.White.copy(alpha = .65f))
                            }
                            Spacer(Modifier.height(8.dp))
                            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color.White.copy(alpha = .14f)).border(1.dp, Color.White.copy(alpha = .2f), RoundedCornerShape(14.dp)).padding(10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                Box(Modifier.clip(RoundedCornerShape(10.dp)).background(Color.White.copy(alpha = .22f)).clickable { onCopy(selectedMethod.accountNumber) }.padding(horizontal = 12.dp, vertical = 8.dp)) {
                                    T(if (copied) "✓ تم!" else "نسخ", 10f, 900, Color.White)
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    T(if (isBinance) "ايدي الحساب" else "رقم الحساب", 8f, 600, Color.White.copy(alpha = .65f))
                                    T(selectedMethod.accountNumber, 18f, 900, Color.White, spacing = .08f)
                                }
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Color.White).border(1.dp, Color(0xFFF4DCE4), RoundedCornerShape(20.dp)).padding(14.dp)) {
                            T(if (isBinance) "المبلغ بالدولار" else "المبلغ المُراد شحنه", 10f, 900, Color(0xFFCC536C), spacing = .1f)
                            T(if (isBinance) "مبلغ التحويل بالدولار" else "مبلغ التحويل بالجنيه السوداني", 11f, 800, Color(0xFF475569), Modifier.padding(top = 8.dp))
                            Row(Modifier.fillMaxWidth().padding(top = 6.dp).clip(RoundedCornerShape(15.dp)).background(Color.White).border(2.dp, Color(0xFFF1B7C5), RoundedCornerShape(15.dp)).padding(horizontal = 13.dp, vertical = 13.dp), verticalAlignment = Alignment.CenterVertically) {
                                T(if (isBinance) "USD" else "SDG", 11f, 900, WalletRed)
                                Spacer(Modifier.width(12.dp))
                                BasicTextField(value = amount, onValueChange = onAmountChange, modifier = Modifier.weight(1f), singleLine = true, textStyle = TextStyle(color = Color(0xFF111827), fontSize = 21.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Start), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), cursorBrush = androidx.compose.ui.graphics.SolidColor(WalletRed), decorationBox = { inner -> if (amount.isEmpty()) T("0.00", 20f, 700, Color(0xFFCBD5E1)); inner() })
                            }
                            if (amountValue > 0) {
                                Spacer(Modifier.height(9.dp))
                                T("بعد اعتماد الشحن سيصبح رصيدك", 9f, 700, WalletRed)
                                T(money(currentBalance + if (isBinance) amountValue else amountValue / usdToSdg), 15f, 900, Color(0xFF8B1E3B), Modifier.padding(top = 3.dp))
                            }
                        }
                        if (!isBinance) {
                            Spacer(Modifier.height(10.dp))
                            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(15.dp)).background(Color(0xFFFFF4F6)).border(1.dp, Color(0xFFF7D9E1), RoundedCornerShape(15.dp)).padding(11.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                Column {
                                    T("الحد الأدنى للشحن العادي", 9f, 700, WalletMuted)
                                    T("${sdg(minimumSdg)} جنيه سوداني", 13f, 900, Color(0xFF8B1E3B))
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    T("سعر الصرف المعتمد", 8f, 600, WalletMuted)
                                    T("1 USD = ${sdg(usdToSdg)} SDG", 10f, 900, Color(0xFF8B1E3B))
                                }
                            }
                        }
                        if (belowMinimum) {
                            Spacer(Modifier.height(8.dp))
                            WalletInlineMessage("المبلغ أقل من الحد الأدنى المطلوب للشحن.", true)
                        }
                        Spacer(Modifier.height(12.dp))
                        WalletPrimaryButton("التالي — رفع الإيصال  →", onNext, enabled = amountValue > 0 && !belowMinimum)
                    } else WalletInlineMessage("اختر طريقة دفع أولاً.", true)
                }
                else -> {
                    WalletTextButton("‹ رجوع", onBack)
                    Spacer(Modifier.height(10.dp))
                    if (selectedMethod != null) {
                        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Color.White).border(1.dp, Color(0xFFF4DCE4), RoundedCornerShape(18.dp)).padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            AsyncImage(model = assetPath(selectedMethod.image), contentDescription = selectedMethod.label, modifier = Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)))
                            Column(Modifier.weight(1f)) {
                                T(selectedMethod.label, 12f, 900, Color(0xFF8B1E3B))
                                T("اسم الحساب: ${selectedMethod.accountName}", 9f, 600, WalletMuted, maxLines = 1)
                                T(selectedMethod.accountNumber, 10f, 800, WalletRed)
                            }
                            T(money(if (isBinance) amountValue else amountValue / usdToSdg), 12f, 900, WalletRed)
                        }
                    }
                    Spacer(Modifier.height(13.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        T("صورة الإيصال", 13f, 900, Color(0xFF8B1E3B))
                        if (receiptReady) T("✓ جاهز", 10f, 900, WalletGreen)
                    }
                    if (receiptUri != null) {
                        Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(Color.White).border(1.dp, Color(0xFFF4DCE4), RoundedCornerShape(22.dp)).padding(9.dp)) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                AsyncImage(model = receiptUri, contentDescription = "إيصال التحويل", modifier = Modifier.fillMaxWidth().heightIn(max = 220.dp).clip(RoundedCornerShape(15.dp)), contentScale = androidx.compose.ui.layout.ContentScale.Fit)
                                T("إيصال التحويل", 10f, 700, Color(0xFFD58A9C), Modifier.padding(top = 7.dp))
                            }
                            Box(Modifier.align(Alignment.TopEnd).size(30.dp).clip(CircleShape).background(Color(0xFFB4232E)).clickable { onRemoveReceipt() }, contentAlignment = Alignment.Center) { T("×", 19f, 900, Color.White) }
                        }
                        WalletTextButton("استبدال الصورة", onPickReceipt)
                    } else {
                        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Color.White).border(2.dp, Color(0xFFF2AEBE), RoundedCornerShape(20.dp)).clickable { onPickReceipt() }.padding(vertical = 27.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            T("▧", 30f, 800, Color(0xFFDD7C96))
                            T("اضغط لرفع صورة الإيصال", 12f, 800, Color(0xFF9F2446), Modifier.padding(top = 8.dp))
                            T("PNG أو JPG أو WEBP · حتى 20 ميجا", 9f, 500, Color(0xFFD58A9C), Modifier.padding(top = 3.dp))
                        }
                    }
                    if (receiptBusy) {
                        Spacer(Modifier.height(8.dp))
                        T("جارٍ تجهيز الصورة وضغطها...", 10f, 700, WalletAmber)
                    }
                    if (error.isNotBlank()) {
                        Spacer(Modifier.height(8.dp))
                        WalletInlineMessage(error, true)
                    }
                    Spacer(Modifier.height(12.dp))
                    WalletPrimaryButton(if (loading) "جارٍ إرسال الطلب..." else "تأكيد طلب الشحن", onSubmit, enabled = receiptReady && !receiptBusy && !loading)
                }
            }
        }
    }
}


@Composable
private fun DepositMethodCard(method: DepositMethod, isLast: Boolean, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Color.White).border(1.dp, Color(0xFFF0E6E9), RoundedCornerShape(18.dp)).clickable { onClick() }.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(Modifier.width(4.dp).height(56.dp).clip(CircleShape).background(method.colors.first()))
        AsyncImage(model = assetPath(method.image), contentDescription = method.label, modifier = Modifier.size(52.dp).clip(RoundedCornerShape(12.dp)).border(1.dp, Color(0xFFF3F4F6), RoundedCornerShape(12.dp)))
        Column(Modifier.weight(1f)) {
            T(method.label, 15f, 900, Color(0xFF111827))
            T(method.subtitle, 9f, 500, Color(0xFF6B7280))
        }
        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Box(Modifier.clip(CircleShape).background(method.colors.first().copy(alpha = .10f)).padding(horizontal = 8.dp, vertical = 4.dp)) { T(method.badge, 8f, 900, method.colors.first()) }
            if (isLast) Box(Modifier.clip(CircleShape).background(Color(0xFFFFF7ED)).border(1.dp, Color(0xFFFDE68A), CircleShape).padding(horizontal = 7.dp, vertical = 3.dp)) { T("★ الأخيرة", 8f, 800, Color(0xFFD97706)) }
        }
        T("‹", 22f, 500, Color(0xFFD1D5DB))
    }
}

@Composable
private fun ReferralWithdrawWizard(
    available: Double, minimum: Double, usdToSdg: Double, step: Int, methodId: String, phone: String,
    accountNumber: String, accountName: String, amount: String, confirmed: Boolean, loading: Boolean,
    error: String, success: Boolean, onMethod: (String) -> Unit, onPhone: (String) -> Unit,
    onAccount: (String) -> Unit, onName: (String) -> Unit, onAmount: (String) -> Unit,
    onConfirmed: (Boolean) -> Unit, onStep: (Int) -> Unit, onSubmit: () -> Unit
) {
    val mobile = methodId in listOf("sudanese", "zain", "mtn")
    Column(Modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(WalletWhite).border(1.dp, WalletLine, RoundedCornerShape(22.dp)).padding(15.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                WalletIconTile("wallet", WalletRed, 30)
                T("سحب رصيد الإحالة", 14f, 900, Color(0xFF8B1E3B))
            }
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Brush.linearGradient(listOf(Color(0xFFFFF1F4), Color.White))).border(1.dp, Color(0xFFF6D6DF), RoundedCornerShape(16.dp)).padding(13.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    T("الرصيد المتاح للسحب", 9f, 700, WalletMuted)
                    T(money(available), 21f, 900, Color(0xFF8B1E3B))
                }
                T("USD", 10f, 900, WalletRed)
            }
            Spacer(Modifier.height(6.dp))
            T("الحد الأدنى للسحب ${money(minimum)} USD • يُسمح فقط بسحب رصيد الإحالة", 9f, 600, Color(0xFFB34E6C), Modifier.fillMaxWidth(), align = TextAlign.Center)
        }
        if (success) {
            Spacer(Modifier.height(10.dp))
            WalletInlineMessage("تم استلام طلب السحب بنجاح وسيتم معالجته خلال 24 ساعة ✅", false)
        }
        Spacer(Modifier.height(10.dp))
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(WalletWhite).border(1.dp, WalletLine, RoundedCornerShape(22.dp)).padding(15.dp)) {
            when (step) {
                1 -> {
                    T("الخطوة 1 من 3 — اختر طريقة السحب", 12f, 900, Color(0xFF65152D))
                    Spacer(Modifier.height(12.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        withdrawMethods.chunked(3).forEach { row ->
                            Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                                row.forEach { m ->
                                    val active = methodId == m.id
                                    Column(Modifier.weight(1f).clip(RoundedCornerShape(15.dp)).background(if (active) Color(0xFFFFF4F7) else Color.White).border(if (active) 2.dp else 1.dp, if (active) WalletPink else WalletLine, RoundedCornerShape(15.dp)).clickable { onMethod(m.id) }.padding(vertical = 9.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                        AsyncImage(model = assetPath(m.image), contentDescription = m.label, modifier = Modifier.size(39.dp).clip(RoundedCornerShape(10.dp)))
                                        T(m.label, 9f, 800, if (active) WalletRed else Color(0xFF8B1E3B), Modifier.padding(top = 5.dp), maxLines = 1)
                                    }
                                }
                                repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    if (error.isNotBlank()) WalletInlineMessage(error, true)
                    Spacer(Modifier.height(8.dp))
                    WalletPrimaryButton("التالي ← بيانات الحساب", { if (methodId.isBlank()) onStep(1) else onStep(2) }, enabled = methodId.isNotBlank())
                }
                2 -> {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        T("الخطوة 2 من 3 — بيانات الحساب", 11f, 900, Color(0xFF65152D))
                        WalletTextButton("رجوع", { onStep(1) })
                    }
                    Spacer(Modifier.height(10.dp))
                    WalletInlineMessage("تأكد من صحة البيانات قبل الإرسال — في حال كانت المعلومات خاطئة لا يمكن استرجاع المبلغ.", true, amber = true)
                    Spacer(Modifier.height(12.dp))
                    if (mobile) {
                        WalletInput("رقم الهاتف", phone, onPhone, "09xxxxxxxx", KeyboardType.Phone)
                        T("⚠️ تأكد من الرقم — خطأ في الرقم قد يؤدي إلى فقدان المبلغ.", 9f, 700, WalletAmber, Modifier.padding(top = 5.dp))
                    } else {
                        WalletInput(if (methodId == "binance") "ايدي حساب باينانس" else "رقم الحساب", accountNumber, onAccount, if (methodId == "binance") "أدخل ID الحساب" else "أدخل رقم الحساب", KeyboardType.Text)
                        Spacer(Modifier.height(9.dp))
                        WalletInput("اسم الحساب", accountName, onName, "الاسم الكامل", KeyboardType.Text)
                    }
                    if (error.isNotBlank()) {
                        Spacer(Modifier.height(8.dp)); WalletInlineMessage(error, true)
                    }
                    Spacer(Modifier.height(12.dp))
                    WalletPrimaryButton("التالي ← تأكيد المبلغ", {
                        if ((mobile && phone.isNotBlank()) || (!mobile && accountNumber.isNotBlank() && accountName.isNotBlank())) onStep(3)
                    }, enabled = if (mobile) phone.isNotBlank() else accountNumber.isNotBlank() && accountName.isNotBlank())
                }
                else -> {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        T("الخطوة 3 من 3 — المبلغ والتأكيد", 11f, 900, Color(0xFF65152D))
                        WalletTextButton("رجوع", { onStep(2) })
                    }
                    Spacer(Modifier.height(12.dp))
                    WalletInput("المبلغ — الحد الأدنى ${money(minimum)} USD", amount, onAmount, "0.00", KeyboardType.Decimal)
                    Spacer(Modifier.height(7.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        T("المتاح: ${money(available)}", 9f, 800, WalletRed)
                        val a = amount.toDoubleOrNull() ?: 0.0
                        if (a > 0) T("${money(a)} USD", 9f, 700, WalletMuted)
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color(0xFFFFF7ED)).border(1.dp, Color(0xFFFDE68A), RoundedCornerShape(12.dp)).clickable { onConfirmed(!confirmed) }.padding(11.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                        Box(Modifier.size(19.dp).clip(RoundedCornerShape(5.dp)).background(if (confirmed) WalletRed else Color.White).border(1.dp, if (confirmed) WalletRed else Color(0xFFD1D5DB), RoundedCornerShape(5.dp)), contentAlignment = Alignment.Center) { if (confirmed) T("✓", 12f, 900, Color.White) }
                        T("أؤكد أن جميع بيانات الحساب صحيحة وأتحمل مسؤوليتها.", 10f, 700, Color(0xFF92400E), Modifier.weight(1f))
                    }
                    if (error.isNotBlank()) {
                        Spacer(Modifier.height(8.dp)); WalletInlineMessage(error, true)
                    }
                    Spacer(Modifier.height(12.dp))
                    WalletPrimaryButton(if (loading) "جارٍ الإرسال..." else "إرسال طلب السحب ✓", onSubmit, enabled = !loading && confirmed && (amount.toDoubleOrNull() ?: 0.0) >= minimum && (amount.toDoubleOrNull() ?: 0.0) <= available)
                }
            }
        }
    }
}

@Composable
private fun WalletInput(label: String, value: String, onValue: (String) -> Unit, placeholder: String, keyboard: KeyboardType = KeyboardType.Text) {
    Column {
        T(label, 10f, 800, Color(0xFF7C2846))
        Row(Modifier.fillMaxWidth().padding(top = 6.dp).clip(RoundedCornerShape(14.dp)).background(Color.White).border(1.dp, Color(0xFFF0C8D4), RoundedCornerShape(14.dp)).padding(horizontal = 12.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            BasicTextField(value = value, onValueChange = onValue, modifier = Modifier.fillMaxWidth(), singleLine = true, textStyle = TextStyle(color = WalletInk, fontSize = 13.sp, fontWeight = FontWeight.SemiBold), keyboardOptions = KeyboardOptions(keyboardType = keyboard), cursorBrush = androidx.compose.ui.graphics.SolidColor(WalletRed), decorationBox = { inner -> if (value.isEmpty()) T(placeholder, 12f, 400, Color(0xFFB8A6AD)); inner() })
        }
    }
}

@Composable
private fun TransactionHistory(
    transactions: List<JSONObject>, totalCount: Int, selectedFilter: String,
    onFilter: (String) -> Unit, onSelect: (JSONObject) -> Unit
) {
    Column(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 2.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                Box(Modifier.size(29.dp).clip(RoundedCornerShape(10.dp)).background(Brush.linearGradient(listOf(Color(0xFFEC4899), Color(0xFFE11D48)))), contentAlignment = Alignment.Center) { T("▤", 16f, 900, Color.White) }
                T("سجل المعاملات", 14f, 900, Color(0xFF7A1940))
                Box(Modifier.clip(CircleShape).background(Color(0xFFFFE4ED)).padding(horizontal = 7.dp, vertical = 3.dp)) { T("LIVE", 7f, 900, Color(0xFFBE185D)) }
            }
            Box(Modifier.clip(CircleShape).background(Color(0xFFFFE4ED)).padding(horizontal = 9.dp, vertical = 4.dp)) { T(totalCount.toString(), 9f, 900, Color(0xFFBE185D)) }
        }
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            transactionFilters.forEach { (id, label) ->
                val active = selectedFilter == id
                Box(Modifier.clip(CircleShape).background(if (active) Brush.horizontalGradient(listOf(Color(0xFFEC4899), Color(0xFFE11D48))) else Brush.horizontalGradient(listOf(Color.White, Color.White))).border(1.dp, if (active) Color.Transparent else Color(0xFFF3DFE5), CircleShape).clickable { onFilter(id) }.padding(horizontal = 12.dp, vertical = 7.dp)) {
                    T(label, 9f, 800, if (active) Color.White else Color(0xFFB83265))
                }
            }
        }
        Spacer(Modifier.height(9.dp))
        if (transactions.isEmpty()) {
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(WalletWhite).border(1.dp, WalletLine, RoundedCornerShape(24.dp)).padding(vertical = 30.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                T("◈", 29f, 800, Color(0xFFF0A6BB))
                T("لا توجد معاملات", 12f, 800, Color(0xFFD17A96), Modifier.padding(top = 8.dp))
                T("جرّب تصنيفاً آخر", 9f, 500, Color(0xFFE1A4B6), Modifier.padding(top = 3.dp))
            }
        } else {
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(23.dp)).background(WalletWhite).border(1.dp, WalletLine, RoundedCornerShape(23.dp))) {
                transactions.take(4).forEachIndexed { index, tx ->
                    TransactionRow(tx, onSelect)
                    if (index != min(3, transactions.size - 1)) Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0xFFF1EDF0)))
                }
                if (transactions.size > 4) {
                    Row(Modifier.fillMaxWidth().background(Color(0xFFFFFBFC)).padding(horizontal = 14.dp, vertical = 11.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        T("يوجد ${transactions.size - 4} معاملة إضافية", 9f, 600, Color(0xFFB83265))
                        T("عرض الكل  ‹", 9f, 900, Color(0xFFB83265))
                    }
                }
            }
        }
    }
}

@Composable
private fun TransactionRow(tx: JSONObject, onSelect: (JSONObject) -> Unit) {
    val amount = jNum(tx, "amount")
    val negative = amount < 0
    val status = tx.optString("status", "completed")
    val statusText = when (status) { "pending" -> "معلّقة"; "rejected" -> "مرفوضة"; "cancelled" -> "ملغاة"; else -> "مكتملة" }
    val statusColor = when (status) { "pending" -> WalletAmber; "rejected" -> WalletRed; "cancelled" -> Color(0xFF6B7280); else -> WalletGreen }
    val type = tx.optString("type")
    val date = formatTxDate(tx.optString("createdAt"))
    Row(Modifier.fillMaxWidth().clickable { onSelect(tx) }.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(Modifier.size(42.dp).clip(RoundedCornerShape(14.dp)).background(if (negative || status == "rejected") Color(0xFFFFF0F1) else if (status == "pending") Color(0xFFFFF7E8) else Color(0xFFECFDF5)), contentAlignment = Alignment.Center) {
            T(when { negative -> "↗"; status == "pending" -> "◷"; status == "rejected" -> "×"; else -> "↙" }, 19f, 900, statusColor)
        }
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                T(transactionLabels[type] ?: type, 11f, 900, Color(0xFF202027), maxLines = 1)
                if (tx.optString("method").isNotBlank()) Box(Modifier.clip(CircleShape).background(Color(0xFFFFF3F7)).border(1.dp, Color(0xFFF7DFE7), CircleShape).padding(horizontal = 6.dp, vertical = 2.dp)) { T(tx.optString("method"), 7f, 700, WalletPink) }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.padding(top = 3.dp)) {
                T("#${(tx.optString("reference").ifBlank { tx.optString("id") }).takeLast(6)}", 8f, 500, Color(0xFF9CA3AF))
                T("·", 8f, 600, Color(0xFFD1D5DB))
                T(date, 8f, 500, Color(0xFF9CA3AF), maxLines = 1)
            }
        }
        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(5.dp)) {
            T("${if (negative) "−" else "+"}${money(kotlin.math.abs(amount))}", 11f, 900, if (negative) Color(0xFFEF4444) else if (status == "pending") WalletAmber else WalletGreen, maxLines = 1)
            Box(Modifier.clip(CircleShape).background(statusColor.copy(alpha = .09f)).border(1.dp, statusColor.copy(alpha = .2f), CircleShape).padding(horizontal = 7.dp, vertical = 3.dp)) { T(statusText, 7f, 800, statusColor) }
        }
    }
    Box(Modifier.fillMaxWidth().height(2.dp).background(Brush.horizontalGradient(listOf(if (negative) Color(0xFFFECACA) else Color(0xFFD1FAE5), if (negative) Color(0xFFFCA5A5) else Color(0xFFA7F3D0), if (negative) Color(0xFFFECACA) else Color(0xFFD1FAE5)))))
}

private fun formatTxDate(raw: String): String {
    return try {
        val parser = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US)
        val d = parser.parse(raw.take(19)) ?: Date()
        SimpleDateFormat("dd MMM · HH:mm", Locale("ar" )).format(d)
    } catch (_: Throwable) { raw.take(16).replace('T', ' ') }
}

@Composable
private fun TransactionDetailDialog(tx: JSONObject, usdToSdg: Double, onClose: () -> Unit, onSupport: () -> Unit) {
    val amount = jNum(tx, "amount")
    val negative = amount < 0
    val status = tx.optString("status")
    val statusLabel = when (status) { "pending" -> "معلّقة"; "rejected" -> "مرفوضة"; "cancelled" -> "ملغاة"; else -> "مكتملة" }
    Dialog(onDismissRequest = onClose) {
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(27.dp)).background(Color.White).border(1.dp, WalletLine, RoundedCornerShape(27.dp)).padding(18.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                T("تفاصيل المعاملة", 15f, 900, Color(0xFF7A1940))
                Box(Modifier.size(29.dp).clip(CircleShape).background(WalletRose50).clickable { onClose() }, contentAlignment = Alignment.Center) { T("×", 18f, 800, WalletRed) }
            }
            Spacer(Modifier.height(13.dp))
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(if (negative) Color(0xFFFFF0F1) else Color(0xFFECFDF5)).padding(15.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                T("المبلغ", 10f, 700, Color(0xFF9D6174))
                T("${if (negative) "−" else "+"}${money(kotlin.math.abs(amount))}", 27f, 900, if (negative) WalletRed else WalletGreen, Modifier.padding(top = 4.dp))
                T("USD", 9f, 800, WalletMuted)
            }
            Spacer(Modifier.height(12.dp))
            WalletDetailRow("النوع", transactionLabels[tx.optString("type")] ?: tx.optString("type"))
            WalletDetailRow("الحالة", statusLabel)
            if (tx.optString("method").isNotBlank()) WalletDetailRow("الطريقة", tx.optString("method"))
            if (tx.optString("reference").isNotBlank()) WalletDetailRow("المرجع", tx.optString("reference"))
            WalletDetailRow("تاريخ العملية", formatTxDate(tx.optString("createdAt")))
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(Modifier.weight(1f).height(42.dp).clip(RoundedCornerShape(13.dp)).background(Color.White).border(1.dp, WalletLine, RoundedCornerShape(13.dp)).clickable { onSupport() }, contentAlignment = Alignment.Center) { T("فتح تذكرة دعم", 10f, 800, Color(0xFF9E2450)) }
                Box(Modifier.weight(1f).height(42.dp).clip(RoundedCornerShape(13.dp)).background(Brush.horizontalGradient(listOf(Color(0xFFEC4899), Color(0xFFE11D48)))).clickable { onClose() }, contentAlignment = Alignment.Center) { T("تم", 10f, 900, Color.White) }
            }
        }
    }
}

@Composable
private fun WalletDetailRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp).padding(bottom = 6.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        T(label, 9f, 500, Color(0xFF9A6376))
        T(value, 9f, 800, Color(0xFF65152D), maxLines = 2)
    }
}

@Composable
private fun WalletPrimaryButton(label: String, onClick: () -> Unit, enabled: Boolean = true) {
    Box(
        Modifier.fillMaxWidth().height(48.dp).clip(RoundedCornerShape(16.dp))
            .background(if (enabled) Brush.linearGradient(listOf(Color(0xFF7F1D1D), Color(0xFFB4232E), Color(0xFFEF4444))) else Brush.linearGradient(listOf(Color(0xFFCEB9BF), Color(0xFFCEB9BF))))
            .clickable(enabled = enabled) { onClick() },
        contentAlignment = Alignment.Center
    ) {
        T(label, 12f, 900, Color.White)
    }
}

@Composable
private fun WalletTextButton(label: String, onClick: () -> Unit) {
    T(label, 10f, 800, Color(0xFFCC536C), Modifier.clickable { onClick() }.padding(vertical = 4.dp))
}

@Composable
private fun WalletInlineMessage(message: String, isError: Boolean, amber: Boolean = false) {
    val bg = if (amber) Color(0xFFFFF7E8) else if (isError) Color(0xFFFFF1F2) else Color(0xFFECFDF5)
    val fg = if (amber) Color(0xFF92400E) else if (isError) Color(0xFFB4232E) else Color(0xFF047857)
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(bg).border(1.dp, fg.copy(alpha = .2f), RoundedCornerShape(14.dp)).padding(11.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        T(if (isError || amber) "!" else "✓", 13f, 900, fg)
        T(message, 10f, 700, fg, Modifier.weight(1f))
    }
}

@Composable
private fun WalletMessageDialog(title: String, message: String, button: String, onClose: () -> Unit) {
    Dialog(onDismissRequest = onClose) {
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(30.dp)).background(Color.White).border(1.dp, Color(0xFFF5D7E0), RoundedCornerShape(30.dp)).padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(80.dp).clip(CircleShape).background(Brush.linearGradient(listOf(Color(0xFFFFF1F2), Color(0xFFFFE4E6)))).border(1.dp, Color(0xFFFECACA), CircleShape), contentAlignment = Alignment.Center) { T("✓", 34f, 900, WalletRed) }
            Spacer(Modifier.height(13.dp))
            Box(Modifier.clip(CircleShape).background(Color(0xFFFFF1F2)).padding(horizontal = 12.dp, vertical = 5.dp)) { T("تم استلام الطلب", 9f, 900, WalletRed) }
            T(title, 17f, 900, Color(0xFF111827), Modifier.padding(top = 9.dp), align = TextAlign.Center)
            T(message, 11f, 500, WalletMuted, Modifier.padding(top = 8.dp), align = TextAlign.Center, lh = 1.6f)
            Spacer(Modifier.height(18.dp))
            WalletPrimaryButton(button, onClose)
        }
    }
}
