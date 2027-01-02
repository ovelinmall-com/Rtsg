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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

private val ADM_PINK = Color(0xFFFF0066)

/**
 * Admin: one button per platform with the price of every plan, and ONE shared "مراسلة" button for all platforms.
 * SERVER: PUT /api/admin/subs-market/plans {platform, planId, price}
 */
@Composable
fun AdminSubsMarketPanel(onNavigate: (String) -> Unit) {
    var open by remember { mutableStateOf<String?>(null) }
    val r12 = RoundedCornerShape(12.dp)
    val subThreads = FFMarket.threads.filter { it.type == "sub" }
    val unread = subThreads.sumOf { FFMarket.unread(it, 0, true) }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        T("💳 اشتراكات المنصات", 18f, 900, Color(0xFF111827))
        Row(
            Modifier.fillMaxWidth().pressable(0.98f) { onNavigate("/admin/sub-chats") }.background(ADM_PINK, r12).padding(horizontal = 14.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Lucide("message-square", 18.dp, Color.White)
            T("مراسلة (كل المنصات)", 14f, 900, Color.White, Modifier.weight(1f))
            if (unread > 0) T("$unread", 11f, 800, ADM_PINK, Modifier.background(Color.White, CircleShape).padding(horizontal = 8.dp, vertical = 2.dp))
            T("${subThreads.size} محادثة", 11f, 700, Color.White.copy(alpha = 0.9f))
        }
        T("اضغط على المنصة لتعديل سعر كل خطة (السعر المبدئي = السعر الرسمي)", 11f, 400, Color(0xFF6B7280))
        for (row in SubCatalog.platforms.chunked(2)) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (p in row) {
                val sel = open == p.slug
                T(p.name, 13f, 800, if (sel) Color.White else Color(0xFF374151),
                    Modifier.weight(1f).pressable(0.97f) { open = if (sel) null else p.slug }.background(if (sel) ADM_PINK else Color.White, r12)
                        .border(1.dp, if (sel) ADM_PINK else Color(0xFFE5E7EB), r12).padding(vertical = 11.dp),
                    align = TextAlign.Center, maxLines = 1)
            }
            if (row.size == 1) Spacer(Modifier.weight(1f))
        }
        SubCatalog.get(open ?: "")?.let { p ->
            Column(Modifier.fillMaxWidth().background(Color.White, r12).border(1.dp, Color(0xFFF3F4F6), r12).padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                T("خطط ${p.name}", 14f, 900, Color(0xFF1F2937))
                for (pl in p.plans) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Column(Modifier.weight(1f)) {
                        T(pl.label, 13f, 700, Color(0xFF111827), maxLines = 1)
                        T("الرسمي: " + Sdg.withUnit(pl.official) + " • " + (if (pl.months == 1) "شهر" else "${pl.months} شهر"), 10f, 400, Color(0xFF6B7280), maxLines = 1)
                    }
                    PriceField("${p.slug}-${pl.id}", Sdg.editText(pl.price), Modifier.width(96.dp)) { pl.price = it.toDoubleOrNull()?.let { v -> Sdg.toUsd(v) } ?: pl.price }
                }
                T(p.officialUrl, 10f, 400, Color(0xFF3B82F6), maxLines = 1)
            }
        }
    }
}

@Composable
private fun PriceField(id: String, value: String, modifier: Modifier, onChange: (String) -> Unit) {
    var text by remember(id) { mutableStateOf(value) }
    val r = RoundedCornerShape(10.dp)
    BasicTextField(text, { text = it; onChange(it) }, modifier, singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        textStyle = tstyle(14f, 700, Color(0xFF111827), 1.4f, TextAlign.Center, 0f, false, null, null),
        decorationBox = { f -> Box(Modifier.background(Color(0xFFF9FAFB), r).border(1.dp, Color(0xFFE5E7EB), r).padding(horizontal = 10.dp, vertical = 8.dp), contentAlignment = Alignment.Center) { f() } })
}
