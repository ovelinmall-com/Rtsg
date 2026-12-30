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
private val R8 = RoundedCornerShape(8.dp)
private val R12 = RoundedCornerShape(12.dp)
private val R16 = RoundedCornerShape(16.dp)

/** admin-analytics.tsx bar chart with zero data */
@Composable
fun AdminZeroBars(days: Int, height: Int) = Row(Modifier.fillMaxWidth().height(height.dp), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
    repeat(days) { Box(Modifier.weight(1f).height(2.dp).background(c(0xF9A8D4), RoundedCornerShape(1.dp))) }
}

/** system-alerts-tab.tsx alert article (preview) */
@Composable
fun AdminAlertRow() {
    Row(Modifier.fillMaxWidth().background(cssGrad(GDir.L, Color.White, c(0xFFF8F9)), R16).border(1.dp, c(0xFFE4E6), R16).padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(Modifier.size(40.dp).background(Color.White, R12).border(1.dp, c(0xFFE4E6), R12), contentAlignment = Alignment.Center) { Lucide("bell-ring", 18.dp, c(0xE11D48)) }
        Column(Modifier.weight(1f)) {
            T("—", 16f, 900, c(0x0F172A))
            T("—", 11f, 500, c(0x64748B))
            T("—", 14f, 400, c(0x334155), Modifier.padding(top = 4.dp), lh = 1.71f)
        }
        Box(Modifier.size(36.dp).background(Color.White, R12).border(1.dp, c(0xFFE4E6), R12), contentAlignment = Alignment.Center) { Lucide("trash-2", 16.dp, c(0xE11D48)) }
    }
}

/** NotifyTab trace results (preview) */
@Composable
fun AdminTraceResult() = Column(Modifier.fillMaxWidth().background(Color.White, R12).border(1.dp, c(0xE5E7EB), R12).padding(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
    T("نتائج التتبع لحسابك:", 10f, 700, c(0x374151))
    Channel("📲 OneSignal (APK)", "Player IDs في DB:", 0xFFF7ED, 0xFFEDD5, 0x9A3412)
    Channel("🔥 FCM (متصفح Chrome)", "Tokens في DB:", 0xEFF6FF, 0xDBEAFE, 0x1E40AF)
}

@Composable
private fun Channel(title: String, label: String, bg: Long, line: Long, fg: Long) = Column(Modifier.fillMaxWidth().background(c(bg), R8).border(1.dp, c(line), R8).padding(8.dp)) {
    T(title, 10f, 700, c(fg))
    Row { T(label, 10f, 400, c(0x374151), Modifier.weight(1f)); T("—", 10f, 700, c(0x374151)) }
}

/** DbUsageTab last purge line (preview) */
@Composable
fun AdminPurgeResult() = T("آخر تفريغ: — — حُذف —، وبقي — طلب.", 10f, 400, c(0x9F1239), Modifier.padding(top = 12.dp).fillMaxWidth().background(c(0xFFF1F2), R12).padding(horizontal = 12.dp, vertical = 8.dp))
