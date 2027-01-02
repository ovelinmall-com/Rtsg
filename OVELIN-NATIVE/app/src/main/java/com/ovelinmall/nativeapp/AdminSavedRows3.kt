package com.ovelinmall.nativeapp

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties

private fun c(v: Long) = Color(0xFF000000 or v)
private val Zinc = Color(0xFF71717A)
private val Ink = Color(0xFF18181B)
private val R12 = RoundedCornerShape(12.dp)
private val R16 = RoundedCornerShape(16.dp)
private val Full = RoundedCornerShape(50)

private fun Modifier.list(r: RoundedCornerShape = R12) = padding(horizontal = 16.dp, vertical = 4.dp).fillMaxWidth().background(Color.White, r).padding(12.dp)

@Composable
private fun Chip(text: String, fg: Color, bg: Color, onClick: () -> Unit = {}) =
    T(text, 10f, 400, fg, Modifier.clickable(onClick = onClick).background(bg, RoundedCornerShape(4.dp)).padding(horizontal = 8.dp, vertical = 4.dp))

/** flash-sales.tsx row (preview) */
@Composable
fun AdminFlashRow() {
    var active by remember { mutableStateOf(true) }
    Row(Modifier.list(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            T("—", 12f, 700, Ink)
            T("خصم —% · ينتهي —", 12f, 400, Zinc)
            T(if (active) "نشط" else "منتهي", 12f, 400, c(if (active) 0x15803D else 0x52525B),
                Modifier.padding(top = 4.dp).background(c(if (active) 0xDCFCE7 else 0xF4F4F5), Full).padding(horizontal = 8.dp, vertical = 2.dp))
        }
        if (active) T("إيقاف", 12f, 400, c(0xEF4444), Modifier.clickable { active = false })
    }
}

/** abtests.tsx row (preview) */
@Composable
fun AdminAbRow() = Column(Modifier.list(R16)) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        T("—", 14f, 700, Ink)
        T("نشط", 10f, 400, c(0x15803D), Modifier.background(c(0xDCFCE7), Full).padding(horizontal = 8.dp, vertical = 2.dp))
    }
    T("—", 12f, 400, Zinc, Modifier.padding(bottom = 8.dp))
    for (variant in listOf("A", "B")) Row(Modifier.padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        T(variant, 12f, 700, Ink, Modifier.width(48.dp))
        Box(Modifier.weight(1f).height(16.dp).background(c(0xF4F4F5), Full))
        T("0 (0%)", 12f, 400, Ink)
    }
}

/** spin.tsx prize row (preview) */
@Composable
fun AdminSpinRow() {
    var active by remember { mutableStateOf(true) }
    Row(Modifier.list(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(Modifier.size(16.dp).background(c(0xEC4899), Full))
        Column(Modifier.weight(1f)) {
            T("—", 12f, 700, Ink)
            T("— · قيمة — · وزن —", 12f, 400, Zinc)
        }
        Chip(if (active) "نشط" else "موقف", if (active) Color.White else Ink, c(if (active) 0x22C55E else 0xD4D4D8)) { active = !active }
        T("حذف", 12f, 400, c(0xEF4444))
    }
}

/** fraud.tsx alert (preview) */
@Composable
fun AdminFraudRow() {
    var solved by remember { mutableStateOf(false) }
    Row(Modifier.padding(horizontal = 16.dp, vertical = 4.dp).fillMaxWidth().background(c(if (solved) 0xFAFAFA else 0xFEF2F2), R12)
        .border(1.dp, c(if (solved) 0xE4E4E7 else 0xFECACA), R12).padding(12.dp)) {
        Column(Modifier.weight(1f)) {
            T("⚠️⚠️⚠️ —", 12f, 700, Ink)
            T("@— · IP —", 12f, 400, c(0x52525B), Modifier.padding(top = 2.dp))
            T("—", 12f, 400, Zinc, Modifier.padding(top = 4.dp))
            T("—", 10f, 400, c(0xA1A1AA), Modifier.padding(top = 4.dp))
        }
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            if (solved) T("✓ تم", 12f, 400, c(0x16A34A)) else {
                Chip("حل", Color.White, c(0x22C55E)) { solved = true }
                Chip("حظر", Color.White, c(0xEF4444))
            }
        }
    }
}

/** profits.tsx result card (preview, profit state) */
@Composable
fun AdminProfitResult() {
    val card = RoundedCornerShape(20.dp)
    Column(Modifier.fillMaxWidth().background(c(0x14101C), card).border(1.dp, Color(0x50F4C842), card).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        T("📅 من — → —", 11f, 400, Color.White.copy(alpha = 0.19f))
        T("الربح الإجمالي من الطلبات", 11f, 400, Color.White.copy(alpha = 0.25f))
        T("— ج.س", 28f, 900, c(0xF4C842))
        Row(Modifier.fillMaxWidth().background(Color.White.copy(alpha = 0.03f), RoundedCornerShape(10.dp)).padding(horizontal = 14.dp, vertical = 8.dp)) {
            T("🤝 خصم إحالات (— إحالة)", 12f, 400, Color.White.copy(alpha = 0.31f), Modifier.weight(1f))
            T("— ج.س", 12f, 700, c(0xF87171))
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0x20F4C842)))
        T("✅ صافي الربح", 12f, 700, c(0x86EFAC))
        T("+— ج.س", 44f, 900, c(0x22C55E))
        T("— طلب منفّذ", 11f, 400, Color.White.copy(alpha = 0.25f))
    }
}
