// Spoofs GL_RENDERER / GL_VENDOR only. GL_VERSION, GL_EXTENSIONS and GL_SHADING_LANGUAGE_VERSION are
// deliberately left untouched and always answered by the real driver: many apps and game engines
// branch on them to decide which rendering features/extensions are actually usable, and getting
// those wrong (not just "looking different") can break rendering outright. RENDERER/VENDOR carry no
// such function -- they are purely identifying strings -- so only they are replaced.
#include <cstring>
#include <android/log.h>
#include "./xdl.h"
#include "Dobby/dobby.h"
#include "VirtualSpoof.h"

#define LOG_TAG "GlSpoof"
#define LOGD(...) __android_log_print(ANDROID_LOG_DEBUG, LOG_TAG, __VA_ARGS__)

typedef unsigned int GLenum;
typedef unsigned char GLubyte;

static const GLenum GL_VENDOR_ENUM = 0x1F00;
static const GLenum GL_RENDERER_ENUM = 0x1F01;

static const GLubyte *(*orig_glGetString)(GLenum name) = nullptr;

static const GLubyte *my_glGetString(GLenum name) {
    if (name == GL_RENDERER_ENUM) {
        return reinterpret_cast<const GLubyte *>(getSpoofedGlRenderer());
    }
    if (name == GL_VENDOR_ENUM) {
        return reinterpret_cast<const GLubyte *>(getSpoofedGlVendor());
    }
    if (orig_glGetString) {
        return orig_glGetString(name);
    }
    return nullptr;
}

static bool g_gl_hook_installed = false;

// libGLESv2.so (the real OpenGL ES driver) is usually loaded lazily, the first time the app creates a
// GL/EGL context -- which can be well after this native library's own load-time constructor runs. So
// this is tried once eagerly at load time (covers apps that already had a context), and again, safely
// and cheaply, from Java each time a guest Activity resumes (covers the much more common case of the
// driver loading later); once installed it is a no-op on every further call. Vulkan-only renderers are
// not covered by this hook.
void install_gl_spoof_hook() {
    if (g_gl_hook_installed) return;
    void *handle = xdl_open("libGLESv2.so", XDL_DEFAULT);
    if (!handle) {
        return;
    }
    void *target = xdl_dsym(handle, "glGetString", nullptr);
    if (target) {
        if (DobbyHook(target, (void *) my_glGetString, (void **) &orig_glGetString) == 0) {
            LOGD("glGetString spoof installed");
            g_gl_hook_installed = true;
        } else {
            LOGD("glGetString hook failed");
        }
    }
    xdl_close(handle);
}

bool is_gl_spoof_installed() {
    return g_gl_hook_installed;
}
