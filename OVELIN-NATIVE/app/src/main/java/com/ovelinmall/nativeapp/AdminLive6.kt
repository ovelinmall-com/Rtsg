package com.ovelinmall.nativeapp

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import org.json.JSONObject

private val Ink = Color(0xFF831843)
private val Muted = Color(0xFF8A5C73)
private val Red = Color(0xFFDC2626)

private fun JSONObject.text(k: String) = if (isNull(k)) "" else optString(k)

@Composable
private fun Twice(label: String, color: Color = Red, enabled: Boolean = true, action: () -> Unit) {
    var armed by remember { mutableStateOf(false) }
    T(if (armed) "تأكيد: $label" else label, 12f, 700, if (enabled) color else Muted,
        Modifier.clickable(enabled = enabled) { if (armed) { armed = false; action() } else armed = true }.padding(8.dp))
}

private suspend fun remove(path: String): String? = runCatching { Session.delete(path) }.fold({ null }, { "تعذر التنفيذ" })

@Composable
fun AdminStatusLive() {
    var version by remember { mutableStateOf(0) }
    Creator("إضافة مكون", listOf("name" to "اسم المكون (مثل API)", "description" to "الوصف", "status" to "operational / degraded / outage / maintenance", "sortOrder" to "ترتيب"),
        "/api/admin/status-components", setOf("sortOrder"), setOf("name")) { version++ }
    key(version) {
        LiveList("حالة النظام", "/api/admin/status-components", listOf("name")) { s, act, busy ->
            val id = s.getInt("id")
            T(s.text("name") + " • " + s.text("status"), 13f, 800, Ink)
            T(s.text("description"), 11f, 400, Muted)
            Row {
                for (next in listOf("operational", "degraded", "outage", "maintenance")) if (next != s.text("status"))
                    T(next, 11f, 700, Color(0xFFDB2777), Modifier.clickable(enabled = !busy) {
                        act { Session.patch("/api/admin/status-components/$id", JSONObject().put("status", next)) }
                    }.padding(6.dp))
            }
            Twice("حذف", enabled = !busy) { act { remove("/api/admin/status-components/$id") } }
        }
    }
}

@Composable
fun AdminAchievementsLive() {
    var version by remember { mutableStateOf(0) }
    Creator("إضافة إنجاز", listOf("code" to "الكود", "icon" to "الأيقونة (إيموجي)", "title" to "العنوان", "description" to "الوصف", "points" to "النقاط"),
        "/api/admin/achievements", setOf("points"), setOf("code", "title")) { version++ }
    key(version) {
        LiveList("الإنجازات", "/api/admin/achievements", listOf("name", "code")) { a, act, busy ->
            T(a.text("icon") + " " + a.text("name") + " #" + a.getInt("id"), 13f, 800, Ink)
            T(a.text("description") + " • +" + a.optInt("rewardPoints") + " نقطة", 11f, 400, Muted)
            Twice("حذف", enabled = !busy) { act { remove("/api/admin/achievements/" + a.getInt("id")) } }
        }
    }
}

@Composable
fun AdminPrizesLive() {
    var version by remember { mutableStateOf(0) }
    Creator("إنشاء سحب (ينتهي بعد 7 أيام لو سبت التاريخ)", listOf("title" to "عنوان السحب", "description" to "الوصف", "prizeName" to "اسم الجائزة",
        "prizeValue" to "قيمة الجائزة (ج.س)", "ticketsPerSpend" to "ج.س لكل تذكرة", "endsAt" to "تاريخ الانتهاء yyyy-mm-dd (اختياري)"),
        "/api/admin/prize-draws", emptySet(), setOf("title", "prizeName")) { version++ }
    key(version) {
        LiveList("سحوبات الجوائز", "/api/admin/prize-draws", listOf("title", "prizeName")) { p, act, busy ->
            val id = p.getInt("id")
            T(p.text("title") + " • " + Sdg.str(p.text("prizeValue")), 13f, 800, Ink)
            T("🎁 " + p.text("prizeName") + " • ينتهي " + p.text("endsAt").take(10) + " • " + p.text("status"), 11f, 400, Muted)
            if (p.text("status") == "active") Twice("اختر الفائز", Ink, !busy) { act { Session.send("/api/admin/prize-draws/$id/draw-winner", JSONObject()) } }
            Twice("حذف", enabled = !busy) { act { remove("/api/admin/prize-draws/$id") } }
        }
    }
}

@Composable
fun AdminAbLive() {
    var version by remember { mutableStateOf(0) }
    Creator("🧪 إنشاء اختبار", listOf("key" to "مفتاح الاختبار (مثل: hero_cta)", "description" to "الوصف", "variants" to "المتغيرات (مفصولة بفاصلة) A,B"),
        "/api/admin/abtests", emptySet(), setOf("key", "variants")) { version++ }
    key(version) {
        LiveList("الاختبارات", "/api/admin/abtests", listOf("key")) { t, act, busy ->
            val id = t.getInt("id")
            val active = t.optBoolean("active", true)
            T(t.text("key") + " • " + if (active) "نشط" else "موقوف", 13f, 800, Ink)
            T(t.text("description") + " • " + t.text("variants"), 11f, 400, Muted)
            Twice(if (active) "إيقاف" else "تفعيل", Ink, !busy) { act { Session.patch("/api/admin/abtests/$id", JSONObject().put("active", !active)) } }
            Twice("حذف", enabled = !busy) { act { remove("/api/admin/abtests/$id") } }
        }
    }
}

@Composable
fun AdminTravelLive() {
    var version by remember { mutableStateOf(0) }
    Creator("إضافة وجهة", listOf("name" to "اسم الوجهة", "country" to "الدولة", "description" to "الوصف", "cashCost" to "السعر ج.س", "pointsCost" to "نقاط VIP",
        "imageUrl" to "رابط صورة", "highlights" to "أبرز المعالم (مفصول بفواصل)"), "/api/admin/travel-destinations", setOf("pointsCost"), setOf("name", "country")) { version++ }
    key(version) {
        LiveList("الوجهات", "/api/admin/travel-destinations", listOf("name", "country")) { d, act, busy ->
            T(d.text("name") + " • " + d.text("country"), 13f, 800, Ink)
            T(Sdg.str(d.text("cashCost")) + " • " + d.text("pointsCost") + " نقطة", 11f, 400, Muted)
            Twice("حذف", enabled = !busy) { act { remove("/api/admin/travel-destinations/" + d.getInt("id")) } }
        }
    }
    LiveList("الحجوزات", "/api/admin/travel-bookings", listOf("status")) { b, act, busy ->
        val id = b.getInt("id")
        T("حجز #$id • المستخدم #" + b.text("userId") + " • " + b.text("status"), 13f, 800, Ink)
        Row {
            for (next in listOf("pending", "confirmed", "completed", "cancelled")) if (next != b.text("status"))
                Twice(next, Ink, !busy) { act { Session.patch("/api/admin/travel-bookings/$id", JSONObject().put("status", next)) } }
        }
    }
}
