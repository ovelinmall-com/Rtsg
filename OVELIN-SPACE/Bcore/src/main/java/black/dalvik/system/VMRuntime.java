package black.dalvik.system;


import top.niunaijun.blackreflection.annotation.BClassName;
import top.niunaijun.blackreflection.annotation.BMethod;
import top.niunaijun.blackreflection.annotation.BStaticMethod;

@BClassName("dalvik.system.VMRuntime")
public interface VMRuntime {
    @BStaticMethod
    String getCurrentInstructionSet();

    @BStaticMethod
    Object getRuntime();

    @BStaticMethod
    Boolean is64BitAbi(String String0);

    @BMethod
    Boolean is64Bit();

    @BMethod
    Boolean isJavaDebuggable();

    @BMethod
    void setTargetSdkVersion(int int0);

    // AOSP's own ActivityThread calls this for every process ActivityManager grants
    // android:largeHeap to, right after Application attach, to actually raise the heap ceiling from
    // the small default up to dalvik.vm.heapsize. On at least one ROM this project runs on, named
    // sub-processes (":pN", which is how every clone here runs) do not get that call made for them
    // even though the app's manifest declares largeHeap="true", capping them at the small default
    // heap regardless of that flag. Calling this ourselves, early in each clone's own process, is a
    // real, no-NDK, no-reflection-into-undocumented-internals fix for exactly that gap.
    @BMethod
    void clearGrowthLimit();
}
