package com.ovelinmall.nativeapp

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog

private class Game(val emoji: String, val count: String, val empty: String, val sub: String, val idLabel: String, val border: Long, val title: Long, val price: Long)

private fun c(v: Long) = Color(0xFF000000 or v)

val ORDER_GAMES: List<String> get() = GAMES_ORDERS.keys.toList()

private val GAMES_ORDERS = mapOf(
    "freefire" to Game("💎", "طلب فري فاير", "لا توجد طلبات فري فاير بعد", "ستظهر طلبات الشحن هنا عند ورودها من العملاء", "", 0xFCE7F3, 0x831843, 0xBE185D),
    "pubg" to Game("🎯", "طلب PUBG Mobile", "لا توجد طلبات PUBG بعد", "ستظهر طلبات الشحن هنا عند وردودها من العملاء", "Player ID", 0xFEF3C7, 0x78350F, 0xB45309),
    "cod" to Game("🎖️", "طلب Call of Duty", "لا توجد طلبات Call of Duty بعد", "ستظهر طلبات الشحن هنا عند ورودها من العملاء", "Player ID", 0xE4E4E7, 0x18181B, 0x3F3F46),
    "coc" to Game("🏰", "طلب Clash of Clans", "لا توجد طلبات Clash of Clans بعد", "ستظهر طلبات الشحن هنا عند ورودها من العملاء", "Player Tag / اسم القرية", 0xFEF3C7, 0x78350F, 0xB45309),
    "cr" to Game("👑", "طلب Clash Royale", "لا توجد طلبات Clash Royale بعد", "ستظهر طلبات الشحن هنا عند ورودها من العملاء", "Player Tag / اسم اللاعب", 0xEDE9FE, 0x4C1D95, 0x6D28D9),
    "ml" to Game("⚔️", "طلب Mobile Legends", "لا توجد طلبات Mobile Legends بعد", "ستظهر طلبات الشحن هنا عند ورودها من العملاء", "Game ID / Server ID", 0xE0E7FF, 0x312E81, 0x4338CA),
    "gi" to Game("🌌", "طلب Genshin Impact", "لا توجد طلبات Genshin Impact بعد", "ستظهر طلبات الشحن هنا عند ورودها من العملاء", "UID / Server", 0xE0F2FE, 0x0C4A6E, 0x0369A1),
    "fc" to Game("⚽", "طلب EA FC Mobile", "لا توجد طلبات EA FC Mobile بعد", "ستظهر طلبات الشحن هنا عند ورودها من العملاء", "UID / Player ID", 0xD1FAE5, 0x064E3B, 0x047857),
    "brawl" to Game("⭐", "طلب Brawl Stars", "لا توجد طلبات Brawl Stars بعد", "ستظهر طلبات الشحن هنا عند ورودها من العملاء", "Player Tag / اسم اللاعب", 0xFFEDD5, 0x7C2D12, 0xC2410C),
    "hok" to Game("⚔️", "طلب Honor of Kings", "لا توجد طلبات Honor of Kings بعد", "ستظهر طلبات الشحن هنا عند ورودها من العملاء", "UID / Server / اسم اللاعب", 0xEDE9FE, 0x4C1D95, 0x6D28D9),
    "sg" to Game("🏃", "طلب Stumble Guys", "لا توجد طلبات Stumble Guys بعد", "ستظهر طلبات الشحن هنا عند ورودها من العملاء", "Stumble Guys ID / اسم اللاعب", 0xE0F2FE, 0x0C4A6E, 0x0369A1),
    "rb" to Game("🪙", "طلب Roblox", "لا توجد طلبات Roblox بعد", "ستظهر طلبات الشحن هنا عند ورودها من العملاء", "Roblox Username", 0xFFE4E6, 0x881337, 0xBE123C)
)

/** *OrdersTab of pages/admin/dashboard.tsx. UI only: no server calls. */
@Composable
fun GameOrdersTab(id: String) {
    val g = GAMES_ORDERS.getValue(id)
    var confirm by remember { mutableStateOf(false) }
    if (!ADMIN_PREVIEW) {
        Column(Modifier.fillMaxWidth().padding(vertical = 64.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            T(g.emoji, 48f, 400, Th.OnSurface, Modifier.padding(bottom = 12.dp))
            T(g.empty, 18f, 700, Th.OnSurface, align = TextAlign.Center)
            T(g.sub, 12f, 400, Th.OnSurfaceMuted, Modifier.padding(top = 8.dp), align = TextAlign.Center)
        }
        return
    }
    val card = RoundedCornerShape(16.dp)
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.size(8.dp).background(c(g.price), CircleShape))
            T((if (id == "freefire") "💎 " else "") + "1 " + g.count, 14f, 700, Th.OnSurface)
        }
        Column(Modifier.fillMaxWidth().background(Color.White, card).border(2.dp, c(g.border), card).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(Modifier.weight(1f)) {
                    T("—", 14f, 900, c(g.title))
                    T("@— • طلب #— • —", 10f, 400, Color(0xFF8A5C73))
                    if (id == "freefire") {
                        for ((label, color) in listOf("اسم اللاعب" to 0xEC4899L, "الايدي" to 0xD97706L)) {
                            Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                T(label, 10f, 700, c(color))
                                T("—", 11f, 900, c(g.title))
                            }
                        }
                    } else {
                        Row(Modifier.padding(top = 8.dp).border(1.dp, c(g.border), RoundedCornerShape(12.dp)).padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Lucide("trophy", 14.dp, c(g.price))
                            Column {
                                T("—", 11f, 900, c(g.title))
                                T(g.idLabel, 9f, 400, c(g.price))
                            }
                        }
                    }
                }
                Column(horizontalAlignment = Alignment.End) {
                    T("— ج.س", 18f, 900, c(g.price))
                    T("ج.س", 9f, 700, Color(0xFF8A5C73))
                    T("⏳ انتظار", 9f, 700, Color(0xFF92400E), Modifier.padding(top = 4.dp).background(Color(0xFFFEF3C7), CircleShape).padding(horizontal = 8.dp, vertical = 2.dp))
                }
            }
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Action("🔄 بدء التنفيذ", 0xFF2563EB) {}
                Action("✅ تم الشحن", 0xFF059669) {}
                Action("❌ رفض + استرداد", 0xFFE11D48) { confirm = true }
                Action("حذف", 0xFFF4F4F5, Color(0xFF3F3F46)) {}
            }
        }
    }
    if (confirm) Dialog(onDismissRequest = { confirm = false }) {
        Column(Modifier.fillMaxWidth().background(Color.White, RoundedCornerShape(24.dp)).padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            T("⚠️", 30f, 400, Color.Black, Modifier.padding(bottom = 8.dp))
            T("تأكيد الرفض", 16f, 900, Color(0xFF1F2937), Modifier.padding(bottom = 4.dp))
            T("—", 14f, 400, Color(0xFF4B5563), Modifier.padding(bottom = 4.dp))
            Column(Modifier.fillMaxWidth().border(1.dp, Color(0xFFFECDD3), RoundedCornerShape(12.dp)).padding(horizontal = 16.dp, vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                T("سيُستردّ للزبون فوراً 💎", 12f, 700, Color(0xFFE11D48))
                T("— ج.س", 20f, 900, Color(0xFFBE123C))
            }
            T("سيصل للزبون إشعار: «الخدمة غير متوفرة — تم استرداد المبلغ»", 11f, 400, Color(0xFF6B7280), Modifier.padding(top = 4.dp, bottom = 16.dp), align = TextAlign.Center)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Action("تأكيد الرفض", 0xFFE11D48, modifier = Modifier.weight(1f)) { confirm = false }
                Action("إلغاء", 0xFFF4F4F5, Color(0xFF3F3F46), Modifier.weight(1f)) { confirm = false }
            }
        }
    }
}

@Composable
private fun Action(label: String, bg: Long, fg: Color = Color.White, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(modifier.pressable(0.95f, onClick).background(Color(bg), RoundedCornerShape(12.dp)).padding(horizontal = 12.dp, vertical = 8.dp), contentAlignment = Alignment.Center) {
        T(label, 11f, 700, fg, maxLines = 1)
    }
}
