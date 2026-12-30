package com.ovelinmall.nativeapp

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

/** true = show the admin button without a session (review builds only). Set false before publishing. */
const val ADMIN_PREVIEW = false

private fun c(v: Long) = Color(0xFF000000 or v)
private val r8 = RoundedCornerShape(8.dp)
private val r12 = RoundedCornerShape(12.dp)
private val r16 = RoundedCornerShape(16.dp)

/** TABS of pages/admin/dashboard.tsx: id|icon|label */
private val TABS = """
limited-admins|shield|الأدمنات المحدودون
stats|layout-dashboard|الإحصائيات
analytics|trending-up|التحليلات
activity|activity|النشاط المباشر
users|users|المستخدمون
active-users|wifi|النشطون الآن
orders|shopping-bag|الطلبات
freefire-orders|trophy|🔥 شحن فري فاير
ff-direct-codes|trophy|💎 أكواد فري فاير
fortnite-codes|trophy|🏗️ أكواد Fortnite
valorant-codes|trophy|🎯 أكواد Valorant
cod-orders|trophy|🎖️ شحن Call of Duty
cod-pricing|tag|🎖️ أسعار Call of Duty
coc-orders|trophy|🏰 شحن Clash of Clans
coc-pricing|tag|🏰 أسعار Clash of Clans
cr-orders|trophy|👑 شحن Clash Royale
cr-pricing|tag|👑 أسعار Clash Royale
ml-orders|trophy|⚔️ شحن Mobile Legends
ml-pricing|tag|⚔️ أسعار Mobile Legends
fc-orders|trophy|⚽ شحن EA FC Mobile
fc-pricing|tag|⚽ أسعار EA FC Mobile
brawl-orders|trophy|⭐ شحن Brawl Stars
brawl-pricing|tag|⭐ أسعار Brawl Stars
hok-orders|trophy|⚔️ شحن Honor of Kings
hok-pricing|tag|⚔️ أسعار Honor of Kings
sg-orders|trophy|🏃 شحن Stumble Guys
sg-pricing|tag|🏃 أسعار Stumble Guys
rb-orders|trophy|🪙 شحن Roblox
rb-pricing|tag|🪙 أسعار Roblox
db-usage|wrench|🗄️ مساحة قاعدة البيانات
gi-orders|trophy|🌌 شحن Genshin Impact
gi-pricing|tag|🌌 أسعار Genshin Impact
pubg-orders|trophy|🎮 شحن PUBG
pubg-codes|key-round|🎮 أكواد PUBG
products|package|المنتجات
transactions|credit-card|المعاملات
deposit-requests|wallet|طلبات الشحن
payment-methods|credit-card|طرق الدفع
referral-withdrawals|credit-card|سحب من المحفظة
service-maintenance|wrench|صيانة الخدمات
support|life-buoy|الدعم
faq|circle-help|الأسئلة
status|activity|حالة النظام
prizes|trophy|السحوبات
achievements|award|الإنجازات
travel|plane|السفر
giftcards|gift|بطاقات الهدايا
posts|newspaper|المنشورات
notify|bell|إشعارات
system-alerts|bell|تنبيهات النظام
settings|settings|إعدادات الموقع
system|settings|الاتصالات الخارجية
""".trim().lines().map { it.split('|') }

private val LINKS = listOf(
    "/admin/freefire-accounts" to "🎮 حسابات FF", "/admin/subs-market" to "💳 خطط الاشتراكات", "/admin/codes" to "🔑 أكواد FF", "/admin/codes?platform=PUBG+Codes" to "🎮 أكواد PUBG",
    "/admin/smm-services" to "📣 خدمات الرشق", "/admin/smm-services-2" to "📣 خدمات الرشق 2", "/admin/profits" to "💰 أرباحي",
    "/admin/analytics" to "📊 تحليلات", "/admin/fraud" to "🛡️ الاحتيال", "/admin/flash-sales" to "⚡ عروض سريعة",
    "/admin/subscriptions" to "🔁 اشتراكات", "/admin/spin" to "🎡 عجلة الحظ", "/admin/abtests" to "🧪 A/B"
)

@Composable
fun AdminScreen(onNavigate: (String) -> Unit) {
    var tab by remember { mutableStateOf("stats") }
    Column(Modifier.fillMaxSize().background(Th.Page)) {
        Column(Modifier.fillMaxWidth().background(cssGrad(GDir.BR, c(0xDB2777), c(0xBE123C))).padding(top = 24.dp, bottom = 16.dp)) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.background(Color.White.copy(alpha = 0.2f), r16).padding(8.dp)) { Lucide("shield", 20.dp, Color.White) }
                    Column {
                        T("لوحة التحكم", 11f, 400, Color.White.copy(alpha = 0.8f))
                        T("OVELIN MALL", 16f, 800, Color.White)
                    }
                }
                Box(Modifier.clip(r12).background(Color.White.copy(alpha = 0.15f)).clickable { onNavigate("/") }.padding(8.dp)) { Lucide("log-out", 16.dp, Color.White) }
            }
            Row(Modifier.padding(top = 12.dp).horizontalScroll(rememberScrollState()).padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                LINKS.forEach { (href, label) ->
                    T(label, 11f, 700, Color.White, Modifier.clip(CircleShape).background(Color.White.copy(alpha = 0.2f)).clickable { onNavigate(href) }.padding(12.dp, 6.dp))
                }
            }
            Row(Modifier.padding(top = 12.dp).horizontalScroll(rememberScrollState()).padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TABS.forEach { (id, icon, label) ->
                    val on = tab == id
                    val fg = if (on) c(0xDB2777) else Color.White
                    Row(Modifier.clip(r16).background(if (on) Color.White else Color.White.copy(alpha = 0.15f)).clickable { tab = id }.padding(12.dp, 8.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Lucide(icon, 14.dp, fg)
                        T(label, 12f, 700, fg)
                    }
                }
            }
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 40.dp)) {
            val mode = when (tab) { "ff-direct-codes" -> "freefire"; "fortnite-codes" -> "fortnite"; "valorant-codes" -> "valorant"; "pubg-codes" -> "pubg"; else -> null }
            if (mode == null && !tab.endsWith("-pricing") && tab.removeSuffix("-orders") !in GAME_PLATFORMS && tab !in listOf("analytics", "activity", "db-usage", "system-alerts", "system", "transactions", "active-users", "posts", "status", "achievements", "prizes", "travel", "giftcards", "limited-admins", "faq", "service-maintenance", "support", "notify", "stats", "deposit-requests", "orders", "users", "products", "referral-withdrawals", "payment-methods", "settings")) T("⚠️ القسم ده لسه ما مربوط بالسيرفر: القوائم الفاضية والأصفار ما حقيقية، والأزرار ما بتحفظ", 12f, 700, androidx.compose.ui.graphics.Color(0xFFB45309))
            val pricing = if (tab.endsWith("-pricing")) PRICING[tab.removeSuffix("-pricing")] else null
            if (mode != null) key(mode) { AdminCodesLive(mode) }
            else if (tab.endsWith("-orders") && tab.removeSuffix("-orders") in GAME_PLATFORMS) key(tab) { AdminGameOrdersLive(tab.removeSuffix("-orders")) }
            else if (pricing != null) key(tab) { AdminPricingLive(pricing[1], pricing[3]) }
            else if (tab == "analytics") AdminAnalyticsLive()
            else if (tab == "activity") AdminActivityLive()
            else if (tab == "db-usage") AdminDbLive()
            else if (tab == "system-alerts") AdminAlertsLive()
            else if (tab == "transactions") AdminTransactionsLive()
            else if (tab == "active-users") AdminActiveUsersLive()
            else if (tab == "posts") AdminPostsLive()
            else if (tab == "status") AdminStatusLive()
            else if (tab == "achievements") AdminAchievementsLive()
            else if (tab == "prizes") AdminPrizesLive()
            else if (tab == "travel") AdminTravelLive()
            else if (tab == "giftcards") AdminGiftLive()
            else if (tab == "limited-admins") AdminLimitedLive()
            else if (tab == "faq") AdminFaqLive()
            else if (tab == "service-maintenance") AdminMaintenanceLive()
            else if (tab == "support") AdminSupportLive()
            else if (tab == "notify") AdminNotifyLive()
            else if (tab == "orders") AdminOrdersLive()
            else if (tab == "users") { AdminTopupLive(); AdminUsersLive() }
            else if (tab == "referral-withdrawals") AdminWithdrawalsLive()
            else if (tab == "payment-methods") AdminPaymentsLive()
            else if (tab == "settings") { AdminSettingsLive(); AdminMoreSettings() }
            else if (tab == "products") { AdminAddProduct(); AdminProductsLive() }
            else if (tab in listOf("orders", "transactions", "service-maintenance", "achievements")) key(tab) { AdminBatchTab2(tab) }
            else if (tab in listOf("stats", "active-users", "referral-withdrawals")) key(tab) { AdminBatchTab3(tab) { tab = it } }
            else if (tab == "payment-methods") AdminPaymentMethodsTab()
            else if (tab == "activity") AdminActivityTab()
            else if (tab in BATCH5_TABS) key(tab) { AdminBatchTab5(tab) }
            else if (tab in BATCH6_TABS) key(tab) { AdminBatchTab6(tab) }
            else if (tab in BATCH7_TABS) key(tab) { AdminBatchTab7(tab) }
            else if (tab == "settings") AdminSettingsTab()
            else if (tab in BATCH_TABS) key(tab) { AdminBatchTab(tab); if (ADMIN_PREVIEW) when (tab) { "status" -> AdminStatusRow(); "giftcards" -> AdminGiftRow(); else -> AdminSavedRow(tab) } }
            else if (pricing != null) key(tab) { PricingTab(pricing) }
            else if (tab.endsWith("-orders") && tab.removeSuffix("-orders") in ORDER_GAMES) key(tab) { GameOrdersTab(tab.removeSuffix("-orders")) }
            else T("الصفحة دي لسه ما اتحوّلت", 14f, 400, Th.OnSurfaceMuted, Modifier.fillMaxWidth().padding(vertical = 48.dp), align = TextAlign.Center)
        }
    }
}

private data class CodeProduct(val id: Int, val name: String, val price: Double, val active: Boolean = true, val codes: List<String> = emptyList())

@Composable
private fun Input(value: String, hint: String, modifier: Modifier, number: Boolean = false, lines: Int = 1, line: Long = 0xFBCFE8, onChange: (String) -> Unit) {
    BasicTextField(value, onChange, modifier, singleLine = lines == 1, minLines = lines,
        keyboardOptions = KeyboardOptions(keyboardType = if (number) KeyboardType.Decimal else KeyboardType.Text),
        textStyle = tstyle(14f, 400, c(0x1F2937), 1.43f, TextAlign.Start, 0f, false, null, null),
        decorationBox = { inner ->
            Box(Modifier.background(Color.White, r12).border(1.dp, c(line), r12).padding(12.dp, 8.dp)) {
                if (value.isEmpty()) T(hint, 14f, 400, c(0x9CA3AF))
                inner()
            }
        })
}

@Composable
private fun Btn(label: String, bg: Color, fg: Color = Color.White, size: Float = 12f, enabled: Boolean = true, onClick: () -> Unit) {
    T(label, size, 700, fg, Modifier.alpha(if (enabled) 1f else 0.5f).clip(r12).background(bg).clickable(enabled = enabled, onClick = onClick).padding(12.dp, 8.dp), maxLines = 1)
}

@Composable
private fun Chip(label: String, bg: Long, fg: Long) = T(label, 12f, 700, c(fg), Modifier.background(c(bg), CircleShape).padding(8.dp, 2.dp))

/** DirectCodesTab. Local state only: nothing is sent to the server. */
@Composable
private fun DirectCodesTab(mode: String) {
    val pubg = mode == "pubg"
    val title = when (mode) { "pubg" -> "🎮 أكواد PUBG Mobile المباشرة"; "fortnite" -> "🏗️ أكواد Fortnite V-Bucks المباشرة"; "valorant" -> "🎯 أكواد Valorant VP المباشرة"; else -> "💎 أكواد فري فاير المباشرة" }
    val hint = when (mode) { "pubg" -> "اسم الفئة (مثال: كود 660 UC)"; "fortnite" -> "اسم الفئة (مثال: 1,000 V-Bucks)"; "valorant" -> "اسم الفئة (مثال: 1,000 VP)"; else -> "اسم الفئة (مثال: كود 5000 جوهرة)" }
    var products by remember { mutableStateOf(listOf<CodeProduct>()) }
    var newName by remember { mutableStateOf("") }
    var newPrice by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("UC") }
    var editing by remember { mutableStateOf<Int?>(null) }
    var editName by remember { mutableStateOf("") }
    var editPrice by remember { mutableStateOf("") }
    var adding by remember { mutableStateOf<Int?>(null) }
    var text by remember { mutableStateOf("") }
    var viewing by remember { mutableStateOf<Int?>(null) }
    var deleting by remember { mutableStateOf<Int?>(null) }
    fun update(id: Int, f: (CodeProduct) -> CodeProduct) { products = products.map { if (it.id == id) f(it) else it } }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Column {
            T(title, 18f, 900, c(0x831843))
            T("(${products.size} منتج)", 12f, 400, Th.OnSurfaceMuted)
        }
        Column(Modifier.fillMaxWidth().background(Color.White.copy(alpha = 0.5f), r16).drawBehind {
            drawRoundRect(c(0xFBCFE8), cornerRadius = CornerRadius(16.dp.toPx()), style = Stroke(2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx()))))
        }.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            T("➕ إضافة فئة كود جديدة", 12f, 700, c(0xBE185D))
            if (pubg) Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("UC", "Royale Pass", "Event", "Gift").forEach { o ->
                    Btn(o, if (category == o) c(0xDB2777) else Color.White, if (category == o) Color.White else c(0x831843)) { category = o }
                }
            }
            Input(newName, hint, Modifier.fillMaxWidth()) { newName = it }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Input(newPrice, "السعر", Modifier.weight(1f), number = true) { newPrice = it }
                Btn("➕ إضافة", c(0xDB2777), size = 14f, enabled = newName.isNotBlank() && newPrice.toDoubleOrNull() != null) {
                    products = products + CodeProduct((products.maxOfOrNull { it.id } ?: 0) + 1, newName.trim(), newPrice.toDouble())
                    newName = ""; newPrice = ""; category = "UC"
                }
            }
        }
        if (products.isEmpty()) T("لا توجد فئات أكواد بعد — أضف فئة جديدة أعلاه", 14f, 400, Th.OnSurfaceMuted, Modifier.fillMaxWidth().padding(vertical = 48.dp), align = TextAlign.Center)
        else products.forEach { p ->
            Column(Modifier.fillMaxWidth().background(Color.White, r16).border(2.dp, c(0xFCE7F3), r16)) {
                Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(Modifier.size(40.dp).background(cssGrad(GDir.BR, c(0xEC4899), c(0xC026D3)), r12), Alignment.Center) { T("💎", 18f) }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (editing == p.id) {
                            Input(editName, "اسم المنتج", Modifier.fillMaxWidth()) { editName = it }
                            Input(editPrice, "السعر", Modifier.fillMaxWidth(), number = true) { editPrice = it }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Btn("✅ حفظ", c(0x059669)) { update(p.id) { it.copy(name = editName, price = editPrice.toDoubleOrNull() ?: it.price) }; editing = null }
                                Btn("إلغاء", c(0xF4F4F5), c(0x3F3F46)) { editing = null }
                            }
                        } else T(p.name, 14f, 700, c(0x1F2937))
                        T("\$${"%.2f".format(java.util.Locale.US, p.price)} USD", 14f, 900, c(0xDB2777))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (p.codes.isNotEmpty()) Chip("${p.codes.size} كود متاح", 0xD1FAE5, 0x047857) else Chip("0 كود متاح", 0xFEE2E2, 0xB91C1C)
                            if (p.active) Chip("مفعّل", 0xDBEAFE, 0x1D4ED8) else Chip("موقوف", 0xF4F4F5, 0x71717A)
                        }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Btn("✏️", c(0xEFF6FF)) { editing = p.id; editName = p.name; editPrice = p.price.toString() }
                        Btn(if (p.active) "⏸" else "▶️", c(0xFAFAFA), c(0x52525B)) { update(p.id) { it.copy(active = !it.active) } }
                        Box(Modifier.clip(r8).background(c(0xFEF2F2)).clickable { deleting = p.id }.padding(8.dp)) { Lucide("trash-2", 14.dp, c(0xDC2626)) }
                    }
                }
                if (deleting == p.id) Row(Modifier.padding(16.dp, 0.dp, 16.dp, 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    T("حذف منتج \"${p.name}\"؟", 12f, 700, c(0xB91C1C), Modifier.weight(1f))
                    Btn("حذف", c(0xDC2626)) { products = products.filterNot { it.id == p.id }; deleting = null }
                    Btn("إلغاء", c(0xF4F4F5), c(0x3F3F46)) { deleting = null }
                }
                Box(Modifier.fillMaxWidth().height(1.dp).background(c(0xFDF2F8)))
                Row(Modifier.padding(16.dp, 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Btn("➕ إضافة أكواد", c(0xDB2777)) { adding = if (adding == p.id) null else p.id; text = "" }
                    Btn("👁 عرض الأكواد", c(0xF4F4F5), c(0x3F3F46)) { viewing = if (viewing == p.id) null else p.id }
                }
                if (adding == p.id) Column(Modifier.padding(16.dp, 0.dp, 16.dp, 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Input(text, "الصق الأكواد هنا (كل كود في سطر جديد)", Modifier.fillMaxWidth(), lines = 4) { text = it }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Btn("حفظ الأكواد", c(0x059669), size = 14f, enabled = text.isNotBlank()) {
                            update(p.id) { it.copy(codes = it.codes + text.lines().map(String::trim).filter(String::isNotEmpty)) }; text = ""; adding = null
                        }
                        Btn("إلغاء", c(0xF4F4F5), c(0x3F3F46), size = 14f) { adding = null }
                    }
                }
                if (viewing == p.id) Column(Modifier.padding(16.dp, 0.dp, 16.dp, 16.dp).heightIn(max = 200.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    T("الأكواد المتاحة (${p.codes.size})", 12f, 700, c(0x4B5563))
                    if (p.codes.isEmpty()) T("لا توجد أكواد متاحة", 12f, 400, c(0x71717A))
                    p.codes.forEachIndexed { i, code ->
                        Row(Modifier.fillMaxWidth().background(c(0xFAFAFA), r8).border(1.dp, c(0xF4F4F5), r8).padding(12.dp, 6.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                            T(code, 12f, 400, c(0x374151))
                            Box(Modifier.clickable { update(p.id) { it.copy(codes = it.codes.filterIndexed { n, _ -> n != i }) } }) { Lucide("trash-2", 12.dp, c(0xEF4444)) }
                        }
                    }
                }
            }
        }
    }
}

/** id|platform|title|add label|example|icon|b200|b300|label|button|price|title color|gradient from|gradient to */
private val PRICING = """
cod|Call of Duty|🎖️ أسعار Call of Duty (CP Points)|CP|400 CP Points|🎖️|E4E4E7|D4D4D8|3F3F46|27272A|27272A|18181B|3F3F46|000000
coc|Clash of Clans|🏰 أسعار Clash of Clans (Gems)|جواهر|1,200 Gems|💎|FDE68A|FCD34D|B45309|B45309|92400E|78350F|D97706|9A3412
cr|Clash Royale|👑 أسعار Clash Royale (Gems)|جواهر|1,200 Gems|💎|DDD6FE|C4B5FD|6D28D9|6D28D9|5B21B6|4C1D95|7C3AED|86198F
ml|Mobile Legends|⚔️ أسعار Mobile Legends (Diamonds)|دايموندز|257 Diamonds|💎|C7D2FE|A5B4FC|4338CA|4338CA|3730A3|312E81|1D4ED8|312E81
gi|Genshin Impact|🌌 أسعار Genshin Impact (GC)|GC|1090 Genesis Crystals|🌟|BAE6FD|7DD3FC|0369A1|0369A1|075985|0C4A6E|0284C7|1E3A8A
fc|EA FC Mobile|⚽ أسعار EA FC Mobile (FC Points)|FC|520 FC Points|⚽|A7F3D0|6EE7B7|047857|047857|065F46|064E3B|059669|115E59
brawl|Brawl Stars|⭐ أسعار Brawl Stars (Gems)|جواهر|170 Gems|⭐|FED7AA|FDBA74|C2410C|C2410C|9A3412|7C2D12|D97706|9F1239
hok|Honor of Kings|⚔️ أسعار Honor of Kings (Tokens)|Tokens|240 Tokens|⚔️|DDD6FE|C4B5FD|6D28D9|6D28D9|5B21B6|4C1D95|6D28D9|312E81
sg|Stumble Guys|🏃 أسعار Stumble Guys (Gems)|جواهر|800 Gems|💎|BAE6FD|7DD3FC|0369A1|0369A1|075985|0C4A6E|0891B2|1E40AF
rb|Roblox|🪙 أسعار Roblox (Robux)|Robux|800 Robux|🪙|FECDD3|FDA4AF|BE123C|BE123C|9F1239|881337|E11D48|881337
""".trim().lines().map { it.split('|') }.associateBy { it[0] }

/** The ten *PricingTab functions share one layout. Local state only. */
@Composable
private fun PricingTab(g: List<String>) {
    fun col(i: Int) = c(g[i].toLong(16))
    val line = g[7].toLong(16)
    var products by remember { mutableStateOf(listOf<CodeProduct>()) }
    var newName by remember { mutableStateOf("") }
    var newPrice by remember { mutableStateOf("") }
    var editing by remember { mutableStateOf<Int?>(null) }
    var editName by remember { mutableStateOf("") }
    var editPrice by remember { mutableStateOf("") }
    var deleting by remember { mutableStateOf<Int?>(null) }
    fun update(id: Int, f: (CodeProduct) -> CodeProduct) { products = products.map { if (it.id == id) f(it) else it } }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Column {
            T(g[2], 18f, 900, col(11))
            T("(${products.size} فئة)", 12f, 400, Th.OnSurfaceMuted)
        }
        T("تُدار هذه الفئات عبر نظام التسعير العام في الموقع (نفس تيوب \"المنتجات\") — أي فئة تضيفها هنا تظهر مباشرة في صفحة شحن ${g[1]}.", 11f, 400, Th.OnSurfaceMuted)
        Column(Modifier.fillMaxWidth().background(Color.White.copy(alpha = 0.5f), r16).drawBehind {
            drawRoundRect(c(line), cornerRadius = CornerRadius(16.dp.toPx()), style = Stroke(2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx()))))
        }.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            T("➕ إضافة فئة ${g[3]} جديدة", 12f, 700, col(8))
            Input(newName, "اسم الفئة (مثال: ${g[4]})", Modifier.fillMaxWidth(), line = line) { newName = it }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Input(newPrice, "السعر", Modifier.weight(1f), number = true, line = line) { newPrice = it }
                Btn("➕ إضافة", col(9), size = 14f, enabled = newName.isNotBlank() && newPrice.toDoubleOrNull() != null) {
                    products = products + CodeProduct((products.maxOfOrNull { it.id } ?: 0) + 1, newName.trim(), newPrice.toDouble())
                    newName = ""; newPrice = ""
                }
            }
        }
        if (products.isEmpty()) T("لا توجد فئات أسعار بعد — أضف فئة جديدة أعلاه", 14f, 400, Th.OnSurfaceMuted, Modifier.fillMaxWidth().padding(vertical = 48.dp), align = TextAlign.Center)
        else products.forEach { p ->
            Column(Modifier.fillMaxWidth().background(Color.White, r16).border(2.dp, col(6), r16)) {
                Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(Modifier.size(40.dp).background(cssGrad(GDir.BR, col(12), col(13)), r12), Alignment.Center) { T(g[5], 18f) }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (editing == p.id) {
                            Input(editName, "اسم الفئة", Modifier.fillMaxWidth(), line = line) { editName = it }
                            Input(editPrice, "السعر", Modifier.fillMaxWidth(), number = true, line = line) { editPrice = it }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Btn("✅ حفظ", c(0x059669)) { update(p.id) { it.copy(name = editName, price = editPrice.toDoubleOrNull() ?: it.price) }; editing = null }
                                Btn("إلغاء", c(0xF4F4F5), c(0x3F3F46)) { editing = null }
                            }
                        } else T(p.name, 14f, 700, c(0x1F2937))
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            T("\$${"%.2f".format(java.util.Locale.US, p.price)} USD", 14f, 900, col(10))
                            if (p.active) Chip("مفعّل", 0xDBEAFE, 0x1D4ED8) else Chip("موقوف", 0xF4F4F5, 0x71717A)
                        }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Btn("✏️", c(0xEFF6FF)) { editing = p.id; editName = p.name; editPrice = p.price.toString() }
                        Btn(if (p.active) "⏸" else "▶️", c(0xFAFAFA), c(0x52525B)) { update(p.id) { it.copy(active = !it.active) } }
                        Box(Modifier.clip(r8).background(c(0xFEF2F2)).clickable { deleting = p.id }.padding(8.dp)) { Lucide("trash-2", 14.dp, c(0xDC2626)) }
                    }
                }
                if (deleting == p.id) Row(Modifier.padding(16.dp, 0.dp, 16.dp, 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    T("حذف فئة \"${p.name}\"؟", 12f, 700, c(0xB91C1C), Modifier.weight(1f))
                    Btn("حذف", c(0xDC2626)) { products = products.filterNot { it.id == p.id }; deleting = null }
                    Btn("إلغاء", c(0xF4F4F5), c(0x3F3F46)) { deleting = null }
                }
            }
        }
    }
}
