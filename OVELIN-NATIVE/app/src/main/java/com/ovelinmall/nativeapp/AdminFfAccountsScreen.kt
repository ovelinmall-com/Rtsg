package com.ovelinmall.nativeapp

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.*
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties

private fun c(v: Long) = Color(0xFF000000 or v)
private val PRIMARY = Color(0xFFFF0066) // --color-primary: hsl(336 100% 50%)
private val r12 = RoundedCornerShape(12.dp)

/** pages/admin/freefire-accounts.tsx (locked on the site by GAME_SERVICES_ENABLED = false). UI only. */
@Composable
fun AdminFfAccountsScreen(onNavigate: (String) -> Unit) {
    var form by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().background(c(0xF9FAFB))) {
        Column(Modifier.fillMaxWidth().background(cssGrad(GDir.R, PRIMARY, c(0xEC4899))).padding(start = 16.dp, end = 16.dp, top = 40.dp, bottom = 20.dp)) {
            Row(Modifier.clickable { onNavigate("/admin") }.padding(bottom = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Lucide("arrow-right", 16.dp, Color.White.copy(alpha = 0.8f))
                T("لوحة التحكم", 14f, 400, Color.White.copy(alpha = 0.8f))
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                T("حسابات Free Fire", 20f, 900, Color.White, Modifier.weight(1f))
                Box(Modifier.pressable { form = true }.background(Color.White, RoundedCornerShape(50)).padding(horizontal = 16.dp, vertical = 8.dp)) {
                    T("+ إضافة حساب", 14f, 700, PRIMARY)
                }
            }
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp)) {
            AdminFfMarketPanels(onNavigate)
        }
    }
}

@Composable
private fun AccountRow(onEdit: () -> Unit) {
    val r16 = RoundedCornerShape(16.dp)
    Row(Modifier.fillMaxWidth().background(Color.White, r16).border(1.dp, c(0xF3F4F6), r16).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(Modifier.size(64.dp).background(c(0xFDF2F8), r12), contentAlignment = Alignment.Center) { Lucide("image-plus", 24.dp, PRIMARY.copy(alpha = 0.4f)) }
        Column(Modifier.weight(1f)) {
            T("—", 16f, 700, c(0x111827), maxLines = 1)
            T("— ج.س", 14f, 600, PRIMARY)
            T("متوفر", 12f, 700, c(0x15803D), Modifier.padding(top = 2.dp).background(c(0xDCFCE7), RoundedCornerShape(50)).padding(horizontal = 8.dp, vertical = 2.dp))
        }
        Box(Modifier.clickable(onClick = onEdit).background(c(0xEFF6FF), r12).padding(8.dp)) { Lucide("edit-3", 16.dp, c(0x2563EB)) }
        Box(Modifier.background(c(0xFEF2F2), r12).padding(8.dp)) { Lucide("trash-2", 16.dp, c(0xEF4444)) }
    }
}

@Composable
private fun AccountForm(onClose: () -> Unit) {
    val v = remember { mutableStateMapOf<String, String>() }
    var status by remember { mutableStateOf("متوفر") }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row {
            T("إضافة حساب جديد", 18f, 900, c(0x111827), Modifier.weight(1f))
            Box(Modifier.clickable(onClick = onClose).padding(4.dp)) { Lucide("x", 20.dp, c(0x6B7280)) }
        }
        Section("📸 صور الحساب")
        Row(
            Modifier.fillMaxWidth().background(c(0xFDF2F8).copy(alpha = 0.5f), r12).drawBehind {
                drawRoundRect(c(0xFBCFE8), cornerRadius = CornerRadius(12.dp.toPx()),
                    style = Stroke(2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx()))))
            }.padding(vertical = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically
        ) {
            Lucide("camera", 20.dp, PRIMARY)
            T("أضف صور الحساب", 14f, 700, PRIMARY)
        }
        Section("📋 المعلومات الأساسية")
        Field("اسم الحساب *", v, "مثال: حساب ماسي نادر")
        Field("السعر (ج.س) *", v, number = true)
        T("الحالة", 12f, 700, c(0x6B7280))
        var menu by remember { mutableStateOf(false) }
        Box {
            Row(Modifier.fillMaxWidth().clickable { menu = true }.background(Color.White, r12).border(1.dp, c(0xE5E7EB), r12).padding(horizontal = 12.dp, vertical = 10.dp)) {
                T(status, 14f, 400, c(0x111827), Modifier.weight(1f))
                Lucide("chevron-down", 16.dp, c(0x6B7280))
            }
            if (menu) Popup(onDismissRequest = { menu = false }, properties = PopupProperties(focusable = true)) {
                Column(Modifier.width(220.dp).background(Color.White, r12).border(1.dp, c(0xE5E7EB), r12)) {
                    for (s in listOf("متوفر", "محجوز", "مباع")) T(s, 14f, 400, c(0x111827), Modifier.fillMaxWidth().clickable { status = s; menu = false }.padding(12.dp))
                }
            }
        }
        Section("🏆 إحصائيات الحساب")
        for ((a, b) in listOf("المستوى" to "أسلحة Evo", "عدد السكنات" to "عدد الشخصيات", "الرتبة" to "السيرفر")) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                val numeric = a != "الرتبة"
                Box(Modifier.weight(1f)) { Field(a, v, number = numeric) }
                Box(Modifier.weight(1f)) { Field(b, v, number = numeric) }
            }
        }
        Section("📝 وصف ومميزات")
        Field("وصف الحساب", v, "وصف مختصر عن الحساب...", lines = 3)
        Field("المميزات (كل ميزة في سطر)", v, "بدون قفل جهاز\nحساب قديم وموثوق\nتسليم فوري", lines = 4)
        Field("الترتيب (رقم أقل = يظهر أولاً)", v, number = true)
        Box(Modifier.fillMaxWidth().background(PRIMARY, r12).padding(vertical = 14.dp), contentAlignment = Alignment.Center) { T("إضافة الحساب", 14f, 900, Color.White) }
    }
}

@Composable
private fun Section(title: String) = T(title, 14f, 900, c(0x1F2937), Modifier.padding(top = 8.dp))

@Composable
private fun Field(label: String, values: MutableMap<String, String>, hint: String = "", number: Boolean = false, lines: Int = 1) {
    val value = values[label] ?: ""
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        T(label, 12f, 700, c(0x6B7280))
        BasicTextField(value, { values[label] = it }, Modifier.fillMaxWidth(), singleLine = lines == 1, minLines = lines,
            keyboardOptions = KeyboardOptions(keyboardType = if (number) KeyboardType.Number else KeyboardType.Text),
            textStyle = tstyle(14f, 400, c(0x111827), 1.4f, TextAlign.Start, 0f, false, null, null),
            decorationBox = { f ->
                Box(Modifier.background(Color.White, r12).border(1.dp, c(0xE5E7EB), r12).padding(horizontal = 12.dp, vertical = 10.dp)) {
                    if (value.isEmpty()) T(hint, 14f, 400, c(0x9CA3AF))
                    f()
                }
            })
    }
}


/** the 10 offer squares: upload fee (0 = free) and how many accounts each one holds. SERVER: PUT /api/admin/ff-market/slots */
@Composable
private fun OffersPanel(game: String) {
    val r16 = RoundedCornerShape(16.dp)
    Column(Modifier.fillMaxWidth().background(Color.White, r16).border(1.dp, c(0xF3F4F6), r16).padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        T("مربعات العروض (10) — ${FFMarket.gameName(game)}", 14f, 900, c(0x1F2937))
        T("سعر الرفع يُخصم من محفظة العميل (0 = مجاني). المربع 1 يعرض حساباته بالتبديل كل ثانيتين.", 11f, 400, c(0x6B7280), lh = 1.5f)
        for (sl in FFMarket.slotsOf(game)) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            T("${sl.index}", 13f, 900, Color.White, Modifier.size(28.dp).background(PRIMARY, RoundedCornerShape(8.dp)).wrapContentSize(Alignment.Center))
            SlotNum("$game-${sl.index}-p", "السعر", Sdg.editText(sl.price), Modifier.weight(1f)) { sl.price = Sdg.toUsd(it.toDoubleOrNull() ?: 0.0) }
            SlotNum("$game-${sl.index}-c", "عدد الحسابات", sl.capacity.toString(), Modifier.weight(1f)) { sl.capacity = it.filter(Char::isDigit).toIntOrNull() ?: 0 }
        }
    }
}

@Composable
private fun SlotNum(id: String, label: String, value: String, modifier: Modifier, onChange: (String) -> Unit) {
    var text by remember(id) { mutableStateOf(value) }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        T(label, 10f, 700, c(0x6B7280))
        BasicTextField(text, { text = it; onChange(it) }, Modifier.fillMaxWidth(), singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            textStyle = tstyle(14f, 600, c(0x111827), 1.4f, TextAlign.Start, 0f, false, null, null),
            decorationBox = { f -> Box(Modifier.background(c(0xF9FAFB), r12).border(1.dp, c(0xE5E7EB), r12).padding(horizontal = 10.dp, vertical = 7.dp)) { f() } })
    }
}

/** purchase chats, one "مراسلة حسابات <اللعبة>" button per game; each opens that game's chats, "مراسلة" joins as الدعم الفني */
@Composable
private fun ChatsPanel(onNavigate: (String) -> Unit) {
    val r16 = RoundedCornerShape(16.dp)
    var open by remember { mutableStateOf<String?>(null) }
    Column(Modifier.fillMaxWidth().padding(top = 12.dp).background(Color.White, r16).border(1.dp, c(0xF3F4F6), r16).padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        T("محادثات الشراء", 14f, 900, c(0x1F2937))
        for (g in FFMarket.gameKeys()) {
            val list = FFMarket.threads.filter { it.game == g && it.type == "acct" }
            val unread = list.sumOf { FFMarket.unread(it, 0, true) }
            val isOpen = open == g
            Row(Modifier.fillMaxWidth().pressable(0.98f) { open = if (isOpen) null else g }.background(if (isOpen) c(0xFDF2F8) else c(0xF9FAFB), r12).padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Lucide("message-square", 16.dp, PRIMARY)
                T("مراسلة حسابات ${FFMarket.gameName(g)}", 13f, 800, c(0x111827), Modifier.weight(1f), maxLines = 1)
                if (unread > 0) T("$unread", 11f, 800, Color.White, Modifier.background(PRIMARY, RoundedCornerShape(50)).padding(horizontal = 7.dp, vertical = 2.dp))
                T("${list.size}", 12f, 700, c(0x6B7280))
                Lucide("chevron-down", 16.dp, c(0x6B7280))
            }
            if (isOpen) {
                if (list.isEmpty()) T("لا توجد محادثات في هذه اللعبة", 12f, 400, c(0x9CA3AF), Modifier.padding(start = 12.dp))
                for (t in list) Row(Modifier.padding(start = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Column(Modifier.weight(1f)) {
                        T(t.accountName, 14f, 700, c(0x111827), maxLines = 1)
                        T("${t.buyerName} ⇄ ${t.sellerName}" + if (t.sold) " · مباع" else "", 11f, 400, c(0x6B7280), maxLines = 1)
                    }
                    T("مراسلة", 12f, 800, Color.White, Modifier.pressable { FFMarket.joinSupport(t); onNavigate("/admin/ff-chat/${t.id}") }.background(PRIMARY, RoundedCornerShape(50)).padding(horizontal = 14.dp, vertical = 7.dp))
                }
            }
        }
    }
}

/** uploads from customers wait here; nothing is listed before the admin approves */
@Composable
private fun ApprovalPanel() {
    val pend = FFMarket.pending()
    if (pend.isEmpty()) return
    val r16 = RoundedCornerShape(16.dp)
    Column(Modifier.fillMaxWidth().padding(bottom = 8.dp).background(c(0xFFFBEB), r16).border(1.dp, c(0xFDE68A), r16).padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            T("بانتظار الموافقة", 14f, 900, c(0x92400E))
            T("${pend.size}", 11f, 800, Color.White, Modifier.background(c(0xF59E0B), RoundedCornerShape(50)).padding(horizontal = 8.dp, vertical = 2.dp))
        }
        for (a in pend) Row(Modifier.fillMaxWidth().background(Color.White, r12).padding(10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(Modifier.size(52.dp).clip(r12).background(c(0xFDF2F8))) {
                a.images.firstOrNull()?.let { coil.compose.AsyncImage(it, a.name, Modifier.fillMaxSize(), contentScale = androidx.compose.ui.layout.ContentScale.Crop) }
            }
            Column(Modifier.weight(1f)) {
                T(a.name, 14f, 800, c(0x111827), maxLines = 1)
                T("${FFMarket.gameName(a.game)} · ${fmtMoney(a.price)} ج.س · مربع ${a.slot}", 11f, 600, PRIMARY, maxLines = 1)
                T("من: ${a.ownerName}" + if (a.fee > 0) " · رسوم ${fmtMoney(a.fee)}" else "", 11f, 400, c(0x6B7280), maxLines = 1)
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                T("موافقة", 12f, 800, Color.White, Modifier.pressable(0.95f) { FFMarket.approve(a) }.background(c(0x16A34A), RoundedCornerShape(50)).padding(horizontal = 12.dp, vertical = 6.dp), align = TextAlign.Center)
                T("رفض", 12f, 800, Color.White, Modifier.pressable(0.95f) { FFMarket.reject(a) }.background(c(0xDC2626), RoundedCornerShape(50)).padding(horizontal = 12.dp, vertical = 6.dp), align = TextAlign.Center)
            }
        }
    }
}

@Composable
private fun MarketRow(acc: MarketAccount) {
    val r16 = RoundedCornerShape(16.dp)
    Row(Modifier.fillMaxWidth().background(Color.White, r16).border(1.dp, c(0xF3F4F6), r16).padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(Modifier.weight(1f)) {
            T(acc.name, 15f, 700, c(0x111827), maxLines = 1)
            T("${FFMarket.gameName(acc.game)} · ${fmtMoney(acc.price)} ج.س · مربع ${acc.slot} · ${acc.ownerName}", 12f, 600, PRIMARY, maxLines = 1)
            T(if (!acc.approved) "بانتظار الموافقة" else when (acc.status) { "reserved" -> "محجوز"; "sold" -> "مباع"; else -> "متوفر" }, 12f, 700, c(0x15803D), Modifier.padding(top = 2.dp).background(c(0xDCFCE7), RoundedCornerShape(50)).padding(horizontal = 8.dp, vertical = 2.dp))
        }
        Box(Modifier.clickable { FFMarket.accounts.remove(acc) }.background(c(0xFEF2F2), r12).padding(8.dp)) { Lucide("trash-2", 16.dp, c(0xEF4444)) }
    }
}


/** market panels shown on top of the live admin page: game picker, upload form, offer squares, purchase chats, listed accounts */
@Composable
fun AdminFfMarketPanels(onNavigate: (String) -> Unit) {
    var form by remember { mutableStateOf(false) }
    var game by remember { mutableStateOf("free-fire") }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        if (form) FFUploadForm(game, true, { form = false }, { form = false })
        else {
            ApprovalPanel()
            T("اللعبة", 12f, 700, c(0x6B7280))
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                for (g in FFMarket.gameKeys()) {
                    val sel = g == game
                    T(FFMarket.gameName(g), 12f, 700, if (sel) Color.White else c(0x374151),
                        Modifier.pressable(0.95f) { game = g }.background(if (sel) PRIMARY else c(0xF3F4F6), RoundedCornerShape(50)).padding(horizontal = 12.dp, vertical = 6.dp), maxLines = 1)
                }
            }
            T("+ رفع حساب ${FFMarket.gameName(game)} (أدمن)", 14f, 800, Color.White, Modifier.fillMaxWidth().padding(top = 4.dp).pressable { form = true }.background(PRIMARY, r12).padding(vertical = 12.dp), align = TextAlign.Center)
            Spacer(Modifier.height(8.dp))
            OffersPanel(game)
            ChatsPanel(onNavigate)
            val mine = FFMarket.accounts.filter { it.game == game }
            if (mine.isNotEmpty()) {
                T("حسابات ${FFMarket.gameName(game)} المحلية", 14f, 900, c(0x1F2937), Modifier.padding(top = 12.dp, bottom = 4.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { for (acc in mine) MarketRow(acc) }
            }
        }
    }
}
