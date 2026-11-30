package com.ovelin.space.location

import android.content.Context
import android.location.Criteria
import android.location.Location
import android.location.LocationManager
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.os.Build
import android.content.pm.PackageManager
import top.niunaijun.blackbox.fake.frameworks.BLocationManager

/**
 * Registers Iskander's Android Test Location Provider for the virtual-app location bridge.
 *
 * IMPORTANT: the provider ID is exactly "Gps" (capital G). Android's standard provider IDs
 * are lower-case ("gps", "network", "passive", and "fused"). AOSP compares these IDs using
 * exact String equality; it does not lowercase provider names. Therefore "Gps" is a separate
 * custom ID and is not the built-in "gps" provider. Do not change this comparison to
 * equals(ignoreCase = true), or this deliberate, case-sensitive distinction is lost.
 *
 * Android marks locations published through the Test Provider API as mock locations.
 */
object AtbaraMockLocationProvider {
    const val PROVIDER_NAME = "Gps"
    private const val PREFS = "atbara_mock_location"
    private const val ENABLED_KEY = "enabled"
    private const val PROVIDER_OWNED_KEY = "provider_owned_Gps"
    // Older builds registered the custom provider as "Gpps" and stored ownership here.
    private const val LEGACY_PROVIDER_NAME = "Gpps"
    private const val LEGACY_PROVIDER_OWNED_KEY = "provider_owned"
    private const val LATITUDE = 17.70217
    private const val LONGITUDE = 33.98638
    private const val UPDATE_INTERVAL_MS = 5_000L

    private val handler = Handler(Looper.getMainLooper())
    @Volatile private var appContext: Context? = null
    @Volatile private var tickerStarted = false

    private val ticker = object : Runnable {
        override fun run() {
            val context = appContext ?: return
            if (!isEnabled(context)) {
                tickerStarted = false
                context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                    .edit().putBoolean(ENABLED_KEY, false).apply()
                BLocationManager.get().setAtbaraProviderReady(false)
                appContext = null
                return
            }
            runCatching { publish(context) }
                .onFailure {
                    android.util.Log.w("AtbaraMockProvider", "Provider refresh failed", it)
                    BLocationManager.get().setAtbaraProviderReady(false)
                    context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                        .edit().putBoolean(ENABLED_KEY, false).apply()
                    tickerStarted = false
                    appContext = null
                    return
                }
            if (!verifyProvider(context)) {
                BLocationManager.get().setAtbaraProviderReady(false)
                context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                    .edit().putBoolean(ENABLED_KEY, false).apply()
                tickerStarted = false
                appContext = null
                return
            }
            handler.postDelayed(this, UPDATE_INTERVAL_MS)
        }
    }

    @Suppress("DEPRECATION")
    fun enable(context: Context): String {
        val app = context.applicationContext
        // Fail closed first, even if the LocationManager service itself is unavailable.
        BLocationManager.get().setAtbaraProviderReady(false)
        val manager = app.getSystemService(LocationManager::class.java)
            ?: return "LocationManager service is unavailable."
        // Never consult the phone's built-in gps/network provider. This feature publishes
        // and verifies only the private test-provider ID "Gps".
        if (app.checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            return "صلاحية الموقع الدقيق غير ممنوحة؛ لم يتم تفعيل عطبرة."
        }
        return try {
            val prefs = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            // Upgrade cleanup: remove only the old test-provider ID if the previous Iskander
            // build explicitly recorded that it owned it. This never targets Android's providers.
            if (prefs.getBoolean(LEGACY_PROVIDER_OWNED_KEY, false)) {
                if (manager.allProviders.any { it == LEGACY_PROVIDER_NAME }) {
                    manager.removeTestProvider(LEGACY_PROVIDER_NAME)
                }
                prefs.edit().putBoolean(LEGACY_PROVIDER_OWNED_KEY, false).apply()
            }

            // These are Android's built-in IDs. Compare exact strings, not case-insensitively:
            // "Gps" is deliberately distinct from the built-in "gps" on standard AOSP Android.
            val reservedNames = setOf(
                LocationManager.GPS_PROVIDER,      // "gps"
                LocationManager.NETWORK_PROVIDER,  // "network"
                LocationManager.PASSIVE_PROVIDER,  // "passive"
                "fused",
            )
            if (PROVIDER_NAME in reservedNames) {
                return "Refusing to register a built-in Android provider ID. Original providers were left untouched."
            }

            // Only an exact ID match is a collision in Android's provider registry.
            // Never call addTestProvider when an exact-name provider already exists: that API
            // replaces a provider with the same name. Reuse it only when Iskander previously
            // registered this exact test-provider ID; otherwise fail closed.
            val existingProvider = manager.allProviders.firstOrNull { it == PROVIDER_NAME }
            val providerWasOwned = prefs.getBoolean(PROVIDER_OWNED_KEY, false)
            if (existingProvider != null && !providerWasOwned) {
                return "Provider ID '$existingProvider' already exists and is not recorded as Iskander-owned. Nothing was changed."
            }

            if (existingProvider == null) {
                manager.addTestProvider(
                    PROVIDER_NAME,
                    false,  // requiresNetwork
                    false,  // requiresSatellite
                    false,  // requiresCell
                    false,  // hasMonetaryCost
                    true,   // supportsAltitude
                    true,   // supportsSpeed
                    true,   // supportsBearing
                    Criteria.POWER_LOW,
                    Criteria.ACCURACY_FINE,
                )
                prefs.edit().putBoolean(PROVIDER_OWNED_KEY, true).apply()
            }
            manager.setTestProviderEnabled(PROVIDER_NAME, true)
            publish(app)
            if (!verifyProvider(app)) {
                prefs.edit().putBoolean(ENABLED_KEY, false).apply()
                BLocationManager.get().setAtbaraProviderReady(false)
                return "تم تسجيل المزوّد لكن اختبار القراءة الفعلية فشل؛ عطبرة غير مفعّلة."
            }
            prefs.edit().putBoolean(ENABLED_KEY, true).apply()
            BLocationManager.get().setAtbaraProviderReady(true)
            if (!BLocationManager.get().isAtbaraProviderReady()) {
                prefs.edit().putBoolean(ENABLED_KEY, false).apply()
                BLocationManager.get().setAtbaraProviderReady(false)
                return "المزوّد موجود، لكن محرك Iskander لم يؤكد الجاهزية؛ لم أعتبر الميزة شغّالة."
            }
            appContext = app
            startTicker()
            "شغّال فعلياً: أندرويد رجّع إحداثيات عطبرة من المزوّد Gps، ومحرك Iskander أكد الجاهزية."
        } catch (security: SecurityException) {
            "Android denied mock-provider access. In Developer options, select Iskander under 'Select mock location app', then try again."
        } catch (error: Exception) {
            "Could not activate the Atbara provider: ${error.message ?: error.javaClass.simpleName}"
        }
    }

    @Suppress("DEPRECATION")
    fun disable(context: Context): String {
        val app = context.applicationContext
        handler.removeCallbacks(ticker)
        tickerStarted = false
        appContext = null
        BLocationManager.get().setAtbaraProviderReady(false)
        val prefs = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(ENABLED_KEY, false).apply()
        return try {
            val manager = app.getSystemService(LocationManager::class.java)
                ?: return "LocationManager service is unavailable."
            var removedAny = false

            if (prefs.getBoolean(PROVIDER_OWNED_KEY, false)) {
                if (manager.allProviders.any { it == PROVIDER_NAME }) {
                    manager.removeTestProvider(PROVIDER_NAME)
                    removedAny = true
                }
                prefs.edit().putBoolean(PROVIDER_OWNED_KEY, false).apply()
            }

            // Also clean the previous build's provider only when its old ownership flag is set.
            if (prefs.getBoolean(LEGACY_PROVIDER_OWNED_KEY, false)) {
                if (manager.allProviders.any { it == LEGACY_PROVIDER_NAME }) {
                    manager.removeTestProvider(LEGACY_PROVIDER_NAME)
                    removedAny = true
                }
                prefs.edit().putBoolean(LEGACY_PROVIDER_OWNED_KEY, false).apply()
            }

            if (removedAny) "Atbara test provider stopped."
            else "No Iskander-owned test provider was registered; no system provider was touched."
        } catch (security: SecurityException) {
            "The provider could not be removed because Android no longer grants mock-provider access. Remove Iskander from the mock-location-app setting."
        } catch (error: Exception) {
            "Could not stop the Atbara provider: ${error.message ?: error.javaClass.simpleName}"
        }
    }

    fun isEnabled(context: Context): Boolean = verifyProvider(context.applicationContext)

    /** A real read-back check against our custom provider only; never reads gps/network. */
    @Suppress("DEPRECATION")
    fun verifyProvider(context: Context): Boolean {
        return try {
            val manager = context.getSystemService(LocationManager::class.java) ?: return false
            if (!manager.allProviders.contains(PROVIDER_NAME)) return false
            if (!manager.isProviderEnabled(PROVIDER_NAME)) return false
            val location = manager.getLastKnownLocation(PROVIDER_NAME) ?: return false
            val rightCoordinates =
                kotlin.math.abs(location.latitude - LATITUDE) < 0.0005 &&
                kotlin.math.abs(location.longitude - LONGITUDE) < 0.0005
            val mock = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                location.isMock
            } else {
                location.isFromMockProvider
            }
            rightCoordinates && mock
        } catch (_: SecurityException) {
            false
        } catch (_: Throwable) {
            false
        }
    }

    fun status(context: Context): String = if (verifyProvider(context.applicationContext) && BLocationManager.get().isAtbaraProviderReady()) {
        "الحالة: شغّال فعلياً — تم التحقق من إحداثيات عطبرة وعلامة Mock، ومحرك Iskander أكد الجاهزية."
    } else {
        "الحالة: غير شغّال — لم يتم التحقق من مزوّد عطبرة؛ التطبيقات لن تستقبل موقع الهاتف الحقيقي من مسار Iskander."
    }

    fun restoreIfEnabled(context: Context) {
        val app = context.applicationContext
        val wasEnabled = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getBoolean(ENABLED_KEY, false)
        if (wasEnabled) {
            val result = enable(app)
            if (!result.startsWith("شغّال فعلياً")) {
                android.util.Log.w("AtbaraMockProvider", result)
            }
        } else {
            BLocationManager.get().setAtbaraProviderReady(false)
        }
    }

    @Suppress("DEPRECATION")
    private fun publish(context: Context) {
        val manager = context.getSystemService(LocationManager::class.java)
            ?: throw IllegalStateException("LocationManager service is unavailable")
        val location = Location(PROVIDER_NAME).apply {
            latitude = LATITUDE
            longitude = LONGITUDE
            altitude = 0.0
            accuracy = 5f
            speed = 0f
            bearing = 0f
            time = System.currentTimeMillis()
            elapsedRealtimeNanos = SystemClock.elapsedRealtimeNanos()
        }
        // The framework's Test Provider path is what sets Location.isMock() for clients.
        manager.setTestProviderLocation(PROVIDER_NAME, location)
    }

    private fun startTicker() {
        if (tickerStarted) handler.removeCallbacks(ticker)
        tickerStarted = true
        handler.post(ticker)
    }
}
