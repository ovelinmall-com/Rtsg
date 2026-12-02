package top.niunaijun.blackbox.fake.service;

import android.os.IInterface;
import android.view.Display;

import java.lang.reflect.Method;

import black.android.hardware.display.BRDisplayManagerGlobal;
import top.niunaijun.blackbox.display.CloneVirtualDisplayManager;
import top.niunaijun.blackbox.fake.hook.ClassInvocationStub;
import top.niunaijun.blackbox.fake.hook.MethodHook;
import top.niunaijun.blackbox.fake.hook.ProxyMethod;
import top.niunaijun.blackbox.utils.MethodParameterUtils;

/**
 * Per-clone display view. Inside a cloned-app process, DEFAULT_DISPLAY (0) resolves to that
 * process' real Android VirtualDisplay, and display enumeration hides the handset display.
 */
public class IDisplayManagerProxy extends ClassInvocationStub {

    public IDisplayManagerProxy() {
    }

    @Override
    protected Object getWho() {
        return BRDisplayManagerGlobal.get(BRDisplayManagerGlobal.get().getInstance()).mDm();
    }

    @Override
    protected void inject(Object baseInvocation, Object proxyInvocation) {
        Object dmg = BRDisplayManagerGlobal.get().getInstance();
        BRDisplayManagerGlobal.get(dmg)._set_mDm(getProxyInvocation());
    }

    @Override
    public boolean isBadEnv() {
        Object dmg = BRDisplayManagerGlobal.get().getInstance();
        IInterface mDm = BRDisplayManagerGlobal.get(dmg).mDm();
        return mDm != getProxyInvocation();
    }

    private static int activeCloneDisplayId() {
        return CloneVirtualDisplayManager.getCurrentProcessDisplayId();
    }

    @ProxyMethod("createVirtualDisplay")
    public static class CreateVirtualDisplay extends MethodHook {
        @Override
        protected String getMethodName() {
            return "createVirtualDisplay";
        }

        @Override
        protected Object hook(Object who, Method method, Object[] args) throws Throwable {
            MethodParameterUtils.replaceFirstAppPkg(args);
            return method.invoke(who, args);
        }
    }

    @ProxyMethod("getDisplayInfo")
    public static class GetDisplayInfo extends MethodHook {
        @Override
        protected Object hook(Object who, Method method, Object[] args) throws Throwable {
            int activeId = activeCloneDisplayId();
            if (activeId == Display.INVALID_DISPLAY || args == null || args.length == 0
                    || !(args[0] instanceof Integer)) {
                return method.invoke(who, args);
            }
            int requestedId = (Integer) args[0];
            if (requestedId != Display.DEFAULT_DISPLAY && requestedId != activeId) {
                // A cloned app must not inspect the handset or another clone's DisplayInfo.
                return null;
            }
            args[0] = activeId;
            Object info = method.invoke(who, args);
            if (activeId == Display.DEFAULT_DISPLAY) {
                // Host-display clone: show the generated screen values instead of the handset's.
                CloneVirtualDisplayManager.applySpoofToDisplayInfo(info);
            }
            return info;
        }
    }

    @ProxyMethod("getDisplayIds")
    public static class GetDisplayIds extends MethodHook {
        @Override
        protected Object hook(Object who, Method method, Object[] args) throws Throwable {
            int activeId = activeCloneDisplayId();
            if (activeId == Display.INVALID_DISPLAY) return method.invoke(who, args);
            return new int[]{activeId};
        }
    }

    @ProxyMethod("getDisplayIdsForPackage")
    public static class GetDisplayIdsForPackage extends MethodHook {
        @Override
        protected Object hook(Object who, Method method, Object[] args) throws Throwable {
            int activeId = activeCloneDisplayId();
            if (activeId == Display.INVALID_DISPLAY) return method.invoke(who, args);
            return new int[]{activeId};
        }
    }
}
