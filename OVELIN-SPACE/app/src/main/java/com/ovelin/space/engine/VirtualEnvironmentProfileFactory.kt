package com.ovelin.space.engine

import com.ovelin.space.data.VirtualEnvironmentReservationEntity
import com.ovelin.space.data.WorkspaceDao
import java.security.SecureRandom
import java.util.UUID

/**
 * Allocates unique, immutable QA scenarios for responsive-layout and sensor-flow testing.
 * These values stay inside Iskander's own database/test tooling; this class does not hook
 * Android Display, Build, SensorManager, or any guest application's device-identification APIs.
 */
internal object VirtualEnvironmentProfileFactory {
    private val random = SecureRandom()

    private val portraitWidthsDp = intArrayOf(320, 360, 375, 393, 412, 432, 480)
    private val portraitHeightsDp = intArrayOf(640, 720, 780, 800, 854, 900, 960)
    private val densityDpiValues = intArrayOf(120, 160, 180, 213, 240, 280, 320, 360, 420)
    private val accelerometerCases = arrayOf("STATIC", "LINEAR_X", "LINEAR_Y", "LINEAR_Z")
    private val gyroscopeCases = arrayOf("STATIC", "ROTATE_X", "ROTATE_Y", "ROTATE_Z")
    private val magnetometerCases = arrayOf("NORTH", "EAST", "SOUTH", "WEST")
    private val proximityCases = arrayOf("NEAR", "FAR")
    private val lightCases = arrayOf("DARK", "INDOOR", "BRIGHT", "SUNLIGHT")

    /**
     * Tries random QA combinations until Room accepts a never-before-reserved tuple.
     * The insert is guarded by a unique DB index, so concurrent creation cannot duplicate it.
     */
    suspend fun reserveUnique(
        dao: WorkspaceDao,
        instanceId: String,
        blackBoxUserId: Int,
    ): VirtualEnvironmentReservationEntity {
        repeat(MAX_ATTEMPTS) {
            val profile = nextProfile(instanceId, blackBoxUserId)
            if (dao.reserveVirtualEnvironmentProfile(profile) != -1L) return profile
        }
        throw IllegalStateException(
            "تعذر حجز إعداد اختبار جديد غير مستخدم. لم يتم إنشاء النسخة بإعداد مكرر.",
        )
    }

    private fun nextProfile(
        instanceId: String,
        blackBoxUserId: Int,
    ): VirtualEnvironmentReservationEntity {
        val orientation = if (random.nextBoolean()) "PORTRAIT" else "LANDSCAPE"
        val shortSide = pick(portraitWidthsDp)
        val longSide = pick(portraitHeightsDp).coerceAtLeast(shortSide + 120)
        val width = if (orientation == "PORTRAIT") shortSide else longSide
        val height = if (orientation == "PORTRAIT") longSide else shortSide

        return VirtualEnvironmentReservationEntity(
            reservationId = UUID.randomUUID().toString(),
            instanceId = instanceId,
            blackBoxUserId = blackBoxUserId,
            viewportWidthDp = width,
            viewportHeightDp = height,
            densityDpi = pick(densityDpiValues),
            orientation = orientation,
            accelerometerScenario = pick(accelerometerCases),
            gyroscopeScenario = pick(gyroscopeCases),
            magnetometerScenario = pick(magnetometerCases),
            proximityScenario = pick(proximityCases),
            lightScenario = pick(lightCases),
            createdAt = System.currentTimeMillis(),
        )
    }

    private fun pick(values: IntArray): Int = values[random.nextInt(values.size)]
    private fun pick(values: Array<String>): String = values[random.nextInt(values.size)]

    private const val MAX_ATTEMPTS = 512
}
