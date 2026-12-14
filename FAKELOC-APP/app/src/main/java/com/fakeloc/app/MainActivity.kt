package com.fakeloc.app

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {

    // اسم المدينة إلى (خط العرض، خط الطول)
    private val cities = linkedMapOf(
        "عطبرة" to (17.7022 to 33.9861),
        "الخرطوم" to (15.5007 to 32.5599),
        "بورتسودان" to (19.6158 to 37.2164),
        "الرياض - السعودية" to (24.7136 to 46.6753),
        "جدة - السعودية" to (21.4858 to 39.1925),
        "مكة - السعودية" to (21.3891 to 39.8579),
        "المدينة المنورة - السعودية" to (24.5247 to 39.5692),
        "الدمام - السعودية" to (26.4207 to 50.0888),
        "القاهرة - مصر" to (30.0444 to 31.2357),
        "دبي - الإمارات" to (25.2048 to 55.2708),
        "اسطنبول - تركيا" to (41.0082 to 28.9784)
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        requestPermissions(
            arrayOf(
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.POST_NOTIFICATIONS
            ), 1
        )

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(48, 96, 48, 48)
        }

        fun add(text: String, action: () -> Unit) {
            root.addView(Button(this).apply {
                this.text = text
                setOnClickListener { action() }
            })
        }

        root.addView(TextView(this).apply {
            text = "أول مرة: افتح Developer options واختار هذا التطبيق في Select mock location app، وبعدين اسمح بتجاهل توفير البطارية عشان الخدمة ما توقف"
            textSize = 15f
            setPadding(0, 0, 0, 32)
        })

        add("فتح Developer options") {
            try {
                startActivity(Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS))
            } catch (e: Exception) {
                Toast.makeText(this, "فعّل Developer options أولًا", Toast.LENGTH_LONG).show()
            }
        }

        add("تجاهل توفير البطارية") { requestBatteryExemption() }

        for ((name, coords) in cities) {
            add(name) { go(coords.first, coords.second) }
        }

        add("إيقاف") { stopService(Intent(this, MockService::class.java)) }

        val scroll = ScrollView(this)
        scroll.addView(root)
        setContentView(scroll)
    }

    private fun go(lat: Double, lon: Double) {
        try {
            startForegroundService(
                Intent(this, MockService::class.java)
                    .putExtra("lat", lat)
                    .putExtra("lon", lon)
            )
        } catch (e: Exception) {
            Toast.makeText(this, "اسمح بإذن الموقع أولًا", Toast.LENGTH_LONG).show()
        }
    }

    private fun requestBatteryExemption() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) return
        val pm = getSystemService(POWER_SERVICE) as PowerManager
        if (pm.isIgnoringBatteryOptimizations(packageName)) {
            Toast.makeText(this, "مفعّل بالفعل", Toast.LENGTH_SHORT).show()
            return
        }
        try {
            startActivity(
                Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS)
                    .setData(Uri.parse("package:$packageName"))
            )
        } catch (e: Exception) {
            startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
        }
    }
}
