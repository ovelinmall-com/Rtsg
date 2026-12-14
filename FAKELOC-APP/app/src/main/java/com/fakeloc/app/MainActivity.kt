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

    // اسم المدينة إلى (خط العرض، خط الطول) — إحداثيات قريبة من مراكز المدن
    // ومعالم مزدحمة بدل نقاط فاضية أو صحراء
    private val cities = linkedMapOf(
        "عطبرة - السوق" to (17.6979 to 33.9922),
        "الخرطوم - وسط البلد" to (15.5881 to 32.5341),
        "بورتسودان - الكورنيش" to (19.6160 to 37.2164),
        "الرياض - مركز المملكة" to (24.7116 to 46.6753),
        "جدة - الكورنيش" to (21.5429 to 39.1728),
        "مكة - الحرم" to (21.4225 to 39.8262),
        "المدينة - الحرم النبوي" to (24.4672 to 39.6111),
        "الدمام - الكورنيش" to (26.4333 to 50.1033),
        "القاهرة - ميدان التحرير" to (30.0444 to 31.2357),
        "دبي - برج خليفة" to (25.1972 to 55.2744),
        "اسطنبول - تقسيم" to (41.0370 to 28.9850),
        "لندن - بيج بن" to (51.5007 to -0.1246),
        "باريس - برج إيفل" to (48.8584 to 2.2945),
        "برلين - بوابة براندنبورغ" to (52.5163 to 13.3777),
        "روما - الكولوسيوم" to (41.8902 to 12.4922),
        "مدريد - بويرتا ديل سول" to (40.4169 to -3.7033)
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
