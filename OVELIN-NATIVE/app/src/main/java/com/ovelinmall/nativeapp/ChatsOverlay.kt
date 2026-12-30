package com.ovelinmall.nativeapp

import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * Wraps the whole app. While the customer has an open purchase/subscription chat (until the admin ends it),
 * a red floating "محادثاتي" button stays on every screen except the chat screens themselves.
 */
@Composable
fun ChatsOverlayHost(route: String, go: (String) -> Unit, content: @Composable () -> Unit) {
    val me = Session.user?.optInt("id") ?: 0
    val mine = if (me == 0) emptyList() else FFMarket.threads.filter { it.buyerId == me || it.sellerId == me }
    val hidden = route.startsWith("/chat/") || route == "/chats" || route.startsWith("/admin") || route == "/login" || route == "/register"
    Box(Modifier.fillMaxSize()) {
        content()
        if (mine.isNotEmpty() && !hidden) {
            val unread = mine.sumOf { FFMarket.unread(it, me, false) }
            Row(
                Modifier.align(Alignment.BottomStart).padding(start = 12.dp, bottom = 96.dp)
                    .pressable(0.94f) { if (mine.size == 1) go("/chat/${mine[0].id}") else go("/chats") }
                    .cssShadow(6f, 16f, 0f, Color(0x66DC2626), 100f)
                    .background(cssGrad(GDir.BR, Color(0xFFEF4444), Color(0xFFBE123C)), CircleShape)
                    .border(1.dp, Color(0x66FFFFFF), CircleShape)
                    .padding(horizontal = 16.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Lucide("message-square", 17.dp, Color.White)
                T("محادثاتي", 14f, 800, Color.White)
                if (unread > 0) T("$unread", 11f, 900, Color(0xFFDC2626), Modifier.background(Color.White, CircleShape).padding(horizontal = 7.dp, vertical = 1.dp))
            }
        }
    }
}
