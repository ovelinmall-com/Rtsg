package com.ovelinmall.nativeapp

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.core.view.WindowCompat

/**
 * Keep routes with implemented Compose screens native. Every other path is resolved by the
 * bundled, original React build so no source route silently falls back to the home screen.
 */
private fun usesOriginalReactScreen(route: String): Boolean {
    val path = route.substringBefore('?').substringBefore('#')
    // Remaining React is deliberately limited to the unconverted administration area and
    // the internal push-debug tool. Customer routes never silently render the React bundle.
    if (path == "/admin" || path == "/admin/codes" || path == "/admin/orders" ||
        path == "/admin/analytics" || path == "/admin/login") return false
    return path.startsWith("/admin") || path == "/push-debug"
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Th.RubyDark.toArgb()
        WindowCompat.getInsetsController(window, window.decorView).isAppearanceLightStatusBars = false
        setContent {
            val d = LocalDensity.current
            var route by remember { mutableStateOf("/") }
            var previousRoute by remember { mutableStateOf("/") }
            val navigate: (String) -> Unit = { target ->
                when {
                    target.startsWith("/") -> { previousRoute = route; route = target }
                    else -> Toast.makeText(this@MainActivity, "مسار غير صالح: $target", Toast.LENGTH_SHORT).show()
                }
            }
            BackHandler(route != "/" && !usesOriginalReactScreen(route)) {
                route = if (previousRoute != route) previousRoute else when {
                    route.startsWith("/product/") -> "/categories"
                    route.startsWith("/game/") || route.startsWith("/category/") || route.startsWith("/hub/") -> "/"
                    route == "/cart" -> "/categories"
                    route.startsWith("/admin") -> "/admin"
                    else -> "/"
                }
            }
            SideEffect {
                val lightStatusBar = route == "/orders" || route == "/categories" || route.startsWith("/category/") || route.startsWith("/game/") || route.startsWith("/hub/") || route.startsWith("/product/") || route == "/cart"
                window.statusBarColor = if (lightStatusBar) android.graphics.Color.WHITE else Th.RubyDark.toArgb()
                WindowCompat.getInsetsController(window, window.decorView).isAppearanceLightStatusBars = lightStatusBar
            }
            CompositionLocalProvider(
                LocalDensity provides Density(d.density, 1f),
                LocalLayoutDirection provides LayoutDirection.Rtl
            ) {
                when {
                    usesOriginalReactScreen(route) -> WebFallbackScreen(route, navigate)
                    route == "/" -> HomeScreen(navigate)
                    route == "/posts" -> NativePostsScreen(navigate)
                    route == "/login" -> LoginScreen(navigate)
                    route == "/register" -> RegisterScreen(navigate)
                    route == "/auth/google/callback" || route.startsWith("/auth/google/callback?") -> NativeGoogleCallbackScreen(route, navigate)
                    route.startsWith("/verify-email") -> VerifyEmailScreen(route.substringAfter("token=", "").substringBefore("&"), navigate)
                    route.startsWith("/cart-success/") -> CartSuccessScreen(route.removePrefix("/cart-success/"), navigate)
                    route == "/forgot-password" -> ForgotPasswordScreen(navigate)
                    route.startsWith("/reset-password") -> ResetPasswordScreen(route.substringAfter("token=", "").substringBefore("&"), navigate)
                    route == "/categories" -> CategoriesScreen(navigate)
                    route.startsWith("/category/") -> CategoryScreen(route.removePrefix("/category/"), navigate)
                    route.startsWith("/product/") -> ProductDetailScreen(route.removePrefix("/product/").substringBefore('?').toIntOrNull() ?: 0, navigate)
                    route == "/cart" -> NativeCartScreen(navigate)
                    route == "/account" -> NativeAccountScreen(navigate)
                    route == "/developer-api" -> NativeDeveloperApiScreen(navigate)
                    route == "/my-codes" -> MyCodesScreen(navigate)
                    route in setOf("/freefire", "/pubg", "/cod", "/coc", "/cr", "/ml", "/fc", "/fn", "/vl", "/bs", "/hok", "/sg", "/rb", "/gi") -> NativeGameHubScreen(route, navigate)
                    route == "/freefire-accounts" -> NativeFreefireAccountsScreen(navigate)
                    route.startsWith("/game/") -> GameCatalogScreen(android.net.Uri.decode(route.removePrefix("/game/").substringBefore('?')), navigate)
                    route.startsWith("/social2/") -> GameCatalogScreen(android.net.Uri.decode(route.removePrefix("/social2/").substringBefore('?')), navigate)
                    route == "/wallet" -> WalletScreen(navigate)
                    route == "/orders" -> NativeOrdersScreen(navigate)
                    route == "/referrals" -> NativeReferralsScreen(navigate)
                    route == "/support" -> NativeSupportListScreen(navigate)
                    route == "/support/new" -> NativeSupportNewScreen(navigate)
                    route.startsWith("/support/") -> NativeSupportDetailScreen(route, navigate)
                    route == "/lounge" -> NativeLoungeScreen(navigate)
                    route == "/transfers" -> NativeTransfersScreen(navigate)
                    route == "/security" -> NativeSecurityScreen(navigate)
                    route == "/help" -> NativeHelpScreen(navigate)
                    route == "/notifications" -> NativeNotificationsScreen(navigate)
                    route == "/wishlist" -> NativeWishlistScreen(navigate)
                    route == "/gift-cards" -> NativeGiftCardsScreen(navigate)
                    route == "/status" -> NativeStatusScreen(navigate)
                    route == "/prizes" -> NativePrizesScreen(navigate)
                    route == "/spin" -> NativeSpinScreen(navigate)
                    route == "/flash" -> NativeFlashScreen(navigate)
                    route == "/subscriptions" -> NativeSubscriptionsScreen(navigate)
                    route == "/crypto" -> NativeCryptoScreen(navigate)
                    route == "/admin" -> AdminHomeScreen(navigate)
                    route == "/admin/codes" -> AdminCodesScreen(navigate)
                    route == "/admin/orders" -> AdminOrdersScreen(navigate)
                    route == "/admin/analytics" -> AdminAnalyticsScreen(navigate)
                    route == "/admin/login" -> AdminLoginPlaceholder(navigate)
                    else -> NativeNotFoundScreen(navigate)
                }
            }
        }
    }
}
