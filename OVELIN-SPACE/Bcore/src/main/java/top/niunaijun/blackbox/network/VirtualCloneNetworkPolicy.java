package top.niunaijun.blackbox.network;

import android.content.Context;
import android.content.SharedPreferences;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.NetworkRequest;
import android.os.Process;
import android.util.Log;

import top.niunaijun.blackbox.utils.CloneStateFiles;

/**
 * Applies a process-scoped network policy to a BlackBox virtual clone.
 *
 * BlackBox starts each virtual app process in a distinct host OS process (the :pN stubs), even
 * though those processes share the host app UID. Android's bindProcessToNetwork() is scoped to
 * the calling process, which gives us a safe isolation point for choosing the normal underlay or
 * the default VPN route per virtual clone process.
 *
 * The app-scoped VPN service owns the TUN-to-SOCKS data plane. This class binds each real
 * BlackBox guest process to either the exact Iskander VPN Network (Tor ON) or its normal default
 * network (Tor OFF), and fails closed when the selected route is unavailable.
 */
public final class VirtualCloneNetworkPolicy {
    private static final String TAG = "CloneNetworkPolicy";
    public static final String PREFS_NAME = "iskander_clone_network_policy";

    private static final String KEY_CLONE_TOR_PREFIX = "clone_tor_";
    private static final String KEY_OWN_VPN_ACTIVE = "own_tor_vpn_active";
    private static final String KEY_OWN_VPN_HANDLE = "own_tor_vpn_handle";
    private static final String KEY_TOR_ENGINE_READY = "tor_engine_ready";
    private static final String KEY_TUN_FORWARDER_READY = "tun_forwarder_ready";
    private static final Object TOR_MONITOR_LOCK = new Object();
    private static ConnectivityManager.NetworkCallback sTorNetworkCallback;
    private static long sTorMonitorNetworkHandle = Long.MIN_VALUE;

    private VirtualCloneNetworkPolicy() { }

    /** Persist a clone's choice before its virtual process is created. */
    public static void setCloneTorEnabled(Context context, int userId, boolean enabled) {
        if (context == null || userId < 0) {
            throw new IllegalArgumentException("Invalid context or virtual user id");
        }
        boolean saved = prefs(context).edit()
                .putBoolean(cloneTorKey(userId), enabled)
                .commit();
        if (!saved) {
            throw new IllegalStateException("Could not persist network policy for virtual user " + userId);
        }
        // Also readable by the clone process without touching SharedPreferences.
        java.util.HashMap<String, String> state = new java.util.HashMap<>();
        state.put("enabled", String.valueOf(enabled));
        CloneStateFiles.write("tor_" + userId, state);
    }

    /** Remove policy data after the virtual user has been deleted. */
    public static void clearClonePolicy(Context context, int userId) {
        if (context == null || userId < 0) return;
        boolean saved = prefs(context).edit().remove(cloneTorKey(userId)).commit();
        if (!saved) {
            throw new IllegalStateException("Could not clear network policy for virtual user " + userId);
        }
    }

    public static boolean isCloneTorEnabled(Context context, int userId) {
        return context != null && userId >= 0 &&
                prefs(context).getBoolean(cloneTorKey(userId), false);
    }

    /**
     * Called by the VPN service only after establish() succeeds and the active network is ours.
     * The handle prevents an unrelated VPN installed by the user from being mistaken for ours.
     */
    public static void markOwnTorVpnActive(Context context, Network vpnNetwork) {
        if (context == null || vpnNetwork == null) {
            throw new IllegalArgumentException("A live VPN Network is required");
        }
        SharedPreferences.Editor editor = prefs(context).edit()
                .putLong(KEY_OWN_VPN_HANDLE, vpnNetwork.getNetworkHandle())
                .putBoolean(KEY_OWN_VPN_ACTIVE, true);
        if (!editor.commit()) {
            throw new IllegalStateException("Could not persist the active VPN network handle");
        }
    }

    /** Called by the VPN service immediately before it tears down its TUN interface. */
    public static void markOwnTorVpnStopped(Context context) {
        if (context == null) return;
        if (!prefs(context).edit()
                .putBoolean(KEY_OWN_VPN_ACTIVE, false)
                .remove(KEY_OWN_VPN_HANDLE)
                .putBoolean(KEY_TUN_FORWARDER_READY, false)
                .putBoolean(KEY_TOR_ENGINE_READY, false)
                .commit()) {
            Log.e(TAG, "Could not clear own VPN runtime marker");
        }
    }

    /** Tor engine readiness alone is insufficient to open a Tor-selected clone. */
    public static void markTorEngineReady(Context context, boolean ready) {
        if (context == null) return;
        if (!prefs(context).edit().putBoolean(KEY_TOR_ENGINE_READY, ready).commit()) {
            throw new IllegalStateException("Could not persist Tor engine readiness");
        }
    }

    /** Must be true only after the TUN packet forwarder has started and passed its own probe. */
    public static void markTunForwarderReady(Context context, boolean ready) {
        if (context == null) return;
        if (!prefs(context).edit().putBoolean(KEY_TUN_FORWARDER_READY, ready).commit()) {
            throw new IllegalStateException("Could not persist TUN forwarder readiness");
        }
    }

    /**
     * True only when the daemon, forwarding data plane and this exact VPN Network are all live.
     * This is a UI/launch preflight; each guest process repeats the checks and binds itself.
     */
    public static boolean isTorRoutingReady(Context context) {
        if (context == null) return false;
        ConnectivityManager connectivity =
                (ConnectivityManager) context.getSystemService(Context.CONNECTIVITY_SERVICE);
        if (connectivity == null) return false;
        SharedPreferences preferences = prefs(context);
        return preferences.getBoolean(KEY_TOR_ENGINE_READY, false) &&
                preferences.getBoolean(KEY_TUN_FORWARDER_READY, false) &&
                findOwnVpnNetwork(preferences, connectivity) != null;
    }

    /**
     * Bind the current BlackBox guest process before the guest Application or its providers run.
     * Tor=false bypasses Iskander's per-app VPN by binding to the physical underlay. Tor=true
     * binds explicitly to the recorded Iskander VPN Network (never to the changing default route),
     * so VPN loss leaves this process without that network instead of silently falling back.
     */
    public static String applyForVirtualUser(Context context, int userId) {
        if (context == null || userId < 0) {
            throw new IllegalStateException("Missing host context or virtual user id");
        }
        ConnectivityManager connectivity =
                (ConnectivityManager) context.getSystemService(Context.CONNECTIVITY_SERVICE);
        if (connectivity == null) {
            throw new IllegalStateException("ConnectivityManager is unavailable");
        }

        SharedPreferences preferences = prefs(context);
        boolean torSelected = preferences.getBoolean(cloneTorKey(userId), false);
        Network active = connectivity.getActiveNetwork();

        if (torSelected) {
            if (!preferences.getBoolean(KEY_TOR_ENGINE_READY, false) ||
                    !preferences.getBoolean(KEY_TUN_FORWARDER_READY, false) ||
                    findOwnVpnNetwork(preferences, connectivity) == null) {
                throw new IllegalStateException(
                        "Tor clone blocked: Tor engine, packet forwarder, and Iskander VPN are not all ready");
            }
            Network vpnNetwork = findOwnVpnNetwork(preferences, connectivity);
            if (vpnNetwork == null || !isOwnVpnNetwork(preferences, connectivity, vpnNetwork)) {
                throw new IllegalStateException("Iskander Tor VPN Network is unavailable");
            }
            // Bind to the exact VPN Network, not null/default. If the VPN disappears, this
            // process remains tied to a lost Network and must not switch to the phone underlay.
            if (!connectivity.bindProcessToNetwork(vpnNetwork)) {
                throw new IllegalStateException("Could not bind Tor clone to Iskander VPN Network");
            }
            Network afterBind = connectivity.getBoundNetworkForProcess();
            if (afterBind == null || !afterBind.equals(vpnNetwork) ||
                    !isOwnVpnNetwork(preferences, connectivity, afterBind)) {
                throw new IllegalStateException("Tor clone VPN binding could not be verified");
            }
            registerTorNetworkLossGuard(connectivity, vpnNetwork);
            // Close the small race between the first network check and callback registration.
            if (!isOwnVpnNetwork(preferences, connectivity, vpnNetwork) ||
                    !vpnNetwork.equals(connectivity.getBoundNetworkForProcess())) {
                throw new IllegalStateException("Tor VPN disappeared while the clone was starting");
            }
            Log.i(TAG, "Virtual user " + userId + " bound to Iskander Tor VPN Network " + vpnNetwork);
            return "TOR_VPN";
        }

        // Always bind Tor-OFF clone processes to the physical phone network, even if our VPN
        // has not started yet. Otherwise a clone launched first would silently be captured by
        // the later app-wide VPN when Tor is enabled for another clone.
        // If Iskander's own VPN is active, explicitly bypass only that VPN and use the
        // phone's physical underlay. Otherwise preserve Android's normal default route (which
        // may be a separate VPN the user already chose); do not silently defeat that VPN.
        Network ownVpn = findOwnVpnNetwork(preferences, connectivity);
        Network normalNetwork = ownVpn != null
                ? findPhysicalInternetNetwork(connectivity, active)
                : (active != null && connectivity.getNetworkCapabilities(active) != null
                    ? active : findPhysicalInternetNetwork(connectivity, active));
        if (normalNetwork == null) {
            throw new IllegalStateException("Normal clone blocked: no usable default Internet network is available");
        }
        if (!connectivity.bindProcessToNetwork(normalNetwork)) {
            throw new IllegalStateException("Could not bind normal clone to its default network");
        }
        Network bound = connectivity.getBoundNetworkForProcess();
        if (bound == null || !bound.equals(normalNetwork)) {
            throw new IllegalStateException("Normal network binding could not be verified");
        }
        Log.i(TAG, "Virtual user " + userId + " bound to normal network (Tor OFF): " + normalNetwork);
        return ownVpn != null ? "PHYSICAL_UNDERLAY" : "DEFAULT_NETWORK";
    }

    /**
     * The host process running the Tor daemon must be pinned to its underlay before Iskander's
     * VPN is established, or the daemon's own upstream sockets could loop back into the TUN.
     */
    public static Network bindCurrentProcessToPhysicalUnderlay(Context context) {
        if (context == null) throw new IllegalArgumentException("Context is required");
        ConnectivityManager connectivity =
                (ConnectivityManager) context.getSystemService(Context.CONNECTIVITY_SERVICE);
        if (connectivity == null) throw new IllegalStateException("ConnectivityManager is unavailable");
        Network active = connectivity.getActiveNetwork();
        Network underlay = findPhysicalInternetNetwork(connectivity, active);
        if (underlay == null) throw new IllegalStateException("No physical Internet network is available");
        if (!connectivity.bindProcessToNetwork(underlay)) {
            throw new IllegalStateException("Could not bind Tor host process to physical underlay");
        }
        Network bound = connectivity.getBoundNetworkForProcess();
        if (bound == null || !bound.equals(underlay)) {
            throw new IllegalStateException("Tor host process underlay binding could not be verified");
        }
        return underlay;
    }

    /**
     * A Tor clone process is killed if its selected VPN network disappears. Android documents
     * that sockets bound to a lost Network fail rather than changing networks; killing the guest
     * process also prevents app code from recreating sockets after the loss.
     */
    private static void registerTorNetworkLossGuard(
            ConnectivityManager connectivity,
            Network vpnNetwork) {
        final long expectedHandle = vpnNetwork.getNetworkHandle();
        synchronized (TOR_MONITOR_LOCK) {
            if (sTorNetworkCallback != null && sTorMonitorNetworkHandle == expectedHandle) return;
            if (sTorNetworkCallback != null) {
                try { connectivity.unregisterNetworkCallback(sTorNetworkCallback); }
                catch (RuntimeException ignored) { }
                sTorNetworkCallback = null;
                sTorMonitorNetworkHandle = Long.MIN_VALUE;
            }
            ConnectivityManager.NetworkCallback callback = new ConnectivityManager.NetworkCallback() {
                @Override
                public void onLost(Network network) {
                    if (network == null || network.getNetworkHandle() != expectedHandle) return;
                    Log.e(TAG, "Tor VPN network lost for clone process; terminating to prevent fallback");
                    Process.killProcess(Process.myPid());
                }
            };
            connectivity.registerNetworkCallback(
                    new NetworkRequest.Builder()
                            .addTransportType(NetworkCapabilities.TRANSPORT_VPN)
                            .build(),
                    callback);
            sTorNetworkCallback = callback;
            sTorMonitorNetworkHandle = expectedHandle;
        }
    }

    private static Network findOwnVpnNetwork(
            SharedPreferences preferences,
            ConnectivityManager connectivity) {
        if (!preferences.getBoolean(KEY_OWN_VPN_ACTIVE, false)) return null;
        long expectedHandle = preferences.getLong(KEY_OWN_VPN_HANDLE, Long.MIN_VALUE);
        if (expectedHandle == Long.MIN_VALUE) return null;
        Network[] networks;
        try {
            networks = connectivity.getAllNetworks();
        } catch (RuntimeException error) {
            Log.w(TAG, "Could not enumerate networks while checking the Iskander VPN", error);
            return null;
        }
        for (Network network : networks) {
            if (network.getNetworkHandle() != expectedHandle) continue;
            NetworkCapabilities capabilities = connectivity.getNetworkCapabilities(network);
            if (capabilities != null && capabilities.hasTransport(NetworkCapabilities.TRANSPORT_VPN)) {
                return network;
            }
        }
        return null;
    }

    private static boolean isOwnVpnNetwork(
            SharedPreferences preferences,
            ConnectivityManager connectivity,
            Network network) {
        if (network == null || !preferences.getBoolean(KEY_OWN_VPN_ACTIVE, false)) return false;
        long expectedHandle = preferences.getLong(KEY_OWN_VPN_HANDLE, Long.MIN_VALUE);
        if (expectedHandle == Long.MIN_VALUE || network.getNetworkHandle() != expectedHandle) return false;
        NetworkCapabilities capabilities = connectivity.getNetworkCapabilities(network);
        return capabilities != null && capabilities.hasTransport(NetworkCapabilities.TRANSPORT_VPN);
    }

    private static Network findPhysicalInternetNetwork(ConnectivityManager connectivity, Network active) {
        Network fallback = null;
        Network validated = null;
        Network[] networks;
        try {
            networks = connectivity.getAllNetworks();
        } catch (RuntimeException error) {
            Log.w(TAG, "getAllNetworks failed", error);
            networks = new Network[0];
        }
        for (Network network : networks) {
            NetworkCapabilities capabilities = connectivity.getNetworkCapabilities(network);
            if (!isPhysicalInternetNetwork(capabilities)) continue;
            if (network.equals(active)) return network;
            if (capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)) {
                validated = network;
            } else if (fallback == null) {
                fallback = network;
            }
        }
        return validated != null ? validated : fallback;
    }

    private static boolean isPhysicalInternetNetwork(NetworkCapabilities capabilities) {
        if (capabilities == null ||
                !capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) ||
                !capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_VPN)) {
            return false;
        }
        return capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
                capabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) ||
                capabilities.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET);
    }

    private static String cloneTorKey(int userId) {
        return KEY_CLONE_TOR_PREFIX + userId;
    }

    private static SharedPreferences prefs(Context context) {
        return context.getApplicationContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }
}
