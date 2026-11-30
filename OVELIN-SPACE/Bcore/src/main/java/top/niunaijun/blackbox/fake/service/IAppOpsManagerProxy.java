package top.niunaijun.blackbox.fake.service;

import android.app.AppOpsManager;
import android.content.Context;
import android.os.IBinder;

import java.lang.reflect.Method;

import black.android.app.BRAppOpsManager;
import black.android.os.BRServiceManager;
import black.com.android.internal.app.BRIAppOpsServiceStub;
import top.niunaijun.blackbox.BlackBoxCore;
import top.niunaijun.blackbox.fake.hook.BinderInvocationStub;
import top.niunaijun.blackbox.fake.hook.MethodHook;
import top.niunaijun.blackbox.fake.hook.ProxyMethod;
import top.niunaijun.blackbox.fake.frameworks.BLocationManager;
import top.niunaijun.blackbox.utils.MethodParameterUtils;
import top.niunaijun.blackbox.utils.Slog;


public class IAppOpsManagerProxy extends BinderInvocationStub {
    public IAppOpsManagerProxy() {
        super(BRServiceManager.get().getService(Context.APP_OPS_SERVICE));
    }

    @Override
    protected Object getWho() {
        IBinder call = BRServiceManager.get().getService(Context.APP_OPS_SERVICE);
        return BRIAppOpsServiceStub.get().asInterface(call);
    }

    @Override
    protected void inject(Object baseInvocation, Object proxyInvocation) {
        if (BRAppOpsManager.get(null)._check_mService() != null) {
            AppOpsManager appOpsManager = (AppOpsManager) BlackBoxCore.getContext().getSystemService(Context.APP_OPS_SERVICE);
            try {
                BRAppOpsManager.get(appOpsManager)._set_mService(getProxyInvocation());
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        replaceSystemService(Context.APP_OPS_SERVICE);
    }

    @Override
    public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
        String methodName = method.getName();

        if ((methodName.startsWith("check") || methodName.startsWith("note") || methodName.startsWith("start"))
                && isLocationOpCall(args) && !BLocationManager.isAtbaraLocationAllowedForCurrentApp()) {
            return resultForMode(method, AppOpsManager.MODE_IGNORED);
        }

        if ((methodName.startsWith("check") || methodName.startsWith("note") || methodName.startsWith("start"))
                && isBlockedOpCall(method, args)) {
            // Media-file location metadata remains blocked; current-position access is virtual.
            return AppOpsManager.MODE_IGNORED;
        }

        if (methodName.startsWith("check") || 
            methodName.startsWith("note") || 
            methodName.startsWith("start")) {
            
            
            Slog.d(TAG, "AppOps invoke: Bypassing system for " + methodName + ", allowing operation");
            return allowedResultFor(method);
        }
        
        
        if (methodName.startsWith("finish")) {
            Slog.d(TAG, "AppOps invoke: Bypassing system for " + methodName);
            return null;
        }
        
        
        try {
            MethodParameterUtils.replaceFirstAppPkg(args);
            MethodParameterUtils.replaceLastUid(args);
            return super.invoke(proxy, method, args);
        } catch (SecurityException e) {
            
            Slog.w(TAG, "AppOps invoke: SecurityException caught for " + methodName + ", allowing operation", e);
            return AppOpsManager.MODE_ALLOWED;
        } catch (Exception e) {
            Slog.e(TAG, "AppOps invoke: Error in method " + methodName, e);
            
            return AppOpsManager.MODE_ALLOWED;
        }
    }

    @Override
    public boolean isBadEnv() {
        return false;
    }

    @ProxyMethod("noteProxyOperation")
    public static class NoteProxyOperation extends MethodHook {
        @Override
        protected Object hook(Object who, Method method, Object[] args) throws Throwable {
            return locationAwareResult(method, args);
        }
    }

    @ProxyMethod("checkPackage")
    public static class CheckPackage extends MethodHook {
        @Override
        protected Object hook(Object who, Method method, Object[] args) throws Throwable {
            
            return AppOpsManager.MODE_ALLOWED;
        }
    }

    @ProxyMethod("checkOperation")
    public static class CheckOperation extends MethodHook {
        @Override
        protected Object hook(Object who, Method method, Object[] args) throws Throwable {
            
            
            return locationAwareResult(method, args);
        }
    }

    
    @ProxyMethod("checkOperationForDevice")
    public static class CheckOperationForDevice extends MethodHook {
        @Override
        protected Object hook(Object who, Method method, Object[] args) throws Throwable {
            
            return locationAwareResult(method, args);
        }
    }

    @ProxyMethod("noteOperation")
    public static class NoteOperation extends MethodHook {
        @Override
        protected Object hook(Object who, Method method, Object[] args) throws Throwable {
            
            return locationAwareResult(method, args);
        }
    }

    @ProxyMethod("checkOpNoThrow")
    public static class CheckOpNoThrow extends MethodHook {
        @Override
        protected Object hook(Object who, Method method, Object[] args) throws Throwable {
            
            return locationAwareResult(method, args);
        }
    }

    
    @ProxyMethod("startOp")
    public static class StartOp extends MethodHook {
        @Override
        protected Object hook(Object who, Method method, Object[] args) throws Throwable {
            
            return locationAwareResult(method, args);
        }
    }

    @ProxyMethod("startOpNoThrow")
    public static class StartOpNoThrow extends MethodHook {
        @Override
        protected Object hook(Object who, Method method, Object[] args) throws Throwable {
            
            return locationAwareResult(method, args);
        }
    }

    
    @ProxyMethod("finishOp")
    public static class FinishOp extends MethodHook {
        @Override
        protected Object hook(Object who, Method method, Object[] args) throws Throwable {
            try {
                int op = (int) args[0];
                String name = getOpPublicName(op);
                if (name != null && isMediaStorageOrAudioOp(name)) {
                    Slog.d(TAG, "AppOps FinishOp: Finishing operation: " + name);
                }
            } catch (Throwable ignored) {
            }
            return null;
        }
    }

    
    @ProxyMethod("noteOp")
    public static class NoteOp extends MethodHook {
        @Override
        protected Object hook(Object who, Method method, Object[] args) throws Throwable {
            
            
            
            return locationAwareResult(method, args);
        }
    }

    
    
    
    
    @ProxyMethod("noteOpNoThrow")
    public static class NoteOpNoThrow extends MethodHook {
        @Override
        protected Object hook(Object who, Method method, Object[] args) throws Throwable {
            return locationAwareResult(method, args);
        }
    }

    
    
    private static boolean isLocationOpCall(Object[] args) {
        if (args == null || args.length == 0) return false;
        Object operation = args[0];
        if (operation instanceof Integer) {
            return isLocationReadOp(getOpPublicName((Integer) operation));
        }
        return operation instanceof String && isLocationReadOp((String) operation);
    }

    private static boolean isLocationReadOp(String name) {
        return AppOpsManager.OPSTR_COARSE_LOCATION.equals(name)
                || AppOpsManager.OPSTR_FINE_LOCATION.equals(name)
                || AppOpsManager.OPSTR_MONITOR_LOCATION.equals(name)
                || AppOpsManager.OPSTR_MONITOR_HIGH_POWER_LOCATION.equals(name);
    }

    private static Object locationAwareResult(Method method, Object[] args) {
        if (isLocationOpCall(args) && !BLocationManager.isAtbaraLocationAllowedForCurrentApp()) {
            return resultForMode(method, AppOpsManager.MODE_IGNORED);
        }
        return allowedResultFor(method);
    }

    private static Object resultForMode(Method method, int mode) {
        Class<?> returnType = method.getReturnType();
        if (returnType == int.class || returnType == Integer.class) return mode;
        try {
            Class<?> syncNotedAppOpClass = Class.forName("android.app.SyncNotedAppOp");
            if (returnType.isAssignableFrom(syncNotedAppOpClass)) {
                try {
                    return syncNotedAppOpClass.getConstructor(int.class, String.class)
                            .newInstance(mode, (String) null);
                } catch (NoSuchMethodException e) {
                    return syncNotedAppOpClass.getConstructor(int.class).newInstance(mode);
                }
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    private static Object allowedResultFor(Method method) {
        Class<?> returnType = method.getReturnType();
        if (returnType == int.class || returnType == Integer.class) {
            return AppOpsManager.MODE_ALLOWED;
        }
        
        
        try {
            Class<?> syncNotedAppOpClass = Class.forName("android.app.SyncNotedAppOp");
            if (returnType.isAssignableFrom(syncNotedAppOpClass)) {
                try {
                    return syncNotedAppOpClass
                            .getConstructor(int.class, String.class)
                            .newInstance(AppOpsManager.MODE_ALLOWED, (String) null);
                } catch (NoSuchMethodException e) {
                    return syncNotedAppOpClass.getConstructor(int.class).newInstance(AppOpsManager.MODE_ALLOWED);
                }
            }
        } catch (Throwable ignored) {
            
        }
        return AppOpsManager.MODE_ALLOWED;
    }

    private static boolean isMediaStorageOrAudioOp(String opPublicNameOrStr) {
        if (opPublicNameOrStr == null) return false;
        
        String n = opPublicNameOrStr.toUpperCase();
        return n.contains("READ_MEDIA")
                || n.contains("READ_EXTERNAL_STORAGE")
                || n.contains("RECORD_AUDIO")
                || n.contains("CAPTURE_AUDIO_OUTPUT")
                || n.contains("MODIFY_AUDIO_SETTINGS")
                || n.contains("AUDIO")
                || n.contains("MICROPHONE")
                || n.contains("FOREGROUND_SERVICE")
                || n.contains("SYSTEM_ALERT_WINDOW")
                || n.contains("WRITE_SETTINGS")
                || n.contains("ACCESS_FINE_LOCATION")
                || n.contains("ACCESS_COARSE_LOCATION")
                || n.contains("CAMERA")
                || n.contains("BODY_SENSORS")
                || n.contains("BLUETOOTH_SCAN")
                || n.contains("BLUETOOTH_CONNECT")
                || n.contains("BLUETOOTH_ADVERTISE")
                || n.contains("NEARBY_WIFI_DEVICES")
                || n.contains("POST_NOTIFICATIONS");
    }

    private static boolean isBlockedOpCall(Method method, Object[] args) {
        Class<?> returnType = method.getReturnType();
        if ((returnType != int.class && returnType != Integer.class) || args == null) {
            return false;
        }
        if (!method.getName().contains("Op")) {
            return false;
        }
        for (Object arg : args) {
            if (arg instanceof Integer) {
                return top.niunaijun.blackbox.utils.BlockedPermissions.isBlockedOp(getOpPublicName((Integer) arg));
            }
        }
        return false;
    }

    private static String getOpPublicName(int op) {
        try {
            
            java.lang.reflect.Method m = AppOpsManager.class.getMethod("opToPublicName", int.class);
            Object name = m.invoke(null, op);
            return name != null ? name.toString() : null;
        } catch (Throwable ignored) {
            return null;
        }
    }
}
