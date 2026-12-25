# OVELIN Native v14 — Authentication conversion

This increment continues from v13 and adds native Jetpack Compose implementations based on the original React source files.

## Converted source screens
- `src/pages/login.tsx` → `LoginScreen`
  - Original Arabic labels, helper text, field order, pink/rose gradient action, forgot-password/register/home links.
  - Uses the original `POST /api/auth/login` contract (`identifier`, `password`).
  - Uses the shared `Api` CookieManager so the server session cookie is retained for protected account/admin API requests.
- `src/pages/register.tsx` + `src/components/RegistrationForm.tsx` → `RegisterScreen`
  - Username, password, confirmation, Gmail-only email, original validation rules and form copy.
  - Uses original `POST /api/auth/register` contract.
  - Referral/OTP controls are not shown because the original `REGISTRATION_REFERRAL_ENABLED` constant is explicitly `false`.
- `src/pages/forgot-password.tsx` → `ForgotPasswordScreen`
  - Uses `POST /api/auth/forgot-password` with `identifier`.
  - Includes the original success explanation, spam note and 30-minute expiry text.
- `src/pages/reset-password.tsx` → `ResetPasswordScreen`
  - Reads the token from the route query string.
  - Uses `POST /api/auth/reset-password` with `token`, `password`.
  - Preserves minimum four-character password rule, confirmation check, invalid-link and success states.

## Files changed
- Added `app/src/main/java/com/ovelinmall/nativeapp/AuthScreens.kt`.
- Updated `MainActivity.kt` route handling for `/login`, `/register`, `/forgot-password`, and `/reset-password?token=...`.

## Fidelity and limitations
- Text, field order, validation, routes and endpoint payloads were read from the original source. No new backend endpoints or database changes were introduced.
- The native form layout uses Compose equivalents of the source's white `fancy-card`, rounded controls and pink-to-rose gradient. It is a native reconstruction, not a pixel-diff verified copy; no Android emulator/screenshot test was available.
- Google OAuth button is not yet ported. The original Google OAuth flow remains web-only until its callback/session behavior is converted.
- Email verification and Google callback pages remain unconverted.
- Android Gradle build and APK were not run: this environment has no Gradle executable/wrapper or Android SDK available.
