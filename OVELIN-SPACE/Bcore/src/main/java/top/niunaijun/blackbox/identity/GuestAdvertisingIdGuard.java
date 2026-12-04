package top.niunaijun.blackbox.identity;

import android.content.ComponentName;
import android.os.IBinder;

import top.niunaijun.blackbox.app.BActivityThread;
import top.niunaijun.blackbox.app.GuestTrace;

/**
 * Replaces the real Advertising ID (GAID) a clone would receive from Google Play Services with a
 * per-clone generated one, WITHOUT touching the binder wire protocol: it lets the real bind to
 * com.google.android.gms's AdvertisingIdService complete normally, then wraps the real interface
 * object (java.lang.reflect.Proxy, the same technique GmsProxy already uses in this codebase) so that
 * only the id-returning method answers with the generated value; every other call still reaches the
 * real service untouched. Every step is wrapped: if anything about the real interface's shape does
 * not match what this expects, the real (unmodified) binder is used instead, so a mismatch can never
 * crash the clone -- it can only leave the real id visible, same as before this guard existed.
 */
public final class GuestAdvertisingIdGuard {

    private static final String GMS_PKG = "com.google.android.gms";
    // Historically stable across Play Services versions; kept as a loose match (contains, not
    // equals) in case a build suffixes or relocates the class.
    private static final String SERVICE_CLASS_HINT = "ads.identifier";
    // Both historical package locations of the AIDL interface, newest first.
    private static final String[] STUB_CLASS_NAMES = {
            "com.google.android.gms.ads.identifier.internal.IAdvertisingIdService$Stub",
            "com.google.android.gms.ads.identifier.service.IAdvertisingIdService$Stub",
    };

    private GuestAdvertisingIdGuard() {
    }

    public static boolean isAdvertisingIdComponent(ComponentName component) {
        return component != null && GMS_PKG.equals(component.getPackageName())
                && component.getClassName() != null
                && component.getClassName().toLowerCase().contains(SERVICE_CLASS_HINT);
    }

    /** Returns a spoofed binder for a successful bind to the real service, or {@code real} unchanged. */
    public static IBinder wrap(IBinder real) {
        if (real == null || !BActivityThread.isThreadInit()) return real;
        final int userId = BActivityThread.getUserId();
        for (String stubClassName : STUB_CLASS_NAMES) {
            try {
                Class<?> stubClass = Class.forName(stubClassName, false, pickClassLoader());
                Class<?> ifaceClass = stubClass.getInterfaces().length > 0
                        ? stubClass.getInterfaces()[0] : stubClass.getSuperclass();
                Object realIface = stubClass.getMethod("asInterface", IBinder.class).invoke(null, real);
                if (realIface == null) continue;

                Object proxyIfaceObj = java.lang.reflect.Proxy.newProxyInstance(
                        ifaceClass.getClassLoader(),
                        new Class<?>[]{ifaceClass},
                        new java.lang.reflect.InvocationHandler() {
                            @Override
                            public Object invoke(Object proxy, java.lang.reflect.Method method, Object[] args)
                                    throws Throwable {
                                if (method.getDeclaringClass() == Object.class) {
                                    return method.invoke(this, args);
                                }
                                String name = method.getName();
                                Class<?> returnType = method.getReturnType();
                                if ("asBinder".equals(name)) {
                                    // Handled by LocalAidlBinder itself; this interface-level call is
                                    // never expected to be made by app code directly.
                                    return null;
                                }
                                if (String.class.equals(returnType) && (args == null || args.length == 0)) {
                                    // getId() in every known revision: no args, returns the id string.
                                    return GuestAdvertisingId.idFor(userId);
                                }
                                if (boolean.class.equals(returnType) && name.toLowerCase().contains("limit")) {
                                    // isLimitAdTrackingEnabled(...): a consistent per-clone answer (off),
                                    // since the id itself already changes per clone.
                                    return Boolean.FALSE;
                                }
                                return method.invoke(realIface, args);
                            }
                        });
                if (!(proxyIfaceObj instanceof android.os.IInterface)) continue;

                String descriptor = (String) stubClass.getField("DESCRIPTOR").get(null);
                IBinder localBinder = new LocalAidlBinder(descriptor, (android.os.IInterface) proxyIfaceObj);
                GuestTrace.log("adid", "GAID spoof active for clone " + userId + " via " + stubClassName);
                return localBinder;
            } catch (Throwable ignored) {
                // Try the next known class name; the final fallback below returns the real binder.
            }
        }
        GuestTrace.log("adid", "GAID spoof NOT installed for clone " + userId
                + " (no matching service interface found; the real id stays visible to this clone)");
        return real;
    }

    private static ClassLoader pickClassLoader() {
        ClassLoader contextLoader = Thread.currentThread().getContextClassLoader();
        return contextLoader != null ? contextLoader : GuestAdvertisingIdGuard.class.getClassLoader();
    }
}
