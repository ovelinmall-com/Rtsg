package top.niunaijun.blackbox.app;

import android.os.Build;

import java.lang.reflect.Field;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;

import top.niunaijun.blackbox.utils.Slog;

/**
 * Android decides "compat changes" (behaviour switched on by an app's targetSdk) per PROCESS,
 * from the host app's own targetSdk - not from the cloned app's. So a clone whose real
 * targetSdk is below 31 (Messenger's Firebase code, for example) still gets the Android 12+
 * rule "PendingIntent must specify FLAG_IMMUTABLE or FLAG_MUTABLE" enforced on it, throws
 * IllegalArgumentException on a background thread, and the whole process dies (black screen).
 *
 * Here we make that one change follow the cloned app's real targetSdk.
 */
public final class GuestCompatChanges {
    private static final String TAG = "GuestCompatChanges";

    /** Compatibility change id of PendingIntent.PENDING_INTENT_EXPLICIT_MUTABILITY_REQUIRED (on for targetSdk >= 31). */
    private static final long PENDING_INTENT_EXPLICIT_MUTABILITY_REQUIRED = 160794467L;

    private GuestCompatChanges() {
    }

    public static void install(final int guestTargetSdk) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
            return;
        }
        try {
            Class<?> compat = Class.forName("android.compat.Compatibility");
            Class<?> delegateClass = Class.forName("android.compat.Compatibility$BehaviorChangeDelegate");

            Object previous = null;
            try {
                Field field = compat.getDeclaredField("sCallbacks");
                field.setAccessible(true);
                previous = field.get(null);
            } catch (Throwable ignored) {
            }
            final Object previousDelegate = previous;

            InvocationHandler handler = new InvocationHandler() {
                @Override
                public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
                    String name = method.getName();
                    if ("isChangeEnabled".equals(name) && args != null && args.length == 1 && args[0] instanceof Long) {
                        if ((Long) args[0] == PENDING_INTENT_EXPLICIT_MUTABILITY_REQUIRED
                                && guestTargetSdk < Build.VERSION_CODES.S) {
                            return Boolean.FALSE;
                        }
                    }
                    if (previousDelegate != null) {
                        try {
                            return method.invoke(previousDelegate, args);
                        } catch (InvocationTargetException e) {
                            throw e.getCause() != null ? e.getCause() : e;
                        }
                    }
                    // Same as the framework's default delegate: everything enabled, nothing reported.
                    return "isChangeEnabled".equals(name) ? Boolean.TRUE : null;
                }
            };

            Object proxy = Proxy.newProxyInstance(delegateClass.getClassLoader(), new Class<?>[]{delegateClass}, handler);
            Method setter = compat.getDeclaredMethod("setBehaviorChangeDelegate", delegateClass);
            setter.setAccessible(true);
            setter.invoke(null, proxy);
            Slog.d(TAG, "Installed compat override for guest targetSdk " + guestTargetSdk);
        } catch (Throwable e) {
            Slog.w(TAG, "Could not install compat override: " + e);
        }
    }
}
