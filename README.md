# WORGCART Android App (`in.org.worg.cart`)

Production-hardened Kotlin + Jetpack Compose + Material 3 WooCommerce mobile client backed by a zero-trust WordPress REST BFF (`/wp-json/worgcart/v1/`).

## Features

- **Catalog & Discovery:** Home shop feed, Explore categories, Blog articles, product specifications, vendor storefronts, and Room-backed offline caching with pagination (`page`, `per_page`) and `updated_after` delta-sync cursors.
- **Wishlist:** Persisted locally in Room (`wishlist_items`) and synced with `/me/wishlist` when signed in.
- **Cart & Checkout:** Server-side quote endpoint (`/checkout/quote`), reseller margin calculation, coupon application, and idempotent order creation (`Idempotency-Key` header).
- **Orders, Invoices & Refunds:** Order history, tax invoice dialog, and refund request flow with rotation-safe ViewModel `StateFlow` and back-navigation handling.
- **Role-Based Account Dashboards:** Explicit capabilities for `customer`, `reseller_pending`, `reseller`, `vendor_pending`, `vendor`, `shop_manager`, and `administrator` — pending roles cannot self-elevate.
- **Security & Auth:** Firebase Auth ID token exchange (`/auth/exchange`) and WooCommerce login (`/auth/login`) returning short-lived Bearer JWTs + rotating refresh tokens stored in Android Keystore AES-256-GCM encrypted storage, plus optional `X-Firebase-AppCheck`.

## Package Structure

```text
app/src/main/java/in/org/worg/cart/
├── data/
│   ├── api/            # Retrofit BFF service, DTOs, AuthInterceptor, TokenRefreshAuthenticator, TokenStorage
│   ├── local/          # Room WorgCartDatabase (v2), entities, DAOs (products, categories, wishlist, sync_state)
│   ├── mapper/         # ProductMapper & WorgCartBffMapper
│   ├── model/          # Domain models (WooProduct, WooCustomer, WooOrder, etc.)
│   ├── remote/dto/     # WooCommerce DTOs
│   └── repository/     # WooCommerceRepository (offline-first stale-while-revalidate)
├── ui/
│   ├── components/     # Feature-grouped dialogs/sheets: catalog, cart_checkout, orders, account, reseller, vendor, shared
│   ├── screens/        # Feature-grouped screens: catalog, cart_checkout, orders, account, reseller, vendor, admin, shared
│   ├── theme/          # Material 3 colors, typography, and theme
│   └── viewmodel/      # WooCommerceViewModel & WooCommerceUiState
└── util/               # ResellerMediaHelper
```

## WordPress Backend Companion Plugin

The Android APK **never** holds WooCommerce `consumer_key` or `consumer_secret` credentials. Deploy `backend/worgcart-api/` to `wp-content/plugins/worgcart-api/` on `https://worg.org.in` and configure these constants in `wp-config.php`:

```php
define( 'WORGCART_JWT_SECRET', 'replace-with-at-least-32-random-characters' );
define( 'WORGCART_FIREBASE_PROJECT_ID', 'your-firebase-project-id' );
define( 'WORGCART_APPCHECK_ENFORCE', false ); // enable after App Check JWKS check is live
```

### BFF Route Contract (`/wp-json/worgcart/v1/`)

- **Public:** `GET /catalog/categories`, `GET /catalog/products`, `GET /catalog/products/{id}`, `GET /vendors/{slug}`, `GET /blog/posts`, `GET /blog/posts/{id}`, `GET /store/public-config`
- **Auth & Profile:** `POST /auth/exchange`, `POST /auth/login`, `POST /auth/refresh`, `POST /auth/logout`, `GET|PATCH /me`, `POST /me/password`, `GET|PUT /me/addresses`, `DELETE /me/addresses/{key}`, `GET /me/notifications`, `POST /me/notifications/{id}/read`, `GET|PUT /me/wishlist`, `PUT|DELETE /me/wishlist/{productId}`
- **Checkout & Orders:** `POST /checkout/quote`, `POST|GET /orders` (`Idempotency-Key` required on `POST`), `GET /orders/{id}`, `GET /orders/{id}/invoice`, `POST /orders/{id}/refunds`
- **Reseller:** `POST /resellers/apply`, `GET /resellers/me`, `GET /resellers/me/catalog-pricing`, `POST /resellers/me/orders`
- **Vendor:** `POST /vendors/apply`, `GET|PATCH /vendors/me/store`, `GET|POST /vendors/me/products`, `PATCH|DELETE /vendors/me/products/{id}`, `GET /vendors/me/orders`, `PATCH /vendors/me/orders/{id}/fulfillment`, `GET /vendors/me/payouts`
- **Admin:** `GET /admin/dashboard`, `GET /admin/applications`, `POST /admin/applications/{id}/decision`, `GET /admin/refunds`, `POST /admin/refunds/{id}/decision`, `GET|PATCH /admin/store-settings`

## Environment Variables & Secrets

Copy `.env.example` to `.env` for local builds (never commit `.env` or keystores):

- `GEMINI_API_KEY` *(optional)* — only if enabling Gemini API features.
- `FIREBASE_APPCHECK_DEBUG_TOKEN` *(optional, ignored from BuildConfig in release)* — debug builds only.

### Release Signing Environment Variables

Release signing in `app/build.gradle.kts` reads directly from environment variables:

```bash
export KEYSTORE_PATH=/path/to/my-upload-key.jks
export STORE_PASSWORD=...
export KEY_PASSWORD=...
```

R8/ProGuard keep rules live in `app/proguard-rules.pro` for Moshi DTOs, Retrofit interfaces, Room entities/DAOs, Firebase, and AndroidX Credentials/GoogleID.

## Build & Test Commands

```bash
# Run JVM unit tests
./gradlew testDebugUnitTest

# Build debug APK
./gradlew assembleDebug

# Run both (matches .github/workflows/android-ci.yml)
./gradlew testDebugUnitTest assembleDebug
```
