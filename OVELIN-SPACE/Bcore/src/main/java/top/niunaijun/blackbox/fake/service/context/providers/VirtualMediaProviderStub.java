package top.niunaijun.blackbox.fake.service.context.providers;

import android.database.Cursor;
import android.net.Uri;
import android.os.IInterface;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;

import top.niunaijun.blackbox.app.BActivityThread;
import top.niunaijun.blackbox.app.GuestTrace;
import top.niunaijun.blackbox.fake.hook.ClassInvocationStub;
import top.niunaijun.blackbox.media.BlackBoxMediaContract;
import top.niunaijun.blackbox.utils.AttributionSourceUtils;

public class VirtualMediaProviderStub extends ClassInvocationStub implements BContentProvider {
    private IInterface mBase;

    @Override
    public IInterface wrapper(IInterface contentProviderProxy, String appPkg) {
        mBase = contentProviderProxy;
        injectHook();
        return (IInterface) getProxyInvocation();
    }

    @Override
    protected Object getWho() {
        return mBase;
    }

    @Override
    protected void inject(Object baseInvocation, Object proxyInvocation) {
    }

    @Override
    protected void onBindMethod() {
    }

    @Override
    public boolean isBadEnv() {
        return false;
    }

    @Override
    public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
        String name = method.getName();
        if ("asBinder".equals(name)) {
            return method.invoke(mBase, args);
        }

        AttributionSourceUtils.fixAttributionSourceInArgs(args);
        Uri requested = null;
        if (args != null) {
            for (int i = 0; i < args.length; i++) {
                Object arg = args[i];
                if (arg instanceof Uri) {
                    requested = (Uri) arg;
                    args[i] = BlackBoxMediaContract.toPrivateUri((Uri) arg, BActivityThread.getUserId());
                }
            }
        }
        GuestTrace.log("media-stub", name + " " + (requested == null ? "" : requested.getPath()));

        try {
            Object result = method.invoke(mBase, args);
            if (result instanceof Uri) {
                return BlackBoxMediaContract.toPublicUri((Uri) result);
            }
            if (result instanceof Cursor) {
                try {
                    GuestTrace.log("media-stub", name + " -> cursor rows=" + ((Cursor) result).getCount());
                } catch (Throwable ignored) {
                }
            } else if (result == null && !"call".equals(name)) {
                GuestTrace.log("media-stub", name + " -> null");
            }
            return result;
        } catch (InvocationTargetException e) {
            // Give the app the provider's real exception instead of a wrapped one.
            Throwable cause = e.getCause() != null ? e.getCause() : e;
            GuestTrace.log("media-stub", name + " FAILED", cause);
            throw cause;
        }
    }
}
