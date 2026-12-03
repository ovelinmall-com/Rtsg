package top.niunaijun.blackbox.app;

import java.util.Properties;

import top.niunaijun.blackbox.BlackBoxCore;
import top.niunaijun.blackbox.network.VirtualCloneNetworkPolicy;
import top.niunaijun.blackbox.utils.CloneStateFiles;

/**
 * Runs the per-clone network policy with a time limit. A hang here used to freeze the whole engine
 * service (it waits for this process while holding its locks), so the step must always end.
 *
 * Fail-closed rule is kept: a clone that opted into Tor is refused if the policy cannot finish in
 * time. A normal (Tor OFF) clone just keeps Android's default routing, and the stack of the stuck
 * thread is written to the trace so the cause can be fixed.
 */
final class GuestNetworkStep {

    private GuestNetworkStep() {
    }

    static String apply(final int userId, long timeoutMs) {
        final String[] result = new String[1];
        final Throwable[] failure = new Throwable[1];
        Thread worker = new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    result[0] = VirtualCloneNetworkPolicy.applyForVirtualUser(BlackBoxCore.getContext(), userId);
                } catch (Throwable error) {
                    failure[0] = error;
                }
            }
        }, "iskander-net-policy");
        worker.setDaemon(true);
        worker.start();
        try {
            worker.join(timeoutMs);
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
        }
        if (worker.isAlive()) {
            StallWatch.dump("network policy (limit " + timeoutMs + " ms)", worker);
            if (torSelected(userId)) {
                throw new IllegalStateException(
                        "Tor clone blocked: the network policy did not finish in time");
            }
            return "SKIPPED_AFTER_TIMEOUT (default Android routing)";
        }
        if (failure[0] != null) {
            if (failure[0] instanceof RuntimeException) throw (RuntimeException) failure[0];
            throw new IllegalStateException(failure[0]);
        }
        return result[0];
    }

    private static boolean torSelected(int userId) {
        Properties saved = CloneStateFiles.read("tor_" + userId);
        return saved != null && "true".equals(saved.getProperty("enabled"));
    }
}
