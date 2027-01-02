package com.ovelinmall.nativeapp

import androidx.compose.runtime.Composable
import android.os.Bundle
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.core.view.WindowCompat

class MainActivity : ComponentActivity() {
    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        Push.handle(intent)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Session.init(this)
        Push.createChannel(this)
        Push.askPermission(this)
        Push.handle(intent)
        window.statusBarColor = Th.RubyDark.toArgb()
        WindowCompat.getInsetsController(window, window.decorView).isAppearanceLightStatusBars = false
        setContent {
            androidx.compose.runtime.LaunchedEffect(Unit) { Session.refresh(); Sdg.load() }
            val d = LocalDensity.current
            // Site is RTL (lang=ar) and its px text does not follow the system font scale
            CompositionLocalProvider(
                LocalDensity provides Density(d.density, 1f),
                LocalLayoutDirection provides LayoutDirection.Rtl
            ) {
                var stack by rememberSaveable { mutableStateOf(listOf("/")) }
                val pages = rememberSaveableStateHolder()
                val back: () -> Unit = { stack = if (stack.size > 1) stack.dropLast(1) else listOf("/") }
                val go: (String) -> Unit = { route ->
                    when (route) {
                        stack.last() -> Unit
                        "/" -> stack = listOf("/")
                        // back arrow of support/new and support/:id returns to the list without stacking it again
                        "/support" -> stack = stack.takeWhile { it != "/support" } + "/support"
                        // chat -> chats list: the chat screens leave the stack so the next back goes out of the chats
                        "/chats" -> stack = stack.filterNot { it.startsWith("/chat/") || it == "/chats" } + "/chats"
                        "/categories", "/wallet", "/account", "/login", "/register", "/orders", "/support/new", "/freefire", "/freefire-accounts", "/freefire-accounts/upload", "/subscriptions", in HUBS.keys -> stack = stack - route + route
                        "/security", "/referrals", "/transfers", "/gift-cards", "/cart", "/wishlist", "/notifications", "/crypto", "/prizes", "/posts", "/status", "/help", "/forgot-password", "/flash" -> stack = stack - route + route
                        "/admin", "/admin/profits", "/admin/spin", "/admin/analytics", "/admin/fraud", "/admin/flash-sales", "/admin/abtests", "/admin/subscriptions", "/admin/freefire-accounts", "/admin/subs-market", "/admin/sub-chats", "/admin/codes", "/admin/codes?platform=PUBG+Codes", "/404", "/spin", "/my-codes", "/lounge" -> stack = stack - route + route
                        else -> if (route.substringBefore('?') in setOf("/reset-password", "/verify-email") || route.startsWith("/cart-success/") || route.startsWith("/category/") || route.startsWith("/support/") || route.startsWith("/chat/") || route.startsWith("/accounts/") || route.startsWith("/admin/ff-chat/") || route.removePrefix("/game/") in GAMES || route.removePrefix("/game/") in SUB_PLATFORMS || route.startsWith("/product/")) stack = stack - route + route
                            else if (listOf("/game/", "/admin", "/push-debug").none { route.startsWith(it) }) stack = stack - "/404" + "/404"
                            else Toast.makeText(this@MainActivity, "الصفحة دي لسه ما اتحوّلت: $route", Toast.LENGTH_SHORT).show()
                    }
                }
                // register the token whenever an account is signed in
                androidx.compose.runtime.LaunchedEffect(Session.user?.optInt("id")) { if (Session.user != null) Push.register() }
                androidx.compose.runtime.LaunchedEffect(Push.route) { Push.route?.let { go(it); Push.route = null } }
                // forced entry: a purchase / a message from the other side pushes the customer into the chat
                val forcedChat = FFMarket.pendingForce(Session.user?.optInt("id") ?: 0)
                androidx.compose.runtime.LaunchedEffect(forcedChat?.id) { forcedChat?.let { go("/chat/${it.id}") } }
                BackHandler(enabled = stack.size > 1, onBack = back)
                ChatsOverlayHost(stack.last(), go) { BounceRoot { pages.SaveableStateProvider(stack.last()) {
                    val route = stack.last()
                    val page: @Composable () -> Unit = { when (route) {
                        in GAMES.keys.map { "/game/$it" } -> GameScreen(GAMES.getValue(route.removePrefix("/game/")), go)
                        "/freefire" -> HubScreen(FREEFIRE_HUB, go)
                        "/freefire-accounts" -> GameAccountsScreen("free-fire", go)
                        "/subscriptions" -> SubscriptionsScreen(go)
                        in SUB_PLATFORMS.keys.map { "/game/$it" } -> SubMarketScreen(route.removePrefix("/game/"), go)
                        in HUBS.keys -> HubScreen(HUBS.getValue(route), go)
                        "/categories" -> CategoriesScreen(go, back)
                        "/wallet" -> WalletScreen(go, back)
                        "/account" -> AccountRoute(go)
                        "/login" -> LoginScreen(go)
                        "/register" -> RegisterRoute(go)
                        "/orders" -> OrdersRoute(go, back)
                        "/support" -> SupportRoute(go)
                        "/support/new" -> SupportNewRoute(go)
                        "/status" -> StatusScreen(go, back)
                        "/help" -> HelpScreen(go, back)
                        "/posts" -> PostsScreen(go, back)
                        "/cart" -> CartRoute(go)
                        "/security" -> SecurityScreen(go, back)
                        "/referrals" -> ReferralsScreen(go, back)
                        "/transfers" -> TransfersScreen(go, back)
                        "/gift-cards" -> GiftCardsScreen(go, back)
                        "/wishlist" -> WishlistScreen(go, back)
                        "/notifications" -> NotificationsRoute(go, back)
                        "/crypto" -> CryptoScreen(go)
                        "/prizes" -> PrizesScreen(go, back)
                        "/forgot-password" -> ForgotScreen(go)
                        "/flash" -> FlashScreen(go)
                        "/404" -> NotFoundScreen(go)
                        "/spin" -> SpinScreen(go)
                        "/admin" -> AdminScreen(go)
                        "/admin/profits" -> AdminPage(go) { AdminProfitsLive() }
                        "/admin/spin" -> AdminPage(go) { AdminSpinLive() }
                        "/admin/analytics" -> AdminPage(go) { AdminAnalyticsLive() }
                        "/admin/fraud" -> AdminPage(go) { AdminFraudLive() }
                        "/admin/flash-sales" -> AdminPage(go) { AdminFlashLive() }
                        "/admin/abtests" -> AdminPage(go) { AdminAbLive() }
                        "/admin/subscriptions" -> AdminPage(go) { AdminSubscriptionsLive() }
                        "/admin/freefire-accounts" -> AdminPage(go) { AdminFfMarketPanels(go); AdminFfAccountsLive() }
                        "/admin/subs-market" -> AdminPage(go) { AdminSubsMarketPanel(go) }
                        "/admin/sub-chats" -> FFChatsScreen(true, go, back, "sub")
                        "/freefire-accounts/upload" -> FFUploadScreen("free-fire", go)
                        "/chats" -> FFChatsScreen(false, go, back)
                        "/admin/codes" -> AdminCodesScreen(false, go)
                        "/admin/codes?platform=PUBG+Codes" -> AdminCodesScreen(true, go)
                        "/my-codes" -> MyCodesRoute(go)
                        "/lounge" -> LoungeScreen(go)
                        else -> {
                            val ticketId = route.removePrefix("/support/").takeIf { route.startsWith("/support/") }?.toIntOrNull()
                            val productId = route.takeIf { it.startsWith("/product/") }?.removePrefix("/product/")?.toIntOrNull()
                            val token = route.substringAfter("token=", "").substringBefore('&')
                            val chatId = route.takeIf { it.startsWith("/chat/") }?.removePrefix("/chat/")
                            val admChatId = route.takeIf { it.startsWith("/admin/ff-chat/") }?.removePrefix("/admin/ff-chat/")
                            val accGame = route.takeIf { it.startsWith("/accounts/") }?.removePrefix("/accounts/")?.substringBefore('/')
                            if (accGame != null && accGame in GAMES) {
                                if (route.endsWith("/upload")) FFUploadScreen(accGame, go) else GameAccountsScreen(accGame, go)
                            }
                            else if (chatId != null) FFChatScreen(chatId, false, go)
                            else if (admChatId != null) FFChatScreen(admChatId, true, go)
                            else if (route.substringBefore('?') == "/reset-password") ResetPasswordScreen(token, go)
                            else if (route.substringBefore('?') == "/verify-email") VerifyEmailScreen(token, go)
                            else if (route.startsWith("/cart-success/")) CartSuccessScreen(route.removePrefix("/cart-success/"), go)
                            else if (route.startsWith("/category/")) CategoryScreen(route.removePrefix("/category/"), go, back)
                            else if (productId != null) ProductScreen(productId, go, back)
                            else if (ticketId != null) SupportDetailRoute(ticketId, go) else HomeScreen(go)
                        }
                    } }
                    if (route.startsWith("/admin")) AdminGate(go) { page() } else page()
                } } }
            }
        }
    }
}
