# WorgCart Mobile BFF API (`worgcart-api`)

Companion WordPress plugin providing the zero-trust `/wp-json/worgcart/v1/...` backend-for-frontend used by the WorgCart Android app so the APK never ships WooCommerce `consumer_key` / `consumer_secret` credentials.

## Installation

1. Copy the `worgcart-api` folder to `wp-content/plugins/worgcart-api/` on your WooCommerce host (`https://worg.org.in`).
2. Add the required secrets to `wp-config.php` **above** `/* That's all, stop editing! */`:

```php
define( 'WORGCART_JWT_SECRET', 'replace-with-a-64-char-random-cryptographic-secret' );
define( 'WORGCART_FIREBASE_PROJECT_ID', 'your-firebase-project-id' );
// Optional: require X-Firebase-AppCheck header once Firebase App Check verification is enabled
define( 'WORGCART_APPCHECK_ENFORCE', false );
```

3. Activate **WorgCart Mobile BFF API** in **WordPress Admin → Plugins**. On activation, the plugin creates:
   - Custom tables: `wp_worgcart_sessions`, `wp_worgcart_idempotency`, `wp_worgcart_applications`, `wp_worgcart_refunds`, `wp_worgcart_notifications`.
   - Explicit roles: `reseller_pending`, `reseller`, `vendor_pending`, `vendor`.

## Security Highlights

- **Zero Client Secrets:** WooCommerce API credentials stay on the server. All order/catalog writes run internally via HPOS-safe `wc_get_order()`, `wc_create_order()`, and `wc_get_products()`.
- **Short-Lived JWTs + Rotating Refresh Tokens:** Access tokens expire in 20 minutes and carry `token_version` so logout, password reset, and role changes immediately invalidate active JWTs. Refresh tokens are 256-bit random values stored SHA-256 hashed with family reuse detection.
- **Strict Authorization:** Every protected route checks JWT + role (`reseller`, `vendor`, `administrator`, `shop_manager`) and item/order ownership (anti-IDOR).
- **Server-Side Pricing & Idempotency:** `/checkout/quote`, `/orders`, and `/resellers/me/orders` recompute totals on the server and honor `Idempotency-Key`.

## Multi-Vendor Plugin Notes (Mercado Pro / Dokan / WCFM)

The scaffold filters vendor orders by product author (`post_author`). If your store uses **Mercado Pro**, **Dokan**, or **WCFM** sub-orders, adapt `worgcart_vendor_get_orders()` and `worgcart_vendor_get_payouts()` to delegate to that plugin's native sub-order and withdrawal tables.

## Optional: App Check Server Verification

`worgcart_check_app_check()` currently enforces header presence when `WORGCART_APPCHECK_ENFORCE` is `true`. Before enabling enforcement in production, verify the token's RS256 signature against `https://firebaseappcheck.googleapis.com/v1/jwks`.
