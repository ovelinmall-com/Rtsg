package com.ovelinmall.nativeapp

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.rotate as turn
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private fun r(v: Int) = RoundedCornerShape(v.dp)
private fun usd(v: Double) = "\u200E$" + String.format(java.util.Locale.US, "%,.2f", v) + " USD"

data class MyCode(val id: Int, val code: String, val product: String?, val platform: String?, val quantity: String?, val price: Double?, val date: String?)

/** pages/my-codes.tsx */
@Composable
fun MyCodesScreen(onNavigate: (String) -> Unit, codes: List<MyCode> = emptyList(), loading: Boolean = false) {
    var search by remember { mutableStateOf("") }
    var copied by remember { mutableStateOf<Int?>(null) }
    val clip = LocalClipboardManager.current
    LaunchedEffect(copied) { if (copied != null) { delay(2000); copied = null } }
    val s = search.lowercase()
    val list = codes.filter { c -> search.isBlank() || listOf(c.code, c.product ?: "", c.platform ?: "").any { it.lowercase().contains(s) } }
    Box(Modifier.fillMaxSize().background(Th.Page)) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            Column(Modifier.fillMaxWidth().clipToBounds().background(cssGrad(GDir.BR, Tw.pink600, Tw.rose600, Tw.pink800))
                .padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 32.dp)) {
                Row(Modifier.alpha(0.8f).pressable(0.95f) { onNavigate("/account") }, verticalAlignment = Alignment.CenterVertically) {
                    Lucide("chevron-right", 16.dp, Color.White); T(" حسابي", 12f, 400, Color.White)
                }
                Spacer(Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.background(Color.White.copy(alpha = 0.15f), r(16)).padding(12.dp)) { Lucide("key-round", 24.dp, Th.Surface) }
                    Column {
                        T("OVELIN MALL", 10f, 700, Color.White.copy(alpha = 0.8f), spacing = 0.2f)
                        T("أكوادي", 24f, 900, Color.White, lh = 1.3333f)
                        T("${codes.size} كود في خزينتك", 12f, 400, Color.White.copy(alpha = 0.9f), Modifier.padding(top = 2.dp))
                    }
                }
            }
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                BasicTextField(search, { search = it }, Modifier.fillMaxWidth().padding(bottom = 4.dp), singleLine = true,
                    textStyle = tstyle(14f, 400, Color(0xFF361726), 1.43f, TextAlign.Start, 0f, false, null, null),
                    decorationBox = { field ->
                        Row(Modifier.background(Th.Surface, r(16)).border(1.dp, Th.SurfaceLine, r(16)).padding(horizontal = 12.dp, vertical = 12.dp),
                            Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                            Lucide("search", 16.dp, Tw.pink400)
                            Box(Modifier.weight(1f)) {
                                if (search.isEmpty()) T("بحث في الأكواد أو المنتجات...", 14f, 400, Th.OnSurfaceMuted)
                                field()
                            }
                        }
                    })
                if (loading) repeat(3) { Box(Modifier.fillMaxWidth().height(112.dp).background(Th.PinkTint.copy(alpha = 0.5f), r(16))) }
                else if (list.isEmpty()) Column(Modifier.fillMaxWidth().padding(vertical = 48.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    T("🔐", 48f, lh = 1f)
                    T("لا توجد أكواد بعد", 16f, 700, Th.OnSurface, Modifier.padding(top = 12.dp))
                    T("اشترِ أول باقة من المتجر وستظهر أكوادك هنا", 12f, 400, Th.OnSurfaceSoft.copy(alpha = 0.8f), Modifier.padding(top = 4.dp, bottom = 16.dp))
                    T("تصفح المتجر", 14f, 700, Color.White, Modifier.pressable(0.95f) { onNavigate("/") }
                        .background(cssGrad(GDir.L, Tw.pink600, Tw.rose600), r(16)).padding(horizontal = 20.dp, vertical = 10.dp))
                }
                for (c in list) Column(Modifier.fillMaxWidth().clip(r(16)).background(Th.Surface).border(2.dp, Th.SurfaceLine, r(16))
                    .drawBehind {
                        // physical right edge stripe (w-1)
                        val w = 4.dp.toPx()
                        drawRect(Brush.verticalGradient(listOf(Tw.emerald500, Tw.teal500, Tw.emerald700)), Offset(size.width - w, 0f), size.copy(width = w))
                    }) {
                    Column(Modifier.padding(16.dp)) {
                        Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(Modifier.weight(1f)) {
                                T(c.product ?: "منتج محذوف", 14f, 800, Th.OnSurface, maxLines = 1)
                                T(c.quantity ?: "—", 11f, 400, Th.OnSurfaceSoft, Modifier.padding(top = 2.dp))
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                T(c.price?.let { usd(it) } ?: "—", 12f, 700, Tw.emerald700)
                                T(c.date ?: "—", 10f, 400, Tw.pink500, Modifier.padding(top = 2.dp))
                            }
                        }
                        Column(Modifier.padding(top = 8.dp).fillMaxWidth().background(Tw.emerald50, r(12))
                            .drawBehind {
                                drawRoundRect(Tw.emerald300, cornerRadius = androidx.compose.ui.geometry.CornerRadius(12.dp.toPx()),
                                    style = androidx.compose.ui.graphics.drawscope.Stroke(1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f))))
                            }.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            T("★ كود التفعيل ★", 9f, 700, Tw.emerald700, Modifier.padding(bottom = 4.dp), spacing = 0.1f)
                            androidx.compose.foundation.text.selection.SelectionContainer { T(c.code, 14f, 700, Tw.emerald900, align = TextAlign.Center) }
                        }
                        Row(Modifier.padding(top = 10.dp).fillMaxWidth().pressable(0.95f) { clip.setText(AnnotatedString(c.code)); copied = c.id }
                            .background(cssGrad(GDir.L, Tw.emerald500, Tw.teal600), r(12)).padding(vertical = 8.dp),
                            Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally), Alignment.CenterVertically) {
                            Lucide(if (copied == c.id) "check-circle-2" else "copy", 14.dp, Color.White)
                            T(if (copied == c.id) "تم النسخ" else "نسخ الكود", 12f, 700, Color.White)
                        }
                    }
                    Box(Modifier.fillMaxWidth().height(6.dp).drawBehind {
                        val u = 6.dp.toPx(); var x = u
                        while (x < size.width) { drawRect(Color(0x66F472B6), Offset(x, 0f), size.copy(width = u)); x += 2 * u }
                    })
                }
                if (list.isNotEmpty()) Column(Modifier.padding(top = 12.dp).fillMaxWidth().background(cssGrad(GDir.BR, Th.PinkTint, Tw.rose100), r(16))
                    .border(1.dp, Th.SurfaceLine, r(16)).padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Lucide("sparkles", 20.dp, Th.OnSurfaceSoft)
                    T("جميع أكوادك محفوظة بأمان — يمكنك العودة لاستعراضها في أي وقت", 12f, 700, Th.OnSurface, Modifier.padding(top = 4.dp), align = TextAlign.Center)
                }
            }
            FooterBlock()
        }
        BottomNav("", onNavigate, Modifier.align(Alignment.BottomCenter))
        Chatbot(Modifier.align(Alignment.BottomEnd))
    }
}

private class Piece(val x: Float, val delay: Int, val dur: Int, val color: Color, val size: Float, val round: Boolean)

/** pages/cart-success.tsx */
@Composable
fun CartSuccessScreen(orderId: String, onNavigate: (String) -> Unit) {
    var copied by remember { mutableStateOf(false) }
    val clip = LocalClipboardManager.current
    LaunchedEffect(copied) { if (copied) { delay(2500); copied = false } }
    val colors = longArrayOf(0xFFF9A8D4, 0xFFFB7185, 0xFFFBBF24, 0xFFFDE68A, 0xFFF472B6, 0xFFE879F9, 0xFFFFFFFF)
    val pieces = remember {
        List(28) { Piece(Math.random().toFloat(), (Math.random() * 1200).toInt(), (2000 + Math.random() * 1800).toInt(), Color(colors[it % 7]), (5 + Math.random() * 7).toFloat(), Math.random() > 0.5) }
    }
    val time = remember { Animatable(0f) }
    val pop = remember { Animatable(0f) }
    LaunchedEffect(Unit) { time.animateTo(5000f, tween(5000, easing = LinearEasing)) }
    LaunchedEffect(Unit) { pop.animateTo(1f, spring(dampingRatio = 0.5f, stiffness = 260f)) }
    val pulse = rememberInfiniteTransition(label = "glow")
    val g by pulse.animateFloat(0f, 1f, infiniteRepeatable(tween(1250, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "g")
    BoxWithConstraints(Modifier.fillMaxSize().background(Th.Page)) {
        Column(Modifier.verticalScroll(rememberScrollState()).fillMaxWidth().heightIn(min = maxHeight).padding(horizontal = 24.dp),
            Arrangement.Center, Alignment.CenterHorizontally) {
            Box(Modifier.padding(bottom = 24.dp).graphicsLayer { scaleX = pop.value; scaleY = pop.value; alpha = pop.value.coerceIn(0f, 1f) }
                .drawBehind {
                    val rad = (size.width / 2 + 36.dp.toPx()) * (1f + 0.18f * g)
                    drawCircle(Brush.radialGradient(listOf(Tw.pink400.copy(alpha = 0.4f * (0.35f + 0.2f * g) * 2), Color.Transparent), center, rad), rad)
                }) {
                Box(Modifier.cssShadow(0f, 50f, 0f, Color(0xA6EC4899), 100f).background(cssGrad(GDir.BR, Tw.pink500, Tw.rose600), CircleShape).padding(20.dp)) {
                    Lucide("check-circle-2", 64.dp, Color.White)
                }
            }
            // text sits on the navy page, so it is light like the other converted pages
            T("تم استلام طلبك! 🎉", 30f, 900, Color.White, lh = 1.2f)
            T("سنبدأ بتنفيذ طلبك خلال دقائق.\nستتلقى إشعاراً عند التسليم.", 14f, 400, Th.OnSurfaceSoft, Modifier.padding(top = 8.dp), lh = 1.625f, align = TextAlign.Center)
            Column(Modifier.padding(top = 24.dp).widthIn(max = 320.dp).fillMaxWidth().supportCard().padding(18.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.background(Th.PinkTint, r(12)).padding(10.dp)) { Lucide("package", 20.dp, Th.OnSurfaceSoft) }
                    Column(Modifier.weight(1f)) {
                        T("رقم الطلب", 11f, 400, Th.OnSurfaceMuted)
                        T("\u200E#$orderId", 24f, 800, Th.OnSurface, lh = 1.25f, spacing = 0.1f)
                    }
                    Box(Modifier.pressable(0.9f) { clip.setText(AnnotatedString("#$orderId")); copied = true }
                        .background(if (copied) Tw.emerald100 else Th.PinkTint, r(12)).padding(10.dp)) {
                        Lucide(if (copied) "check-circle-2" else "copy", 16.dp, if (copied) Tw.emerald600 else Th.OnSurfaceSoft)
                    }
                }
                Box(Modifier.padding(top = 12.dp).fillMaxWidth().height(1.dp).background(Th.PinkTint))
                Row(Modifier.fillMaxWidth().padding(top = 12.dp), Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally), Alignment.CenterVertically) {
                    Lucide("star", 14.dp, Tw.amber500, fill = Tw.amber500)
                    T("ربحت نقاط ولاء بهذا الطلب — تحقق من حسابك!", 11f, 400, Th.OnSurfaceSoft)
                }
            }
            Column(Modifier.padding(top = 20.dp).widthIn(max = 320.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(Modifier.fillMaxWidth().pressable(0.95f) { onNavigate("/orders") }.cssShadow(4f, 20f, 0f, Color(0x66EC4899), 16f)
                    .background(cssGrad(GDir.R, Tw.pink500, Tw.rose600), r(16)).padding(vertical = 14.dp),
                    Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), Alignment.CenterVertically) {
                    T("تتبع طلبك", 16f, 700, Color.White); Lucide("arrow-left", 16.dp, Color.White)
                }
                T("طلب جديد", 16f, 700, Th.OnSurfaceSoft, Modifier.fillMaxWidth().pressable(0.95f) { onNavigate("/") }
                    .background(Th.Surface, r(16)).border(2.dp, Th.SurfaceLine, r(16)).padding(vertical = 14.dp), align = TextAlign.Center)
            }
        }
        // confetti: y -40 -> 900, rotate 600, fade, ease-in
        Canvas(Modifier.fillMaxSize()) {
            for (p in pieces) {
                val k = ((time.value - p.delay) / p.dur).coerceIn(0f, 1f)
                if (k >= 1f) continue
                val e = EaseIn.transform(k)
                val a = if (e < 0.33f) 1f else if (e < 0.66f) 1f - 0.4f * (e - 0.33f) / 0.33f else 0.6f * (1f - e) / 0.34f
                val d = p.size.dp.toPx()
                val at = Offset(p.x * size.width, (-40f + 940f * e).dp.toPx())
                turn(600f * e, Offset(at.x + d / 2, at.y + d / 2)) {
                    drawRoundRect(p.color.copy(alpha = a.coerceIn(0f, 1f)), at, androidx.compose.ui.geometry.Size(d, d),
                        androidx.compose.ui.geometry.CornerRadius(if (p.round) d / 2 else 2.dp.toPx()))
                }
            }
        }
        Chatbot(Modifier.align(Alignment.BottomEnd))
    }
}

private class Prize(val id: Int, val label: String, val color: Color)

/** pages/spin.tsx */
@Composable
fun SpinScreen(onNavigate: (String) -> Unit) {
    val prizes by produceState(emptyList<Prize>()) {
        runCatching {
            val a = org.json.JSONArray(Api.text("/api/spin/prizes"))
            List(a.length()) { val o = a.getJSONObject(it); Prize(o.getInt("id"), o.optString("label"), Color(android.graphics.Color.parseColor(o.optString("color")))) }
        }.onSuccess { value = it }
    }
    val angle = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    Box(Modifier.fillMaxSize().background(Th.Page)) {
        if (prizes.isEmpty()) {
            T("جاري تحميل عجلة الحظ...", 16f, 400, Th.OnSurfaceSoft, Modifier.fillMaxWidth().padding(24.dp), align = TextAlign.Center)
        } else Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 80.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            val slice = 360f / prizes.size
            Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 20.dp)) {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    T("🎡 عجلة الحظ اليومية", 24f, 700, Color.White, lh = 1.3333f)
                    T("دورة واحدة كل يوم - جرب حظك!", 14f, 400, Th.OnSurfaceSoft, Modifier.padding(top = 4.dp))
                }
                // right-4 = physical right = Start in RTL
                T("← رجوع", 14f, 400, Tw.pink500, Modifier.align(Alignment.TopStart).clickable { onNavigate("/") })
            }
            Box(Modifier.size(320.dp), contentAlignment = Alignment.TopCenter) {
                Box(Modifier.fillMaxSize().graphicsLayer { rotationZ = angle.value }.clip(CircleShape).border(8.dp, Th.SurfaceLine, CircleShape).padding(8.dp).clip(CircleShape),
                    contentAlignment = Alignment.TopCenter) {
                    // CSS border triangles: apex at the top, 160-high, pivot at its bottom centre
                    Canvas(Modifier.fillMaxSize()) {
                        val h = 160.dp.toPx()
                        val half = h * kotlin.math.tan(Math.toRadians(slice / 2.0)).toFloat()
                        val cx = size.width / 2
                        prizes.forEachIndexed { i, p ->
                            turn(i * slice + slice / 2, Offset(cx, h)) {
                                drawPath(Path().apply { moveTo(cx, 0f); lineTo(cx + half, h); lineTo(cx - half, h); close() }, p.color)
                            }
                        }
                    }
                    prizes.forEachIndexed { i, p ->
                        Box(Modifier.requiredSize(80.dp, 160.dp).graphicsLayer { rotationZ = i * slice + slice / 2; transformOrigin = TransformOrigin(0.5f, 1f) }) {
                            T(p.label, 12f, 700, Color.White, Modifier.fillMaxWidth().padding(top = 30.dp), lh = 1.1f, align = TextAlign.Center)
                        }
                    }
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Box(Modifier.size(64.dp).background(Color.White, CircleShape), contentAlignment = Alignment.Center) { T("🎁", 30f) }
                    }
                }
                T("▼", 30f, 400, Color.White, Modifier.offset(y = (-8).dp))
            }
            // spinning needs the signed-in POST /api/spin: UI only for now
            T("🎰 دوّر العجلة", 16f, 700, Color.White, Modifier.padding(top = 32.dp)
                .pressable(1f) { scope.launch { angle.animateTo(angle.value + 2160f, tween(4500, easing = CubicBezierEasing(0.2f, 0.8f, 0.2f, 1f))) } }
                .background(cssGrad(GDir.R, Tw.pink500, Tw.pink600), CircleShape).padding(horizontal = 32.dp, vertical = 12.dp))
            Column(Modifier.padding(start = 16.dp, end = 16.dp, top = 24.dp).fillMaxWidth().background(Th.Surface, r(12)).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)) {
                T("📋 الجوائز المتاحة:", 12f, 700, Th.OnSurfaceSoft)
                for (pair in prizes.chunked(2)) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (p in pair) Row(Modifier.weight(1f), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
                        Box(Modifier.size(12.dp).background(p.color, CircleShape)); T(p.label, 12f, 400, Th.OnSurfaceSoft)
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
        Chatbot(Modifier.align(Alignment.BottomEnd))
    }
}
