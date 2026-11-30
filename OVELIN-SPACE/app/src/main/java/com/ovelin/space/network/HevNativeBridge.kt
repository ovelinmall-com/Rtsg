package com.ovelin.space.network

import android.util.Log
import java.io.File
import java.lang.reflect.Modifier

/** Thin reflection bridge to the Hev AAR's stable JNI surface. */
internal object HevNativeBridge {
    private const val TAG = "IskanderHev"
    private const val BRIDGE_CLASS = "com.wgtunnel.hevtunnel.TProxyService"

    fun start(configFile: File, tunFd: Int): Boolean = invokeBoolean(
        "TProxyStartService",
        arrayOf(String::class.java, Int::class.javaPrimitiveType!!),
        arrayOf(configFile.absolutePath, tunFd),
    )

    fun isRunning(): Boolean = invokeBoolean("TProxyIsRunning", emptyArray(), emptyArray())

    fun stop(): Boolean = invokeBoolean("TProxyStopService", emptyArray(), emptyArray())

    private fun invokeBoolean(name: String, parameterTypes: Array<Class<*>>, args: Array<Any>): Boolean {
        return try {
            val bridge = Class.forName(BRIDGE_CLASS)
            val method = bridge.getMethod(name, *parameterTypes)
            val receiver = if (Modifier.isStatic(method.modifiers)) null else {
                bridge.getField("INSTANCE").get(null)
            }
            method.invoke(receiver, *args) as? Boolean ?: false
        } catch (error: Throwable) {
            Log.e(TAG, "Hev JNI call failed: $name", error)
            false
        }
    }
}
