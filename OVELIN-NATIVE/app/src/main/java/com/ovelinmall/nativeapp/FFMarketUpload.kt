package com.ovelinmall.nativeapp

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import kotlinx.coroutines.launch

private val MPINK = Color(0xFFFF0066)
private val MPINK2 = Color(0xFFEC4899)
private val INK = Color(0xFF111827)
private val MUTED = Color(0xFF6B7280)
private val LINE = Color(0xFFE5E7EB)
private val r12 = RoundedCornerShape(12.dp)

/** Customer page "رفع حساب": same form as the admin's upload page, plus the offer squares and the wallet fee. */
@Composable
fun FFUploadScreen(game: String, onNavigate: (String) -> Unit) {
    if (Session.user == null) { LoginScreen(onNavigate); return }
    Column(Modifier.fillMaxSize().background(Color(0xFFF9FAFB))) {
        Column(Modifier.fillMaxWidth().background(cssGrad(GDir.R, MPINK, MPINK2)).padding(start = 16.dp, end = 16.dp, top = 40.dp, bottom = 20.dp)) {
            Row(Modifier.clickable { onNavigate("/accounts/$game") }.padding(bottom = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Lucide("arrow-right", 16.dp, Color.White.copy(alpha = 0.8f))
                T("حسابات ${FFMarket.gameName(game)}", 14f, 400, Color.White.copy(alpha = 0.8f))
            }
            T("رفع حساب", 20f, 900, Color.White)
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp)) {
            FFUploadForm(game, false, { onNavigate("/accounts/$game") }, { onNavigate("/accounts/$game") })
            Spacer(Modifier.height(96.dp))
        }
    }
}

/** Shared by the customer page and the admin page. */
@Composable
fun FFUploadForm(game: String, admin: Boolean, onDone: () -> Unit, onClose: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val v = remember { mutableStateMapOf<String, String>() }
    val images = remember { mutableStateListOf<String>() }
    var slot by remember { mutableStateOf(0) }
    var busy by remember { mutableStateOf(false) }
    val balance by produceState<Double?>(null, FFMarket.localSpent) { value = if (admin) 0.0 else FFMarket.balance() }
    LaunchedEffect(Unit) { if (slot == 0) slot = (1..SLOT_COUNT).firstOrNull { FFMarket.freeIn(game, it) > 0 } ?: 1 }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetMultipleContents()) { uris ->
        for (u in uris) copyToCache(ctx, u, "acc")?.let { images.add(it) }
    }
    val fee = if (admin || slot == 0) 0.0 else FFMarket.slotsOf(game)[slot - 1].price

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row {
            T(if (admin) "إضافة حساب جديد" else "رفع حساب للبيع", 18f, 900, INK, Modifier.weight(1f))
            Box(Modifier.clickable(onClick = onClose).padding(4.dp)) { Lucide("x", 20.dp, MUTED) }
        }
        MSection("📸 صور الحساب")
        Row(
            Modifier.fillMaxWidth().clickable { picker.launch("image/*") }.background(Color(0xFFFDF2F8).copy(alpha = 0.5f), r12).drawBehind {
                drawRoundRect(Color(0xFFFBCFE8), cornerRadius = CornerRadius(12.dp.toPx()),
                    style = Stroke(2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx()))))
            }.padding(vertical = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically
        ) {
            Lucide("camera", 20.dp, MPINK)
            T(if (images.isEmpty()) "أضف صور الحساب" else "إضافة المزيد (${images.size})", 14f, 700, MPINK)
        }
        if (images.isNotEmpty()) Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for ((i, p) in images.withIndex()) Box(Modifier.size(84.dp)) {
                AsyncImage(p, null, Modifier.fillMaxSize().clip(r12), contentScale = ContentScale.Crop)
                if (i == 0) T("الغلاف", 10f, 700, Color.White, Modifier.align(Alignment.BottomStart).padding(4.dp).background(MPINK, CircleShape).padding(horizontal = 6.dp, vertical = 1.dp))
                Box(Modifier.align(Alignment.TopEnd).padding(3.dp).clickable { images.remove(p) }.background(Color(0xCC000000), CircleShape).padding(4.dp)) { Lucide("x", 12.dp, Color.White) }
            }
        }
        MSection("📋 المعلومات الأساسية")
        MField("اسم الحساب *", v, "مثال: حساب ماسي نادر")
        MField("سعر الحساب (ج.س) *", v, number = true)
        MSection("🏆 إحصائيات الحساب")
        for ((a, b) in listOf("المستوى" to "أسلحة Evo", "عدد السكنات" to "عدد الشخصيات", "الرتبة" to "السيرفر")) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                val numeric = a != "الرتبة"
                Box(Modifier.weight(1f)) { MField(a, v, number = numeric) }
                Box(Modifier.weight(1f)) { MField(b, v, number = numeric) }
            }
        }
        MSection("📝 وصف ومميزات")
        MField("وصف الحساب", v, "وصف مختصر عن الحساب...", lines = 3)
        MField("المميزات (كل ميزة في سطر)", v, "بدون قفل جهاز\nحساب قديم وموثوق\nتسليم فوري", lines = 4)

        if (!admin) {
            MSection("⭐ اختر مربع العرض")
            T("كل مربع له سعر رفع خاص به، والمربع الأول يعرض حساباته متحركة كل ثانيتين. السعر صفر = رفع مجاني.", 12f, 400, MUTED, lh = 1.5f)
            for (row in (1..SLOT_COUNT).chunked(5)) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (i in row) SlotTile(game, i, slot == i, Modifier.weight(1f)) { slot = i }
            }
            Column(Modifier.fillMaxWidth().background(Color(0xFFFDF2F8), r12).border(1.dp, Color(0xFFFBCFE8), r12).padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row { T("رسوم الرفع", 13f, 600, INK, Modifier.weight(1f)); T(if (fee == 0.0) "مجاناً" else "${fmtMoney(fee)} $FEE_UNIT", 13f, 800, MPINK) }
                Row { T("رصيد محفظتك", 13f, 600, INK, Modifier.weight(1f)); T(balance?.let { "${fmtMoney(it)} $FEE_UNIT" } ?: "…", 13f, 800, INK) }
                if (balance != null && balance!! < fee) T("رصيدك لا يكفي لرسوم هذا المربع. اشحن المحفظة أو اختر مربعاً أرخص.", 12f, 600, Color(0xFFDC2626))
            }
        }
        Box(
            Modifier.fillMaxWidth().alpha(if (busy) 0.6f else 1f).pressable(0.97f) {
                if (busy) return@pressable
                busy = true
                scope.launch {
                    val stats = mapOf(
                        "level" to v["المستوى"].orEmpty(), "evo_weapons_count" to v["أسلحة Evo"].orEmpty(), "skins_count" to v["عدد السكنات"].orEmpty(),
                        "characters_count" to v["عدد الشخصيات"].orEmpty(), "rank" to v["الرتبة"].orEmpty(), "server" to v["السيرفر"].orEmpty()
                    )
                    val err = FFMarket.createListing(
                        game, if (slot == 0) 1 else slot, v["اسم الحساب *"].orEmpty(), Sdg.toUsd(v["سعر الحساب (ج.س) *"].orEmpty().toDoubleOrNull() ?: 0.0),
                        images.toList(), stats, v["وصف الحساب"].orEmpty(),
                        v["المميزات (كل ميزة في سطر)"].orEmpty().lines().map { it.trim() }.filter { it.isNotEmpty() }, admin
                    )
                    busy = false
                    if (err != null) Toast.makeText(ctx, err, Toast.LENGTH_LONG).show()
                    else { Toast.makeText(ctx, if (admin) "تم رفع الحساب" else "تم رفع الحساب وهو بانتظار موافقة الإدارة", Toast.LENGTH_LONG).show(); onDone() }
                }
            }.background(MPINK, r12).padding(vertical = 14.dp), contentAlignment = Alignment.Center
        ) { T(if (busy) "جارٍ الرفع…" else if (admin) "إضافة الحساب" else if (fee > 0.0) "رفع الحساب وخصم ${fmtMoney(fee)} $FEE_UNIT" else "رفع الحساب", 14f, 900, Color.White) }
    }
}

@Composable
private fun SlotTile(game: String, i: Int, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val s = FFMarket.slotsOf(game)[i - 1]
    val free = FFMarket.freeIn(game, i)
    val full = free <= 0
    val shape = RoundedCornerShape(14.dp)
    Column(
        modifier.aspectRatio(0.8f).alpha(if (full) 0.45f else 1f)
            .then(if (full) Modifier else Modifier.pressable(0.95f, onClick))
            .background(if (selected) cssGrad(GDir.BR, MPINK, MPINK2) else cssGrad(GDir.B, Color.White, Color(0xFFFFF3F7)), shape)
            .border(1.dp, if (selected) Color.Transparent else Color(0xFFFBCFE8), shape).padding(4.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center
    ) {
        T("$i", 18f, 900, if (selected) Color.White else INK, lh = 1.1f)
        T(if (s.price == 0.0) "مجاني" else fmtMoney(s.price), 11f, 800, if (selected) Color.White else MPINK, lh = 1.2f, maxLines = 1)
        T(if (full) "ممتلئ" else "متبقي $free", 9f, 600, if (selected) Color.White.copy(alpha = 0.9f) else MUTED, lh = 1.2f, maxLines = 1)
        if (i == 1) T("متحرك", 9f, 700, if (selected) Color.White else Color(0xFF16A34A), lh = 1.2f)
    }
}

@Composable
private fun MSection(title: String) = T(title, 14f, 900, Color(0xFF1F2937), Modifier.padding(top = 8.dp))

@Composable
private fun MField(label: String, values: MutableMap<String, String>, hint: String = "", number: Boolean = false, lines: Int = 1) {
    val value = values[label] ?: ""
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        T(label, 12f, 700, MUTED)
        BasicTextField(value, { values[label] = it }, Modifier.fillMaxWidth(), singleLine = lines == 1, minLines = lines,
            keyboardOptions = KeyboardOptions(keyboardType = if (number) KeyboardType.Number else KeyboardType.Text),
            textStyle = tstyle(14f, 400, INK, 1.4f, TextAlign.Start, 0f, false, null, null),
            decorationBox = { f ->
                Box(Modifier.background(Color.White, r12).border(1.dp, LINE, r12).padding(horizontal = 12.dp, vertical = 10.dp)) {
                    if (value.isEmpty()) T(hint, 14f, 400, Color(0xFF9CA3AF))
                    f()
                }
            })
    }
}
