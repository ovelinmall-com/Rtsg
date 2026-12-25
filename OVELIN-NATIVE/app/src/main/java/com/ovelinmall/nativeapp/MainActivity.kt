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
                        "/categories", "/wallet", "/login" -> stack = stack - route + route
                        else -> Toast.makeText(this@MainActivity, "الصفحة دي لسه ما اتحوّلت: $route", Toast.LENGTH_SHORT).show()
                    }
                }
                BackHandler(enabled = stack.size > 1, onBack = back)
                pages.SaveableStateProvider(stack.last()) {
                    when (stack.last()) {
                        "/categories" -> CategoriesScreen(go, back)
                        "/wallet" -> WalletScreen(go, back)
                        "/login" -> LoginScreen(go)
                        else -> HomeScreen(go)
                    }
                }
            }
        }
    }
}
