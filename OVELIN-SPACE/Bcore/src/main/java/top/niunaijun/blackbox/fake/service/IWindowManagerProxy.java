package top.niunaijun.blackbox.fake.service;

import android.os.IInterface;

import java.lang.reflect.Method;

import black.android.os.BRServiceManager;
import black.android.view.BRIWindowManagerStub;
import black.android.view.BRWindowManagerGlobal;
import top.niunaijun.blackbox.fake.hook.BinderInvocationStub;
import android.view.Display;
import top.niunaijun.blackbox.display.CloneVirtualDisplayManager;
import top.niunaijun.blackbox.fake.hook.MethodHook;
import top.niunaijun.blackbox.fake.hook.ProxyMethod;


public class IWindowManagerProxy extends BinderInvocationStub {
    public static final String TAG = "WindowManagerStub";

    public IWindowManagerProxy() {
        super(BRServiceManager.get().getService("window"));
    }

    @Override
    protected Object getWho() {
        return BRIWindowManagerStub.get().asInterface(BRServiceManager.get().getService("window"));
    }

    @Override
    protected void inject(Object baseInvocation, Object proxyInvocation) {
        replaceSystemService("window");
        BRWindowManagerGlobal.get()._set_sWindowManagerService(null);
    }

    @Override
    public boolean isBadEnv() {
        return false;
    }

    private static Object invokeForCloneDisplay(Object who, Method method, Object[] args) throws Throwable {
        int activeId = CloneVirtualDisplayManager.getCurrentProcessDisplayId();
        if (activeId != Display.INVALID_DISPLAY && args != null && args.length > 0
                && args[0] instanceof Integer) {
            int requestedId = (Integer) args[0];
            if (requestedId == Display.DEFAULT_DISPLAY || requestedId == activeId) {
                args[0] = activeId;
            }
        }
        return method.invoke(who, args);
    }

    @ProxyMethod("getInitialDisplaySize")
    public static class GetInitialDisplaySize extends MethodHook {
        @Override
        protected Object hook(Object who, Method method, Object[] args) throws Throwable {
            Object result = invokeForCloneDisplay(who, method, args);
            CloneVirtualDisplayManager.applySpoofToSize(args);
            return result;
        }
    }

    @ProxyMethod("getBaseDisplaySize")
    public static class GetBaseDisplaySize extends MethodHook {
        @Override
        protected Object hook(Object who, Method method, Object[] args) throws Throwable {
            Object result = invokeForCloneDisplay(who, method, args);
            CloneVirtualDisplayManager.applySpoofToSize(args);
            return result;
        }
    }

    @ProxyMethod("getInitialDisplayDensity")
    public static class GetInitialDisplayDensity extends MethodHook {
        @Override
        protected Object hook(Object who, Method method, Object[] args) throws Throwable {
            return invokeForCloneDisplay(who, method, args);
        }
    }

    @ProxyMethod("getBaseDisplayDensity")
    public static class GetBaseDisplayDensity extends MethodHook {
        @Override
        protected Object hook(Object who, Method method, Object[] args) throws Throwable {
            return invokeForCloneDisplay(who, method, args);
        }
    }

    @ProxyMethod("getDisplayInfo")
    public static class GetDisplayInfo extends MethodHook {
        @Override
        protected Object hook(Object who, Method method, Object[] args) throws Throwable {
            Object result = invokeForCloneDisplay(who, method, args);
            CloneVirtualDisplayManager.applySpoofToDisplayInfo(result);
            return result;
        }
    }

    @ProxyMethod("openSession")
    public static class OpenSession extends MethodHook {
        @Override
        protected Object hook(Object who, Method method, Object[] args) throws Throwable {
            IInterface session = (IInterface) method.invoke(who, args);
            IWindowSessionProxy IWindowSessionProxy = new IWindowSessionProxy(session);
            IWindowSessionProxy.injectHook();
            return IWindowSessionProxy.getProxyInvocation();
        }
    }
}
