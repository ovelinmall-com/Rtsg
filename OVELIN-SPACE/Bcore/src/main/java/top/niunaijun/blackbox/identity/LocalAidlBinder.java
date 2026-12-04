package top.niunaijun.blackbox.identity;

import android.os.Binder;
import android.os.IInterface;

/**
 * A Binder that answers Stub.asInterface(IBinder) with a LOCAL Java object instead of a cross-process
 * proxy, using the same shortcut Android's own AIDL-generated code checks for first: when
 * queryLocalInterface(descriptor) returns a non-null object of the right type, asInterface() returns
 * it directly and never touches the transact()/Parcel wire format. This avoids needing to know or
 * reimplement the real service's transaction codes at all.
 */
final class LocalAidlBinder extends Binder {
    private final String descriptor;
    private final IInterface localInterface;

    LocalAidlBinder(String descriptor, IInterface localInterface) {
        this.descriptor = descriptor;
        this.localInterface = localInterface;
    }

    @Override
    public String getInterfaceDescriptor() {
        return descriptor;
    }

    @Override
    public IInterface queryLocalInterface(String requestedDescriptor) {
        return descriptor.equals(requestedDescriptor) ? localInterface : null;
    }
}
