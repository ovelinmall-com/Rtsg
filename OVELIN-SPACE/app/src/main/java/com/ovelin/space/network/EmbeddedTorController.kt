package com.ovelin.space.network

import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.ServiceConnection
import android.os.IBinder
import android.util.Log
import androidx.core.content.ContextCompat
import java.net.InetSocketAddress
import java.net.Socket
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.torproject.jni.TorService
import top.niunaijun.blackbox.network.VirtualCloneNetworkPolicy

/** Coordinates embedded Tor and the fail-closed per-process TUN routing service. */
class EmbeddedTorController(context: Context) {
    private val appContext = context.applicationContext
    private val mainScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val mutableState = MutableStateFlow(TorRuntimeStatus())
    val state: StateFlow<TorRuntimeStatus> = mutableState.asStateFlow()

    @Volatile private var torService: TorService? = null
    private var serviceConnection: ServiceConnection? = null
    private var receiverRegistered = false
    private var isBound = false
    private var stopRequested = false
    private var readySignalReceived = false
    private var startupTimeoutJob: Job? = null
    private var socksProbeJob: Job? = null

    private val statusReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent == null) return
            when (intent.action) {
                TorRoutingVpnService.ACTION_STATE -> {
                    if (stopRequested) return
                    when (intent.getStringExtra(TorRoutingVpnService.EXTRA_STATE)) {
                        TorRoutingVpnService.STATE_READY -> {
                            startupTimeoutJob?.cancel()
                            val detail = intent.getStringExtra(TorRoutingVpnService.EXTRA_DETAIL)
                                ?: "Tor connection and TUN data plane verified."
                            mutableState.value = TorRuntimeStatus(
                                phase = TorRuntimePhase.READY,
                                socksPort = mutableState.value.socksPort,
                                detail = detail,
                            )
                        }
                        TorRoutingVpnService.STATE_FAILED -> {
                            val detail = intent.getStringExtra(TorRoutingVpnService.EXTRA_DETAIL)
                                ?: "تعذر تشغيل شبكة Tor."
                            failAndRelease(detail)
                        }
                    }
                }
                TorService.ACTION_STATUS -> {
                    val servicePackage = intent.getStringExtra(TorService.EXTRA_SERVICE_PACKAGE_NAME)
                    if (servicePackage != null && servicePackage != appContext.packageName) return
                    when (intent.getStringExtra(TorService.EXTRA_STATUS)) {
                        TorService.STATUS_STARTING -> {
                            if (!stopRequested) mutableState.value = TorRuntimeStatus(TorRuntimePhase.STARTING)
                        }
                        TorService.STATUS_ON -> {
                            readySignalReceived = true
                            verifySocksWhenAvailable()
                        }
                        TorService.STATUS_STOPPING, TorService.STATUS_OFF -> {
                            if (!stopRequested && mutableState.value.phase != TorRuntimePhase.STOPPED) {
                                failAndRelease("محرك Tor توقف قبل أو أثناء تشغيل مسار الشبكة.")
                            }
                        }
                    }
                }
                TorService.ACTION_ERROR -> {
                    val servicePackage = intent.getStringExtra(TorService.EXTRA_SERVICE_PACKAGE_NAME)
                    if (servicePackage != null && servicePackage != appContext.packageName) return
                    failAndRelease(intent.getStringExtra(Intent.EXTRA_TEXT) ?: "تعذر تشغيل محرك Tor.")
                }
            }
        }
    }

    private fun verifySocksWhenAvailable() {
        if (!readySignalReceived || torService == null || socksProbeJob?.isActive == true) return
        socksProbeJob = mainScope.launch {
            val service = torService ?: return@launch
            val port = withContext(Dispatchers.IO) { runCatching { service.socksPort }.getOrDefault(-1) }
            val socksReady = if (port in 1..65535) {
                withContext(Dispatchers.IO) {
                    val deadline = System.nanoTime() + SOCKS_READY_WINDOW_MS * 1_000_000L
                    var ready = false
                    while (!ready && System.nanoTime() < deadline) {
                        ready = probeSocks5NoAuthBlocking(port)
                        if (!ready) Thread.sleep(SOCKS_RETRY_INTERVAL_MS)
                    }
                    ready
                }
            } else false

            if (!socksReady || stopRequested) {
                if (!stopRequested) failAndRelease("Tor أعلن الاتصال، لكن اختبار SOCKS5 فشل.")
                return@launch
            }

            try {
                VirtualCloneNetworkPolicy.markTorEngineReady(appContext, true)
                // The VPN service is already in the foreground (ACTION_PREPARE), so this second
                // command can install the TUN as soon as the local Tor SOCKS listener is ready.
                appContext.startService(
                    Intent(appContext, TorRoutingVpnService::class.java)
                        .setAction(TorRoutingVpnService.ACTION_START)
                        .putExtra(TorRoutingVpnService.EXTRA_SOCKS_PORT, port),
                )
                mutableState.value = TorRuntimeStatus(
                    phase = TorRuntimePhase.STARTING,
                    socksPort = port,
                    detail = "Tor daemon ready; verifying isolated VPN path…",
                )
            } catch (error: Throwable) {
                failAndRelease(error.message ?: "تعذر بدء مسار VPN الخاص بـTor.")
            }
        }
    }

    /** Call only after Android's VpnService.prepare() consent has been granted. */
    fun start() {
        mainScope.launch {
            if (mutableState.value.phase == TorRuntimePhase.STARTING ||
                mutableState.value.phase == TorRuntimePhase.READY
            ) return@launch

            stopRequested = false
            readySignalReceived = false
            startupTimeoutJob?.cancel()
            socksProbeJob?.cancel()
            runCatching { VirtualCloneNetworkPolicy.markTorEngineReady(appContext, false) }
            runCatching { VirtualCloneNetworkPolicy.markTunForwarderReady(appContext, false) }
            mutableState.value = TorRuntimeStatus(TorRuntimePhase.STARTING, detail = "Preparing physical underlay…")

            try {
                val filter = IntentFilter().apply {
                    addAction(TorService.ACTION_STATUS)
                    addAction(TorService.ACTION_ERROR)
                    addAction(TorRoutingVpnService.ACTION_STATE)
                }
                ContextCompat.registerReceiver(
                    appContext,
                    statusReceiver,
                    filter,
                    ContextCompat.RECEIVER_NOT_EXPORTED,
                )
                receiverRegistered = true

                // Enter foreground immediately after user consent so Tor can finish circuit
                // construction even if the user backgrounds Iskander during startup.
                ContextCompat.startForegroundService(
                    appContext,
                    Intent(appContext, TorRoutingVpnService::class.java)
                        .setAction(TorRoutingVpnService.ACTION_PREPARE),
                )

                val connection = object : ServiceConnection {
                    override fun onServiceConnected(name: ComponentName?, binder: IBinder?) {
                        val localBinder = binder as? TorService.LocalBinder
                        val connectedService = localBinder?.service
                        if (connectedService == null) {
                            failAndRelease("خدمة Tor رجعت Binder غير صالح.")
                            return
                        }
                        torService = connectedService
                        verifySocksWhenAvailable()
                    }

                    override fun onServiceDisconnected(name: ComponentName?) {
                        torService = null
                        if (!stopRequested) failAndRelease("انقطع اتصال خدمة Tor.")
                    }

                    override fun onBindingDied(name: ComponentName?) {
                        torService = null
                        if (!stopRequested) failAndRelease("نظام Android أنهى ربط خدمة Tor.")
                    }

                    override fun onNullBinding(name: ComponentName?) {
                        failAndRelease("خدمة Tor لم توفر اتصالاً صالحاً.")
                    }
                }
                serviceConnection = connection
                isBound = appContext.bindService(
                    Intent(appContext, TorService::class.java),
                    connection,
                    Context.BIND_AUTO_CREATE,
                )
                if (!isBound) {
                    failAndRelease("Android رفض تشغيل خدمة Tor المدمجة.")
                    return@launch
                }

                startupTimeoutJob = mainScope.launch {
                    delay(STARTUP_TIMEOUT_MS)
                    if (mutableState.value.phase == TorRuntimePhase.STARTING) {
                        failAndRelease("انتهت مهلة تشغيل Tor أو اختبار مسار VPN.")
                    }
                }
                verifySocksWhenAvailable()
            } catch (error: Throwable) {
                Log.e(TAG, "Could not start embedded Tor and VPN routing", error)
                failAndRelease(error.message ?: "فشل بدء نظام Tor.")
            }
        }
    }

    fun stop() {
        mainScope.launch {
            stopRequested = true
            startupTimeoutJob?.cancel()
            socksProbeJob?.cancel()
            appContext.stopService(Intent(appContext, TorRoutingVpnService::class.java))
            releaseBinding()
            runCatching { VirtualCloneNetworkPolicy.markTorEngineReady(appContext, false) }
            runCatching { VirtualCloneNetworkPolicy.markTunForwarderReady(appContext, false) }
            readySignalReceived = false
            mutableState.value = TorRuntimeStatus(TorRuntimePhase.STOPPED)
            stopRequested = false
        }
    }

    private fun failAndRelease(message: String) {
        startupTimeoutJob?.cancel()
        socksProbeJob?.cancel()
        appContext.stopService(Intent(appContext, TorRoutingVpnService::class.java))
        releaseBinding()
        runCatching { VirtualCloneNetworkPolicy.markTorEngineReady(appContext, false) }
        runCatching { VirtualCloneNetworkPolicy.markTunForwarderReady(appContext, false) }
        mutableState.value = TorRuntimeStatus(TorRuntimePhase.FAILED, detail = message)
    }

    private fun releaseBinding() {
        if (receiverRegistered) {
            runCatching { appContext.unregisterReceiver(statusReceiver) }
            receiverRegistered = false
        }
        val connection = serviceConnection
        serviceConnection = null
        torService = null
        if (isBound && connection != null) {
            runCatching { appContext.unbindService(connection) }
            isBound = false
        }
    }

    private fun probeSocks5NoAuthBlocking(port: Int): Boolean = runCatching {
        Socket().use { socket ->
            socket.connect(InetSocketAddress("127.0.0.1", port), SOCKS_PROBE_TIMEOUT_MS)
            socket.soTimeout = SOCKS_PROBE_TIMEOUT_MS
            val output = socket.getOutputStream()
            val input = socket.getInputStream()
            output.write(byteArrayOf(0x05, 0x01, 0x00))
            output.flush()
            input.read() == 0x05 && input.read() == 0x00
        }
    }.getOrDefault(false)

    companion object {
        private const val TAG = "IskanderTor"
        private const val STARTUP_TIMEOUT_MS = 240_000L
        private const val SOCKS_PROBE_TIMEOUT_MS = 3_000
        private const val SOCKS_READY_WINDOW_MS = 10_000L
        private const val SOCKS_RETRY_INTERVAL_MS = 250L
    }
}

enum class TorRuntimePhase { STOPPED, STARTING, READY, FAILED }

data class TorRuntimeStatus(
    val phase: TorRuntimePhase = TorRuntimePhase.STOPPED,
    val socksPort: Int? = null,
    val detail: String? = null,
)
