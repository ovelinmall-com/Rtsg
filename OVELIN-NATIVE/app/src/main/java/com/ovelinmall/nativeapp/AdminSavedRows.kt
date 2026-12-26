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
private val Muted = Color(0xFF8A5C73)
private val R12 = RoundedCornerShape(12.dp)

@Composable
private fun IconBtn(icon: String) = Box(Modifier.background(Color.White, R12).padding(8.dp)) { Lucide(icon, 14.dp, c(0xBE185D)) }

@Composable
private fun RowCard(content: @Composable RowScope.() -> Unit) {
    val r = RoundedCornerShape(16.dp)
    Row(Modifier.fillMaxWidth().background(Color.White, r).border(2.dp, Color(0x8CC8C8C8), r).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp), content = content)
}

/** saved-item rows of dashboard.tsx (preview values) */
@Composable
fun AdminSavedRow(id: String) {
    when (id) {
        "faq" -> RowCard {
            Column(Modifier.weight(1f)) {
                T("—", 12f, 700, c(0x831843))
                T("—", 10f, 400, Muted, Modifier.padding(top = 4.dp), maxLines = 2)
                T("— • نشط", 10f, 400, c(0xDB2777), Modifier.padding(top = 4.dp))
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) { IconBtn("edit-3"); IconBtn("trash-2") }
        }
        "achievements" -> RowCard {
            T("🏆", 24f, 400, Color.Black)
            Column(Modifier.weight(1f)) {
                T("— #—", 12f, 700, c(0x831843), maxLines = 1)
                T("—", 10f, 400, Muted, maxLines = 1)
                T("+— نقطة • نشط", 10f, 400, c(0xDB2777), Modifier.padding(top = 2.dp))
            }
            IconBtn("trash-2")
        }
        "travel" -> RowCard {
            Box(Modifier.size(48.dp).background(cssGrad(GDir.BR, c(0xFCE7F3), c(0xFFE4E6)), R12), contentAlignment = Alignment.Center) { Lucide("plane", 20.dp, c(0xEC4899)) }
            Column(Modifier.weight(1f)) {
                T("— • —", 12f, 700, c(0x831843), maxLines = 1)
                T("$— USD • — نقطة • — أيام", 10f, 400, Muted)
            }
            IconBtn("trash-2")
        }
        "prizes" -> Column(Modifier.fillMaxWidth().background(cssGrad(GDir.BR, c(0xFBBF24), c(0xEC4899)), RoundedCornerShape(16.dp)).padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                T("—", 14f, 700, Color.White, Modifier.weight(1f))
                T("$— USD", 12f, 400, Color.White.copy(alpha = 0.9f))
            }
            T("🎁 — • ينتهي —", 11f, 400, Color.White.copy(alpha = 0.9f), Modifier.padding(top = 4.dp))
            T("الحالة: —", 10f, 400, Color.White.copy(alpha = 0.8f), Modifier.padding(top = 4.dp))
            Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Row(Modifier.weight(1f).background(Color.White.copy(alpha = 0.25f), R12).padding(vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically) {
                    Lucide("trophy", 12.dp, Color.White)
                    T("اختر الفائز", 11f, 700, Color.White)
                }
                Box(Modifier.background(Color.White.copy(alpha = 0.2f), R12).padding(horizontal = 12.dp, vertical = 8.dp)) { Lucide("trash-2", 12.dp, Color.White) }
            }
        }
    }
}
