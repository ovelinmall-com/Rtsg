package com.ovelin.space.qa

import android.app.Activity
import android.app.ActivityOptions
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.SurfaceHolder
import android.view.SurfaceView
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import java.util.UUID
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Transparent QA harness. It creates a real, app-owned Android VirtualDisplay and starts only
 * Iskander's own probe Activity on that display. It deliberately does not route cloned APKs here.
 */
class QaVirtualDisplayHostActivity : Activity(), SurfaceHolder.Callback {
    private lateinit var surfaceView: SurfaceView
    private lateinit var statusView: TextView
    private lateinit var testId: String
    private lateinit var displayManager: DisplayManager

    private var virtualDisplay: VirtualDisplay? = null
    private val handler = Handler(Looper.getMainLooper())
    private val pollReport = object : Runnable {
        override fun run() {
            renderProbeReport()
            if (!isFinishing && !isDestroyed) handler.postDelayed(this, REPORT_POLL_MS)
        }
    }

    private var expectedWidthPx = 0
    private var expectedHeightPx = 0
    private var expectedDensityDpi = 0
    private var expectedWidthDp = 0
    private var expectedHeightDp = 0
    private var expectedOrientation = "PORTRAIT"
    private var instanceId = ""
    private var ownsTestSlot = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ownsTestSlot = ACTIVE_TEST.compareAndSet(false, true)
        if (!ownsTestSlot) {
            finishWithMessage("في اختبار شاشة افتراضية تاني شغال بالفعل. اقفلو قبل بدء اختبار جديد.")
            return
        }
        testId = UUID.randomUUID().toString()
        instanceId = intent.getStringExtra(EXTRA_INSTANCE_ID).orEmpty()
        expectedWidthPx = intent.getIntExtra(EXTRA_WIDTH_PX, 0)
        expectedHeightPx = intent.getIntExtra(EXTRA_HEIGHT_PX, 0)
        expectedDensityDpi = intent.getIntExtra(EXTRA_DENSITY_DPI, 0)
        expectedWidthDp = intent.getIntExtra(EXTRA_WIDTH_DP, 0)
        expectedHeightDp = intent.getIntExtra(EXTRA_HEIGHT_DP, 0)
        expectedOrientation = intent.getStringExtra(EXTRA_ORIENTATION) ?: "PORTRAIT"

        if (expectedWidthPx <= 0 || expectedHeightPx <= 0 || expectedDensityDpi <= 0 ||
            expectedWidthDp <= 0 || expectedHeightDp <= 0
        ) {
            finishWithMessage("ملف اختبار غير صالح: أبعاد الشاشة أو الكثافة ناقصة.")
            return
        }

        val memoryInfo = android.app.ActivityManager.MemoryInfo()
        getSystemService(android.app.ActivityManager::class.java)?.getMemoryInfo(memoryInfo)
        if (memoryInfo.lowMemory || memoryInfo.availMem < MIN_AVAILABLE_MEMORY_BYTES) {
            finishWithMessage("الذاكرة المتاحة قليلة لاختبار شاشة افتراضية بالدقة دي. حرّر الذاكرة وجرب تاني.")
            return
        }

        displayManager = getSystemService(Context.DISPLAY_SERVICE) as DisplayManager
        buildHostUi()
        handler.post(pollReport)
    }

    private fun buildHostUi() {
        val root = FrameLayout(this).apply {
            setBackgroundColor(0xFF0B0F14.toInt())
        }
        surfaceView = SurfaceView(this).apply {
            holder.addCallback(this@QaVirtualDisplayHostActivity)
            holder.setFixedSize(expectedWidthPx, expectedHeightPx)
        }
        root.addView(
            surfaceView,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT,
            ),
        )

        val panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), dp(12), dp(14), dp(12))
            setBackgroundColor(0xE6101720.toInt())
        }
        val title = TextView(this).apply {
            text = "اختبار شاشة افتراضية فعلية — QA فقط"
            textSize = 16f
            setTextColor(0xFFFFFFFF.toInt())
        }
        statusView = TextView(this).apply {
            text = "جاري تجهيز سطح العرض…"
            textSize = 12f
            setTextColor(0xFFB7C7D8.toInt())
            setPadding(0, dp(8), 0, dp(8))
        }
        val close = Button(this).apply {
            text = "إغلاق الاختبار"
            setOnClickListener { finish() }
        }
        panel.addView(title)
        panel.addView(statusView)
        panel.addView(close)
        val panelParams = FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT,
            FrameLayout.LayoutParams.WRAP_CONTENT,
            Gravity.TOP,
        )
        root.addView(panel, panelParams)
        setContentView(root)
    }

    override fun surfaceCreated(holder: SurfaceHolder) {
        if (virtualDisplay != null || isFinishing) return
        createAndLaunchProbe(holder)
    }

    override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) = Unit

    override fun surfaceDestroyed(holder: SurfaceHolder) {
        releaseVirtualDisplay("اتقفل سطح العرض.")
    }

    private fun createAndLaunchProbe(holder: SurfaceHolder) {
        if (!packageManager.hasSystemFeature(PackageManager.FEATURE_ACTIVITIES_ON_SECONDARY_DISPLAYS)) {
            setStatus("الجهاز ما بيدعم تشغيل Activities على شاشة ثانوية؛ ما تم تشغيل الاختبار.")
            return
        }

        val created = runCatching {
            displayManager.createVirtualDisplay(
                "Iskander-QA-$instanceId",
                expectedWidthPx,
                expectedHeightPx,
                expectedDensityDpi,
                holder.surface,
                0, // Private, own-content display. No mirroring and no third-party activity access.
            )
        }.getOrNull()

        if (created == null) {
            setStatus("Android رفض إنشاء VirtualDisplay. لم يتم استخدام شاشة الهاتف كبديل.")
            return
        }
        virtualDisplay = created

        val probeIntent = Intent(this, QaVirtualDisplayProbeActivity::class.java).apply {
            putExtra(QaVirtualDisplayProbeActivity.EXTRA_TEST_ID, testId)
            putExtra(QaVirtualDisplayProbeActivity.EXTRA_INSTANCE_ID, instanceId)
            putExtra(QaVirtualDisplayProbeActivity.EXTRA_EXPECTED_WIDTH_PX, expectedWidthPx)
            putExtra(QaVirtualDisplayProbeActivity.EXTRA_EXPECTED_HEIGHT_PX, expectedHeightPx)
            putExtra(QaVirtualDisplayProbeActivity.EXTRA_EXPECTED_DENSITY_DPI, expectedDensityDpi)
            putExtra(QaVirtualDisplayProbeActivity.EXTRA_EXPECTED_WIDTH_DP, expectedWidthDp)
            putExtra(QaVirtualDisplayProbeActivity.EXTRA_EXPECTED_HEIGHT_DP, expectedHeightDp)
            putExtra(QaVirtualDisplayProbeActivity.EXTRA_EXPECTED_ORIENTATION, expectedOrientation)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
                !ActivityManagerCompat.isStartAllowed(this, created.display.displayId, probeIntent)
            ) {
                releaseVirtualDisplay("Android منع تشغيل نشاط الاختبار على الشاشة الافتراضية.")
                return
            }
            val options = ActivityOptions.makeBasic().setLaunchDisplayId(created.display.displayId)
            startActivity(probeIntent, options.toBundle())
            setStatus("تم إنشاء شاشة Android الافتراضية رقم ${created.display.displayId}. في انتظار قراءات النشاط الموجود عليها…")
        } catch (error: Throwable) {
            releaseVirtualDisplay("فشل تشغيل نشاط الفحص على الشاشة الافتراضية: ${error.javaClass.simpleName}")
        }
    }

    private fun renderProbeReport() {
        val report = getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
            .getString(REPORT_PREFIX + testId, null)
        if (report != null) setStatus(report)
    }

    private fun setStatus(message: String) {
        if (::statusView.isInitialized) statusView.text = message
    }

    private fun releaseVirtualDisplay(message: String) {
        virtualDisplay?.let { display ->
            runCatching { display.release() }
        }
        virtualDisplay = null
        setStatus(message)
    }

    private fun finishWithMessage(message: String) {
        setContentView(TextView(this).apply {
            text = message
            textSize = 16f
            setPadding(dp(24), dp(24), dp(24), dp(24))
        })
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    override fun onDestroy() {
        handler.removeCallbacks(pollReport)
        releaseVirtualDisplay("انتهى اختبار الشاشة الافتراضية.")
        if (ownsTestSlot) ACTIVE_TEST.set(false)
        super.onDestroy()
    }

    companion object {
        const val EXTRA_INSTANCE_ID = "qa.instance_id"
        const val EXTRA_WIDTH_PX = "qa.width_px"
        const val EXTRA_HEIGHT_PX = "qa.height_px"
        const val EXTRA_DENSITY_DPI = "qa.density_dpi"
        const val EXTRA_WIDTH_DP = "qa.width_dp"
        const val EXTRA_HEIGHT_DP = "qa.height_dp"
        const val EXTRA_ORIENTATION = "qa.orientation"

        private const val PREFS_NAME = "qa_virtual_display_probe"
        private const val REPORT_PREFIX = "report."
        private const val REPORT_POLL_MS = 350L
        private const val MIN_AVAILABLE_MEMORY_BYTES = 200L * 1024L * 1024L
        private val ACTIVE_TEST = AtomicBoolean(false)

        fun createIntent(
            context: Context,
            instanceId: String,
            widthPx: Int,
            heightPx: Int,
            densityDpi: Int,
            widthDp: Int,
            heightDp: Int,
            orientation: String,
        ): Intent = Intent(context, QaVirtualDisplayHostActivity::class.java).apply {
            putExtra(EXTRA_INSTANCE_ID, instanceId)
            putExtra(EXTRA_WIDTH_PX, widthPx)
            putExtra(EXTRA_HEIGHT_PX, heightPx)
            putExtra(EXTRA_DENSITY_DPI, densityDpi)
            putExtra(EXTRA_WIDTH_DP, widthDp)
            putExtra(EXTRA_HEIGHT_DP, heightDp)
            putExtra(EXTRA_ORIENTATION, orientation)
        }
    }
}

/** Small compatibility wrapper for the API-29 secondary-display launch policy check. */
private object ActivityManagerCompat {
    fun isStartAllowed(context: Context, displayId: Int, intent: Intent): Boolean =
        context.getSystemService(android.app.ActivityManager::class.java)
            ?.isActivityStartAllowedOnDisplay(context, displayId, intent)
            ?: false
}
