package com.ovelin.space.qa

import android.app.Activity
import android.os.Bundle
import android.util.DisplayMetrics
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import kotlin.math.abs

/**
 * Runs only on an Iskander-owned VirtualDisplay. These readings come from this Activity's real
 * Android Display/Resources context, not from a fabricated response to another app's API calls.
 */
class QaVirtualDisplayProbeActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val testId = intent.getStringExtra(EXTRA_TEST_ID).orEmpty()
        val instanceId = intent.getStringExtra(EXTRA_INSTANCE_ID).orEmpty()
        val expectedWidth = intent.getIntExtra(EXTRA_EXPECTED_WIDTH_PX, 0)
        val expectedHeight = intent.getIntExtra(EXTRA_EXPECTED_HEIGHT_PX, 0)
        val expectedDensity = intent.getIntExtra(EXTRA_EXPECTED_DENSITY_DPI, 0)
        val expectedWidthDp = intent.getIntExtra(EXTRA_EXPECTED_WIDTH_DP, 0)
        val expectedHeightDp = intent.getIntExtra(EXTRA_EXPECTED_HEIGHT_DP, 0)
        val expectedOrientation = intent.getStringExtra(EXTRA_EXPECTED_ORIENTATION) ?: "PORTRAIT"

        val metrics = DisplayMetrics()
        val currentDisplay = display
        if (currentDisplay != null) {
            @Suppress("DEPRECATION")
            currentDisplay.getRealMetrics(metrics)
        }
        val resourceMetrics = resources.displayMetrics
        val configuration = resources.configuration
        val actualOrientation = if (metrics.widthPixels <= metrics.heightPixels) "PORTRAIT" else "LANDSCAPE"
        val actualDpWidth = configuration.screenWidthDp
        val actualDpHeight = configuration.screenHeightDp

        val resolutionPass = metrics.widthPixels == expectedWidth && metrics.heightPixels == expectedHeight
        val densityPass = metrics.densityDpi == expectedDensity
        val resourcesPass = resourceMetrics.widthPixels == expectedWidth &&
            resourceMetrics.heightPixels == expectedHeight &&
            resourceMetrics.densityDpi == expectedDensity
        val logicalPass = abs(actualDpWidth - expectedWidthDp) <= 1 &&
            abs(actualDpHeight - expectedHeightDp) <= 1
        val orientationPass = actualOrientation == expectedOrientation
        val allPass = resolutionPass && densityPass && resourcesPass && logicalPass && orientationPass

        val lines = listOf(
            "اختبار Android VirtualDisplay — نتيجة مباشرة",
            "الحالة: ${if (allPass) "PASS" else "CHECK FAILED"}",
            "Display ID: ${currentDisplay?.displayId ?: -1}",
            "",
            "القيم المطلوبة:",
            "Resolution: $expectedWidth × $expectedHeight px",
            "Density: $expectedDensity dpi",
            "Orientation: $expectedOrientation",
            "",
            "قراءة Activity.display.getRealMetrics():",
            "Resolution: ${metrics.widthPixels} × ${metrics.heightPixels} px — ${if (resolutionPass) "PASS" else "FAIL"}",
            "Density: ${metrics.densityDpi} dpi — ${if (densityPass) "PASS" else "FAIL"}",
            "",
            "قراءة Activity.resources.displayMetrics:",
            "Resolution: ${resourceMetrics.widthPixels} × ${resourceMetrics.heightPixels} px",
            "Density: ${resourceMetrics.densityDpi} dpi",
            "Logical viewport: $actualDpWidth × $actualDpHeight dp (expected $expectedWidthDp × $expectedHeightDp)",
            "Resources match: ${if (resourcesPass) "PASS" else "FAIL"}",
            "Logical viewport match: ${if (logicalPass) "PASS" else "FAIL"}",
            "Orientation: $actualOrientation — ${if (orientationPass) "PASS" else "FAIL"}",
            "",
            "دي شاشة اختبار فعلية مملوكة لإسكندر. ما بتغيّر بيانات شاشة الهاتف، وما بتطبّق على التطبيقات المستنسخة.",
        ).joinToString("\n")

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.TOP
            setPadding(22, 24, 22, 24)
            setBackgroundColor(0xFF101820.toInt())
        }
        val content = TextView(this).apply {
            text = lines
            textSize = 15f
            setTextColor(0xFFFFFFFF.toInt())
            typeface = android.graphics.Typeface.MONOSPACE
            setLineSpacing(4f, 1.0f)
        }
        root.addView(content)
        setContentView(ScrollView(this).apply { addView(root) })

        getSharedPreferences(PREFS_NAME, MODE_PRIVATE).edit()
            .putString(REPORT_PREFIX + testId, lines)
            .apply()
    }

    companion object {
        const val EXTRA_TEST_ID = "probe.test_id"
        const val EXTRA_INSTANCE_ID = "probe.instance_id"
        const val EXTRA_EXPECTED_WIDTH_PX = "probe.expected_width_px"
        const val EXTRA_EXPECTED_HEIGHT_PX = "probe.expected_height_px"
        const val EXTRA_EXPECTED_DENSITY_DPI = "probe.expected_density_dpi"
        const val EXTRA_EXPECTED_WIDTH_DP = "probe.expected_width_dp"
        const val EXTRA_EXPECTED_HEIGHT_DP = "probe.expected_height_dp"
        const val EXTRA_EXPECTED_ORIENTATION = "probe.expected_orientation"

        private const val PREFS_NAME = "qa_virtual_display_probe"
        private const val REPORT_PREFIX = "report."
    }
}
