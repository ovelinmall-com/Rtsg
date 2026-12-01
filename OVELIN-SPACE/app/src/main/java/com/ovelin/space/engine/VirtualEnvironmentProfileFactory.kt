package com.ovelin.space.engine

import com.ovelin.space.data.ReservedScreenSpecEntity
import com.ovelin.space.data.VirtualEnvironmentReservationEntity
import com.ovelin.space.data.WorkspaceDao
import java.security.SecureRandom
import java.util.UUID
import kotlin.math.roundToInt

/**
 * Allocates immutable, non-repeating per-clone Android VirtualDisplay profiles.
 *
 * The reserved pixel size and density are consumed by CloneVirtualDisplayManager at clone launch.
 * Sensor scenario labels remain QA metadata and are not injected into guest sensor APIs. The
 * candidate space is generated from bounded mobile-display constraints instead of a short fixed
 * catalog, and Room's unique reservation ledger prevents reuse after a clone is deleted.
 */
internal object VirtualEnvironmentProfileFactory {
    private val random = SecureRandom()

    private data class DisplayCandidate(
        val widthPx: Int,
        val heightPx: Int,
        val densityDpi: Int,
        val widthDp: Int,
        val heightDp: Int,
    )

    private val accelerometerCases = arrayOf("STATIC", "LINEAR_X", "LINEAR_Y", "LINEAR_Z")
    private val gyroscopeCases = arrayOf("STATIC", "ROTATE_X", "ROTATE_Y", "ROTATE_Z")
    private val magnetometerCases = arrayOf("NORTH", "EAST", "SOUTH", "WEST")
    private val proximityCases = arrayOf("NEAR", "FAR")
    private val lightCases = arrayOf("DARK", "INDOOR", "BRIGHT", "SUNLIGHT")

    /**
     * Generate-and-reserve on clone creation. No precomputed 508-entry list is built.
     *
     * Candidate domain:
     * - even panel width: 720..1600 px
     * - aspect ratio: 1.650..2.450 in 0.001 increments
     * - density: 220..700 dpi
     * - accepted portrait logical viewport: 320..480 x 640..1100 dp
     * - orientation: portrait or landscape
     *
     * These are generated viewport values within common phone-sized bounds; they are not a
     * claim that a particular manufacturer/model ships each generated tuple. The number of
     * possible tuples is very large but finite. If a candidate is already reserved, generation
     * retries. A unique SQLite reservation is the final authority under concurrent creation.
     */
    suspend fun reserveUnique(
        dao: WorkspaceDao,
        instanceId: String,
        blackBoxUserId: Int,
    ): VirtualEnvironmentReservationEntity {
        repeat(MAX_RESERVATION_ATTEMPTS) {
            val candidate = nextCandidate() ?: return@repeat
            val landscape = random.nextBoolean()
            val orientation = if (landscape) "LANDSCAPE" else "PORTRAIT"
            val widthPx = if (landscape) candidate.heightPx else candidate.widthPx
            val heightPx = if (landscape) candidate.widthPx else candidate.heightPx
            val widthDp = if (landscape) candidate.heightDp else candidate.widthDp
            val heightDp = if (landscape) candidate.widthDp else candidate.heightDp

            val reservationId = UUID.randomUUID().toString()
            val createdAt = System.currentTimeMillis()
            val profile = VirtualEnvironmentReservationEntity(
                reservationId = reservationId,
                instanceId = instanceId,
                blackBoxUserId = blackBoxUserId,
                viewportWidthDp = widthDp,
                viewportHeightDp = heightDp,
                screenWidthPx = widthPx,
                screenHeightPx = heightPx,
                densityDpi = candidate.densityDpi,
                orientation = orientation,
                accelerometerScenario = pick(accelerometerCases),
                gyroscopeScenario = pick(gyroscopeCases),
                magnetometerScenario = pick(magnetometerCases),
                proximityScenario = pick(proximityCases),
                lightScenario = pick(lightCases),
                createdAt = createdAt,
            )
            val screenKey = "${widthPx}x${heightPx}@${candidate.densityDpi}"
            val screenSpec = ReservedScreenSpecEntity(
                screenKey = screenKey,
                reservationId = reservationId,
                createdAt = createdAt,
            )
            if (dao.reserveUniqueVirtualEnvironmentProfile(profile, screenSpec)) return profile
        }

        throw IllegalStateException(
            "تعذر حجز ملف شاشة QA فريد بعد محاولات التوليد. لم يتم إنشاء نسخة بملف مكرر.",
        )
    }

    private fun nextCandidate(): DisplayCandidate? {
        val widthPx = MIN_PANEL_WIDTH_PX + random.nextInt(PANEL_WIDTH_STEPS) * 2
        val aspectMilli = MIN_ASPECT_MILLI + random.nextInt(ASPECT_STEPS)
        val rawHeightPx = widthPx * aspectMilli / 1000.0
        val heightPx = (rawHeightPx / 2.0).roundToInt() * 2
        val densityDpi = MIN_DENSITY_DPI + random.nextInt(DENSITY_STEPS)
        val widthDp = (widthPx * 160.0 / densityDpi).roundToInt()
        val heightDp = (heightPx * 160.0 / densityDpi).roundToInt()

        if (widthDp !in MIN_WIDTH_DP..MAX_WIDTH_DP || heightDp !in MIN_HEIGHT_DP..MAX_HEIGHT_DP) {
            return null
        }
        return DisplayCandidate(widthPx, heightPx, densityDpi, widthDp, heightDp)
    }

    private fun pick(values: Array<String>): String = values[random.nextInt(values.size)]

    private const val MIN_PANEL_WIDTH_PX = 720
    private const val MAX_PANEL_WIDTH_PX = 1600
    private const val PANEL_WIDTH_STEPS = ((MAX_PANEL_WIDTH_PX - MIN_PANEL_WIDTH_PX) / 2) + 1
    private const val MIN_ASPECT_MILLI = 1650
    private const val MAX_ASPECT_MILLI = 2450
    private const val ASPECT_STEPS = MAX_ASPECT_MILLI - MIN_ASPECT_MILLI + 1
    private const val MIN_DENSITY_DPI = 220
    private const val MAX_DENSITY_DPI = 700
    private const val DENSITY_STEPS = MAX_DENSITY_DPI - MIN_DENSITY_DPI + 1
    private const val MIN_WIDTH_DP = 320
    private const val MAX_WIDTH_DP = 480
    private const val MIN_HEIGHT_DP = 640
    private const val MAX_HEIGHT_DP = 1100
    private const val MAX_RESERVATION_ATTEMPTS = 20_000
}
