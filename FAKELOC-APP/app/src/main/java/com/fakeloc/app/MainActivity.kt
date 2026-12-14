package com.fakeloc.app

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {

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
            text = "أول مرة: افتح Developer options واختار هذا التطبيق في Select mock location app"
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
        add("عطبرة") { go(17.7022, 33.9861) }
        add("الرياض - السعودية") { go(24.7136, 46.6753) }
        add("جدة - السعودية") { go(21.4858, 39.1925) }
        add("إيقاف") { stopService(Intent(this, MockService::class.java)) }

        setContentView(root)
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
}
