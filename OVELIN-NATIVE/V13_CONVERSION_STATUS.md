# OVELIN Native v13 — Code Mate + Admin Orders

## Implemented in this pass

### Code Mate / game code inventory
- Added native `/admin/codes` screen in `AdminCodeOrderScreens.kt`.
- Uses the original server endpoints without changing backend behavior:
  - `GET /api/admin/stats` for owner/admin session validation.
  - `GET /api/admin/products` for the product catalog.
  - `GET /api/admin/codes/stats` for available/sold/reserved totals.
  - `GET /api/admin/products/:id/codes` for the selected product's code inventory.
  - `POST /api/admin/products/:id/codes` for bulk code insertion (string split behavior remains server-side; note is sent as supplied).
  - `DELETE /api/admin/codes/:id` for deleting an unsold code only.
- Product list supports search and opens the code inventory for the selected product.
- Shows stock totals, per-product stock, code status, bulk-add input, and delete action.

### Receiving and processing orders
- Added native `/admin/orders` screen.
- Uses the original admin order endpoints:
  - `GET /api/admin/orders`
  - `PATCH /api/admin/orders/:id`
- Shows order number, customer username, product, final price, target information, status and whether a receipt is attached.
- Supports status actions `processing`, `completed`, and `rejected`. The original server remains responsible for order events, refunds, notifications and audit records.

### Customer code wallet
- Added `/my-codes` customer screen using `GET /api/my-codes`.
- Added an “أكواد الألعاب” shortcut in the Account quick actions.

### Navigation
- Added native admin home `/admin`, Code Mate `/admin/codes`, orders `/admin/orders`, admin auto-login check `/admin/login`.
- Added API PATCH and DELETE methods to the shared HTTP client.

## Important dependencies / limitations
- Admin endpoints are protected by the existing server session. Native admin screens check `/api/admin/stats`; they do not bypass permissions.
- Admin auto-login calls the original `/api/admin/auto-login` endpoint. If there is no valid owner session, it directs the user toward the existing web login route. Native customer authentication has not yet been ported, so a complete native sign-in flow is still required before protected user/admin operations can be used independently.
- No backend routes, database schema, code allocation, order fulfillment, refunds, or payment behavior were modified. The native app calls the existing server implementation.
- This pass does not claim all customer and admin pages are converted. The original App.tsx still declares additional customer and admin routes. See outstanding inventory below.
- Android build and device screenshot comparison were not run: this project snapshot has no Gradle wrapper and this environment has no Gradle/Android SDK installed. Exact pixel parity and build success are therefore unverified.

## Remaining customer routes to convert from original App.tsx
- Posts, auth (login/register/Google callback/forgot/reset/verify), cart-success, developer-api, referrals, lounge, transfers, security, help, notifications, wishlist, gift-cards, status, prizes, spin, flash, subscriptions, crypto, freefire-accounts, and the remaining game hub/product variants as distinct source designs.
- Existing wallet/account/orders/support and catalog routes are retained from v12; some screens still need source-by-source visual verification and any missing subpages such as support-new/support-detail.

## Remaining admin routes / modules
- Analytics, fraud, flash sales, subscriptions, spin, A/B tests, SMM services providers 1 and 2, profits, Free Fire accounts, admin support, activity feed, limited admins, payment methods, system alerts, and the additional dashboard tabs present inside the original `admin/dashboard.tsx` (users, products, transactions, deposit requests, referral withdrawals, maintenance, FAQ/status/prizes/achievements/travel/giftcards/posts/notifications/settings/system, game order and pricing tabs).
- `/admin/orders` in this native pass is a dedicated order receiving/processing surface using the original orders API; it does not yet reproduce the full multi-tab admin dashboard.
