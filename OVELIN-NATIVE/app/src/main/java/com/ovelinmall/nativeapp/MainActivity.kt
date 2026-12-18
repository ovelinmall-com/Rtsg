package com.ovelinmall.nativeapp

import android.os.Bundle
import android.widget.Toast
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
                HomeScreen { route ->
                    Toast.makeText(this@MainActivity, "الصفحة دي لسه ما اتحوّلت: $route", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }
}
