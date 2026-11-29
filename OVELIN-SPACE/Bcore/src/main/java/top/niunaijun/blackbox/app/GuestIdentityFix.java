package top.niunaijun.blackbox.app;

import android.app.Activity;
import android.app.Application;
import android.content.Context;
import android.content.ContextWrapper;
import android.os.Build;
import android.os.Bundle;

import androidx.annotation.RequiresApi;

import java.lang.reflect.Field;

import top.niunaijun.blackbox.BlackBoxCore;

/**
 * A clone runs under the host app's UID, but its contexts carry the CLONED app's package name as
 * the "operating package" and in the AttributionSource. Android's audio, camera and permission
 * services check that the package named there is owned by the calling UID; "com.facebook.orca"
 * is not owned by Iskander's UID, so they refuse (microphone records silence, the voice message
 * is never created). Here every clone context is switched to name the host package instead,
 * which does own the UID. What the cloned app sees from getPackageName() is not touched.
 */
public final class GuestIdentityFix {
    private static final String TAG = "identity";

    private GuestIdentityFix() {
    }

    public static void install(Application application) {
        try {
            fixContext(application);
            application.registerActivityLifecycleCallbacks(new Application.ActivityLifecycleCallbacks() {
                @Override
                public void onActivityPreCreated(Activity activity, Bundle savedInstanceState) {
                    fixContext(activity);
                }

                @Override
                public void onActivityCreated(Activity activity, Bundle savedInstanceState) {
                    fixContext(activity);
                }

                @Override
                public void onActivityStarted(Activity activity) {
                }

                @Override
                public void onActivityResumed(Activity activity) {
                }

                @Override
                public void onActivityPaused(Activity activity) {
                }

                @Override
                public void onActivityStopped(Activity activity) {
                }

                @Override
                public void onActivitySaveInstanceState(Activity activity, Bundle outState) {
                }

                @Override
                public void onActivityDestroyed(Activity activity) {
                }
            });
        } catch (Throwable t) {
            GuestTrace.log(TAG, "install failed", t);
        }
    }

    public static void fixContext(Context context) {
        try {
            if (context == null) {
                return;
            }
            String host = BlackBoxCore.getHostPkg();
            Context base = context;
            for (int i = 0; i < 10 && base instanceof ContextWrapper; i++) {
                Context next = ((ContextWrapper) base).getBaseContext();
                if (next == null || next == base) {
                    break;
                }
                base = next;
            }
            if (base == null || !"android.app.ContextImpl".equals(base.getClass().getName())) {
                return;
            }
            boolean opChanged = setStringField(base, "mOpPackageName", host);
            boolean attributionChanged = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
                    && fixAttributionSource(base, host);
            if (opChanged || attributionChanged) {
                GuestTrace.log(TAG, context.getClass().getSimpleName() + " now identifies as " + host
                        + " (op=" + opChanged + " attribution=" + attributionChanged + ")");
            }
        } catch (Throwable t) {
            GuestTrace.log(TAG, "fixContext failed for " + (context == null ? "null" : context.getClass().getName()), t);
        }
    }

    private static boolean setStringField(Object target, String name, String value) throws Exception {
        Field field = target.getClass().getDeclaredField(name);
        field.setAccessible(true);
        Object old = field.get(target);
        if (value.equals(old)) {
            return false;
        }
        field.set(target, value);
        return true;
    }

    @RequiresApi(Build.VERSION_CODES.S)
    private static boolean fixAttributionSource(Object contextImpl, String host) throws Exception {
        Field field = contextImpl.getClass().getDeclaredField("mAttributionSource");
        field.setAccessible(true);
        android.content.AttributionSource old = (android.content.AttributionSource) field.get(contextImpl);
        if (old != null && host.equals(old.getPackageName())) {
            return false;
        }
        int uid = old != null ? old.getUid() : android.os.Process.myUid();
        android.content.AttributionSource.Builder builder =
                new android.content.AttributionSource.Builder(uid).setPackageName(host);
        if (old != null && old.getAttributionTag() != null) {
            builder.setAttributionTag(old.getAttributionTag());
        }
        field.set(contextImpl, builder.build());
        return true;
    }
}
