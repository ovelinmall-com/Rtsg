# OVELIN MALL — Native catalog navigation conversion

## Source references inspected
- `artifacts/ovelin/src/App.tsx` route map
- `artifacts/ovelin/src/pages/home.tsx` game and subscription card destinations
- `artifacts/ovelin/src/lib/gamePlatforms.ts` platform slugs and platform identifiers
- `artifacts/ovelin/src/pages/categories.tsx`
- `artifacts/ovelin/src/pages/category.tsx`
- `artifacts/ovelin/src/pages/game.tsx` subscription/game product listing behavior
- `artifacts/ovelin/src/pages/product.tsx`
- `artifacts/ovelin/src/components/SubscriptionProductDetail.tsx`
- `artifacts/api-server/src/routes/catalog.ts` public catalog endpoints and response shape

## Native routes added
- `/categories`
- `/category/:slug`
- `/game/:slug`
- Native game landing routes (`/hub/:slug`) for the home-card destinations, then onward to the package catalog (`/game/:slug`).
- Legacy game destinations used by the home cards (`/pubg`, `/freefire`, `/cod`, `/coc`, `/cr`, `/ml`, `/fc`, `/fn`, `/vl`, `/bs`, `/hok`, `/sg`, `/rb`, `/gi`) are mapped to their native game catalog route.
- `/product/:id`
- `/cart`

## Flow covered
Home game card → matching game landing page → package catalog → product details and target-information form → cart screen. App-subscription card → app package catalog → product details and target-information form → cart screen.

The catalog reads public products from the source API using the same public endpoints and query parameters found in the source server (`/api/products?platform=...`, `/api/products?category=...`, `/api/products/:id`). Product and category card data are parsed from the server response rather than fabricated.

## Scope and limitations
- This pass implements the visual navigation and page surfaces only, consistent with the user's instruction to defer internal business logic.
- The cart is currently a visual endpoint/preview; adding items to the server cart, authentication, checkout, payment, and order creation are not wired yet.
- Login remains a placeholder route notification until its source screen is converted.
- Android build and device screenshot comparison have not been run in this environment (no Gradle executable/wrapper or Android SDK available). Thus exact pixel parity and build success are not claimed.
