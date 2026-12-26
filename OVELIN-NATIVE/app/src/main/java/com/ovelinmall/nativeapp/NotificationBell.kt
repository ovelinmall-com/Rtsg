package com.ovelinmall.nativeapp

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

data class Notice(val id: Int, val title: String, val message: String, val date: String, val isRead: Boolean, val link: String? = null)

private fun c(v: Long) = Color(0xFF000000 or v)
private val P50 = c(0xFDF2F8); private val P100 = c(0xFCE7F3); private val P200 = c(0xFBCFE8); private val P500 = c(0xEC4899)
private val P600 = c(0xDB2777); private val P700 = c(0xBE185D); private val P800 = c(0x9D174D); private val P900 = c(0x831843)

/** components/NotificationBell.tsx */
@Composable
fun NotificationBell(list: List<Notice>, onNavigate: (String) -> Unit) {
    var open by remember { mutableStateOf(false) }
    // opening marks everything as read (optimistic, like the site)
    var allRead by remember(list) { mutableStateOf(false) }
    val count = if (allRead) 0 else list.count { !it.isRead }
    Box {
        Box(Modifier.pressable(0.95f) { open = true; allRead = true }.background(Color.White.copy(alpha = 0.15f), RoundedCornerShape(16.dp)).padding(10.dp)) {
            Lucide("bell", 20.dp, Color.White)
        }
        if (count > 0) Box(Modifier.align(Alignment.TopEnd).offset(x = 4.dp, y = (-4).dp).defaultMinSize(18.dp, 18.dp).background(P500, CircleShape).border(2.dp, P600, CircleShape).padding(horizontal = 4.dp), contentAlignment = Alignment.Center) {
            T(if (count > 9) "9+" else "$count", 10f, 900, Color.White, lh = 1.2f)
        }
    }
    if (!open) return
    val maxHeight = (LocalConfiguration.current.screenHeightDp * 0.85f).dp
    Dialog(onDismissRequest = { open = false }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Box(Modifier.fillMaxSize().clickable { open = false }, contentAlignment = Alignment.BottomCenter) {
                Column(Modifier.fillMaxWidth().heightIn(max = maxHeight).background(Color.White, RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)).clickable {}) {
                    Row(Modifier.padding(horizontal = 20.dp, vertical = 16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Lucide("bell", 20.dp, P600)
                        T("الإشعارات", 16f, 800, P900)
                        if (count > 0) Box(Modifier.background(P500, CircleShape).padding(horizontal = 8.dp, vertical = 2.dp)) { T("$count جديد", 10f, 700, Color.White) }
                        Spacer(Modifier.weight(1f))
                        Box(Modifier.clickable { open = false }.padding(6.dp)) { Lucide("x", 16.dp, P700) }
                    }
                    Box(Modifier.fillMaxWidth().height(1.dp).background(P100))
                    Column(Modifier.verticalScroll(rememberScrollState()).padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (list.isEmpty()) Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 48.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(Modifier.background(cssGrad(GDir.BR, P100, c(0xFFE4E6)), RoundedCornerShape(24.dp)).padding(16.dp)) { Lucide("inbox", 40.dp, P500) }
                            T("لا توجد إشعارات بعد", 16f, 700, P900, Modifier.padding(top = 16.dp))
                            T("ستظهر هنا تحديثات طلباتك ومحفظتك لحظياً", 12f, 400, c(0x64748B), Modifier.padding(top = 4.dp), align = TextAlign.Center)
                        }
                        for (n in list) {
                            val read = allRead || n.isRead
                            val s = RoundedCornerShape(16.dp)
                            Row(Modifier.fillMaxWidth().pressable(0.99f) { n.link?.let { open = false; onNavigate(it) } }.background(Color.White, s)
                                .border(1.dp, if (read) P50 else P200, s).padding(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Box(Modifier.padding(top = 6.dp).size(8.dp).background(if (read) Color.Transparent else P500, CircleShape))
                                Column(Modifier.weight(1f)) {
                                    T(n.title, 12f, 800, P900)
                                    T(n.message, 11f, 400, P800.copy(alpha = 0.8f), Modifier.padding(top = 2.dp))
                                    T(n.date, 10f, 400, c(0x64748B), Modifier.padding(top = 6.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
