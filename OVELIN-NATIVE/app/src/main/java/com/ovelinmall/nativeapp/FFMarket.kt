package com.ovelinmall.nativeapp

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONObject
import java.io.File

/**
 * Free Fire accounts marketplace (customer uploads, paid offer slots, 3-way purchase chat).
 *
 * Everything here runs on a LOCAL in-memory store so the whole flow can be used and styled now.
 * Every place that must talk to the server is marked "SERVER:" — see docs/FF_MARKET_API.md for the contract.
 */
const val SUPPORT_ID = -1
const val SUPPORT_NAME = "الدعم الفني"
const val FEE_UNIT = "USD"
const val SLOT_COUNT = 10

fun fmtMoney(v: Double): String = if (v % 1.0 == 0.0) v.toLong().toString() else String.format(java.util.Locale.US, "%.2f", v)

/** One of the 10 offer squares: the fee a customer pays to upload into it (0 = free) and how many accounts it holds. */
class OfferSlot(val index: Int, price: Double, capacity: Int) {
    var price by mutableStateOf(price)
    var capacity by mutableStateOf(capacity)
}

class MarketAccount(
    val id: String, val ownerId: Int, val ownerName: String, val name: String, val price: Double,
    val images: List<String>, val stats: Map<String, String>, val description: String, val features: List<String>, val slot: Int,
    val game: String = "free-fire"
) {
    /** available | reserved | sold */
    var status by mutableStateOf("available")
    /** customer uploads wait for the admin's approval before they are listed (admin uploads are approved at once) */
    var approved by mutableStateOf(true)
    /** upload fee already paid, refunded when the admin rejects */
    var fee = 0.0
}

private val TAG_DEFS = listOf(
    Triple("level", "trophy", "مستوى %s"), Triple("evo_weapons_count", "zap", "Evo %s"), Triple("skins_count", "shirt", "%s سكن"),
    Triple("characters_count", "users", "%s شخصية"), Triple("rank", "medal", "%s"), Triple("server", "globe", "%s")
)

/** converts to the model used by the existing accounts page, so the card design stays exactly the same */
fun MarketAccount.toFF(): FFAccount {
    val clean = stats.filterValues { it.isNotBlank() }
    val tags = TAG_DEFS.filter { it.first in clean }.map { it.second to it.third.format(clean.getValue(it.first)) }
    return FFAccount(name, price, status, images.firstOrNull().orEmpty(), tags, images, clean, description, features,
        id = id, slot = slot, ownerId = ownerId)
}

/** kind: text | image | voice | system. role: buyer | seller | support | system */
class Msg(
    val id: Long, val senderId: Int, val senderName: String, val role: String, val kind: String, val text: String,
    val uri: String = "", val durMs: Long = 0L, val time: Long = System.currentTimeMillis(),
    val hiddenFor: Set<Int> = emptySet(), val onlyFor: Set<Int>? = null,
    val amps: List<Float> = emptyList()
) {
    val readBy = mutableStateListOf<Int>()
}

fun Msg.visibleTo(viewer: Int, admin: Boolean): Boolean = admin || (viewer !in hiddenFor && (onlyFor == null || viewer in onlyFor))

class ChatThread(
    val id: String, val accountId: String, val accountName: String, val accountPrice: Double,
    val buyerId: Int, val buyerName: String, val sellerId: Int, val sellerName: String, val game: String = "free-fire",
    /** "acct" = account purchase (buyer + seller + support) | "sub" = subscription purchase (customer + support only) */
    val type: String = "acct", val officialUrl: String = ""
) {
    val messages = mutableStateListOf<Msg>()
    /** customers whose new messages are hidden from the other customer (support is collecting account data) */
    val hidden = mutableStateListOf<Int>()
    val typing = mutableStateMapOf<Int, Boolean>()
    /** customers who must be pushed into this chat the next time the app is in the foreground */
    val forceFor = mutableStateListOf<Int>()
    var supportJoined by mutableStateOf(false)
    var sold by mutableStateOf(false)
    /** the automatic "support will contact you soon" reply was already shown to the buyer */
    var autoDone by mutableStateOf(false)
}

object FFMarket {
    /** each game has its own 10 offer squares. SERVER: GET /api/ff-market/slots?game= */
    private val slotMap = mutableMapOf<String, List<OfferSlot>>()
    fun slotsOf(game: String): List<OfferSlot> = slotMap.getOrPut(game) {
        List(SLOT_COUNT) { i -> OfferSlot(i + 1, if (i == 0) 1000.0 else if (i == 1) 7000.0 else 0.0, if (i == 0) 5 else 10) }
    }
    fun gameName(game: String): String = GAMES[game]?.platform ?: SubCatalog.name(game) ?: game
    fun gameKeys(): List<String> = GAMES.keys.toList()
    val accounts = mutableStateListOf<MarketAccount>()
    val threads = mutableStateListOf<ChatThread>()
    var supportOnline by mutableStateOf(true)
    /** wallet amount already charged locally (until the server does it) */
    var localSpent by mutableStateOf(0.0)
    var openThreadId by mutableStateOf<String?>(null)
    private var seq = 1L

    val meId: Int get() = Session.user?.optInt("id") ?: 0
    val meName: String get() = Session.user?.optString("username").orEmpty().ifEmpty { "عميل" }

    /** SERVER: GET /api/wallet (already used by the wallet screen) */
    suspend fun balance(): Double =
        (runCatching { JSONObject(Session.get("/api/wallet")).optString("balance").toDoubleOrNull() }.getOrNull() ?: 0.0) - localSpent

    fun freeIn(game: String, slot: Int): Int = slotsOf(game)[slot - 1].capacity - accounts.count { it.game == game && it.slot == slot && it.status != "sold" }

    fun listed(game: String): List<MarketAccount> = accounts.filter { it.game == game && it.approved && it.status != "sold" }

    /** SERVER: POST /api/ff-market/listings — validates, charges the slot fee from the wallet, stores the account. Returns an error text or null. */
    suspend fun createListing(
        game: String, slot: Int, name: String, price: Double, images: List<String>, stats: Map<String, String>,
        description: String, features: List<String>, admin: Boolean
    ): String? {
        if (name.isBlank()) return "اكتب اسم الحساب"
        if (price <= 0.0) return "اكتب سعر الحساب"
        if (images.isEmpty()) return "أضف صورة واحدة على الأقل"
        if (freeIn(game, slot) <= 0) return "هذا المربع ممتلئ، اختر مربعاً آخر"
        val fee = if (admin) 0.0 else slotsOf(game)[slot - 1].price
        if (fee > 0.0) {
            val bal = balance()
            if (bal < fee) return "رصيد محفظتك لا يكفي لرسوم الرفع (${fmtMoney(fee)} $FEE_UNIT)، رصيدك ${fmtMoney(bal)} $FEE_UNIT"
            localSpent += fee
        }
        val acc = MarketAccount("m${seq++}", meId, meName, name.trim(), price, images, stats, description.trim(), features, slot, game)
        acc.approved = admin
        acc.fee = fee
        accounts.add(0, acc)
        return null
    }

    fun pending(): List<MarketAccount> = accounts.filter { !it.approved }

    /** SERVER: POST /api/admin/ff-market/listings/:id/approve */
    fun approve(a: MarketAccount) { a.approved = true }

    /** SERVER: POST /api/admin/ff-market/listings/:id/reject — removes the upload and refunds the upload fee */
    fun reject(a: MarketAccount) { if (accounts.remove(a)) localSpent -= a.fee }

    /** SERVER: POST /api/ff-market/purchases — checks the wallet, reserves the account, opens the 3-way chat. Returns (error, threadId). */
    suspend fun buy(accountId: String): Pair<String?, String?> {
        val a = accounts.firstOrNull { it.id == accountId } ?: return "الحساب غير موجود" to null
        if (a.status != "available") return "الحساب غير متاح حالياً" to null
        if (a.ownerId == meId && meId != 0) return "لا يمكنك شراء حسابك" to null
        val bal = balance()
        if (bal < a.price) return "رصيد محفظتك لا يكفي. المطلوب ${fmtMoney(a.price)} $FEE_UNIT ورصيدك ${fmtMoney(bal)} $FEE_UNIT" to null
        a.status = "reserved"
        val t = ChatThread("t${seq++}", a.id, a.name, a.price, meId, meName, a.ownerId, a.ownerName, a.game)
        threads.add(0, t)
        addSystem(t, "طلب ${t.buyerName} شراء الحساب «${a.name}» بسعر ${fmtMoney(a.price)} $FEE_UNIT")
        // buyer and seller are both pushed into the chat as soon as they are in the app
        t.forceFor.addAll(listOf(t.buyerId, t.sellerId).distinct())
        return null to t.id
    }

    /**
     * SERVER: POST /api/subs-market/purchases — checks the wallet, opens the chat with الدعم الفني.
     * The official subscription page is sent as a message FROM the customer that only the admin can see.
     */
    suspend fun buySub(slug: String, planId: String): Pair<String?, String?> {
        val pl = SubCatalog.get(slug) ?: return "المنصة غير موجودة" to null
        val plan = pl.plans.firstOrNull { it.id == planId } ?: return "الخطة غير موجودة" to null
        if (meId == 0) return "سجّل الدخول أولاً" to null
        val bal = balance()
        if (bal < plan.price) return "رصيد محفظتك لا يكفي. المطلوب ${fmtMoney(plan.price)} $FEE_UNIT ورصيدك ${fmtMoney(bal)} $FEE_UNIT" to null
        val title = "${pl.name} — ${plan.name}"
        val t = ChatThread("t${seq++}", "", title, plan.price, meId, meName, meId, meName, slug, type = "sub", officialUrl = pl.officialUrl)
        threads.add(0, t)
        // what the customer sees is generic; the plan details are for the admin only
        addSystem(t, "تم فتح المحادثة مع $SUPPORT_NAME، سيتواصل معك قريباً لإتمام طلبك.", setOf(meId))
        addSystem(t, "طلب ${t.buyerName} اشتراك $title بسعر ${if (plan.price > 0.0) fmtMoney(plan.price) + " " + FEE_UNIT else "حسب الطلب"}", setOf(SUPPORT_ID))
        // admin-only: looks like a message the customer sent, but the customer never sees it
        t.messages.add(Msg(seq++, meId, meName, "buyer", "link",
            "اشتراك ${pl.name} — خطة ${plan.name} ${if (plan.months > 0) " (${plan.months} شهر)" else ""} بسعر ${if (plan.price > 0.0) fmtMoney(plan.price) + " " + FEE_UNIT else "حسب الطلب — حدّد السعر مع العميل"}", pl.officialUrl, hiddenFor = setOf(meId)))
        t.forceFor.add(meId)
        return null to t.id
    }

    /** "التواصل مع الدعم لشراء الحساب" on a listed (non-market) account: opens (or reuses) the purchase chat. Returns the thread id. */
    fun contactSupport(a: FFAccount, game: String): String? {
        if (meId == 0) return null
        threads.firstOrNull { it.type == "acct" && it.accountId.isEmpty() && it.accountName == a.name && it.game == game && it.buyerId == meId }?.let { return it.id }
        val t = ChatThread("t${seq++}", "", a.name, a.price, meId, meName, meId, meName, game)
        threads.add(0, t)
        addSystem(t, "طلب $meName شراء الحساب «${a.name}» بسعر ${fmtMoney(a.price)} $FEE_UNIT")
        return t.id
    }

    /** the automatic reply shown 3 seconds after the buyer opens the chat */
    fun autoReply(t: ChatThread) {
        if (t.autoDone) return
        t.autoDone = true
        if (t.supportJoined) return
        t.messages.add(Msg(seq++, SUPPORT_ID, SUPPORT_NAME, "support", "text", "هذا رد آلي، وسيتواصل معك الدعم الفني قريباً.", onlyFor = setOf(t.buyerId)))
    }

    fun thread(id: String): ChatThread? = threads.firstOrNull { it.id == id }
    fun account(id: String): MarketAccount? = accounts.firstOrNull { it.id == id }

    /** the thread that must be shown to this user right now (null = none) */
    fun pendingForce(userId: Int): ChatThread? = if (userId == 0) null else threads.firstOrNull { userId in it.forceFor }

    fun enter(t: ChatThread, userId: Int) { t.forceFor.remove(userId) }

    fun roleOf(t: ChatThread, userId: Int, admin: Boolean): String =
        if (admin) "support" else if (userId == t.buyerId) "buyer" else "seller"

    fun nameOf(t: ChatThread, userId: Int): String = when (userId) {
        SUPPORT_ID -> SUPPORT_NAME
        t.buyerId -> t.buyerName
        t.sellerId -> t.sellerName
        else -> "عميل"
    }

    private fun addSystem(t: ChatThread, text: String, onlyFor: Set<Int>? = null) {
        t.messages.add(Msg(seq++, 0, "", "system", "system", text, onlyFor = onlyFor))
    }

    /** SERVER: POST /api/ff-market/threads/:id/messages */
    fun send(t: ChatThread, role: String, kind: String, text: String, uri: String = "", durMs: Long = 0L, amps: List<Float> = emptyList()): Msg {
        val senderId = when (role) { "support" -> SUPPORT_ID; "buyer" -> t.buyerId; else -> t.sellerId }
        val customers = setOf(t.buyerId, t.sellerId)
        val hiddenFor = if (role != "support" && senderId in t.hidden) customers - senderId else emptySet()
        val m = Msg(seq++, senderId, nameOf(t, senderId), role, kind, text, uri, durMs, hiddenFor = hiddenFor, amps = amps)
        t.messages.add(m)
        t.typing[senderId] = false
        // a message from the other side pushes the customers who are outside the chat back into it
        for (uid in customers - senderId - hiddenFor) if (uid != meId && uid !in t.forceFor) t.forceFor.add(uid)
        if (role == "support" && !t.supportJoined) t.supportJoined = true
        return m
    }

    /** support joins the chat (the "مراسلة" button in the admin panel) */
    fun joinSupport(t: ChatThread) {
        if (t.supportJoined) return
        t.supportJoined = true
        addSystem(t, "انضم $SUPPORT_NAME إلى المحادثة")
        for (uid in setOf(t.buyerId, t.sellerId)) if (uid != meId) t.forceFor.add(uid)
    }

    /** support hides/unhides the new messages of one customer from the other one, with a notice to both */
    fun setHidden(t: ChatThread, userId: Int, on: Boolean) {
        if ((userId in t.hidden) == on) return
        if (on) t.hidden.add(userId) else t.hidden.remove(userId)
        val other = if (userId == t.buyerId) t.sellerId else t.buyerId
        val name = nameOf(t, userId)
        if (on) {
            addSystem(t, "قام $SUPPORT_NAME بإخفاء رسائلك القادمة عن الطرف الآخر لطلب بيانات الحساب منك.", setOf(userId))
            addSystem(t, "قام $SUPPORT_NAME بإخفاء الرسائل القادمة من $name لطلب بيانات الحساب منه.", setOf(other))
        } else {
            addSystem(t, "تم إلغاء الإخفاء، رسائلك الجديدة تظهر الآن للطرف الآخر.", setOf(userId))
            addSystem(t, "تم إلغاء الإخفاء، يمكنك الآن رؤية الرسائل الجديدة من $name.", setOf(other))
        }
    }

    fun markRead(t: ChatThread, viewer: Int, admin: Boolean) {
        val id = if (admin) SUPPORT_ID else viewer
        for (m in t.messages) if (m.kind != "system" && m.senderId != id && m.visibleTo(viewer, admin) && id !in m.readBy) m.readBy.add(id)
    }

    fun setTyping(t: ChatThread, userId: Int, on: Boolean) { if (t.typing[userId] != on) t.typing[userId] = on }

    /** "تم البيع": the account leaves the listing at once; the buyer pays and the seller is credited (SERVER) */
    fun markSold(t: ChatThread) {
        if (t.sold) return
        t.sold = true
        account(t.accountId)?.status = "sold"
        addSystem(t, "تم بيع الحساب «${t.accountName}» وإزالته من العرض")
    }

    /** "إنهاء المحادثة": removes the chat completely, nothing is kept. An unsold account goes back on sale. */
    fun endThread(ctx: Context, t: ChatThread) {
        if (!t.sold) account(t.accountId)?.let { if (it.status == "reserved") it.status = "available" }
        for (m in t.messages) if (m.uri.isNotEmpty()) runCatching { File(android.net.Uri.parse(m.uri).path!!).delete() }
        threads.remove(t)
    }

    fun unread(t: ChatThread, viewer: Int, admin: Boolean): Int {
        val id = if (admin) SUPPORT_ID else viewer
        return t.messages.count { it.kind != "system" && it.senderId != id && it.visibleTo(viewer, admin) && id !in it.readBy }
    }
}

/** copies a picked content:// file into app-private cache and returns a file:// uri string (stable for Coil / MediaPlayer) */
fun copyToCache(ctx: Context, uri: android.net.Uri, prefix: String, ext: String = "jpg"): String? = runCatching {
    val dir = File(ctx.cacheDir, "ffchat").apply { mkdirs() }
    val f = File(dir, "${prefix}_${System.nanoTime()}.$ext")
    ctx.contentResolver.openInputStream(uri)!!.use { i -> f.outputStream().use { o -> i.copyTo(o) } }
    android.net.Uri.fromFile(f).toString()
}.getOrNull()
