# OVELIN Native v15 — source-based continuation

This version continues from the v14 native project. The new work is limited to pages and behavior present in the React source; no new business features or endpoints were invented.

## Newly ported

### Customer
- `/verify-email`: reads the `token` query parameter, POSTs `{ token }` to `/api/auth/verify-email`, and reproduces the source loading/success/error states and Arabic messages.
- `/cart-success/:orderId`: displays the source success message, order number, copy action, loyalty line, and navigation to `/orders` or `/`.

### Admin
- `/admin/analytics`: GET `/api/admin/analytics/summary` and `/api/admin/analytics/funnel`; renders the same eight 24-hour metrics, seven-day conversion funnel, event types, and top products found in `pages/admin/analytics.tsx`.
- Admin dashboard's existing analytics link now opens this native screen.

## Important limitations
- These additions do not mean all customer or admin pages have been converted. The route inventory still contains many unconverted pages/tabs.
- The customer posts page, email resend flow, Google OAuth callback, and remaining admin modules are not included in this version.
- The native login/session work from v14 remains as previously documented; protected admin endpoints require a valid server session.
- No backend or database files were changed.
- Gradle/Android SDK are not available in this environment, so no APK build or runtime screenshot test was performed. Visual pixel-equivalence is not verified.
