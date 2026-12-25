# OVELIN MALL — Wallet native conversion (initial pass)

## Source reference
- Web source: `artifacts/ovelin/src/pages/wallet.tsx`
- Related web source not yet fully ported: `artifacts/ovelin/src/pages/wallet-extras.tsx`
- Related crypto component not yet ported: `artifacts/ovelin/src/components/CryptoDepositPanel.tsx`

## Native files changed
- `app/src/main/java/com/ovelinmall/nativeapp/WalletScreen.kt`
- `app/src/main/java/com/ovelinmall/nativeapp/Api.kt`
- `app/src/main/java/com/ovelinmall/nativeapp/MainActivity.kt`
- `app/src/main/assets/payment/*`
- `app/src/main/assets/wallet/ovelin-bag.jpg`

## Implemented in this pass
- Wallet page entry from the existing bottom navigation.
- Balance card, balance visibility toggle, refresh, totals, pending count and VIP tag.
- Wallet health score, 30-day forecast and balance distribution.
- Manual deposit flow for configured Bankak, MyCashi, OCash and Binance Pay methods.
- Receipt image picker, image resizing/JPEG compression, multipart upload and deposit submission.
- Referral-balance withdrawal flow for the payment methods exposed by the web screen.
- Transaction filtering, recent transaction rows and transaction details dialog.
- API paths and request field names are mapped to the corresponding server routes.

## Still pending before calling the wallet screen complete
- Port native authentication/session establishment. The existing Android project did not yet contain the login screen. Protected wallet endpoints therefore return 401 until the native login flow is implemented and shares the session cookie.
- Port `WalletExtras`: ticker, analytics, insights, savings pots, P2P transfers/lookup/QR and statement export.
- Port the direct crypto deposit component (`CryptoDepositPanel`) and its supported network/currency flow. Manual Binance Pay is present; direct NOWPayments flow is not.
- Pixel-by-pixel visual comparison and interaction verification on a real Android device.

## Build verification
A full Android build was not run in this environment: this project copy has no Gradle wrapper and the environment does not provide Gradle or an Android SDK. The Kotlin files were checked for delimiter balance and a parser-only attempt was made, but unresolved Android/Compose dependencies prevent a valid compile result. Do not treat this archive as a verified APK build.
