



#include "BoxCore.h"
#include "Log.h"
#include "IO.h"
#include <jni.h>
#include <string>
#include <algorithm>
#include <JniHook/JniHook.h>
#include <Hook/VMClassLoaderHook.h>
#include <Hook/UnixFileSystemHook.h>
#include <Hook/FileSystemHook.h>
#include <Hook/BinderHook.h>
#include <Hook/DexFileHook.h>
#include <Hook/RuntimeHook.h>
#include "Utils/HexDump.h"
#include "Utils/VirtualSpoof.h"
#include "hidden_api.h"

struct {
    JavaVM *vm;
    jclass NativeCoreClass;
    jmethodID getCallingUidId;
    jmethodID redirectPathString;
    jmethodID redirectPathFile;
    jmethodID loadEmptyDex;
    jmethodID loadEmptyDexL;
    int api_level;
} VMEnv;


JNIEnv *getEnv() {
    JNIEnv *env;
    VMEnv.vm->GetEnv(reinterpret_cast<void **>(&env), JNI_VERSION_1_6);
    return env;
}

JNIEnv *ensureEnvCreated() {
    JNIEnv *env = getEnv();
    if (env == NULL) {
        VMEnv.vm->AttachCurrentThread(&env, NULL);
    }
    return env;
}

int BoxCore::getCallingUid(JNIEnv *env, int orig) {
    env = ensureEnvCreated();
    return env->CallStaticIntMethod(VMEnv.NativeCoreClass, VMEnv.getCallingUidId, orig);
}

jstring BoxCore::redirectPathString(JNIEnv *env, jstring path) {
    env = ensureEnvCreated();
    return (jstring) env->CallStaticObjectMethod(VMEnv.NativeCoreClass, VMEnv.redirectPathString, path);
}

jobject BoxCore::redirectPathFile(JNIEnv *env, jobject path) {
    env = ensureEnvCreated();
    return env->CallStaticObjectMethod(VMEnv.NativeCoreClass, VMEnv.redirectPathFile, path);
}

jlongArray BoxCore::loadEmptyDex(JNIEnv *env) {
    env = ensureEnvCreated();
    return (jlongArray) env->CallStaticObjectMethod(VMEnv.NativeCoreClass, VMEnv.loadEmptyDex);
}

int BoxCore::getApiLevel() {
    return VMEnv.api_level;
}

JavaVM *BoxCore::getJavaVM() {
    return VMEnv.vm;
}

void nativeHook(JNIEnv *env) {
    BaseHook::init(env);
    UnixFileSystemHook::init(env);
    FileSystemHook::init();
    VMClassLoaderHook::init(env);

    BinderHook::init(env);
    DexFileHook::init(env);
}

void hideXposed(JNIEnv *env, jclass clazz) {
    ALOGD("set hideXposed");
    VMClassLoaderHook::hideXposed();
}

void init(JNIEnv *env, jobject clazz, jint api_level) {
    ALOGD("NativeCore init.");
    VMEnv.api_level = api_level;
    VMEnv.NativeCoreClass = (jclass) env->NewGlobalRef(env->FindClass(VMCORE_CLASS));
    VMEnv.getCallingUidId = env->GetStaticMethodID(VMEnv.NativeCoreClass, "getCallingUid", "(I)I");
    VMEnv.redirectPathString = env->GetStaticMethodID(VMEnv.NativeCoreClass, "redirectPath",
                                                      "(Ljava/lang/String;)Ljava/lang/String;");
    VMEnv.redirectPathFile = env->GetStaticMethodID(VMEnv.NativeCoreClass, "redirectPath",
                                                    "(Ljava/io/File;)Ljava/io/File;");
    VMEnv.loadEmptyDex = env->GetStaticMethodID(VMEnv.NativeCoreClass, "loadEmptyDex",
                                                "()[J");

    JniHook::InitJniHook(env, api_level);
}

void addIORule(JNIEnv *env, jclass clazz, jstring target_path,
               jstring relocate_path) {
    ALOGD("set addIORule");
    IO::addRule(env->GetStringUTFChars(target_path, JNI_FALSE),
                env->GetStringUTFChars(relocate_path, JNI_FALSE));
}

void enableIO(JNIEnv *env, jclass clazz) {
    ALOGD("set enableIO");
    IO::init(env);
    nativeHook(env);
}

bool disableHiddenApi(JNIEnv *env, jclass clazz) {
    ALOGD("set disableHiddenApi");
    if(!disable_hidden_api(env)){
        ALOGD("set disableHiddenApi Fail!!!");
        return false;
    }
    return true;
}

bool disableResourceLoading(JNIEnv *env, jclass clazz) {
    ALOGD("set disableResourceLoading");
    if(!disable_resource_loading()){
        ALOGD("set disableResourceLoading Fail!!!");
        return false;
    }
    return true;
}

void setDeviceSpoof(JNIEnv *env, jclass clazz,
                    jstring manufacturer,
                    jstring brand,
                    jstring model,
                    jstring device,
                    jstring product,
                    jstring fingerprint,
                    jstring serial) {
    const char *c_manufacturer = manufacturer ? env->GetStringUTFChars(manufacturer, JNI_FALSE) : nullptr;
    const char *c_brand = brand ? env->GetStringUTFChars(brand, JNI_FALSE) : nullptr;
    const char *c_model = model ? env->GetStringUTFChars(model, JNI_FALSE) : nullptr;
    const char *c_device = device ? env->GetStringUTFChars(device, JNI_FALSE) : nullptr;
    const char *c_product = product ? env->GetStringUTFChars(product, JNI_FALSE) : nullptr;
    const char *c_fingerprint = fingerprint ? env->GetStringUTFChars(fingerprint, JNI_FALSE) : nullptr;
    const char *c_serial = serial ? env->GetStringUTFChars(serial, JNI_FALSE) : nullptr;

    setDeviceSpoofValues(c_manufacturer, c_brand, c_model, c_device, c_product, c_fingerprint, c_serial);

    if (manufacturer) env->ReleaseStringUTFChars(manufacturer, c_manufacturer);
    if (brand) env->ReleaseStringUTFChars(brand, c_brand);
    if (model) env->ReleaseStringUTFChars(model, c_model);
    if (device) env->ReleaseStringUTFChars(device, c_device);
    if (product) env->ReleaseStringUTFChars(product, c_product);
    if (fingerprint) env->ReleaseStringUTFChars(fingerprint, c_fingerprint);
    if (serial) env->ReleaseStringUTFChars(serial, c_serial);
}


// Writes a static String field (android.os.Build.* or android.os.Build$VERSION.*) directly through
// JNI instead of Java reflection. This is the ONLY technique that reliably survives on newer Android
// versions: Java reflection's Field.set() on a static final field of a framework class is refused on
// some OEM/Android builds, while a JNI SetStaticObjectField writes the field's current value slot
// directly and is not subject to that Java-level refusal. It must run once per guest process, as
// early as possible (before the guest app's own code reads the field), because it changes the
// in-memory value for the lifetime of this process only -- it does not touch disk or system state.
void setSocSpoof(JNIEnv *env, jclass clazz, jstring jPlatform, jstring jChipname,
                 jstring jGlRenderer, jstring jGlVendor) {
    const char *platform = jPlatform ? env->GetStringUTFChars(jPlatform, nullptr) : nullptr;
    const char *chipname = jChipname ? env->GetStringUTFChars(jChipname, nullptr) : nullptr;
    const char *glRenderer = jGlRenderer ? env->GetStringUTFChars(jGlRenderer, nullptr) : nullptr;
    const char *glVendor = jGlVendor ? env->GetStringUTFChars(jGlVendor, nullptr) : nullptr;

    setSocSpoofValues(platform, chipname, glRenderer, glVendor);

    if (platform) env->ReleaseStringUTFChars(jPlatform, platform);
    if (chipname) env->ReleaseStringUTFChars(jChipname, chipname);
    if (glRenderer) env->ReleaseStringUTFChars(jGlRenderer, glRenderer);
    if (glVendor) env->ReleaseStringUTFChars(jGlVendor, glVendor);
}

jboolean installGlSpoof(JNIEnv *env, jclass clazz) {
    install_gl_spoof_hook();
    return is_gl_spoof_installed() ? JNI_TRUE : JNI_FALSE;
}

jboolean setBuildField(JNIEnv *env, jclass clazz, jstring jOwner, jstring jField, jstring jValue) {
    if (!jOwner || !jField || !jValue) return JNI_FALSE;
    const char *ownerNameDotted = env->GetStringUTFChars(jOwner, nullptr);
    const char *fieldName = env->GetStringUTFChars(jField, nullptr);
    jboolean ok = JNI_FALSE;

    // FindClass needs the JNI internal form ("android/os/Build"), not the Java source form the
    // caller passes in ("android.os.Build"); only '.' is replaced, so a nested class's '$' (e.g.
    // "android/os/Build$VERSION") is left exactly as JNI expects it.
    std::string ownerNameSlashed(ownerNameDotted);
    std::replace(ownerNameSlashed.begin(), ownerNameSlashed.end(), '.', '/');
    const char *ownerName = ownerNameSlashed.c_str();

    jclass ownerClass = env->FindClass(ownerName);
    if (env->ExceptionCheck()) { env->ExceptionClear(); ownerClass = nullptr; }

    if (ownerClass != nullptr) {
        jfieldID fid = env->GetStaticFieldID(ownerClass, fieldName, "Ljava/lang/String;");
        if (env->ExceptionCheck()) { env->ExceptionClear(); fid = nullptr; }
        if (fid != nullptr) {
            env->SetStaticObjectField(ownerClass, fid, jValue);
            if (env->ExceptionCheck()) {
                env->ExceptionClear();
            } else {
                ok = JNI_TRUE;
            }
        }
        env->DeleteLocalRef(ownerClass);
    }

    env->ReleaseStringUTFChars(jOwner, ownerNameDotted);
    env->ReleaseStringUTFChars(jField, fieldName);
    return ok;
}

static JNINativeMethod gMethods[] = {
        {"disableHiddenApi", "()Z",                               (void *) disableHiddenApi},
        {"disableResourceLoading", "()Z",                         (void *) disableResourceLoading},
        {"hideXposed", "()V",                                     (void *) hideXposed},
        {"addIORule",  "(Ljava/lang/String;Ljava/lang/String;)V", (void *) addIORule},
        {"enableIO",   "()V",                                     (void *) enableIO},
        {"init",       "(I)V",                                    (void *) init},
        {"setDeviceSpoof", "(Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;)V", (void *) setDeviceSpoof},
        {"setBuildField", "(Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;)Z", (void *) setBuildField},
        {"setSocSpoof", "(Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;)V", (void *) setSocSpoof},
        {"installGlSpoof", "()Z", (void *) installGlSpoof},
};

int registerNativeMethods(JNIEnv *env, const char *className,
                          JNINativeMethod *gMethods, int numMethods) {
    jclass clazz;
    clazz = env->FindClass(className);
    if (clazz == nullptr) {
        return JNI_FALSE;
    }
    if (env->RegisterNatives(clazz, gMethods, numMethods) < 0) {
        return JNI_FALSE;
    }
    return JNI_TRUE;
}

int registerNatives(JNIEnv *env) {
    if (!registerNativeMethods(env, VMCORE_CLASS, gMethods,
                               sizeof(gMethods) / sizeof(gMethods[0])))
        return JNI_FALSE;
    return JNI_TRUE;
}

void registerMethod(JNIEnv *jenv) {
    registerNatives(jenv);
}

JNIEXPORT jint JNI_OnLoad(JavaVM *vm, void *reserved) {
    JNIEnv *env;
    VMEnv.vm = vm;
    if (vm->GetEnv(reinterpret_cast<void **>(&env), JNI_VERSION_1_6) != JNI_OK) {
        return JNI_EVERSION;
    }
    registerMethod(env);
    return JNI_VERSION_1_6;
}
