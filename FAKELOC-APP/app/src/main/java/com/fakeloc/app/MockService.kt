package com.fakeloc.app

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.location.Criteria
import android.location.Location
import android.location.LocationManager
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.SystemClock
import android.widget.Toast

class MockService : Service() {

    private val handler = Handler(Looper.getMainLooper())
    private var lat = 0.0
    private var lon = 0.0
    private var lm: LocationManager? = null
    private val provider = LocationManager.GPS_PROVIDER

    private val tick = object : Runnable {
        override fun run() {
            try {
                val l = Location(provider).apply {
                    latitude = lat
                    longitude = lon
                    accuracy = 5f
                    altitude = 0.0
                    time = System.currentTimeMillis()
                    elapsedRealtimeNanos = SystemClock.elapsedRealtimeNanos()
                }
                lm?.setTestProviderLocation(provider, l)
                handler.postDelayed(this, 1000)
            } catch (e: Exception) {
                fail("خطأ: " + e.message)
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        try {
            startForeground(1, buildNotification())
        } catch (e: Exception) {
            fail("اسمح بإذن الموقع أولًا")
            return START_NOT_STICKY
        }

        lat = intent?.getDoubleExtra("lat", 0.0) ?: 0.0
        lon = intent?.getDoubleExtra("lon", 0.0) ?: 0.0

        try {
            val m = getSystemService(LOCATION_SERVICE) as LocationManager
            lm = m
            try { m.removeTestProvider(provider) } catch (_: Exception) {}
            m.addTestProvider(
                provider, false, false, false, false,
                true, true, true, Criteria.POWER_LOW, Criteria.ACCURACY_FINE
            )
            m.setTestProviderEnabled(provider, true)
        } catch (e: SecurityException) {
            fail("اختار التطبيق في Developer options ← Select mock location app")
            return START_NOT_STICKY
        } catch (e: Exception) {
            fail("خطأ: " + e.message)
            return START_NOT_STICKY
        }

        handler.removeCallbacks(tick)
        handler.post(tick)
        return START_STICKY
    }

    private fun fail(msg: String) {
        Toast.makeText(this, msg, Toast.LENGTH_LONG).show()
        stopSelf()
    }

    override fun onDestroy() {
        handler.removeCallbacks(tick)
        try { lm?.removeTestProvider(provider) } catch (_: Exception) {}
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun buildNotification(): Notification {
        val channelId = "mock"
        getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(channelId, "Mock location", NotificationManager.IMPORTANCE_LOW)
        )
        return Notification.Builder(this, channelId)
            .setContentTitle("الموقع المزيف شغال")
            .setSmallIcon(android.R.drawable.ic_menu_mylocation)
            .build()
    }
}
