#pragma once

void setDeviceSpoofValues(
        const char *manufacturer,
        const char *brand,
        const char *model,
        const char *device,
        const char *product,
        const char *fingerprint,
        const char *serial);

// Chipset identity: ro.board.platform / ro.hardware / ro.chipname (system properties),
// plus the GL_RENDERER / GL_VENDOR strings a graphics-using app can read.
void setSocSpoofValues(
        const char *platform,
        const char *chipname,
        const char *glRenderer,
        const char *glVendor);

// Used by the glGetString hook (installed separately, see GlSpoof.cpp) to read the current values.
const char *getSpoofedGlRenderer();
const char *getSpoofedGlVendor();

// Defined in GlSpoof.cpp. Tries to install the glGetString hook (no-op if already installed or if
// libGLESv2.so is not loaded in this process yet); safe to call repeatedly and cheaply from Java.
void install_gl_spoof_hook();
bool is_gl_spoof_installed();
