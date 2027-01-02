package com.ovelinmall.nativeapp

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import org.json.JSONObject

private val Ink = Color(0xFF831843)
private val Muted = Color(0xFF8A5C73)
private val Red = Color(0xFFDC2626)

private fun JSONObject.text(k: String) = if (isNull(k)) "" else optString(k)

/** button that asks twice */
@Composable
private fun Twice(label: String, color: Color = Red, enabled: Boolean = true, action: () -> Unit) {
    var armed by remember { mutableStateOf(false) }
    T(if (armed) "تأكيد: $label" else label, 12f, 700, if (enabled) color else Muted,
        Modifier.clickable(enabled = enabled) { if (armed) { armed = false; action() } else armed = true }.padding(8.dp))
}

private suspend fun remove(path: String): String? = runCatching { Session.delete(path) }.fold({ null }, { "تعذر التنفيذ" })

@Composable
fun AdminGiftLive() {
    var version by remember { mutableStateOf(0) }
    Creator("إصدار بطاقة هدية", listOf("amount" to "المبلغ ج.س", "expiresInDays" to "تنتهي خلال (يوم)", "message" to "رسالة (اختياري)", "recipientUserId" to "رقم المستخدم المستلم (اختياري)"),
        "/api/admin/gift-cards", setOf("amount", "expiresInDays", "recipientUserId"), setOf("amount")) { version++ }
    key(version) {
        LiveList("بطاقات الهدايا", "/api/admin/gift-cards", listOf("code")) { g, act, busy ->
            val clipboard = androidx.compose.ui.platform.LocalClipboardManager.current
            T("\u2066" + g.text("code") + "\u2069  ⧉", 14f, 900, Ink, Modifier.clickable { clipboard.setText(androidx.compose.ui.text.AnnotatedString(g.text("code"))) })
            T(Sdg.str(g.text("amount")) + " • " + g.text("status"), 11f, 400, Muted)
            Twice("حذف", enabled = !busy) { act { remove("/api/admin/gift-cards/" + g.getInt("id")) } }
        }
    }
}

@Composable
fun AdminLimitedLive() {
    var version by remember { mutableStateOf(0) }
    Creator("ترقية إلى مشرف محدود", listOf("email" to "name@example.com"), "/api/admin/limited-admins", emptySet(), setOf("email")) { version++ }
    key(version) {
        LiveList("المشرفون المحدودون", "/api/admin/limited-admins", listOf("username", "email")) { a, act, busy ->
            T(a.text("username"), 14f, 800, Ink)
            T(a.text("email"), 12f, 400, Muted)
            Twice("سحب الصلاحية", enabled = !busy) { act { remove("/api/admin/limited-admins/" + a.getInt("id")) } }
        }
    }
}

@Composable
fun AdminSubscriptionsLive() {
    var version by remember { mutableStateOf(0) }
    Creator("➕ إضافة خطة جديدة", listOf("productId" to "رقم منتج الاشتراك", "name" to "اسم الخطة", "description" to "وصف (اختياري)", "price" to "السعر (ج.س)",
        "intervalDays" to "المدة (يوم)", "discountPct" to "خصم %", "sortOrder" to "الترتيب"), "/api/admin/subscription-plans",
        setOf("productId", "price", "intervalDays", "discountPct", "sortOrder"), setOf("productId", "name", "price", "intervalDays")) { version++ }
    key(version) {
        LiveList("الخطط", "/api/admin/subscription-plans", listOf("name", "productName")) { p, act, busy ->
            val id = p.getInt("id")
            val active = p.optBoolean("active", true)
            T(p.text("productName") + " • " + p.text("name"), 13f, 800, Ink)
            T(Sdg.str(p.text("price")) + " • كل " + p.optInt("intervalDays") + " يوم • " + if (active) "مفعّلة" else "موقوفة", 11f, 400, Muted)
            EditFields(p, "/api/admin/subscription-plans/$id", listOf("name" to "اسم الخطة", "description" to "وصف", "price" to "السعر (ج.س)", "intervalDays" to "المدة (يوم)", "discountPct" to "خصم %", "sortOrder" to "الترتيب"), put = true)
            Twice(if (active) "إيقاف" else "تفعيل", Ink, !busy) { act { Session.patch("/api/admin/subscription-plans/$id/toggle", JSONObject()) } }
            Twice("حذف", enabled = !busy) { act { remove("/api/admin/subscription-plans/$id") } }
        }
        LiveList("اشتراكات العملاء", "/api/admin/subscriptions", listOf("username", "productName")) { s, act, busy ->
            T("@" + s.text("username") + " • " + s.text("productName"), 13f, 800, Ink)
            T(s.text("targetInfo") + " • " + s.text("status"), 11f, 400, Muted)
            if (s.text("status") == "active") Twice("إلغاء الاشتراك", enabled = !busy) {
                act { Session.patch("/api/admin/subscriptions/" + s.getInt("id"), JSONObject().put("status", "cancelled")) }
            }
        }
    }
    LiveList("المنتجات (للأرقام)", "/api/admin/products", listOf("name"), keep = { it.optString("category") == "app_subscriptions" }) { p, _, _ ->
        T("#" + p.getInt("id") + " • " + p.text("name"), 12f, 400, Ink)
    }
}

@Composable
fun AdminFraudLive() {
    LiveList("🛡️ كشف الاحتيال", "/api/admin/fraud", listOf("username", "reason", "ip")) { a, act, busy ->
        val id = a.getInt("id")
        T("@" + a.text("username") + " • " + a.text("severity"), 13f, 800, Ink)
        T((a.text("reason").ifEmpty { a.text("type") }) + " • IP " + a.text("ip"), 11f, 400, Muted)
        if (!a.optBoolean("resolved")) {
            Twice("حل", Color(0xFF15803D), !busy) { act { Session.send("/api/admin/fraud/$id/resolve", JSONObject()) } }
            Twice("حظر المستخدم", enabled = !busy) { act { Session.send("/api/admin/fraud/$id/block-user", JSONObject()) } }
        } else T("✓ تم", 12f, 700, Color(0xFF16A34A))
    }
}
