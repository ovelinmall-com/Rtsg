package com.ovelin.space.engine

import android.content.Context
import android.os.StatFs
import com.ovelin.space.data.ImportedAppEntity
import com.ovelin.space.data.VirtualInstanceEntity
import com.ovelin.space.data.WorkspaceDao
import java.io.File
import java.util.UUID
import java.util.zip.ZipFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import top.niunaijun.blackbox.BlackBoxCore
import top.niunaijun.blackbox.display.CloneVirtualDisplayManager
import top.niunaijun.blackbox.sensor.GuestSensorScenarios
import top.niunaijun.blackbox.app.LaunchWatchdog
import top.niunaijun.blackbox.core.GmsCore
import top.niunaijun.blackbox.core.env.BEnvironment
import top.niunaijun.blackbox.utils.NativeUtils
import top.niunaijun.blackbox.network.VirtualCloneNetworkPolicy
import top.niunaijun.blackbox.fake.device.DeviceSpoofManager
import top.niunaijun.blackbox.fake.frameworks.BLocationManager

/**
 * Each instance is one BlackBox virtual user that holds exactly one installed package. Guest
 * private storage, external virtual storage, media gallery, and display are keyed by that user id.
 */
class BlackBoxEngine(
    private val context: Context,
    private val dao: WorkspaceDao,
    private val workspaceRoot: File,
) : VirtualizationEngine {

    private val lock = Mutex()

    override val status: EngineStatus
        get() = EngineStatus(
            available = true,
            engineName = "BlackBox (Apache-2.0)",
            explanation = "محرك افتراضي مدمج. التوافق يختلف من تطبيق لآخر ويجب اختباره على الجهاز.",
        )

    override suspend fun remainingCapacity(): Int = withContext(Dispatchers.IO) {
        val available = StatFs(context.filesDir.absolutePath).availableBytes
        val usable = available - RESERVE_BYTES
        if (usable <= 0) 0 else (usable / ESTIMATED_INSTANCE_BYTES).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
    }

    override suspend fun createInstance(
        app: ImportedAppEntity,
        displayName: String,
        identity: DeviceIdentity?,
        folderId: String?,
        useTor: Boolean,
    ): EngineResult = lock.withLock {
        withContext(Dispatchers.IO) {
            if (remainingCapacity() <= 0) {
                return@withContext EngineResult.Unsupported("المساحة المتاحة غير كافية لإنشاء نسخة جديدة.")
            }
            unsupportedAbiReason(app)?.let { return@withContext EngineResult.Unsupported(it) }
            val core = BlackBoxCore.get()
            val existing = dao.getInstances()
            val userId = (FIRST_USER_ID..MAX_USER_ID).firstOrNull { id -> existing.none { it.instanceNumber == id } }
                ?: return@withContext EngineResult.Unsupported("تم الوصول إلى الحد الأقصى لعدد النسخ.")

            try {
                // Write the network decision before creating/installing anything in this virtual
                // user. Package installation or GMS setup may start a guest-side process early.
                VirtualCloneNetworkPolicy.setCloneTorEnabled(context, userId, useTor)
                if (core.users.none { it.id == userId }) core.createUser(userId)
                val result = if (app.sourceType == "INSTALLED") {
                    core.installPackageAsUser(app.packageName, userId)
                } else {
                    val apk = File(workspaceRoot, app.apkPaths.lineSequence().first())
                    core.installPackageAsUser(apk, userId)
                }
                if (!result.success) {
                    runCatching { VirtualCloneNetworkPolicy.clearClonePolicy(context, userId) }
                    runCatching { core.deleteUser(userId) }
                    return@withContext EngineResult.Unsupported(result.msg ?: "فشل تثبيت النسخة داخل المحرك.")
                }
                ensureNativeLibs(app)
                // Many apps (WhatsApp included) refuse to start unless Google Play Services is
                // present inside their own environment. We only clone the GMS package into this
                // virtual user; per-clone Build/Android-ID values are generated separately below.
                runCatching {
                    if (GmsCore.isSupportGms()) {
                        GmsCore.installGApps(userId)
                        for (pkg in GMS_PACKAGES) ensureNativeLibsForHostPackage(pkg)
                    }
                }
                // Keep the existing per-clone randomized Build/Android-ID profile. It is generated
                // once for this virtual user and remains stable for the clone's lifetime.
                DeviceSpoofManager.saveRandomProfile(userId, identity?.manufacturer, identity?.model)

                // Reserve an app-internal QA viewport/sensor scenario. The reservation has no
                // delete path, so deleting this clone never makes the scenario available again.
                val instanceId = UUID.randomUUID().toString()
                VirtualEnvironmentProfileFactory.reserveUnique(dao, instanceId, userId)
                dao.upsertInstance(
                    VirtualInstanceEntity(
                        id = instanceId,
                        appId = app.id,
                        displayName = displayName,
                        instanceNumber = userId,
                        dataPath = "blackbox/user/$userId",
                        state = STATE_READY,
                        createdAt = System.currentTimeMillis(),
                        lastLaunchedAt = null,
                        folderId = folderId,
                        useTor = useTor,
                    ),
                )
                EngineResult.Completed("تم إنشاء النسخة: $displayName")
            } catch (error: Throwable) {
                runCatching { VirtualCloneNetworkPolicy.clearClonePolicy(context, userId) }
                runCatching { core.uninstallPackageAsUser(app.packageName, userId) }
                runCatching { core.deleteUser(userId) }
                DeviceSpoofManager.resetToDefaults(userId)
                EngineResult.Unsupported(error.message ?: "تعذر إنشاء النسخة.")
            }
        }
    }

    override suspend fun launchInstance(instance: VirtualInstanceEntity): EngineResult =
        withContext(Dispatchers.IO) {
            // Re-sync the database choice before starting the process. This also migrates
            // existing clones created before the process policy store was added (OFF by default).
            runCatching {
                VirtualCloneNetworkPolicy.setCloneTorEnabled(
                    context,
                    instance.instanceNumber,
                    instance.useTor,
                )
            }.onFailure {
                return@withContext EngineResult.Unsupported(
                    it.message ?: "تعذر حفظ إعداد شبكة النسخة.",
                )
            }
            // Fail closed. A Tor clone is launched only while the embedded daemon, TUN
            // forwarder, and exact Iskander VPN Network have all passed the end-to-end Tor probe.
            // BActivityThread repeats the process-level bind/verification before guest code runs.
            if (instance.useTor && !VirtualCloneNetworkPolicy.isTorRoutingReady(context)) {
                return@withContext EngineResult.Unsupported(
                    "Tor غير جاهز بالكامل. شغّل Iskander Secure Network وانتظر نجاح اختبار الاتصال قبل فتح النسخة.",
                )
            }
            val app = dao.getImportedApp(instance.appId)
                ?: return@withContext EngineResult.Unsupported("التطبيق الأصلي المستورد غير موجود.")
            ensureNativeLibs(app)
            unsupportedAbiReason(app)?.let { return@withContext EngineResult.Unsupported(it) }
            // Idempotent: fixes instances created before this check existed too.
            runCatching {
                if (GmsCore.isSupportGms()) {
                    GmsCore.installGApps(instance.instanceNumber)
                    for (pkg in GMS_PACKAGES) ensureNativeLibsForHostPackage(pkg)
                }
            }
            // Each clone must have its own immutable display reservation. Do not launch on the
            // handset's default display when the reservation is missing or Android rejects the
            // secondary-display route.
            val displayProfile = dao.getVirtualEnvironmentReservation(instance.id)
                ?: return@withContext EngineResult.Unsupported(
                    "ملف الشاشة المستقل للنسخة غير موجود؛ تم إيقاف التشغيل بدلاً من استخدام شاشة الهاتف.",
                )

            // Sensor broker: the clone process asks Iskander (through the clone bridge) for these
            // scenarios and never reports real sensor readings.
            GuestSensorScenarios.register(
                instance.instanceNumber,
                displayProfile.accelerometerScenario,
                displayProfile.gyroscopeScenario,
                displayProfile.magnetometerScenario,
                displayProfile.proximityScenario,
                displayProfile.lightScenario,
            )

            // Clear a stale process and its old display before creating a fresh per-clone display.
            if (instance.state == STATE_RUNNING) {
                runCatching { BlackBoxCore.get().stopPackage(app.packageName, instance.instanceNumber) }
            }
            CloneVirtualDisplayManager.releaseForUser(instance.instanceNumber)
            try {
                CloneVirtualDisplayManager.createForUser(
                    context,
                    instance.instanceNumber,
                    displayProfile.screenWidthPx,
                    displayProfile.screenHeightPx,
                    displayProfile.densityDpi,
                )
            } catch (error: Throwable) {
                CloneVirtualDisplayManager.releaseForUser(instance.instanceNumber)
                return@withContext EngineResult.Unsupported(
                    "تعذر إنشاء شاشة Android مستقلة للنسخة؛ ما تم استخدام شاشة الهاتف. ${error.message ?: error.javaClass.simpleName}",
                )
            }

            // Record what actually happens after this launch (opened / crashed / black screen).
            runCatching { LaunchWatchdog.begin(app.packageName, instance.instanceNumber) }
            val launched = runCatching { BlackBoxCore.get().launchApk(app.packageName, instance.instanceNumber) }
                .getOrElse {
                    CloneVirtualDisplayManager.releaseForUser(instance.instanceNumber)
                    return@withContext EngineResult.Unsupported(it.message ?: "تعذر تشغيل النسخة.")
                }
            if (!launched) {
                CloneVirtualDisplayManager.releaseForUser(instance.instanceNumber)
                return@withContext EngineResult.Unsupported("لا توجد واجهة تشغيل لهذا التطبيق داخل المحرك.")
            }
            dao.upsertInstance(instance.copy(state = STATE_RUNNING, lastLaunchedAt = System.currentTimeMillis()))
            runCatching { LaunchWatchdog.watch(app.packageName, instance.instanceNumber) }
            EngineResult.Completed("تم تشغيل ${instance.displayName}")
        }

    override suspend fun stopInstance(instance: VirtualInstanceEntity): EngineResult =
        withContext(Dispatchers.IO) {
            val app = dao.getImportedApp(instance.appId)
                ?: run {
                    CloneVirtualDisplayManager.releaseForUser(instance.instanceNumber)
                    return@withContext EngineResult.Unsupported("التطبيق الأصلي المستورد غير موجود.")
                }
            runCatching { BlackBoxCore.get().stopPackage(app.packageName, instance.instanceNumber) }
                .onFailure { return@withContext EngineResult.Unsupported(it.message ?: "تعذر إيقاف النسخة.") }
            CloneVirtualDisplayManager.releaseForUser(instance.instanceNumber)
            dao.upsertInstance(instance.copy(state = STATE_READY))
            EngineResult.Completed("تم إيقاف ${instance.displayName}")
        }

    override suspend fun deleteInstance(instance: VirtualInstanceEntity): EngineResult = lock.withLock {
        withContext(Dispatchers.IO) {
            val app = dao.getImportedApp(instance.appId)
            val core = BlackBoxCore.get()
            // Deletion must never leave an Android-owned display behind, including when
            // package metadata is already missing or the virtual uninstall later fails.
            CloneVirtualDisplayManager.releaseForUser(instance.instanceNumber)
            runCatching {
                if (app != null) {
                    // Clear the per-clone location allow-list entry before this user ID can be reused.
                    BLocationManager.disableFakeLocation(instance.instanceNumber, app.packageName)
                    core.stopPackage(app.packageName, instance.instanceNumber)
                    core.uninstallPackageAsUser(app.packageName, instance.instanceNumber)
                }
                core.deleteUser(instance.instanceNumber)
            }.onFailure { return@withContext EngineResult.Unsupported(it.message ?: "تعذر حذف النسخة.") }
            DeviceSpoofManager.resetToDefaults(instance.instanceNumber)
            runCatching { VirtualCloneNetworkPolicy.clearClonePolicy(context, instance.instanceNumber) }
                .onFailure {
                    return@withContext EngineResult.Unsupported(
                        it.message ?: "تعذر حذف إعداد شبكة النسخة.",
                    )
                }
            dao.deleteInstance(instance.id)
            EngineResult.Completed("تم حذف ${instance.displayName}")
        }
    }

    override fun hasIdentity(instance: VirtualInstanceEntity): Boolean =
        runCatching { DeviceSpoofManager.hasCustomProfile(instance.instanceNumber) }.getOrDefault(false)

    override suspend fun diagnostics(): String = withContext(Dispatchers.IO) {
        val out = StringBuilder()
        fun line(label: String, value: String) { out.append(label).append(": ").append(value).append('\n') }
        line(
            "Iskander build",
            runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }
                .getOrElse { "?" } + " (dual-ABI build)",
        )
        line("Process bitness", if (android.os.Process.is64Bit()) "64-bit (arm64-v8a build)" else "32-bit (armeabi-v7a build)")
        line("Android", "${android.os.Build.VERSION.RELEASE} (API ${android.os.Build.VERSION.SDK_INT})")
        line("Device", "${android.os.Build.MANUFACTURER} ${android.os.Build.MODEL}")
        line("ABIs", android.os.Build.SUPPORTED_ABIS.joinToString())
        line("Host targetSdk", context.applicationInfo.targetSdkVersion.toString())
        if (context.applicationInfo.targetSdkVersion >= 31) {
            line(
                "WARNING",
                "this APK targets API ${context.applicationInfo.targetSdkVersion}, but the engine needs 28 " +
                    "(app/build.gradle.kts). Cloned apps that target lower will crash, e.g. the PendingIntent " +
                    "FLAG_IMMUTABLE error. Rebuild with targetSdk = 28.",
            )
        }
        line(
            "Page size",
            runCatching { android.system.Os.sysconf(android.system.OsConstants._SC_PAGE_SIZE).toString() }
                .getOrElse { "?" },
        )
        val core = runCatching { BlackBoxCore.get() }.getOrNull()
        if (core == null) {
            line("Engine core", "NOT LOADED")
        } else {
            line("Engine service", runCatching { "OK (${core.users.size} virtual users)" }
                .getOrElse { "FAILED: ${it.javaClass.simpleName}: ${it.message}" })
            line("All-files access", runCatching { core.hasAllFilesAccess().toString() }.getOrElse { "?" })
        }
        val networkInstances = runCatching { dao.getInstances() }.getOrElse { emptyList() }
        line("Instances in database", networkInstances.size.toString())
        line("Per-clone display profiles ever reserved", runCatching {
            dao.countVirtualEnvironmentReservations().toString()
        }.getOrElse { "unavailable: ${it.javaClass.simpleName}" })
        line("Tor opted-in clones", networkInstances.count { it.useTor }.toString())
        line("Per-clone process routing", "INSTALLED: each BlackBox :pN process applies its own network binding before guest app code")
        line("Per-clone Android VirtualDisplay", "${CloneVirtualDisplayManager.activeDisplayCount()} active private display(s), ${CloneVirtualDisplayManager.hostSpoofCount()} clone(s) on the handset display with generated screen values; each launched clone is routed by virtual user id")
        line("Clone media isolation", "one private MediaStore gallery per virtual user; host workspace library is separate")
        line("Per-clone Build/Android ID profile", "random profile is generated once per virtual user; native telephony, Wi-Fi, Bluetooth, camera, and audio APIs are not redacted by the QA layer")
        line("Last launch verdict", runCatching { LaunchWatchdog.lastVerdict() }.getOrElse { "(unavailable: ${it.message})" })
        line("Sensor broker", "Java SensorManager route: a clone sees only 5 generated sensors (accelerometer, gyroscope, magnetometer, light, proximity); every SensorEvent is rewritten from the clone scenarios before app code runs. Per-process status: see the sensor lines in the cloned-app trace. Native ASensor and direct-HAL access are not covered")
        line("Display profile verification", "each launch verifies Android VirtualDisplay pixels/DPI; each guest Activity logs its actual display id, DisplayMetrics, and Resources metrics")
        line("Tor packet forwarding", if (VirtualCloneNetworkPolicy.isTorRoutingReady(context)) "READY: TUN-to-SOCKS + Tor egress probe passed" else "NOT READY: Tor clones remain fail-closed")
        line("Tor runtime gate", "Tor daemon + Hev native forwarder + Iskander VPN Network + IsTor end-to-end check")
        line("Free capacity (est.)", runCatching { remainingCapacity().toString() }.getOrElse { "?" })

        out.append(
            runCatching {
                FingerprintAudit.buildSection(
                    networkInstances.map { FingerprintAudit.CloneInstance(it.instanceNumber, it.displayName) },
                )
            }.getOrElse { "\n--- Fingerprint uniqueness audit ---\nunavailable: ${it.message}\n" },
        )

        out.append("\n--- Instances ---\n")
        runCatching {
            for (instance in dao.getInstances()) {
                val app = dao.getImportedApp(instance.appId)
                if (app == null) {
                    out.append("${instance.displayName}: source app missing\n")
                    continue
                }
                val libs = BEnvironment.getAppLibDir(app.packageName).list()?.count { it.endsWith(".so") } ?: 0
                val qaProfile = dao.getVirtualEnvironmentReservation(instance.id)
                val qaSummary = qaProfile?.let {
                    "qaDisplay=${it.screenWidthPx}x${it.screenHeightPx}px/${it.viewportWidthDp}x${it.viewportHeightDp}dp@${it.densityDpi}dpi/${it.orientation} " +
                        "qaSensorLabels=${it.accelerometerScenario},${it.gyroscopeScenario},${it.magnetometerScenario}," +
                        "${it.proximityScenario},${it.lightScenario}"
                } ?: "qaProfile=not-assigned"
                out.append(
                    "${instance.displayName} [${app.packageName}] src=${app.sourceType} " +
                        "engineLibs=$libs apkAbis=${nativeAbisOf(app).joinToString().ifEmpty { "none" }} " +
                        "$qaSummary\n",
                )
            }
        }
        out.append("\n--- Native library extraction log ---\n")
        val extraction = runCatching {
            val process = Runtime.getRuntime().exec(arrayOf("logcat", "-d", "-t", "3000", "-v", "threadtime"))
            process.inputStream.bufferedReader().useLines { lines ->
                lines.filter { "VirtualM" in it || "CopyExecutor" in it }.toList().takeLast(25)
            }
        }.getOrElse { emptyList() }
        out.append(if (extraction.isEmpty()) "(nothing logged)\n" else extraction.joinToString("\n") + "\n")

        out.append("\n--- Cloned-app trace (newest last; CRASH / STALL / activity steps) ---\n")
        out.append(runCatching { top.niunaijun.blackbox.app.GuestTrace.tail(300) }.getOrElse { "(trace unavailable: ${it.message})" })

        out.append("\n--- Host permissions (clones are checked against these) ---\n")
        out.append(permissionsReport())

        out.append("\n--- Audio / voice related log lines ---\n")
        out.append(audioLogLines())

        out.append("\n--- Workspace media-library self-test (host-side user 0) ---\n")
        out.append(galleryProbe())

        out.append("\n--- Why processes exited (Android's own record) ---\n")
        out.append(exitReasonsReport())

        out.append("\n--- Recent engine errors ---\n")
        val errors = runCatching {
            val process = Runtime.getRuntime().exec(arrayOf("logcat", "-d", "-t", "1500", "-v", "threadtime"))
            process.inputStream.bufferedReader().useLines { lines ->
                lines.filter { l ->
                    (" E " in l || " F " in l || "FATAL" in l || "AndroidRuntime" in l) ||
                        (" W " in l && ENGINE_TAGS.any { tag -> tag in l })
                }.toList().takeLast(120)
            }
        }.getOrElse { listOf("logcat unavailable: ${it.message}") }
        out.append(if (errors.isEmpty()) "(none)\n" else errors.joinToString("\n"))
        out.toString()
    }

    private fun permissionsReport(): String {
        val names = mutableListOf("RECORD_AUDIO", "CAMERA", "READ_PHONE_STATE")
        if (android.os.Build.VERSION.SDK_INT >= 33) {
            names += listOf("POST_NOTIFICATIONS", "READ_MEDIA_IMAGES", "READ_MEDIA_VIDEO")
        }
        val virtualLocation = listOf(
            "ACCESS_FINE_LOCATION", "ACCESS_COARSE_LOCATION", "ACCESS_BACKGROUND_LOCATION",
        )
        val declared: Set<String> = runCatching {
            @Suppress("DEPRECATION")
            context.packageManager
                .getPackageInfo(context.packageName, android.content.pm.PackageManager.GET_PERMISSIONS)
                .requestedPermissions?.toSet()
        }.getOrNull() ?: emptySet()
        fun granted(name: String) = context.checkSelfPermission("android.permission.$name") ==
            android.content.pm.PackageManager.PERMISSION_GRANTED
        val sb = StringBuilder()
        names.forEach { sb.append(it).append(": ").append(if (granted(it)) "granted" else "NOT granted").append('\n') }
        sb.append("-- location: Android-owned Atbara test provider, routed to cloned-app LocationManager requests --\n")
        virtualLocation.forEach {
            val isDeclared = "android.permission.$it" in declared
            sb.append(it).append(": ")
                .append("virtual grant in clones")
                .append(" | declared in host manifest: ").append(if (isDeclared) "yes" else "no (by design)")
                .append('\n')
        }
        sb.append("-- contacts: never requested by clones; only usable if YOU enable them in Android settings --\n")
        listOf("READ_CONTACTS", "WRITE_CONTACTS").forEach {
            sb.append(it).append(": ").append(if (granted(it)) "enabled by you" else "off")
                .append(" | declared in host manifest: ")
                .append(if ("android.permission.$it" in declared) "yes" else "NO (cannot be enabled)")
                .append('\n')
        }
        return sb.toString()
    }

    /** Last audio/recording related lines of this app's own log (clones log under this UID). */
    private fun audioLogLines(): String = runCatching {
        val process = ProcessBuilder("logcat", "-d", "-v", "time", "-t", "4000")
            .redirectErrorStream(true).start()
        val pattern = Regex(
            "AudioRecord|MediaRecorder|AudioFlinger|AudioPolicy|RECORD_AUDIO|not owned by uid|" +
                "AttributionSource|AppOps|voice|audio_hw|MediaCodec|MediaMuxer",
            RegexOption.IGNORE_CASE,
        )
        val lines = process.inputStream.bufferedReader().useLines { seq ->
            seq.filter { pattern.containsMatchIn(it) }.toList()
        }
        runCatching { process.destroy() }
        if (lines.isEmpty()) "(none)\n" else lines.takeLast(60).joinToString("\n", postfix = "\n")
    }.getOrElse { "(logcat unavailable: ${it.message})\n" }

    /** Runs the same kind of query a gallery picker sends, against our own provider. */
    private fun galleryProbe(): String = runCatching {
        val sb = StringBuilder()
        val base = top.niunaijun.blackbox.media.BlackBoxMediaStore.getSharedGalleryBase()
        val fileCount = base.walkTopDown().filter { it.isFile }.count()
        val indexed = top.niunaijun.blackbox.media.BlackBoxMediaStore.listMediaEntries(0)
        sb.append("folder=").append(base.absolutePath).append(" files=").append(fileCount)
            .append(" indexed=").append(indexed.size).append('\n')
        val uri = android.net.Uri.parse(
            "content://${context.packageName}.blackbox.MediaProvider/external/images/media?bbx_user_id=0",
        )
        val columns = arrayOf(
            "_id", "_display_name", "orientation", "bucket_display_name", "bucket_id",
            "relative_path", "datetaken", "width", "height", "mime_type",
        )
        val args = android.os.Bundle().apply {
            putInt(android.content.ContentResolver.QUERY_ARG_LIMIT, 3)
            putStringArray(
                android.content.ContentResolver.QUERY_ARG_SORT_COLUMNS,
                arrayOf("date_modified"),
            )
            putInt(
                android.content.ContentResolver.QUERY_ARG_SORT_DIRECTION,
                android.content.ContentResolver.QUERY_SORT_DIRECTION_DESCENDING,
            )
        }
        val cursor = context.contentResolver.query(uri, columns, args, null)
        if (cursor == null) {
            sb.append("provider query returned NULL (provider not reachable)\n")
        } else {
            cursor.use { c ->
                sb.append("provider query rows=").append(c.count)
                    .append(" columns=").append(c.columnNames.joinToString(",")).append('\n')
                var shown = 0
                while (c.moveToNext() && shown < 3) {
                    sb.append("  row: ")
                    for (i in 0 until c.columnCount) {
                        sb.append(c.getColumnName(i)).append('=').append(c.getString(i)).append(' ')
                    }
                    sb.append('\n')
                    shown++
                }
            }
        }
        sb.toString()
    }.getOrElse { "self-test failed: $it\n" }

    /** Android's record of why this app's processes (host + every clone process) ended. API 30+. */
    private fun exitReasonsReport(): String {
        if (android.os.Build.VERSION.SDK_INT < 30) return "(needs Android 11+)\n"
        return runCatching {
            val am = context.getSystemService(android.content.Context.ACTIVITY_SERVICE) as android.app.ActivityManager
            val infos = am.getHistoricalProcessExitReasons(context.packageName, 0, 15)
            if (infos.isEmpty()) return@runCatching "(none recorded)\n"
            val names = mapOf(
                0 to "UNKNOWN", 1 to "EXIT_SELF", 2 to "SIGNALED", 3 to "LOW_MEMORY", 4 to "CRASH",
                5 to "CRASH_NATIVE", 6 to "ANR", 7 to "INITIALIZATION_FAILURE", 8 to "PERMISSION_CHANGE",
                9 to "EXCESSIVE_RESOURCE_USAGE", 10 to "USER_REQUESTED", 11 to "USER_STOPPED",
                12 to "DEPENDENCY_DIED", 13 to "OTHER", 14 to "FREEZER", 15 to "PACKAGE_STATE_CHANGE",
                16 to "PACKAGE_UPDATED",
            )
            val fmt = java.text.SimpleDateFormat("MM-dd HH:mm:ss", java.util.Locale.US)
            infos.joinToString("\n", postfix = "\n") { i ->
                "${fmt.format(java.util.Date(i.timestamp))} ${i.processName} pid=${i.pid} " +
                    "reason=${names[i.reason] ?: i.reason} status=${i.status} " +
                    "importance=${i.importance} desc=${i.description ?: "-"}"
            }
        }.getOrElse { "(unavailable: ${it.message})\n" }
    }

    /**
     * Apps installed from the phone usually keep their native libraries inside split APKs
     * (config.arm64_v8a.apk) that Android loads straight from the zip. The virtual runtime needs
     * them as real files, otherwise the app dies with UnsatisfiedLinkError (black screen).
     * Safe to call repeatedly; files that are already extracted are skipped.
     */
    private fun ensureNativeLibs(app: ImportedAppEntity) {
        if (app.sourceType == "INSTALLED") {
            ensureNativeLibsForHostPackage(app.packageName)
            return
        }
        // Apps restored from a raw APK file never went through ensureNativeLibsForHostPackage
        // (that reads from PackageManager, which only knows about apps installed on the phone).
        // Extract straight from the stored APK + any split files instead.
        runCatching {
            val libDir = BEnvironment.getAppLibDir(app.packageName)
            for (relPath in app.apkPaths.lineSequence().filter { it.isNotBlank() }) {
                val apk = File(workspaceRoot, relPath)
                runCatching { NativeUtils.copyNativeLib(apk, libDir) }
            }
        }
    }

    /**
     * Extracting GMS by package name installs it "as a system app" (CopyExecutor skips native-lib
     * copy for that path, see Bcore's InstallOption.FLAG_SYSTEM), so GMS's own native code would
     * still point at the host's path. Since our process is forced 32-bit, that's only safe if the
     * host happened to keep 32-bit libs there. Doing the same extraction we do for cloned apps
     * removes that uncertainty; PackageManagerCompat already prefers this dir when it has libs.
     */
    private fun ensureNativeLibsForHostPackage(packageName: String) {
        runCatching {
            val info = context.packageManager.getApplicationInfo(packageName, 0)
            val libDir = BEnvironment.getAppLibDir(packageName)
            val apks = buildList {
                add(info.sourceDir)
                info.splitSourceDirs?.let { addAll(it) }
            }
            for (path in apks) {
                runCatching { NativeUtils.copyNativeLib(File(path), libDir) }
            }
        }
    }

    private fun apkPathsOf(app: ImportedAppEntity): List<String> =
        if (app.sourceType == "INSTALLED") {
            val info = context.packageManager.getApplicationInfo(app.packageName, 0)
            buildList {
                add(info.sourceDir)
                info.splitSourceDirs?.let { addAll(it) }
            }
        } else {
            app.apkPaths.lineSequence().filter { it.isNotBlank() }.map { File(workspaceRoot, it).path }.toList()
        }

    /** ABIs for which the app ships native libraries (empty set = pure Java/Kotlin app). */
    private fun nativeAbisOf(app: ImportedAppEntity): Set<String> {
        val abis = linkedSetOf<String>()
        for (path in runCatching { apkPathsOf(app) }.getOrDefault(emptyList())) {
            runCatching {
                ZipFile(path).use { zip ->
                    for (entry in zip.entries()) {
                        val name = entry.name
                        if (name.startsWith("lib/") && name.endsWith(".so")) {
                            abis += name.substringAfter("lib/").substringBefore('/')
                        }
                    }
                }
            }
        }
        return abis
    }

    /**
     * The virtual runtime executes the guest inside this app's own process. A 64-bit process cannot
     * load 32-bit libraries, so apps that only ship 32-bit code would die with a black screen.
     */
    // Iskander always runs its own process as 32-bit (see app/build.gradle.kts), so a clone
    // only fails on apps that ship ONLY 64-bit native code and no 32-bit fallback — rare, but real.
    private fun unsupportedAbiReason(app: ImportedAppEntity): String? {
        val abis = nativeAbisOf(app)
        if (abis.isEmpty()) return null
        val hostIs64 = android.os.Process.is64Bit()
        val has64 = abis.any { it.contains("64") }
        val has32 = abis.any { it.startsWith("armeabi") || it == "x86" }
        return when {
            hostIs64 && !has64 ->
                "هذا التطبيق 32-بت فقط (${abis.joinToString()}). ثبّت نسخة Iskander المخصصة لـ 32-بت (armeabi-v7a)."
            !hostIs64 && !has32 ->
                "هذا التطبيق 64-بت فقط (${abis.joinToString()}). ثبّت نسخة Iskander المخصصة لـ 64-بت (arm64-v8a)."
            else -> null
        }
    }

    companion object {
        const val STATE_READY = "READY"
        const val STATE_RUNNING = "RUNNING"
        private val GMS_PACKAGES = listOf(GmsCore.GMS_PKG, GmsCore.GSF_PKG, GmsCore.VENDING_PKG)
        private val ENGINE_TAGS = listOf(
            "BlackBox", "BActivityThread", "HCallbackProxy", "CopyExecutor", "BPackageManager",
            "IOCore", "VirtualM", "OvelinApplication", "NativeCore",
        )
        private const val FIRST_USER_ID = 1
        private const val MAX_USER_ID = 9999
        private const val RESERVE_BYTES = 1L * 1024 * 1024 * 1024
        private const val ESTIMATED_INSTANCE_BYTES = 150L * 1024 * 1024
    }
}
