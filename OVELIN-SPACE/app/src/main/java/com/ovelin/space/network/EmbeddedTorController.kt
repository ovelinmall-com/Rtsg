package com.ovelin.space.network

import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.ServiceConnection
import android.os.IBinder
import android.os.SystemClock
import android.util.Log
import androidx.core.content.ContextCompat
import java.net.InetSocketAddress
import java.net.Socket
import net.freehaven.tor.control.TorControlCommands
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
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
    private var cleanupJob: Job? = null
    private var torStoppingSignal = CompletableDeferred<Unit>()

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
                        TorService.STATUS_STOPPING -> {
                            // TorService broadcasts STOPPING from its native Tor thread immediately
                            // before mainConfigurationFree(). Keep the Binder and receiver alive
                            // until that native cleanup window has elapsed; unbinding here used to
                            // race TorService.onDestroy() against libtor's own teardown.
                            if (!torStoppingSignal.isCompleted) torStoppingSignal.complete(Unit)
                            if (!stopRequested && mutableState.value.phase == TorRuntimePhase.STOPPED) {
                                releaseBindingAfterNativeExitIfStopped()
                            } else if (!stopRequested) {
                                failAndRelease("محرك Tor توقف قبل أو أثناء تشغيل مسار الشبكة.")
                            }
                        }
                        TorService.STATUS_OFF -> {
                            if (!torStoppingSignal.isCompleted) torStoppingSignal.complete(Unit)
                            if (!stopRequested && mutableState.value.phase == TorRuntimePhase.STOPPED) {
                                releaseBindingAfterNativeExitIfStopped()
                            } else if (!stopRequested) {
                                failAndRelease("محرك Tor أنهى الخدمة قبل اكتمال مسار الشبكة.")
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
        if (stopRequested || !readySignalReceived || torService == null || socksProbeJob?.isActive == true) return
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
            // Do not bind a fresh TorService while a prior instance is still releasing its
            // control connection/native configuration.
            cleanupJob?.join()
            if (mutableState.value.phase == TorRuntimePhase.STARTING ||
                mutableState.value.phase == TorRuntimePhase.READY
            ) return@launch

            if (isBound && !torStoppingSignal.isCompleted) {
                mutableState.value = TorRuntimeStatus(
                    TorRuntimePhase.FAILED,
                    detail = "خدمة Tor السابقة لم ترسل إشارة التوقف؛ تم الاحتفاظ بالربط لمنع تداخل التشغيل الأصلي.",
                )
                Log.e(TAG, "Refusing to unbind/restart TorService before STATUS_STOPPING or STATUS_OFF")
                return@launch
            }
            if (!awaitTorNativeThreadExit(TOR_NATIVE_RESTART_WAIT_MS)) {
                mutableState.value = TorRuntimeStatus(
                    TorRuntimePhase.FAILED,
                    detail = "محرك Tor السابق لم يؤكد انتهاء التنظيف الأصلي؛ لن نبدأ نسخة متداخلة منه.",
                )
                Log.e(TAG, "Refusing to overlap TorService instances while the previous torThread is still alive")
                return@launch
            }
            if (isBound) releaseBinding()

            stopRequested = false
            torStoppingSignal = CompletableDeferred()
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
        if (cleanupJob?.isActive == true) return
        cleanupJob = mainScope.launch {
            stopRequested = true
            startupTimeoutJob?.cancel()
            socksProbeJob?.cancel()
            val nativeStopped = shutdownTorAndWaitForNativeCleanup()
            stopVpnRoutingService()
            if (nativeStopped || !isBound) {
                releaseBinding()
            } else {
                Log.e(TAG, "Keeping TorService bound: native cleanup could not be confirmed")
            }
            runCatching { VirtualCloneNetworkPolicy.markTorEngineReady(appContext, false) }
            runCatching { VirtualCloneNetworkPolicy.markTunForwarderReady(appContext, false) }
            readySignalReceived = false
            mutableState.value = if (nativeStopped || !isBound) {
                TorRuntimeStatus(TorRuntimePhase.STOPPED)
            } else {
                TorRuntimeStatus(
                    TorRuntimePhase.FAILED,
                    detail = "تم إيقاف توجيه VPN، لكن Tor لم يؤكد اكتمال التنظيف الأصلي؛ تم الاحتفاظ بالخدمة لتجنب انهيار Native.",
                )
            }
            stopRequested = false
        }
    }

    private fun failAndRelease(message: String) {
        if (cleanupJob?.isActive == true) return
        cleanupJob = mainScope.launch {
            stopRequested = true
            startupTimeoutJob?.cancel()
            socksProbeJob?.cancel()
            val nativeStopped = shutdownTorAndWaitForNativeCleanup()
            stopVpnRoutingService()
            if (nativeStopped || !isBound) {
                releaseBinding()
            } else {
                Log.e(TAG, "Keeping TorService bound: native cleanup could not be confirmed")
            }
            runCatching { VirtualCloneNetworkPolicy.markTorEngineReady(appContext, false) }
            runCatching { VirtualCloneNetworkPolicy.markTunForwarderReady(appContext, false) }
            readySignalReceived = false
            mutableState.value = TorRuntimeStatus(TorRuntimePhase.FAILED, detail = message)
            stopRequested = false
        }
    }

    /**
     * Ask Tor to shut down over its ControlPort, wait for the STOPPING signal, and then wait for
     * the Tor worker Thread to exit (its finally block has completed mainConfigurationFree()).
     * Only after that is it safe to unbind and let TorService.onDestroy() release its runLock.
     */
    private suspend fun shutdownTorAndWaitForNativeCleanup(): Boolean {
        var control = runCatching { torService?.getTorControlConnection() }.getOrNull()
        if (control == null && isBound && !torStoppingSignal.isCompleted) {
            withTimeoutOrNull(TOR_CONTROL_READY_WAIT_MS) {
                while (control == null && !torStoppingSignal.isCompleted) {
                    delay(TOR_CONTROL_POLL_MS)
                    control = runCatching { torService?.getTorControlConnection() }.getOrNull()
                }
            }
        }

        if (control != null && !torStoppingSignal.isCompleted) {
            withContext(Dispatchers.IO) {
                runCatching { control?.shutdownTor(TorControlCommands.SIGNAL_SHUTDOWN) }
                    .onFailure { Log.w(TAG, "Could not request orderly Tor shutdown", it) }
            }
        }

        if (!isBound) return true
        if (!torStoppingSignal.isCompleted) {
            withTimeoutOrNull(TOR_NATIVE_STOP_WAIT_MS) { torStoppingSignal.await() }
        }
        if (!torStoppingSignal.isCompleted) {
            Log.e(TAG, "TorService did not emit STATUS_STOPPING/STATUS_OFF; retaining the live binding")
            return false
        }

        if (!awaitTorServiceConnection(TOR_CONTROL_READY_WAIT_MS)) {
            Log.e(TAG, "TorService status arrived before its Binder connection; retaining the binding")
            return false
        }

        // TorService emits STOPPING immediately before mainConfigurationFree(). Wait until its
        // actual Tor worker Thread exits; only then unbind. TorService releases its runLock from
        // onDestroy(), so waiting for runLock to become unlocked before unbinding would deadlock.
        val nativeStopped = awaitTorNativeThreadExit(TOR_NATIVE_STOP_WAIT_MS)
        if (!nativeStopped) {
            Log.e(TAG, "Timed out waiting for TorService.torThread to exit after native configuration cleanup")
        }
        return nativeStopped
    }

    private suspend fun awaitTorServiceConnection(timeoutMs: Long): Boolean {
        if (!isBound || torService != null) return true
        val deadline = SystemClock.elapsedRealtime() + timeoutMs
        while (SystemClock.elapsedRealtime() < deadline) {
            if (!isBound || torService != null) return true
            delay(TOR_NATIVE_EXIT_POLL_MS)
        }
        return !isBound || torService != null
    }

    /**
     * TorService's worker is a private Thread in the pinned tor-android implementation. Its
     * finally block calls mainConfigurationFree() before the thread exits, while runLock is
     * released later from TorService.onDestroy(). Inspecting runLock here would deadlock because
     * onDestroy() cannot run until this client unbinds. We therefore wait for torThread to exit,
     * then unbind so onDestroy() can release the lock safely. Fail closed if the library layout
     * changes and the worker cannot be inspected.
     */
    private fun isTorNativeThreadAlive(): Boolean? = runCatching {
        val service = torService ?: throw IllegalStateException("TorService Binder is not connected")
        val field = TorService::class.java.getDeclaredField("torThread")
        field.isAccessible = true
        val thread = field.get(service) as? Thread
            ?: throw IllegalStateException("TorService.torThread is not a Thread")
        thread.isAlive
    }.onFailure {
        Log.w(TAG, "Unable to inspect TorService native worker thread", it)
    }.getOrNull()

    private suspend fun awaitTorNativeThreadExit(timeoutMs: Long): Boolean {
        if (!isBound) return true
        val deadline = SystemClock.elapsedRealtime() + timeoutMs
        while (SystemClock.elapsedRealtime() < deadline) {
            when (isTorNativeThreadAlive()) {
                false -> return true
                true -> delay(TOR_NATIVE_EXIT_POLL_MS)
                null -> return false
            }
        }
        return isTorNativeThreadAlive() == false
    }

    private fun releaseBindingAfterNativeExitIfStopped() {
        if (cleanupJob?.isActive == true || stopRequested || mutableState.value.phase != TorRuntimePhase.STOPPED) {
            return
        }
        mainScope.launch {
            if (mutableState.value.phase == TorRuntimePhase.STOPPED
                && awaitTorNativeThreadExit(TOR_NATIVE_STOP_WAIT_MS)) {
                releaseBinding()
            }
        }
    }

    private fun stopVpnRoutingService() {
        runCatching { appContext.stopService(Intent(appContext, TorRoutingVpnService::class.java)) }
            .onFailure { Log.w(TAG, "Could not stop Tor VPN routing service cleanly", it) }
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
        private const val TOR_CONTROL_READY_WAIT_MS = 12_000L
        private const val TOR_CONTROL_POLL_MS = 200L
        private const val TOR_NATIVE_STOP_WAIT_MS = 18_000L
        private const val TOR_NATIVE_RESTART_WAIT_MS = 18_000L
        private const val TOR_NATIVE_EXIT_POLL_MS = 50L
    }
}

enum class TorRuntimePhase { STOPPED, STARTING, READY, FAILED }

data class TorRuntimeStatus(
    val phase: TorRuntimePhase = TorRuntimePhase.STOPPED,
    val socksPort: Int? = null,
    val detail: String? = null,
)
