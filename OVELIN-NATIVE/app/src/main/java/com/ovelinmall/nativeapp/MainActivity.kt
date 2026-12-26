package com.ovelinmall.nativeapp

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
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Th.RubyDark.toArgb()
        WindowCompat.getInsetsController(window, window.decorView).isAppearanceLightStatusBars = false
        setContent {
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
                        "/categories", "/wallet", "/account", "/login", "/register", "/orders", "/support/new", "/freefire", "/freefire-accounts", "/subscriptions", in HUBS.keys -> stack = stack - route + route
                        "/security", "/referrals", "/transfers", "/gift-cards", "/cart", "/wishlist", "/notifications", "/crypto", "/prizes", "/posts", "/status", "/help", "/forgot-password", "/flash" -> stack = stack - route + route
                        "/admin", "/admin/profits", "/admin/spin", "/admin/analytics", "/admin/fraud", "/admin/flash-sales", "/admin/abtests", "/admin/subscriptions", "/admin/freefire-accounts", "/admin/codes", "/admin/codes?platform=PUBG+Codes", "/404", "/spin", "/my-codes", "/lounge" -> stack = stack - route + route
                        else -> if (route.substringBefore('?') in setOf("/reset-password", "/verify-email") || route.startsWith("/cart-success/") || route.startsWith("/category/") || route.startsWith("/support/") || route.removePrefix("/game/") in GAMES || route.removePrefix("/game/") in SUB_PLATFORMS || route.startsWith("/product/")) stack = stack - route + route
                            else if (listOf("/game/", "/admin", "/push-debug").none { route.startsWith(it) }) stack = stack - "/404" + "/404"
                            else Toast.makeText(this@MainActivity, "الصفحة دي لسه ما اتحوّلت: $route", Toast.LENGTH_SHORT).show()
                    }
                }
                BackHandler(enabled = stack.size > 1, onBack = back)
                BounceRoot { pages.SaveableStateProvider(stack.last()) {
                    val route = stack.last()
                    when (route) {
                        in GAMES.keys.map { "/game/$it" } -> GameScreen(GAMES.getValue(route.removePrefix("/game/")), go)
                        "/freefire" -> HubScreen(FREEFIRE_HUB, go)
                        "/freefire-accounts" -> FreefireAccountsScreen(go)
                        "/subscriptions" -> SubscriptionsScreen(go)
                        in SUB_PLATFORMS.keys.map { "/game/$it" } -> SubPackagesScreen(SUB_PLATFORMS.getValue(route.removePrefix("/game/")), go)
                        in HUBS.keys -> HubScreen(HUBS.getValue(route), go)
                        "/categories" -> CategoriesScreen(go, back)
                        "/wallet" -> WalletScreen(go, back)
                        "/account" -> AccountScreen(go)
                        "/login" -> LoginScreen(go)
                        "/register" -> RegisterScreen(go)
                        "/orders" -> OrdersScreen(go, back)
                        "/support" -> SupportScreen(go)
                        "/support/new" -> SupportNewScreen(go)
                        "/status" -> StatusScreen(go, back)
                        "/help" -> HelpScreen(go, back)
                        "/posts" -> PostsScreen(go, back)
                        "/cart" -> CartScreen(go)
                        "/security" -> SecurityScreen(go, back)
                        "/referrals" -> ReferralsScreen(go, back)
                        "/transfers" -> TransfersScreen(go, back)
                        "/gift-cards" -> GiftCardsScreen(go, back)
                        "/wishlist" -> WishlistScreen(go, back)
                        "/notifications" -> NotificationsScreen(go, back)
                        "/crypto" -> CryptoScreen(go)
                        "/prizes" -> PrizesScreen(go, back)
                        "/forgot-password" -> ForgotScreen(go)
                        "/flash" -> FlashScreen(go)
                        "/404" -> NotFoundScreen(go)
                        "/spin" -> SpinScreen(go)
                        "/admin" -> AdminScreen(go)
                        "/admin/profits" -> AdminProfitsScreen(go)
                        "/admin/spin" -> AdminSpinScreen(go)
                        "/admin/analytics" -> AdminAnalyticsScreen(go)
                        "/admin/fraud" -> AdminFraudScreen(go)
                        "/admin/flash-sales" -> AdminFlashSalesScreen(go)
                        "/admin/abtests" -> AdminAbTestsScreen(go)
                        "/admin/subscriptions" -> AdminSubscriptionsScreen(go)
                        "/admin/freefire-accounts" -> AdminFfAccountsScreen(go)
                        "/admin/codes" -> AdminCodesScreen(false, go)
                        "/admin/codes?platform=PUBG+Codes" -> AdminCodesScreen(true, go)
                        "/my-codes" -> MyCodesScreen(go)
                        "/lounge" -> LoungeScreen(go)
                        else -> {
                            val ticketId = route.removePrefix("/support/").takeIf { route.startsWith("/support/") }?.toIntOrNull()
                            val productId = route.takeIf { it.startsWith("/product/") }?.removePrefix("/product/")?.toIntOrNull()
                            val token = route.substringAfter("token=", "").substringBefore('&')
                            if (route.substringBefore('?') == "/reset-password") ResetPasswordScreen(token, go)
                            else if (route.substringBefore('?') == "/verify-email") VerifyEmailScreen(token, go)
                            else if (route.startsWith("/cart-success/")) CartSuccessScreen(route.removePrefix("/cart-success/"), go)
                            else if (route.startsWith("/category/")) CategoryScreen(route.removePrefix("/category/"), go, back)
                            else if (productId != null) ProductScreen(productId, go, back)
                            else if (ticketId != null) SupportDetailScreen(ticketId, go) else HomeScreen(go)
                        }
                    }
                } }
            }
        }
    }
}
