package com.ovelinmall.nativeapp

import android.content.Context
import android.print.PrintManager
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale
import kotlin.math.*

data class Ticker(val usdtSar: Double, val usdtUsd: Double, val btcUsd: Double, val ethUsd: Double, val source: String)
data class Day(val day: String, val inflow: Double, val outflow: Double)
data class Analytics(val daily: List<Day> = emptyList(), val byCategory: List<Pair<String, Double>> = emptyList(),
    val inflow: Double = 0.0, val outflow: Double = 0.0, val savingsRate: Float = 0f, val spendRatio: Float = 0f)
data class StatementRow(val date: String, val type: String, val status: String, val amount: Double, val description: String)
data class StatementData(val username: String, val inflow: Double, val outflow: Double, val net: Double, val rows: List<StatementRow>)

private fun c(v: Long) = Color(0xFF000000 or v)
private val P100 = c(0xFCE7F3); private val P200 = c(0xFBCFE8); private val P500 = c(0xEC4899); private val P700 = c(0xBE185D); private val P900 = c(0x831843)
private val PIE_COLORS = listOf(0xEC4899L, 0xEC4899L, 0xF59E0BL, 0x10B981L, 0x3B82F6L, 0xEF4444L, 0x06B6D4L, 0x84CC16L).map { c(it) }
private fun num(v: Double) = String.format(Locale.US, "%,.2f", v)

/** wallet-extras.tsx — CurrencyTicker */
@Composable
fun CurrencyTicker(t: Ticker?) {
    if (t == null) return
    val items = listOf(
        listOf("USDT/SAR", String.format(Locale.US, "%.2f", t.usdtSar), "dollar-sign") to c(0x059669),
        listOf("USDT/USD", "$" + String.format(Locale.US, "%.2f", t.usdtUsd), "dollar-sign") to c(0x059669),
        listOf("BTC/USD", "$" + String.format(Locale.US, "%,d", t.btcUsd.roundToLong()), "bitcoin") to c(0xD97706),
        listOf("ETH/USD", "$" + String.format(Locale.US, "%,d", t.ethUsd.roundToLong()), "bitcoin") to c(0x4F46E5)
    )
    val s = RoundedCornerShape(24.dp)
    Column(Modifier.fillMaxWidth().cssShadow(20f, 40f, -8f, Color(0x0F000000), 24f).background(Color.White, s).border(2.dp, Color(0x8CC8C8C8), s)) {
        Row(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Lucide("refresh-ccw", 14.dp, P500)
            T("أسعار العملات لحظياً", 12f, 800, P900, Modifier.weight(1f))
            T(t.source, 9f, 400, P500)
        }
        // dir="ltr" grid
        CompositionLocalProvider(androidx.compose.ui.platform.LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Ltr) {
            Row(Modifier.height(IntrinsicSize.Min)) {
                items.forEachIndexed { i, (v, tone) ->
                    if (i > 0) Box(Modifier.width(1.dp).fillMaxHeight().background(P100))
                    Column(Modifier.weight(1f).padding(horizontal = 8.dp, vertical = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Row(verticalAlignment = Alignment.CenterVertically) { Lucide(v[2], 14.dp, tone); T(v[0], 9f, 700, tone, maxLines = 1) }
                        T(v[1], 12f, 800, P900, Modifier.padding(top = 2.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun ChartBox(title: String, content: @Composable ColumnScope.() -> Unit) {
    val s = RoundedCornerShape(16.dp)
    Column(Modifier.fillMaxWidth().background(Color.White, s).border(2.dp, Color(0x8CC8C8C8), s).padding(8.dp)) {
        T(title, 10f, 700, P700, Modifier.padding(start = 4.dp, end = 4.dp, bottom = 4.dp))
        content()
    }
}

/** wallet-extras.tsx — daily BarChart + category PieChart */
@Composable
fun AnalyticsCharts(a: Analytics, days: Int) {
    if (a.daily.size > 1) Box(Modifier.padding(bottom = 12.dp)) {
        ChartBox("حركة يومية ($days يوم)") {
            Canvas(Modifier.fillMaxWidth().height(140.dp)) {
                val text = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply { color = c(0x666666).toArgb(); textSize = 9.sp.toPx() }
                val left = 28.dp.toPx(); val bottom = size.height - 18.dp.toPx(); val top = 5.dp.toPx()
                val peak = maxOf(1.0, a.daily.maxOf { maxOf(it.inflow, it.outflow) })
                val raw = peak / 4
                val mag = 10.0.pow(floor(log10(raw)))
                val step = listOf(1.0, 2.0, 2.5, 5.0, 10.0).first { it * mag >= raw } * mag
                val max = step * 4
                for (i in 0..4) {
                    val y = bottom - (bottom - top) * i / 4f
                    drawLine(c(0xE5E7EB), Offset(left, y), Offset(size.width, y), 1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 3.dp.toPx())))
                    val v = step * i
                    drawIntoCanvas { it.nativeCanvas.drawText(if (v % 1.0 == 0.0) v.toLong().toString() else v.toString(), 0f, y + 3.dp.toPx(), text) }
                }
                val slot = (size.width - left) / a.daily.size
                val w = slot * 0.4f
                val every = maxOf(1, a.daily.size / 6)
                a.daily.forEachIndexed { i, d ->
                    val x = left + slot * i + slot * 0.1f
                    listOf(d.inflow to c(0x10B981), d.outflow to P500).forEachIndexed { k, (v, color) ->
                        val h = ((bottom - top) * v / max).toFloat()
                        if (h > 0f) {
                            val r = CornerRadius(minOf(6.dp.toPx(), w / 2, h))
                            drawPath(Path().apply { addRoundRect(RoundRect(Rect(Offset(x + w * k, bottom - h), Size(w, h)), topLeft = r, topRight = r)) }, color)
                        }
                    }
                    if (i % every == 0) drawIntoCanvas { it.nativeCanvas.drawText(d.day.drop(5), x, size.height - 4.dp.toPx(), text) }
                }
            }
        }
    }
    val pie = a.byCategory.filter { it.second > 0 }.take(8)
    if (pie.isEmpty()) {
        T("لا توجد طلبات بعد لرسم الفئات", 11f, 400, c(0x64748B), Modifier.fillMaxWidth().padding(vertical = 8.dp), align = androidx.compose.ui.text.style.TextAlign.Center)
    } else ChartBox("إنفاقك حسب الفئة") {
        val total = pie.sumOf { it.second }
        Canvas(Modifier.fillMaxWidth().height(150.dp)) {
            val r = 60.dp.toPx()
            val text = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply { textSize = 12.sp.toPx(); textAlign = android.graphics.Paint.Align.CENTER }
            var start = 0f
            pie.forEachIndexed { i, (_, v) ->
                val sweep = (v / total * 360).toFloat()
                drawArc(PIE_COLORS[i % PIE_COLORS.size], start, -sweep, true, Offset(center.x - r, center.y - r), Size(r * 2, r * 2))
                val mid = Math.toRadians((start - sweep / 2).toDouble())
                val lr = r + 14.dp.toPx()
                text.color = PIE_COLORS[i % PIE_COLORS.size].toArgb()
                drawIntoCanvas { it.nativeCanvas.drawText("${(v / total * 100).roundToInt()}%", center.x + (lr * cos(mid)).toFloat(), center.y + (lr * sin(mid)).toFloat() + 4.dp.toPx(), text) }
                start -= sweep
            }
        }
        @OptIn(ExperimentalLayoutApi::class)
        FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally)) {
            pie.forEachIndexed { i, (name, _) ->
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Box(Modifier.size(10.dp).background(PIE_COLORS[i % PIE_COLORS.size])); T(name, 9f, 400, PIE_COLORS[i % PIE_COLORS.size])
                }
            }
        }
    }
}

/** wallet-extras.tsx — PdfStatement result + print() */
@Composable
fun StatementResult(d: StatementData, from: String, to: String) {
    val context = LocalContext.current
    var web by remember { mutableStateOf<WebView?>(null) }
    val s = RoundedCornerShape(16.dp)
    Column(Modifier.fillMaxWidth().background(Color.White, s).border(1.dp, P200, s).padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row {
            listOf("داخل" to d.inflow, "خارج" to d.outflow, "الصافي" to d.net).forEachIndexed { i, (label, v) ->
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    T(label, 9f, 700, if (i == 0) c(0x059669) else c(0xDB2777))
                    Money(v, 11f, 400, if (i == 0) c(0x047857) else P700)
                }
            }
        }
        T("${d.rows.size} معاملة في الفترة المحددة", 10f, 400, P700)
        Box(Modifier.fillMaxWidth().background(cssGrad(GDir.BR, c(0x0EA5E9), c(0x2563EB)), s)
            .clickable { web = printStatement(context, d, from, to) }.padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
            T("طباعة / حفظ PDF", 12f, 800, Color.White)
        }
    }
}

private fun printStatement(context: Context, d: StatementData, from: String, to: String): WebView {
    fun esc(v: String) = v.replace("&", "&amp;").replace("<", "&lt;")
    fun money(v: Double) = "<strong>$${num(v)} USD</strong>"
    val rows = d.rows.joinToString("") {
        "<tr><td>${esc(it.date)}</td><td>${esc(it.type)}</td><td>${esc(it.status)}</td><td style=\"text-align:left; color:${if (it.amount >= 0) "#059669" else "#dc2626"}\">${if (it.amount < 0) "−" else "+"}${money(abs(it.amount))}</td><td>${esc(it.description)}</td></tr>"
    }.ifEmpty { "<tr><td colspan=\"5\" style=\"text-align:center;color:#9ca3af;padding:24px\">لا معاملات في هذه الفترة</td></tr>" }
    fun box(label: String, v: Double) = "<div class=\"box\"><div class=\"lbl\">$label</div><div class=\"val\">${money(v)}</div></div>"
    val issued = java.text.DateFormat.getDateTimeInstance(java.text.DateFormat.SHORT, java.text.DateFormat.MEDIUM, Locale("ar", "EG")).format(java.util.Date())
    val html = "<html dir=\"rtl\" lang=\"ar\"><head><meta charset=\"utf-8\" /><title>كشف حساب OVELIN MALL — ${esc(d.username)}</title>$STATEMENT_CSS</head><body>" +
        "<div class=\"h\"><div><div class=\"brand\">OVELIN MALL</div><div class=\"sub\">كشف حساب • @${esc(d.username)}</div></div>" +
        "<div style=\"text-align:left\"><div class=\"sub\">من $from</div><div class=\"sub\">إلى $to</div><div class=\"sub\">صدر: $issued</div></div></div>" +
        "<div class=\"totals\">${box("إجمالي داخل", d.inflow)}${box("إجمالي خارج", d.outflow)}${box("الصافي", d.net)}</div>" +
        "<table><thead><tr><th>التاريخ</th><th>النوع</th><th>الحالة</th><th>المبلغ</th><th>الوصف</th></tr></thead><tbody>$rows</tbody></table>" +
        "<div class=\"footer\">OVELIN MALL • كشف رسمي • هذا المستند مولّد آلياً</div></body></html>"
    return WebView(context).apply {
        webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView, url: String?) {
                val name = "OVELIN MALL $from $to"
                (context.getSystemService(Context.PRINT_SERVICE) as PrintManager).print(name, view.createPrintDocumentAdapter(name), null)
            }
        }
        loadDataWithBaseURL(null, html, "text/html", "utf-8", null)
    }
}

/** copied verbatim from wallet-extras.tsx */
private const val STATEMENT_CSS = """<style>
          body { font-family: 'Segoe UI', Tahoma, sans-serif; padding: 24px; color: #1f2937; }
          .h { display:flex; justify-content:space-between; border-bottom:3px solid #ec4899; padding-bottom:12px; margin-bottom:16px; }
          .brand { font-size:28px; font-weight:900; color:#ec4899; }
          .sub { color:#6b7280; font-size:12px; }
          .totals { display:flex; gap:12px; margin-bottom:16px; }
          .box { flex:1; background:#ffffff; border:1px solid #e5e7eb; border-radius:12px; padding:10px; }
          .box .lbl { font-size:11px; color:#9d174d; font-weight:700; }
          .box .val { font-size:20px; font-weight:900; color:#831843; }
          table { width:100%; border-collapse:collapse; font-size:11px; }
          th,td { border-bottom:1px solid #e5e7eb; padding:6px 8px; text-align:right; }
          th { background:#ffffff; font-weight:800; color:#9d174d; }
          .footer { margin-top:24px; font-size:10px; color:#9ca3af; text-align:center; }
        </style>"""
