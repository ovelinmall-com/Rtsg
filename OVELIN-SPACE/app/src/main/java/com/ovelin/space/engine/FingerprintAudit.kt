package com.ovelin.space.engine

import top.niunaijun.blackbox.display.CloneVirtualDisplayManager
import top.niunaijun.blackbox.fake.device.DeviceSpoofIds
import top.niunaijun.blackbox.identity.GuestAdvertisingId
import top.niunaijun.blackbox.sensor.GuestSensorScenarios

/**
 * Self-check: for the clones that already exist, reads back every generated identity value
 * (telephony, Wi-Fi/Bluetooth MAC, Build/SOC/GL strings, advertising id, sensor scenarios, display
 * profile) and reports, field by field, whether every clone actually got a DIFFERENT value, whether
 * two or more clones ended up SHARING one (a real bug -- it would fingerprint them as the same
 * device), or whether a value is simply MISSING (never generated). Needs at least two clones to say
 * anything meaningful; with one clone there is nothing to compare against.
 */
object FingerprintAudit {

    fun buildSection(instances: List<CloneInstance>): String {
        val header = "\n--- Fingerprint uniqueness audit (%d clone%s) ---\n"
        if (instances.size < 2) {
            return header.format(instances.size, if (instances.size == 1) "" else "s") +
                "Need at least 2 clones to compare identities; only ${instances.size} found. " +
                "Create one more clone and run diagnostics again.\n"
        }

        val rows = instances.map { instance -> collect(instance) }
        val allFields = rows.flatMap { it.values.keys }.distinct()

        val sb = StringBuilder(header.format(instances.size, "s"))
        var uniqueCount = 0
        var sharedCount = 0
        var missingCount = 0

        for (field in allFields) {
            val perClone = rows.map { it.label to (it.values[field] ?: "") }
            val missing = perClone.filter { it.second.isBlank() }
            val present = perClone.filter { it.second.isNotBlank() }
            val duplicateGroups = present.groupBy { it.second }.filter { it.value.size > 1 }

            when {
                missing.isNotEmpty() -> {
                    missingCount++
                    val who = missing.joinToString(", ") { it.first }
                    sb.append("FAIL    ").append(field).append(": not generated for ").append(who).append('\n')
                }
                duplicateGroups.isNotEmpty() -> {
                    sharedCount++
                    val detail = duplicateGroups.entries.joinToString("; ") { (value, group) ->
                        "\"$value\" shared by " + group.joinToString(", ") { it.first }
                    }
                    sb.append("SHARED  ").append(field).append(": ").append(detail).append('\n')
                }
                else -> {
                    uniqueCount++
                    sb.append("UNIQUE  ").append(field)
                        .append(": all ").append(present.size).append(" clones differ\n")
                }
            }
        }

        sb.append(
            "Summary: $uniqueCount unique (good), $sharedCount shared (bug), " +
                "$missingCount missing (bug), out of ${allFields.size} fields checked.\n",
        )
        return sb.toString()
    }

    data class CloneInstance(val userId: Int, val label: String)

    private data class Row(val label: String, val values: Map<String, String>)

    private fun collect(instance: CloneInstance): Row {
        val values = linkedMapOf<String, String>()

        val ids = runCatching { DeviceSpoofIds.get(instance.userId) }.getOrNull()
        if (ids != null) {
            values["IMEI"] = ids.imei1 ?: ""
            values["MEID"] = ids.meid ?: ""
            values["IMSI"] = ids.imsi ?: ""
            values["ICCID"] = ids.iccid ?: ""
            values["Phone number"] = ids.phoneNumber ?: ""
            values["Wi-Fi MAC"] = ids.wifiMac ?: ""
            values["Bluetooth MAC"] = ids.bluetoothMac ?: ""
            values["Board"] = ids.board ?: ""
            values["Hardware"] = ids.hardware ?: ""
            values["Build ID"] = ids.buildId ?: ""
            values["Bootloader"] = ids.bootloader ?: ""
            values["Incremental"] = ids.incremental ?: ""
            values["SOC platform"] = ids.socPlatform ?: ""
            values["SOC chipname"] = ids.socChipname ?: ""
            values["GL_RENDERER"] = ids.glRenderer ?: ""
            values["GL_VENDOR"] = ids.glVendor ?: ""
        }

        values["Advertising ID"] = runCatching { GuestAdvertisingId.idFor(instance.userId) }.getOrElse { "" }

        val sensors = runCatching { GuestSensorScenarios.snapshotBundle(instance.userId) }.getOrNull()
        if (sensors != null && sensors.containsKey("accelerometer")) {
            values["Accelerometer scenario"] = sensors.getString("accelerometer") ?: ""
            values["Gyroscope scenario"] = sensors.getString("gyroscope") ?: ""
            values["Magnetometer scenario"] = sensors.getString("magnetometer") ?: ""
            values["Proximity scenario"] = sensors.getString("proximity") ?: ""
            values["Light scenario"] = sensors.getString("light") ?: ""
        }

        val display = runCatching { CloneVirtualDisplayManager.getDisplaySnapshotBundle(instance.userId) }.getOrNull()
        if (display != null && display.containsKey("widthPx")) {
            values["Display profile"] =
                "${display.getInt("widthPx")}x${display.getInt("heightPx")}@${display.getInt("densityDpi")}"
        }

        return Row(instance.label, values)
    }
}
