package top.niunaijun.blackbox.fake.service;

import android.content.Context;
import android.location.LocationManager;
import android.util.Log;

import java.lang.reflect.Method;
import java.util.Arrays;

import black.android.location.BRILocationManagerStub;
import black.android.os.BRServiceManager;
import top.niunaijun.blackbox.app.BActivityThread;
import top.niunaijun.blackbox.fake.frameworks.BLocationManager;
import top.niunaijun.blackbox.fake.hook.BinderInvocationStub;
import top.niunaijun.blackbox.fake.hook.MethodHook;
import top.niunaijun.blackbox.fake.hook.ProxyMethod;
import top.niunaijun.blackbox.utils.MethodParameterUtils;


public class ILocationManagerProxy extends BinderInvocationStub {
    public static final String TAG = "ILocationManagerProxy";

    public ILocationManagerProxy() {
        super(BRServiceManager.get().getService(Context.LOCATION_SERVICE));
    }

    @Override
    protected Object getWho() {
        return BRILocationManagerStub.get().asInterface(BRServiceManager.get().getService(Context.LOCATION_SERVICE));
    }

    @Override
    protected void inject(Object baseInvocation, Object proxyInvocation) {
        replaceSystemService(Context.LOCATION_SERVICE);
    }

    @Override
    public boolean isBadEnv() {
        return false;
    }

    private static boolean isAtbaraRoutingEnabled() {
        return BLocationManager.isFakeLocationEnable()
                && BLocationManager.get().isAtbaraProviderReady();
    }

    @Override
    public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {

        MethodParameterUtils.replaceFirstAppPkg(args);
        
        
        String packageName = BActivityThread.getAppPackageName();
        if (packageName != null && packageName.equals("com.google.android.gms")) {
            
            if (method.getName().equals("getLastLocation") || 
                method.getName().equals("getLastKnownLocation") ||
                method.getName().equals("requestLocationUpdates")) {
                Log.w(TAG, "Blocking location request from Google Play Services to prevent crash");
                return null;
            }
        }

        // Privacy-first: if fake-location disabled, avoid accidentally falling through to the host
        // for location getters / update registration that may not have explicit @ProxyMethod hooks
        // on some OEM/framework builds.
        try {
            if (!isAtbaraRoutingEnabled() && method != null) {
                String n = method.getName();
                if ("getLastLocation".equals(n) || "getLastKnownLocation".equals(n)) {
                    return null;
                }
                if ("requestLocationUpdates".equals(n) || "registerLocationListener".equals(n) || "getCurrentLocation".equals(n)) {
                    return defaultReturn(method);
                }
            }
        } catch (Throwable ignored) {
        }
        
        return super.invoke(proxy, method, args);
    }

    private static Object defaultReturn(Method method) {
        if (method == null) {
            return null;
        }
        Class<?> rt = method.getReturnType();
        if (rt == null || rt == Void.TYPE) {
            return null;
        }
        if (rt == Boolean.TYPE) {
            return true;
        }
        if (rt == Integer.TYPE) {
            return 0;
        }
        if (rt == Long.TYPE) {
            return 0L;
        }
        if (rt == Float.TYPE) {
            return 0f;
        }
        if (rt == Double.TYPE) {
            return 0d;
        }
        if (rt == Short.TYPE) {
            return (short) 0;
        }
        if (rt == Byte.TYPE) {
            return (byte) 0;
        }
        if (rt == Character.TYPE) {
            return (char) 0;
        }
        return null;
    }

    /**
     * Redirect standard provider requests from cloned apps to Iskander's custom Android
     * Test Provider ID ("Gps", capital G). This ID is distinct from Android's built-in
     * lower-case "gps" provider. The returned Location objects are created/marked by Android.
     */
    private static Object[] withOfficialTestProvider(Object[] args) {
        if (args == null) {
            return null;
        }
        Object[] mapped = args.clone();
        for (int i = 0; i < mapped.length; i++) {
            Object value = mapped[i];
            if (LocationManager.GPS_PROVIDER.equals(value)
                    || LocationManager.NETWORK_PROVIDER.equals(value)
                    || LocationManager.PASSIVE_PROVIDER.equals(value)) {
                mapped[i] = BLocationManager.OFFICIAL_TEST_PROVIDER;
            }
        }
        return mapped;
    }

    @ProxyMethod("registerGnssStatusCallback")
    public static class RegisterGnssStatusCallback extends MethodHook {

        @Override
        protected Object hook(Object who, Method method, Object[] args) throws Throwable {
            
            return true;
        }
    }

    @ProxyMethod("getLastLocation")
    public static class GetLastLocation extends MethodHook {

        @Override
        protected Object hook(Object who, Method method, Object[] args) throws Throwable {
            if (!isAtbaraRoutingEnabled()) {
                return null;
            }
            return method.invoke(who, withOfficialTestProvider(args));
        }
    }

    @ProxyMethod("getLastKnownLocation")
    public static class GetLastKnownLocation extends MethodHook {

        @Override
        protected Object hook(Object who, Method method, Object[] args) throws Throwable {
            if (!isAtbaraRoutingEnabled()) {
                return null;
            }
            return method.invoke(who, withOfficialTestProvider(args));
        }
    }

    @ProxyMethod("requestLocationUpdates")
    public static class RequestLocationUpdates extends MethodHook {

        @Override
        protected Object hook(Object who, Method method, Object[] args) throws Throwable {
            if (!isAtbaraRoutingEnabled()) {
                return defaultReturn(method);
            }
            // Let Android's LocationManager deliver the official test-provider Location.
            return method.invoke(who, withOfficialTestProvider(args));
        }
    }

    @ProxyMethod("registerLocationListener")
    public static class RegisterLocationListener extends MethodHook {
        @Override
        protected Object hook(Object who, Method method, Object[] args) throws Throwable {
            if (!isAtbaraRoutingEnabled()) {
                return defaultReturn(method);
            }
            return method.invoke(who, withOfficialTestProvider(args));
        }
    }

    @ProxyMethod("getCurrentLocation")
    public static class GetCurrentLocation extends MethodHook {
        @Override
        protected Object hook(Object who, Method method, Object[] args) throws Throwable {
            if (!isAtbaraRoutingEnabled()) {
                return defaultReturn(method);
            }
            // The OS test provider delivers the Location and attaches its mock metadata.
            return method.invoke(who, withOfficialTestProvider(args));
        }
    }

    @ProxyMethod("removeUpdates")
    public static class RemoveUpdates extends MethodHook {

        @Override
        protected Object hook(Object who, Method method, Object[] args) throws Throwable {
            try {
                return method.invoke(who, args);
            } catch (Exception e) {
                if (e.getCause() instanceof SecurityException) {
                    Log.w(TAG, "Location permission denied for removeUpdates, returning default");
                    return defaultReturn(method);
                }
                throw e;
            }
        }
    }

    @ProxyMethod("getProviderProperties")
    public static class GetProviderProperties extends MethodHook {

        @Override
        protected Object hook(Object who, Method method, Object[] args) throws Throwable {
            if (isAtbaraRoutingEnabled()) {
                return method.invoke(who, withOfficialTestProvider(args));
            }
            return method.invoke(who, args);
        }
    }

    @ProxyMethod("isLocationEnabledForUser")
    public static class IsLocationEnabledForUser extends MethodHook {
        @Override
        protected Object hook(Object who, Method method, Object[] args) throws Throwable {
            // Virtual environment: prefer "enabled" to avoid framework/service enforcement
            // killing location-dependent SDKs when host location mode is off.
            if (isAtbaraRoutingEnabled()) {
                return true;
            }
            // Privacy-first: if fake-location disabled, report disabled.
            return false;
        }
    }

    @ProxyMethod("isLocationEnabled")
    public static class IsLocationEnabled extends MethodHook {
        @Override
        protected Object hook(Object who, Method method, Object[] args) throws Throwable {
            if (isAtbaraRoutingEnabled()) {
                return true;
            }
            return false;
        }
    }

    @ProxyMethod("removeGpsStatusListener")
    public static class RemoveGpsStatusListener extends MethodHook {

        @Override
        protected Object hook(Object who, Method method, Object[] args) throws Throwable {
            
            return 0;
        }
    }

    @ProxyMethod("getBestProvider")
    public static class GetBestProvider extends MethodHook {

        @Override
        protected Object hook(Object who, Method method, Object[] args) throws Throwable {
            if (isAtbaraRoutingEnabled()) {
                return LocationManager.GPS_PROVIDER;
            }
            return method.invoke(who, args);
        }
    }

    @ProxyMethod("getAllProviders")
    public static class GetAllProviders extends MethodHook {

        @Override
        protected Object hook(Object who, Method method, Object[] args) throws Throwable {
            if (isAtbaraRoutingEnabled()) {
                return Arrays.asList(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER, LocationManager.PASSIVE_PROVIDER);
            }
            return method.invoke(who, args);
        }
    }

    @ProxyMethod("getProviders")
    public static class GetProviders extends MethodHook {
        @Override
        protected Object hook(Object who, Method method, Object[] args) throws Throwable {
            if (isAtbaraRoutingEnabled()) {
                return Arrays.asList(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER, LocationManager.PASSIVE_PROVIDER);
            }
            return method.invoke(who, args);
        }
    }

    @ProxyMethod("isProviderEnabled")
    public static class IsProviderEnabled extends MethodHook {
        @Override
        protected Object hook(Object who, Method method, Object[] args) throws Throwable {
            if (!isAtbaraRoutingEnabled()) {
                return method.invoke(who, args);
            }
            return method.invoke(who, withOfficialTestProvider(args));
        }
    }

    @ProxyMethod("isProviderEnabledForUser")
    public static class isProviderEnabledForUser extends MethodHook {

        @Override
        protected Object hook(Object who, Method method, Object[] args) throws Throwable {
            if (!isAtbaraRoutingEnabled()) {
                return method.invoke(who, args);
            }
            return method.invoke(who, withOfficialTestProvider(args));
        }
    }

    @ProxyMethod("setExtraLocationControllerPackageEnabled")
    public static class setExtraLocationControllerPackageEnabled extends MethodHook {

        @Override
        protected Object hook(Object who, Method method, Object[] args) throws Throwable {
            return 0;
        }
    }
}
