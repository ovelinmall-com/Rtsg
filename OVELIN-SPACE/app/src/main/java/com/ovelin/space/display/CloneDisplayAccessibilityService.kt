package com.ovelin.space.display

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.content.ComponentName
import android.content.Context
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.accessibility.AccessibilityEvent
import android.graphics.Path

/**
 * User-enabled input bridge for the Iskander clone preview.
 * Gestures are explicitly targeted at the selected clone's logical display id (API 30+).
 * The service does not inspect window contents or collect accessibility text/events.
 */
class CloneDisplayAccessibilityService : AccessibilityService() {

    override fun onServiceConnected() {
        super.onServiceConnected()
        connectedService = this
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit

    override fun onInterrupt() = Unit

    override fun onDestroy() {
        if (connectedService === this) connectedService = null
        super.onDestroy()
    }

    companion object {
        @Volatile
        private var connectedService: CloneDisplayAccessibilityService? = null

        fun isConnected(): Boolean = connectedService != null

        fun isEnabledByUser(context: Context): Boolean {
            val expected = ComponentName(context, CloneDisplayAccessibilityService::class.java)
                .flattenToString()
            val enabled = Settings.Secure.getString(
                context.contentResolver,
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
            ) ?: return false
            return enabled.split(':').any { it.equals(expected, ignoreCase = true) }
        }

        /** Dispatch one mapped touch path to the clone display, never to DEFAULT_DISPLAY. */
        fun dispatchPath(displayId: Int, path: Path, durationMs: Long): Boolean {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R || displayId < 0) return false
            val service = connectedService ?: return false
            return try {
                val gesture = GestureDescription.Builder()
                    .addStroke(
                        GestureDescription.StrokeDescription(
                            Path(path),
                            0L,
                            durationMs.coerceIn(40L, 10_000L),
                        ),
                    )
                    .setDisplayId(displayId)
                    .build()
                service.dispatchGesture(gesture, null, Handler(Looper.getMainLooper()))
            } catch (_: Throwable) {
                false
            }
        }
    }
}
