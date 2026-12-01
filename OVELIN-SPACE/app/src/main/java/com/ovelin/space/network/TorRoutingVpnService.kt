package com.ovelin.space.network

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.VpnService
import android.os.Build
import android.os.ParcelFileDescriptor
import android.util.Log
import androidx.core.app.NotificationCompat
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import top.niunaijun.blackbox.network.VirtualCloneNetworkPolicy
import java.io.File
import java.net.URL
import javax.net.ssl.HttpsURLConnection

/**
 * App-scoped VPN data plane for BlackBox clone processes.
 * The VPN allow-list includes Iskander's UID; individual :pN processes then bind either to this
 * VPN Network (Tor ON) or directly to the physical underlay (Tor OFF). The host process remains
 * pinned to the physical underlay so Tor's upstream sockets cannot loop back into its own TUN.
 */
class TorRoutingVpnService : VpnService() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    // Serialize TUN setup and teardown. Previously ACTION_STOP/onRevoke could close the fd and
    // native forwarder while startTunnel() was still installing them.
    private val tunnelLifecycleMutex = Mutex()
    private val connectivity: ConnectivityManager by lazy {
        requireNotNull(getSystemService(ConnectivityManager::class.java)) {
            "ConnectivityManager غير متاح."
        }
    }

    @Volatile private var tunInterface: ParcelFileDescriptor? = null
    @Volatile private var forwarderStarted = false
    @Volatile private var startupJobActive = false
    @Volatile private var destroyRequested = false
    @Volatile private var hostBindingCaptured = false
    @Volatile private var previousHostBinding: Network? = null
    @Volatile private var watchdogJob: kotlinx.coroutines.Job? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                serviceScope.launch {
                    stopTunnel()
                    stopSelf(startId)
                }
                return START_NOT_STICKY
            }
            ACTION_PREPARE -> {
                startAsForeground()
                return START_NOT_STICKY
            }
            ACTION_START -> {
                val socksPort = intent.getIntExtra(EXTRA_SOCKS_PORT, -1)
                startAsForeground()
                if (!startupJobActive) {
                    startupJobActive = true
                    serviceScope.launch {
                        try {
                            startTunnel(socksPort)
                        } catch (cancelled: CancellationException) {
                            throw cancelled
                        } catch (error: Throwable) {
                            Log.e(TAG, "Tor VPN data plane failed", error)
                            stopTunnel()
                            publishState(STATE_FAILED, error.message ?: "تعذر تشغيل مسار Tor.")
                            stopForeground(STOP_FOREGROUND_REMOVE)
                            stopSelf(startId)
                        } finally {
                            startupJobActive = false
                        }
                    }
                }
                return START_NOT_STICKY
            }
            else -> {
                stopSelf(startId)
                return START_NOT_STICKY
            }
        }
    }

    override fun onRevoke() {
        serviceScope.launch { stopTunnel(); stopSelf() }
        super.onRevoke()
    }

    override fun onDestroy() {
        // Cancel any in-flight start/watchdog first, then acquire the same lifecycle mutex used
        // by startTunnel()/stopTunnel(). This prevents onDestroy() from closing the TUN fd or
        // stopping Hev while startup is still creating/configuring those native resources.
        destroyRequested = true
        serviceScope.cancel()
        try {
            runBlocking {
                withTimeout(SERVICE_DESTROY_LOCK_TIMEOUT_MS) {
                    tunnelLifecycleMutex.withLock {
                        withContext(Dispatchers.IO) { stopTunnelBlocking() }
                    }
                }
            }
        } catch (error: Throwable) {
            // Never stop Hev or close the descriptor outside the lifecycle mutex: doing so while
            // startTunnel() is still configuring native state recreates the use-after-close race.
            // The cancelled startTunnel() has a NonCancellable finally block that performs this
            // cleanup as soon as its in-flight blocking operation returns and releases the lock.
            Log.e(TAG, "Tor VPN teardown is waiting for the in-flight setup to release its lifecycle lock", error)
        }
        super.onDestroy()
    }

    private fun startAsForeground() {
        val manager = getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager.createNotificationChannel(
                NotificationChannel(CHANNEL_ID, "Iskander Secure Network", NotificationManager.IMPORTANCE_LOW),
            )
        }
        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_sys_warning)
            .setContentTitle("Iskander Secure Network")
            .setContentText("Tor connection is being secured")
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private suspend fun startTunnel(socksPort: Int) = tunnelLifecycleMutex.withLock {
        try {
            withContext(Dispatchers.IO) {
        require(socksPort in 1..65535) { "منفذ Tor SOCKS غير صالح." }
        stopTunnelBlocking()
        VirtualCloneNetworkPolicy.markTorEngineReady(applicationContext, true)
        VirtualCloneNetworkPolicy.markTunForwarderReady(applicationContext, false)

        val existingNetworks = connectivity.allNetworks
        val knownHandles = existingNetworks.map { it.networkHandle }.toSet()
        val existingVpn = existingNetworks.firstOrNull { network ->
            connectivity.getNetworkCapabilities(network)
                ?.hasTransport(NetworkCapabilities.TRANSPORT_VPN) == true
        }
        if (existingVpn != null) {
            error("في VPN تاني شغال حالياً. اقفله أولاً عشان Iskander ما يستبدلوش.")
        }

        // TorService and this service run in the host app process. Pin that process to the
        // physical underlay before creating the VPN so Tor/Hev upstream sockets cannot loop back
        // into the TUN. Preserve and restore the previous process binding on every teardown path.
        previousHostBinding = connectivity.boundNetworkForProcess
        hostBindingCaptured = true
        val underlay = VirtualCloneNetworkPolicy.bindCurrentProcessToPhysicalUnderlay(applicationContext)

        val builder = Builder()
            .setSession("Iskander Tor for selected clones")
            .setMtu(TUN_MTU)
            .addAddress(TUN_IPV4, 32)
            .addRoute("0.0.0.0", 0)
            .addDnsServer(MAP_DNS)
            .addAddress(TUN_IPV6, 128)
            .addRoute("::", 0)
            // Only this Android package (all its processes) enters the TUN. Per-process
            // binding below separates opted-in clones from normal clones.
            .addAllowedApplication(packageName)
            .allowBypass()

        val established = builder.establish() ?: error("Android رفض إنشاء واجهة VPN.")
        tunInterface = established
        if (!setUnderlyingNetworks(arrayOf(underlay))) {
            error("تعذر تثبيت شبكة الهاتف كمسار خارجي لمحرك Tor.")
        }

        val configFile = writeHevConfig(socksPort)
        val started = HevNativeBridge.start(configFile, established.fd)
        if (!started) error("محرك TUN-to-SOCKS رفض بدء التشغيل.")
        forwarderStarted = true

        var running = false
        for (attempt in 0 until NATIVE_START_ATTEMPTS) {
            if (HevNativeBridge.isRunning()) {
                running = true
                break
            }
            delay(NATIVE_POLL_MS)
        }
        if (!running) error("محرك TUN-to-SOCKS لم يدخل حالة التشغيل.")

        val vpnNetwork = awaitNewVpnNetwork(knownHandles)
        VirtualCloneNetworkPolicy.markOwnTorVpnActive(applicationContext, vpnNetwork)

        // READY is not based on a local SOCKS handshake. We require a live HTTPS request that
        // reaches Tor Project's check endpoint through this exact VPN Network and reports IsTor.
        val exitIp = verifyTorExit(vpnNetwork)
            ?: error("فشل اختبار الخروج عبر Tor؛ تم إبقاء النسخ المحمية مغلقة.")

        VirtualCloneNetworkPolicy.markTunForwarderReady(applicationContext, true)
        publishState(STATE_READY, "Tor path verified. Exit IP: $exitIp")
        startDataPlaneWatchdog(socksPort)
                Log.i(TAG, "TUN-to-SOCKS forwarding verified through Tor exit $exitIp")
            }
        } finally {
            if (destroyRequested) {
                withContext(NonCancellable + Dispatchers.IO) {
                    stopTunnelBlocking()
                }
            }
        }
    }

    /**
     * Continuously checks both ends of the local data plane. If the native forwarder or Tor
     * SOCKS listener disappears, the VPN is torn down so the exact VPN Network vanishes; every
     * Tor-bound clone is pinned to that Network and will be killed by its per-process loss guard.
     */
    private fun startDataPlaneWatchdog(socksPort: Int) {
        watchdogJob?.cancel()
        watchdogJob = serviceScope.launch(Dispatchers.IO) {
            while (isActive) {
                delay(DATA_PLANE_WATCHDOG_INTERVAL_MS)
                val forwarderAlive = runCatching { HevNativeBridge.isRunning() }.getOrDefault(false)
                val socksAlive = probeSocks5(socksPort)
                if (!forwarderAlive || !socksAlive) {
                    val detail = when {
                        !forwarderAlive -> "محرك تمرير الحزم توقف؛ تم قطع النسخ المحمية."
                        else -> "خدمة Tor SOCKS توقفت؛ تم قطع النسخ المحمية."
                    }
                    Log.e(TAG, detail)
                    publishState(STATE_FAILED, detail)
                    stopTunnel()
                    stopForeground(STOP_FOREGROUND_REMOVE)
                    stopSelf()
                    break
                }
            }
        }
    }

    private fun probeSocks5(port: Int): Boolean = runCatching {
        java.net.Socket().use { socket ->
            socket.connect(java.net.InetSocketAddress("127.0.0.1", port), SOCKS_PROBE_TIMEOUT_MS)
            socket.soTimeout = SOCKS_PROBE_TIMEOUT_MS
            val output = socket.getOutputStream()
            val input = socket.getInputStream()
            output.write(byteArrayOf(0x05, 0x01, 0x00))
            output.flush()
            input.read() == 0x05 && input.read() == 0x00
        }
    }.getOrDefault(false)

    private fun writeHevConfig(socksPort: Int): File {
        val config = File(cacheDir, "iskander-hev-tor.yml")
        val yaml = """
            misc:
              task-stack-size: 24576
              tcp-buffer-size: 4096
              max-session-count: 768
              log-level: warn
            tunnel:
              mtu: $TUN_MTU
              ipv4: '$TUN_IPV4'
              ipv6: '$TUN_IPV6'
              icmp: 'off'
            socks5:
              address: '127.0.0.1'
              port: $socksPort
              udp: 'udp'
            mapdns:
              address: '$MAP_DNS'
              port: 53
              network: '100.64.0.0'
              netmask: '255.192.0.0'
              cache-size: 4096
        """.trimIndent() + "\n"
        config.writeText(yaml, Charsets.UTF_8)
        return config
    }

    private suspend fun awaitNewVpnNetwork(knownHandles: Set<Long>): Network {
        repeat(VPN_NETWORK_ATTEMPTS) {
            val candidate = connectivity.allNetworks.firstOrNull { network ->
                network.networkHandle !in knownHandles &&
                    connectivity.getNetworkCapabilities(network)
                        ?.hasTransport(NetworkCapabilities.TRANSPORT_VPN) == true
            }
            if (candidate != null) return candidate
            delay(VPN_NETWORK_POLL_MS)
        }
        error("واجهة VPN اتنشأت، لكن Android ما أعلن شبكة Tor الخاصة بيها.")
    }

    private fun verifyTorExit(network: Network): String? = runCatching {
        val connection = network.openConnection(URL(TOR_CHECK_URL)) as HttpsURLConnection
        connection.connectTimeout = TOR_PROBE_TIMEOUT_MS
        connection.readTimeout = TOR_PROBE_TIMEOUT_MS
        connection.requestMethod = "GET"
        connection.setRequestProperty("Accept", "application/json")
        try {
            if (connection.responseCode != 200) return null
            val body = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            val json = JSONObject(body)
            if (!json.optBoolean("IsTor", false)) return null
            json.optString("IP").takeIf { it.isNotBlank() && it != "null" }
        } finally {
            connection.disconnect()
        }
    }.onFailure { Log.w(TAG, "Tor end-to-end probe failed", it) }.getOrNull()

    private suspend fun stopTunnel() = tunnelLifecycleMutex.withLock {
        withContext(Dispatchers.IO) { stopTunnelBlocking() }
    }

    @Synchronized
    private fun stopTunnelBlocking() {
        watchdogJob?.cancel()
        watchdogJob = null
        // Clear the readiness markers before closing the route so new clone processes cannot
        // observe a half-torn-down VPN as ready.
        runCatching { VirtualCloneNetworkPolicy.markOwnTorVpnStopped(applicationContext) }
        runCatching { VirtualCloneNetworkPolicy.markTunForwarderReady(applicationContext, false) }
        if (forwarderStarted) runCatching { HevNativeBridge.stop() }
        forwarderStarted = false
        runCatching { tunInterface?.close() }
        tunInterface = null

        if (hostBindingCaptured) {
            val prior = previousHostBinding
            val restored = runCatching { connectivity.bindProcessToNetwork(prior) }.getOrDefault(false)
            if (!restored) {
                // If the old Network vanished during shutdown, clear the pin and let Android
                // select its current default network instead of retaining a dead Network handle.
                runCatching { connectivity.bindProcessToNetwork(null) }
            }
            previousHostBinding = null
            hostBindingCaptured = false
        }
    }

    private fun publishState(state: String, detail: String) {
        sendBroadcast(
            Intent(ACTION_STATE)
                .setPackage(packageName)
                .putExtra(EXTRA_STATE, state)
                .putExtra(EXTRA_DETAIL, detail),
        )
    }

    companion object {
        private const val TAG = "IskanderTorVpn"
        private const val CHANNEL_ID = "iskander_secure_network"
        private const val NOTIFICATION_ID = 7002
        private const val TUN_MTU = 1400
        private const val TUN_IPV4 = "198.18.0.1"
        private const val TUN_IPV6 = "fc00::1"
        private const val MAP_DNS = "198.18.0.2"
        private const val TOR_CHECK_URL = "https://check.torproject.org/api/ip"
        private const val TOR_PROBE_TIMEOUT_MS = 20_000
        private const val NATIVE_START_ATTEMPTS = 30
        private const val NATIVE_POLL_MS = 250L
        private const val VPN_NETWORK_ATTEMPTS = 40
        private const val VPN_NETWORK_POLL_MS = 250L
        private const val DATA_PLANE_WATCHDOG_INTERVAL_MS = 5_000L
        private const val SOCKS_PROBE_TIMEOUT_MS = 2_000
        private const val SERVICE_DESTROY_LOCK_TIMEOUT_MS = 8_000L

        const val ACTION_PREPARE = "com.ovelin.space.action.PREPARE_TOR_ROUTING_VPN"
        const val ACTION_START = "com.ovelin.space.action.START_TOR_ROUTING_VPN"
        const val ACTION_STOP = "com.ovelin.space.action.STOP_TOR_ROUTING_VPN"
        const val ACTION_STATE = "com.ovelin.space.action.TOR_ROUTING_VPN_STATE"
        const val EXTRA_SOCKS_PORT = "tor_socks_port"
        const val EXTRA_STATE = "tor_vpn_state"
        const val EXTRA_DETAIL = "tor_vpn_detail"
        const val STATE_READY = "ready"
        const val STATE_FAILED = "failed"
    }
}
