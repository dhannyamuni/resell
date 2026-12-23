<?php
/**
 * Plugin Name: WorgCart Mobile BFF API
 * Description: Zero-trust REST API backend-for-frontend (/wp-json/worgcart/v1/) for the WorgCart Android app. Enforces JWT + rotating refresh sessions, Firebase token exchange, strict RBAC, anti-IDOR ownership checks, server-side pricing, Idempotency-Key orders, and HPOS-safe WooCommerce CRUD.
 * Version: 1.0.0
 * Author: WorgCart
 * Requires at least: 6.2
 * Requires PHP: 8.0
 * WC requires at least: 8.0
 */

if ( ! defined( 'ABSPATH' ) ) {
	exit;
}

define( 'WORGCART_API_NAMESPACE', 'worgcart/v1' );
define( 'WORGCART_API_VERSION', '1.0.0' );
define( 'WORGCART_ACCESS_TTL', 1200 ); // 20 minutes
define( 'WORGCART_REFRESH_TTL', 2592000 ); // 30 days
define( 'WORGCART_GOOGLE_CERTS_URL', 'https://www.googleapis.com/robot/v1/metadata/x509/securetoken@system.gserviceaccount.com' );

/**
 * Declare WooCommerce High-Performance Order Storage (HPOS) compatibility.
 */
add_action( 'before_woocommerce_init', function () {
	if ( class_exists( '\Automattic\WooCommerce\Utilities\FeaturesUtil' ) ) {
		\Automattic\WooCommerce\Utilities\FeaturesUtil::declare_compatibility(
			'custom_order_tables',
			__FILE__,
			true
		);
	}
} );

/**
 * Activation hook: create custom tables and explicit marketplace roles.
 */
register_activation_hook( __FILE__, 'worgcart_api_activate' );
function worgcart_api_activate(): void {
	global $wpdb;
	require_once ABSPATH . 'wp-admin/includes/upgrade.php';

	$charset = $wpdb->get_charset_collate();

	$sessions_table = $wpdb->prefix . 'worgcart_sessions';
	$sql_sessions   = "CREATE TABLE {$sessions_table} (
		id BIGINT(20) UNSIGNED NOT NULL AUTO_INCREMENT,
		user_id BIGINT(20) UNSIGNED NOT NULL,
		token_hash CHAR(64) NOT NULL,
		family_id CHAR(36) NOT NULL,
		user_agent VARCHAR(255) DEFAULT '',
		ip_hash CHAR(64) DEFAULT '',
		expires_at DATETIME NOT NULL,
		revoked_at DATETIME NULL,
		created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
		PRIMARY KEY (id),
		UNIQUE KEY token_hash (token_hash),
		KEY user_id (user_id),
		KEY family_id (family_id)
	) {$charset};";

	$idemp_table = $wpdb->prefix . 'worgcart_idempotency';
	$sql_idemp   = "CREATE TABLE {$idemp_table} (
		id BIGINT(20) UNSIGNED NOT NULL AUTO_INCREMENT,
		user_id BIGINT(20) UNSIGNED NOT NULL,
		idem_key VARCHAR(128) NOT NULL,
		route VARCHAR(64) NOT NULL,
		response_json LONGTEXT NOT NULL,
		status_code INT(11) NOT NULL DEFAULT 200,
		created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
		PRIMARY KEY (id),
		UNIQUE KEY user_key_route (user_id, idem_key, route)
	) {$charset};";

	$apps_table = $wpdb->prefix . 'worgcart_applications';
	$sql_apps   = "CREATE TABLE {$apps_table} (
		id VARCHAR(36) NOT NULL,
		type VARCHAR(20) NOT NULL,
		user_id BIGINT(20) UNSIGNED NOT NULL,
		business_name VARCHAR(200) NOT NULL DEFAULT '',
		payload_json LONGTEXT NOT NULL,
		status VARCHAR(20) NOT NULL DEFAULT 'pending',
		reason VARCHAR(500) NULL,
		submitted_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
		decided_at DATETIME NULL,
		decided_by BIGINT(20) UNSIGNED NULL,
		PRIMARY KEY (id),
		KEY type_status (type, status),
		KEY user_id (user_id)
	) {$charset};";

	$refunds_table = $wpdb->prefix . 'worgcart_refunds';
	$sql_refunds   = "CREATE TABLE {$refunds_table} (
		id VARCHAR(36) NOT NULL,
		order_id BIGINT(20) UNSIGNED NOT NULL,
		user_id BIGINT(20) UNSIGNED NOT NULL,
		reason VARCHAR(1000) NOT NULL DEFAULT '',
		evidence_upload_id VARCHAR(128) NULL,
		requested_amount DECIMAL(12,2) NOT NULL DEFAULT 0.00,
		status VARCHAR(20) NOT NULL DEFAULT 'pending',
		decision_reason VARCHAR(500) NULL,
		created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
		PRIMARY KEY (id),
		KEY order_id (order_id),
		KEY status (status)
	) {$charset};";

	$notif_table = $wpdb->prefix . 'worgcart_notifications';
	$sql_notif   = "CREATE TABLE {$notif_table} (
		id VARCHAR(36) NOT NULL,
		user_id BIGINT(20) UNSIGNED NOT NULL,
		title VARCHAR(200) NOT NULL DEFAULT '',
		body VARCHAR(1000) NOT NULL DEFAULT '',
		type VARCHAR(32) NOT NULL DEFAULT 'order',
		is_read TINYINT(1) NOT NULL DEFAULT 0,
		created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
		PRIMARY KEY (id),
		KEY user_read (user_id, is_read)
	) {$charset};";

	dbDelta( $sql_sessions );
	dbDelta( $sql_idemp );
	dbDelta( $sql_apps );
	dbDelta( $sql_refunds );
	dbDelta( $sql_notif );

	// Explicit roles prevent self-elevation during registration.
	add_role( 'reseller_pending', 'Reseller (Pending)', array( 'read' => true ) );
	add_role( 'reseller', 'Reseller', array( 'read' => true, 'worgcart_reseller' => true ) );
	add_role( 'vendor_pending', 'Vendor (Pending)', array( 'read' => true ) );
	add_role( 'vendor', 'Vendor', array( 'read' => true, 'worgcart_vendor' => true ) );
}

/* ============================================================================
 * 1. Configuration, Crypto & JWT Helpers
 * ========================================================================== */

function worgcart_get_jwt_secret(): string|WP_Error {
	$secret = defined( 'WORGCART_JWT_SECRET' ) ? (string) WORGCART_JWT_SECRET : (string) getenv( 'WORGCART_JWT_SECRET' );
	if ( strlen( $secret ) < 32 ) {
		return new WP_Error(
			'worgcart_server_misconfigured',
			'Server authentication secret is not configured. Define WORGCART_JWT_SECRET (min 32 chars) in wp-config.php.',
			array( 'status' => 500 )
		);
	}
	return $secret;
}

function worgcart_get_firebase_project_id(): string {
	return defined( 'WORGCART_FIREBASE_PROJECT_ID' )
		? (string) WORGCART_FIREBASE_PROJECT_ID
		: (string) getenv( 'WORGCART_FIREBASE_PROJECT_ID' );
}

function worgcart_base64url_encode( string $data ): string {
	return rtrim( strtr( base64_encode( $data ), '+/', '-_' ), '=' );
}

function worgcart_base64url_decode( string $data ): string|false {
	$pad = strlen( $data ) % 4;
	if ( $pad > 0 ) {
		$data .= str_repeat( '=', 4 - $pad );
	}
	return base64_decode( strtr( $data, '-_', '+/' ), true );
}

function worgcart_get_token_version( int $user_id ): int {
	$ver = (int) get_user_meta( $user_id, '_worgcart_token_version', true );
	return $ver > 0 ? $ver : 1;
}

function worgcart_bump_token_version( int $user_id ): int {
	$next = worgcart_get_token_version( $user_id ) + 1;
	update_user_meta( $user_id, '_worgcart_token_version', $next );
	return $next;
}

add_action( 'after_password_reset', function ( WP_User $user ) {
	worgcart_bump_token_version( $user->ID );
	worgcart_revoke_all_user_sessions( $user->ID );
} );

function worgcart_issue_access_jwt( WP_User $user ): string|WP_Error {
	$secret = worgcart_get_jwt_secret();
	if ( is_wp_error( $secret ) ) {
		return $secret;
	}

	$now       = time();
	$vendor_id = get_user_meta( $user->ID, '_worgcart_vendor_id', true );
	$res_id    = get_user_meta( $user->ID, '_worgcart_reseller_id', true );

	$header  = array( 'alg' => 'HS256', 'typ' => 'JWT' );
	$payload = array(
		'iss'           => home_url(),
		'sub'           => (int) $user->ID,
		'roles'         => array_values( (array) $user->roles ),
		'vendor_id'     => $vendor_id ? (int) $vendor_id : null,
		'reseller_id'   => $res_id ? (string) $res_id : null,
		'token_version' => worgcart_get_token_version( $user->ID ),
		'iat'           => $now,
		'exp'           => $now + WORGCART_ACCESS_TTL,
	);

	$segments = array(
		worgcart_base64url_encode( wp_json_encode( $header ) ),
		worgcart_base64url_encode( wp_json_encode( $payload ) ),
	);
	$sig        = hash_hmac( 'sha256', implode( '.', $segments ), $secret, true );
	$segments[] = worgcart_base64url_encode( $sig );

	return implode( '.', $segments );
}

function worgcart_verify_access_jwt( string $token ): array|WP_Error {
	$secret = worgcart_get_jwt_secret();
	if ( is_wp_error( $secret ) ) {
		return $secret;
	}

	$parts = explode( '.', $token );
	if ( count( $parts ) !== 3 ) {
		return new WP_Error( 'worgcart_invalid_token', 'Malformed access token.', array( 'status' => 401 ) );
	}

	[$h64, $p64, $s64] = $parts;
	$header = json_decode( (string) worgcart_base64url_decode( $h64 ), true );
	if ( ! is_array( $header ) || ( $header['alg'] ?? '' ) !== 'HS256' ) {
		return new WP_Error( 'worgcart_invalid_token', 'Unsupported token algorithm.', array( 'status' => 401 ) );
	}

	$expected = hash_hmac( 'sha256', $h64 . '.' . $p64, $secret, true );
	$provided = worgcart_base64url_decode( $s64 );
	if ( $provided === false || ! hash_equals( $expected, $provided ) ) {
		return new WP_Error( 'worgcart_invalid_token', 'Invalid token signature.', array( 'status' => 401 ) );
	}

	$payload = json_decode( (string) worgcart_base64url_decode( $p64 ), true );
	if ( ! is_array( $payload ) ) {
		return new WP_Error( 'worgcart_invalid_token', 'Invalid token payload.', array( 'status' => 401 ) );
	}

	$now = time();
	if ( (int) ( $payload['exp'] ?? 0 ) <= $now ) {
		return new WP_Error( 'worgcart_token_expired', 'Access token expired.', array( 'status' => 401 ) );
	}

	$user_id = (int) ( $payload['sub'] ?? 0 );
	$user    = get_userdata( $user_id );
	if ( ! $user ) {
		return new WP_Error( 'worgcart_invalid_user', 'Account not found.', array( 'status' => 401 ) );
	}

	if ( (int) ( $payload['token_version'] ?? 0 ) !== worgcart_get_token_version( $user_id ) ) {
		return new WP_Error( 'worgcart_token_revoked', 'Session has been revoked.', array( 'status' => 401 ) );
	}

	return array( 'user' => $user, 'claims' => $payload );
}

/**
 * Fetch and cache Google's x509 certificates for verifying Firebase ID tokens.
 */
function worgcart_get_google_certs(): array|WP_Error {
	$cached = get_transient( 'worgcart_google_firebase_certs' );
	if ( is_array( $cached ) && ! empty( $cached ) ) {
		return $cached;
	}

	$res = wp_remote_get( WORGCART_GOOGLE_CERTS_URL, array( 'timeout' => 10 ) );
	if ( is_wp_error( $res ) || wp_remote_retrieve_response_code( $res ) !== 200 ) {
		return new WP_Error( 'worgcart_certs_unavailable', 'Unable to fetch identity verification keys.', array( 'status' => 503 ) );
	}

	$certs = json_decode( wp_remote_retrieve_body( $res ), true );
	if ( ! is_array( $certs ) || empty( $certs ) ) {
		return new WP_Error( 'worgcart_certs_invalid', 'Invalid identity verification keys.', array( 'status' => 503 ) );
	}

	// Cache for 1 hour (well within Google's max-age rotation window).
	set_transient( 'worgcart_google_firebase_certs', $certs, HOUR_IN_SECONDS );
	return $certs;
}

/**
 * Verify a Firebase ID token (RS256 signature, iss, aud, exp, iat, sub).
 */
function worgcart_verify_firebase_id_token( string $id_token ): array|WP_Error {
	$project_id = worgcart_get_firebase_project_id();
	if ( $project_id === '' ) {
		return new WP_Error(
			'worgcart_firebase_not_configured',
			'Define WORGCART_FIREBASE_PROJECT_ID in wp-config.php.',
			array( 'status' => 500 )
		);
	}

	$parts = explode( '.', $id_token );
	if ( count( $parts ) !== 3 ) {
		return new WP_Error( 'worgcart_invalid_id_token', 'Malformed Firebase ID token.', array( 'status' => 401 ) );
	}

	[$h64, $p64, $s64] = $parts;
	$header = json_decode( (string) worgcart_base64url_decode( $h64 ), true );
	if ( ! is_array( $header ) || ( $header['alg'] ?? '' ) !== 'RS256' || empty( $header['kid'] ) ) {
		return new WP_Error( 'worgcart_invalid_id_token', 'Unsupported Firebase token header.', array( 'status' => 401 ) );
	}

	$certs = worgcart_get_google_certs();
	if ( is_wp_error( $certs ) ) {
		return $certs;
	}

	$kid = (string) $header['kid'];
	if ( empty( $certs[ $kid ] ) ) {
		delete_transient( 'worgcart_google_firebase_certs' );
		$certs = worgcart_get_google_certs();
		if ( is_wp_error( $certs ) || empty( $certs[ $kid ] ) ) {
			return new WP_Error( 'worgcart_invalid_kid', 'Unknown signing key ID.', array( 'status' => 401 ) );
		}
	}

	$sig = worgcart_base64url_decode( $s64 );
	if ( $sig === false ) {
		return new WP_Error( 'worgcart_invalid_id_token', 'Invalid token signature encoding.', array( 'status' => 401 ) );
	}

	$ok = openssl_verify( $h64 . '.' . $p64, $sig, $certs[ $kid ], OPENSSL_ALGO_SHA256 );
	if ( $ok !== 1 ) {
		return new WP_Error( 'worgcart_invalid_signature', 'Firebase ID token signature verification failed.', array( 'status' => 401 ) );
	}

	$claims = json_decode( (string) worgcart_base64url_decode( $p64 ), true );
	if ( ! is_array( $claims ) ) {
		return new WP_Error( 'worgcart_invalid_claims', 'Invalid Firebase ID token payload.', array( 'status' => 401 ) );
	}

	$now = time();
	$iss = 'https://securetoken.google.com/' . $project_id;
	if ( ( $claims['iss'] ?? '' ) !== $iss || ( $claims['aud'] ?? '' ) !== $project_id ) {
		return new WP_Error( 'worgcart_invalid_audience', 'Firebase token issuer or audience mismatch.', array( 'status' => 401 ) );
	}
	if ( (int) ( $claims['exp'] ?? 0 ) <= $now || (int) ( $claims['iat'] ?? 0 ) > $now + 300 ) {
		return new WP_Error( 'worgcart_token_expired', 'Firebase ID token is expired or not yet valid.', array( 'status' => 401 ) );
	}
	if ( empty( $claims['sub'] ) || ! is_string( $claims['sub'] ) ) {
		return new WP_Error( 'worgcart_invalid_sub', 'Missing Firebase subject.', array( 'status' => 401 ) );
	}

	return $claims;
}

/* ============================================================================
 * 2. Refresh Token Sessions & Rate Limiting
 * ========================================================================== */

function worgcart_create_session( int $user_id, ?string $family_id = null ): string {
	global $wpdb;
	$table     = $wpdb->prefix . 'worgcart_sessions';
	$raw_token = worgcart_base64url_encode( random_bytes( 32 ) );
	$hash      = hash( 'sha256', $raw_token );
	$family    = $family_id ?: wp_generate_uuid4();
	$ip_hash   = hash( 'sha256', (string) ( $_SERVER['REMOTE_ADDR'] ?? '' ) . NONCE_SALT );
	$ua        = substr( sanitize_text_field( (string) ( $_SERVER['HTTP_USER_AGENT'] ?? '' ) ), 0, 250 );
	$expires   = gmdate( 'Y-m-d H:i:s', time() + WORGCART_REFRESH_TTL );

	$wpdb->insert(
		$table,
		array(
			'user_id'    => $user_id,
			'token_hash' => $hash,
			'family_id'  => $family,
			'user_agent' => $ua,
			'ip_hash'    => $ip_hash,
			'expires_at' => $expires,
		),
		array( '%d', '%s', '%s', '%s', '%s', '%s' )
	);

	return $raw_token;
}

function worgcart_rotate_session( string $raw_refresh_token ): array|WP_Error {
	global $wpdb;
	$table = $wpdb->prefix . 'worgcart_sessions';
	$hash  = hash( 'sha256', $raw_refresh_token );

	$row = $wpdb->get_row(
		$wpdb->prepare( "SELECT * FROM {$table} WHERE token_hash = %s LIMIT 1", $hash )
	);
	if ( ! $row ) {
		return new WP_Error( 'worgcart_invalid_refresh', 'Invalid refresh token.', array( 'status' => 401 ) );
	}

	// Reuse detection: if an already-revoked token is presented, revoke the entire family.
	if ( ! empty( $row->revoked_at ) ) {
		$wpdb->update(
			$table,
			array( 'revoked_at' => gmdate( 'Y-m-d H:i:s' ) ),
			array( 'family_id' => $row->family_id ),
			array( '%s' ),
			array( '%s' )
		);
		return new WP_Error( 'worgcart_refresh_reused', 'Refresh token was already used. Please sign in again.', array( 'status' => 401 ) );
	}

	if ( strtotime( $row->expires_at . ' UTC' ) <= time() ) {
		return new WP_Error( 'worgcart_refresh_expired', 'Refresh token expired.', array( 'status' => 401 ) );
	}

	$wpdb->update(
		$table,
		array( 'revoked_at' => gmdate( 'Y-m-d H:i:s' ) ),
		array( 'id' => (int) $row->id ),
		array( '%s' ),
		array( '%d' )
	);

	$user = get_userdata( (int) $row->user_id );
	if ( ! $user ) {
		return new WP_Error( 'worgcart_invalid_user', 'Account no longer exists.', array( 'status' => 401 ) );
	}

	$new_refresh = worgcart_create_session( $user->ID, (string) $row->family_id );
	return array( 'user' => $user, 'refresh_token' => $new_refresh );
}

function worgcart_revoke_refresh_token( string $raw_refresh_token ): void {
	global $wpdb;
	$table = $wpdb->prefix . 'worgcart_sessions';
	$wpdb->update(
		$table,
		array( 'revoked_at' => gmdate( 'Y-m-d H:i:s' ) ),
		array( 'token_hash' => hash( 'sha256', $raw_refresh_token ) ),
		array( '%s' ),
		array( '%s' )
	);
}

function worgcart_revoke_all_user_sessions( int $user_id ): void {
	global $wpdb;
	$table = $wpdb->prefix . 'worgcart_sessions';
	$wpdb->query(
		$wpdb->prepare(
			"UPDATE {$table} SET revoked_at = %s WHERE user_id = %d AND revoked_at IS NULL",
			gmdate( 'Y-m-d H:i:s' ),
			$user_id
		)
	);
}

function worgcart_check_rate_limit( string $bucket, int $max_attempts, int $window_seconds ): bool|WP_Error {
	$ip_hash = hash( 'sha256', (string) ( $_SERVER['REMOTE_ADDR'] ?? '' ) . NONCE_SALT );
	$key     = 'wc_rl_' . md5( $bucket . '|' . $ip_hash );
	$count   = (int) get_transient( $key );
	if ( $count >= $max_attempts ) {
		return new WP_Error( 'worgcart_rate_limited', 'Too many requests. Please try again shortly.', array( 'status' => 429 ) );
	}
	set_transient( $key, $count + 1, $window_seconds );
	return true;
}

/* ============================================================================
 * 3. Permission Callbacks (Never __return_true for protected routes)
 * ========================================================================== */

function worgcart_check_app_check( WP_REST_Request $request ): bool|WP_Error {
	if ( defined( 'WORGCART_APPCHECK_ENFORCE' ) && WORGCART_APPCHECK_ENFORCE ) {
		$header = (string) $request->get_header( 'X-Firebase-AppCheck' );
		if ( trim( $header ) === '' ) {
			return new WP_Error( 'worgcart_appcheck_required', 'Missing App Check token.', array( 'status' => 401 ) );
		}
		// Full server-side JWK verification against firebaseappcheck.googleapis.com can be plugged in here.
	}
	return true;
}

function worgcart_perm_public( WP_REST_Request $request ): bool|WP_Error {
	return worgcart_check_app_check( $request );
}

function worgcart_perm_auth( WP_REST_Request $request ): bool|WP_Error {
	$ac = worgcart_check_app_check( $request );
	if ( is_wp_error( $ac ) ) {
		return $ac;
	}

	$auth_header = (string) $request->get_header( 'authorization' );
	if ( stripos( $auth_header, 'Bearer ' ) !== 0 ) {
		return new WP_Error( 'worgcart_auth_required', 'Authentication required.', array( 'status' => 401 ) );
	}

	$token    = trim( substr( $auth_header, 7 ) );
	$verified = worgcart_verify_access_jwt( $token );
	if ( is_wp_error( $verified ) ) {
		return $verified;
	}

	$user = $verified['user'];
	wp_set_current_user( $user->ID );
	$request->set_param( '_wc_auth_claims', $verified['claims'] );
	return true;
}

function worgcart_user_has_any_role( array $allowed_roles ): bool {
	$user = wp_get_current_user();
	if ( ! $user || ! $user->exists() ) {
		return false;
	}
	return ! empty( array_intersect( $allowed_roles, (array) $user->roles ) );
}

function worgcart_perm_reseller( WP_REST_Request $request ): bool|WP_Error {
	$auth = worgcart_perm_auth( $request );
	if ( is_wp_error( $auth ) ) {
		return $auth;
	}
	if ( ! worgcart_user_has_any_role( array( 'reseller', 'administrator', 'shop_manager' ) ) ) {
		return new WP_Error( 'worgcart_forbidden', 'Approved reseller role required.', array( 'status' => 403 ) );
	}
	return true;
}

function worgcart_perm_vendor( WP_REST_Request $request ): bool|WP_Error {
	$auth = worgcart_perm_auth( $request );
	if ( is_wp_error( $auth ) ) {
		return $auth;
	}
	if ( ! worgcart_user_has_any_role( array( 'vendor', 'administrator', 'shop_manager' ) ) ) {
		return new WP_Error( 'worgcart_forbidden', 'Approved vendor role required.', array( 'status' => 403 ) );
	}
	return true;
}

function worgcart_perm_admin( WP_REST_Request $request ): bool|WP_Error {
	$auth = worgcart_perm_auth( $request );
	if ( is_wp_error( $auth ) ) {
		return $auth;
	}
	if ( ! worgcart_user_has_any_role( array( 'administrator', 'shop_manager' ) ) ) {
		return new WP_Error( 'worgcart_forbidden', 'Administrator or shop manager role required.', array( 'status' => 403 ) );
	}
	return true;
}

/* ============================================================================
 * 4. Route Registration (Sections A–F)
 * ========================================================================== */

add_action( 'rest_api_init', 'worgcart_register_routes' );
function worgcart_register_routes(): void {
	$ns = WORGCART_API_NAMESPACE;

	// A. Public Catalog, Content & Storefronts
	register_rest_route( $ns, '/catalog/categories', array(
		'methods'             => 'GET',
		'callback'            => 'worgcart_get_categories',
		'permission_callback' => 'worgcart_perm_public',
	) );
	register_rest_route( $ns, '/catalog/products', array(
		'methods'             => 'GET',
		'callback'            => 'worgcart_get_products',
		'permission_callback' => 'worgcart_perm_public',
	) );
	register_rest_route( $ns, '/catalog/products/(?P<id>\d+)', array(
		'methods'             => 'GET',
		'callback'            => 'worgcart_get_product_by_id',
		'permission_callback' => 'worgcart_perm_public',
	) );
	register_rest_route( $ns, '/vendors/(?P<slug>[a-zA-Z0-9_-]+)', array(
		'methods'             => 'GET',
		'callback'            => 'worgcart_get_vendor_storefront',
		'permission_callback' => 'worgcart_perm_public',
	) );
	register_rest_route( $ns, '/blog/posts', array(
		'methods'             => 'GET',
		'callback'            => 'worgcart_get_blog_posts',
		'permission_callback' => 'worgcart_perm_public',
	) );
	register_rest_route( $ns, '/blog/posts/(?P<id>\d+)', array(
		'methods'             => 'GET',
		'callback'            => 'worgcart_get_blog_post_by_id',
		'permission_callback' => 'worgcart_perm_public',
	) );
	register_rest_route( $ns, '/store/public-config', array(
		'methods'             => 'GET',
		'callback'            => 'worgcart_get_public_config',
		'permission_callback' => 'worgcart_perm_public',
	) );

	// B. Auth, Profile & Addresses
	register_rest_route( $ns, '/auth/exchange', array(
		'methods'             => 'POST',
		'callback'            => 'worgcart_auth_exchange',
		'permission_callback' => 'worgcart_perm_public',
	) );
	register_rest_route( $ns, '/auth/login', array(
		'methods'             => 'POST',
		'callback'            => 'worgcart_auth_login',
		'permission_callback' => 'worgcart_perm_public',
	) );
	register_rest_route( $ns, '/auth/refresh', array(
		'methods'             => 'POST',
		'callback'            => 'worgcart_auth_refresh',
		'permission_callback' => 'worgcart_perm_public',
	) );
	register_rest_route( $ns, '/auth/logout', array(
		'methods'             => 'POST',
		'callback'            => 'worgcart_auth_logout',
		'permission_callback' => 'worgcart_perm_auth',
	) );
	register_rest_route( $ns, '/me', array(
		array(
			'methods'             => 'GET',
			'callback'            => 'worgcart_get_me',
			'permission_callback' => 'worgcart_perm_auth',
		),
		array(
			'methods'             => 'PATCH',
			'callback'            => 'worgcart_update_me',
			'permission_callback' => 'worgcart_perm_auth',
		),
	) );
	register_rest_route( $ns, '/me/password', array(
		'methods'             => 'POST',
		'callback'            => 'worgcart_change_password',
		'permission_callback' => 'worgcart_perm_auth',
	) );
	register_rest_route( $ns, '/me/addresses', array(
		array(
			'methods'             => 'GET',
			'callback'            => 'worgcart_get_addresses',
			'permission_callback' => 'worgcart_perm_auth',
		),
		array(
			'methods'             => 'PUT',
			'callback'            => 'worgcart_upsert_address',
			'permission_callback' => 'worgcart_perm_auth',
		),
	) );
	register_rest_route( $ns, '/me/addresses/(?P<key>[a-zA-Z0-9_-]+)', array(
		'methods'             => 'DELETE',
		'callback'            => 'worgcart_delete_address',
		'permission_callback' => 'worgcart_perm_auth',
	) );
	register_rest_route( $ns, '/me/notifications', array(
		'methods'             => 'GET',
		'callback'            => 'worgcart_get_notifications',
		'permission_callback' => 'worgcart_perm_auth',
	) );
	register_rest_route( $ns, '/me/notifications/(?P<id>[a-zA-Z0-9_-]+)/read', array(
		'methods'             => 'POST',
		'callback'            => 'worgcart_mark_notification_read',
		'permission_callback' => 'worgcart_perm_auth',
	) );
	register_rest_route( $ns, '/me/wishlist', array(
		array(
			'methods'             => 'GET',
			'callback'            => 'worgcart_get_wishlist',
			'permission_callback' => 'worgcart_perm_auth',
		),
		array(
			'methods'             => 'PUT',
			'callback'            => 'worgcart_replace_wishlist',
			'permission_callback' => 'worgcart_perm_auth',
		),
	) );
	register_rest_route( $ns, '/me/wishlist/(?P<product_id>\d+)', array(
		array(
			'methods'             => 'PUT',
			'callback'            => 'worgcart_add_wishlist_item',
			'permission_callback' => 'worgcart_perm_auth',
		),
		array(
			'methods'             => 'DELETE',
			'callback'            => 'worgcart_remove_wishlist_item',
			'permission_callback' => 'worgcart_perm_auth',
		),
	) );

	// C. Cart Quote, Checkout, Orders, Invoices & Refunds
	register_rest_route( $ns, '/checkout/quote', array(
		'methods'             => 'POST',
		'callback'            => 'worgcart_checkout_quote',
		'permission_callback' => 'worgcart_perm_public',
	) );
	register_rest_route( $ns, '/orders', array(
		array(
			'methods'             => 'POST',
			'callback'            => 'worgcart_create_order',
			'permission_callback' => 'worgcart_perm_auth',
		),
		array(
			'methods'             => 'GET',
			'callback'            => 'worgcart_get_orders',
			'permission_callback' => 'worgcart_perm_auth',
		),
	) );
	register_rest_route( $ns, '/orders/(?P<id>\d+)', array(
		'methods'             => 'GET',
		'callback'            => 'worgcart_get_order_by_id',
		'permission_callback' => 'worgcart_perm_auth',
	) );
	register_rest_route( $ns, '/orders/(?P<id>\d+)/invoice', array(
		'methods'             => 'GET',
		'callback'            => 'worgcart_get_order_invoice',
		'permission_callback' => 'worgcart_perm_auth',
	) );
	register_rest_route( $ns, '/orders/(?P<id>\d+)/refunds', array(
		'methods'             => 'POST',
		'callback'            => 'worgcart_request_order_refund',
		'permission_callback' => 'worgcart_perm_auth',
	) );

	// D. Reseller Flow
	register_rest_route( $ns, '/resellers/apply', array(
		'methods'             => 'POST',
		'callback'            => 'worgcart_reseller_apply',
		'permission_callback' => 'worgcart_perm_auth',
	) );
	register_rest_route( $ns, '/resellers/me', array(
		'methods'             => 'GET',
		'callback'            => 'worgcart_reseller_me',
		'permission_callback' => 'worgcart_perm_auth',
	) );
	register_rest_route( $ns, '/resellers/me/catalog-pricing', array(
		'methods'             => 'GET',
		'callback'            => 'worgcart_reseller_catalog_pricing',
		'permission_callback' => 'worgcart_perm_reseller',
	) );
	register_rest_route( $ns, '/resellers/me/orders', array(
		'methods'             => 'POST',
		'callback'            => 'worgcart_reseller_create_order',
		'permission_callback' => 'worgcart_perm_reseller',
	) );

	// E. Vendor Flow
	register_rest_route( $ns, '/vendors/apply', array(
		'methods'             => 'POST',
		'callback'            => 'worgcart_vendor_apply',
		'permission_callback' => 'worgcart_perm_auth',
	) );
	register_rest_route( $ns, '/vendors/me/store', array(
		array(
			'methods'             => 'GET',
			'callback'            => 'worgcart_vendor_get_store',
			'permission_callback' => 'worgcart_perm_vendor',
		),
		array(
			'methods'             => 'PATCH',
			'callback'            => 'worgcart_vendor_update_store',
			'permission_callback' => 'worgcart_perm_vendor',
		),
	) );
	register_rest_route( $ns, '/vendors/me/products', array(
		array(
			'methods'             => 'GET',
			'callback'            => 'worgcart_vendor_get_products',
			'permission_callback' => 'worgcart_perm_vendor',
		),
		array(
			'methods'             => 'POST',
			'callback'            => 'worgcart_vendor_create_product',
			'permission_callback' => 'worgcart_perm_vendor',
		),
	) );
	register_rest_route( $ns, '/vendors/me/products/(?P<id>\d+)', array(
		array(
			'methods'             => 'PATCH',
			'callback'            => 'worgcart_vendor_update_product',
			'permission_callback' => 'worgcart_perm_vendor',
		),
		array(
			'methods'             => 'DELETE',
			'callback'            => 'worgcart_vendor_delete_product',
			'permission_callback' => 'worgcart_perm_vendor',
		),
	) );
	register_rest_route( $ns, '/vendors/me/orders', array(
		'methods'             => 'GET',
		'callback'            => 'worgcart_vendor_get_orders',
		'permission_callback' => 'worgcart_perm_vendor',
	) );
	register_rest_route( $ns, '/vendors/me/orders/(?P<id>\d+)/fulfillment', array(
		'methods'             => 'PATCH',
		'callback'            => 'worgcart_vendor_update_fulfillment',
		'permission_callback' => 'worgcart_perm_vendor',
	) );
	register_rest_route( $ns, '/vendors/me/payouts', array(
		'methods'             => 'GET',
		'callback'            => 'worgcart_vendor_get_payouts',
		'permission_callback' => 'worgcart_perm_vendor',
	) );

	// F. Admin & Store Settings Flow
	register_rest_route( $ns, '/admin/dashboard', array(
		'methods'             => 'GET',
		'callback'            => 'worgcart_admin_dashboard',
		'permission_callback' => 'worgcart_perm_admin',
	) );
	register_rest_route( $ns, '/admin/applications', array(
		'methods'             => 'GET',
		'callback'            => 'worgcart_admin_list_applications',
		'permission_callback' => 'worgcart_perm_admin',
	) );
	register_rest_route( $ns, '/admin/applications/(?P<id>[a-zA-Z0-9_-]+)/decision', array(
		'methods'             => 'POST',
		'callback'            => 'worgcart_admin_decide_application',
		'permission_callback' => 'worgcart_perm_admin',
	) );
	register_rest_route( $ns, '/admin/refunds', array(
		'methods'             => 'GET',
		'callback'            => 'worgcart_admin_list_refunds',
		'permission_callback' => 'worgcart_perm_admin',
	) );
	register_rest_route( $ns, '/admin/refunds/(?P<id>[a-zA-Z0-9_-]+)/decision', array(
		'methods'             => 'POST',
		'callback'            => 'worgcart_admin_decide_refund',
		'permission_callback' => 'worgcart_perm_admin',
	) );
	register_rest_route( $ns, '/admin/store-settings', array(
		array(
			'methods'             => 'GET',
			'callback'            => 'worgcart_admin_get_store_settings',
			'permission_callback' => 'worgcart_perm_admin',
		),
		array(
			'methods'             => 'PATCH',
			'callback'            => 'worgcart_admin_update_store_settings',
			'permission_callback' => 'worgcart_perm_admin',
		),
	) );
}

/* ============================================================================
 * 5. Domain Serializers & Pricing Helpers
 * ========================================================================== */

function worgcart_serialize_user( WP_User $user ): array {
	global $wpdb;
	$notif_table = $wpdb->prefix . 'worgcart_notifications';
	$unread      = (int) $wpdb->get_var(
		$wpdb->prepare( "SELECT COUNT(*) FROM {$notif_table} WHERE user_id = %d AND is_read = 0", $user->ID )
	);

	$apps_table = $wpdb->prefix . 'worgcart_applications';
	$rows       = $wpdb->get_results(
		$wpdb->prepare( "SELECT type, status FROM {$apps_table} WHERE user_id = %d ORDER BY submitted_at DESC", $user->ID )
	);
	$statuses = array();
	foreach ( (array) $rows as $r ) {
		if ( ! isset( $statuses[ $r->type ] ) ) {
			$statuses[ $r->type ] = $r->status;
		}
	}

	$vendor_id = get_user_meta( $user->ID, '_worgcart_vendor_id', true );
	$res_id    = get_user_meta( $user->ID, '_worgcart_reseller_id', true );

	return array(
		'id'                   => (int) $user->ID,
		'email'                => (string) $user->user_email,
		'first_name'           => (string) get_user_meta( $user->ID, 'first_name', true ),
		'last_name'            => (string) get_user_meta( $user->ID, 'last_name', true ),
		'phone'                => (string) get_user_meta( $user->ID, 'billing_phone', true ),
		'avatar_url'           => esc_url_raw( (string) get_avatar_url( $user->ID ) ),
		'roles'                => array_values( (array) $user->roles ),
		'vendor_id'            => $vendor_id ? (int) $vendor_id : null,
		'reseller_id'          => $res_id ? (string) $res_id : null,
		'application_statuses' => (object) $statuses,
		'unread_notifications' => $unread,
	);
}

function worgcart_serialize_product( WC_Product $product, bool $include_reseller = false ): array {
	$images = array();
	foreach ( array_filter( array_merge( array( $product->get_image_id() ), $product->get_gallery_image_ids() ) ) as $img_id ) {
		$src = wp_get_attachment_image_url( $img_id, 'large' );
		if ( $src ) {
			$images[] = array(
				'id'  => (int) $img_id,
				'src' => esc_url_raw( $src ),
				'alt' => (string) get_post_meta( $img_id, '_wp_attachment_image_alt', true ),
			);
		}
	}

	$cats = array();
	$terms = get_the_terms( $product->get_id(), 'product_cat' );
	if ( is_array( $terms ) ) {
		foreach ( $terms as $term ) {
			$cats[] = array(
				'id'   => (int) $term->term_id,
				'name' => (string) $term->name,
				'slug' => (string) $term->slug,
			);
		}
	}

	$vendor_id = (int) get_post_field( 'post_author', $product->get_id() );
	$vendor    = null;
	if ( $vendor_id > 0 ) {
		$u = get_userdata( $vendor_id );
		if ( $u && in_array( 'vendor', (array) $u->roles, true ) ) {
			$vendor = array(
				'id'         => $vendor_id,
				'store_name' => (string) ( get_user_meta( $vendor_id, '_worgcart_store_name', true ) ?: $u->display_name ),
				'slug'       => (string) ( get_user_meta( $vendor_id, '_worgcart_store_slug', true ) ?: $u->user_nicename ),
				'rating'     => (float) ( get_user_meta( $vendor_id, '_worgcart_store_rating', true ) ?: 4.8 ),
				'avatar_url' => esc_url_raw( (string) get_avatar_url( $vendor_id ) ),
			);
		}
	}

	$reseller_price = null;
	if ( $include_reseller ) {
		$meta_res = get_post_meta( $product->get_id(), '_worgcart_reseller_price', true );
		$reseller_price = $meta_res !== '' ? number_format( (float) $meta_res, 2, '.', '' ) : number_format( (float) $product->get_price() * 0.85, 2, '.', '' );
	}

	$modified = $product->get_date_modified();
	return array(
		'id'                => (int) $product->get_id(),
		'name'              => (string) $product->get_name(),
		'slug'              => (string) $product->get_slug(),
		'price'             => (string) $product->get_price(),
		'regular_price'     => (string) $product->get_regular_price(),
		'sale_price'        => $product->get_sale_price() !== '' ? (string) $product->get_sale_price() : null,
		'reseller_price'    => $reseller_price,
		'on_sale'           => (bool) $product->is_on_sale(),
		'description'       => wp_kses_post( (string) $product->get_description() ),
		'short_description' => wp_kses_post( (string) $product->get_short_description() ),
		'images'            => $images,
		'categories'        => $cats,
		'average_rating'    => (string) $product->get_average_rating(),
		'rating_count'      => (int) $product->get_rating_count(),
		'stock_status'      => (string) $product->get_stock_status(),
		'attributes'        => array(),
		'specs'             => array(),
		'variations'        => array(),
		'vendor'            => $vendor,
		'updated_at'        => $modified ? $modified->date( 'c' ) : null,
	);
}

function worgcart_serialize_order( WC_Order $order ): array {
	$lines = array();
	foreach ( $order->get_items() as $item_id => $item ) {
		if ( ! $item instanceof WC_Order_Item_Product ) {
			continue;
		}
		$qty       = max( 1, (int) $item->get_quantity() );
		$line_tot  = (float) $item->get_total();
		$prod      = $item->get_product();
		$img_url   = $prod ? wp_get_attachment_image_url( $prod->get_image_id(), 'thumbnail' ) : null;
		$vendor_id = $prod ? (int) get_post_field( 'post_author', $prod->get_id() ) : null;
		$lines[]   = array(
			'id'           => (int) $item_id,
			'product_id'   => (int) $item->get_product_id(),
			'variation_id' => $item->get_variation_id() ? (int) $item->get_variation_id() : null,
			'name'         => (string) $item->get_name(),
			'quantity'     => $qty,
			'unit_price'   => round( $line_tot / $qty, 2 ),
			'total'        => round( $line_tot, 2 ),
			'image_url'    => $img_url ? esc_url_raw( $img_url ) : null,
			'vendor_id'    => $vendor_id ?: null,
			'tracking_id'  => (string) $order->get_meta( '_worgcart_tracking_id' ) ?: null,
			'courier_name' => (string) $order->get_meta( '_worgcart_courier_name' ) ?: null,
		);
	}

	$created = $order->get_date_created();
	$status  = (string) $order->get_status();
	$actions = array( 'invoice' );
	if ( in_array( $status, array( 'completed', 'processing' ), true ) ) {
		$actions[] = 'refund';
	}

	return array(
		'id'                   => (int) $order->get_id(),
		'number'               => (string) $order->get_order_number(),
		'status'               => $status,
		'total'                => (float) $order->get_total(),
		'subtotal'             => (float) $order->get_subtotal(),
		'discount_total'       => (float) $order->get_discount_total(),
		'shipping_total'       => (float) $order->get_shipping_total(),
		'tax_total'            => (float) $order->get_total_tax(),
		'currency'             => (string) $order->get_currency(),
		'date_created'         => $created ? $created->date( 'c' ) : '',
		'payment_method_title' => (string) $order->get_payment_method_title(),
		'tracking_id'          => (string) $order->get_meta( '_worgcart_tracking_id' ) ?: null,
		'courier_name'         => (string) $order->get_meta( '_worgcart_courier_name' ) ?: null,
		'allowed_actions'      => $actions,
		'line_items'           => $lines,
		'shipping'             => array(
			'key'        => 'shipping',
			'type'       => 'shipping',
			'first_name' => (string) $order->get_shipping_first_name(),
			'last_name'  => (string) $order->get_shipping_last_name(),
			'address_1'  => (string) $order->get_shipping_address_1(),
			'address_2'  => (string) $order->get_shipping_address_2(),
			'city'       => (string) $order->get_shipping_city(),
			'state'      => (string) $order->get_shipping_state(),
			'postcode'   => (string) $order->get_shipping_postcode(),
			'country'    => (string) $order->get_shipping_country(),
			'email'      => (string) $order->get_billing_email(),
			'phone'      => (string) $order->get_billing_phone(),
		),
	);
}

/**
 * Recompute pricing exclusively on the server (never trusts client money fields).
 */
function worgcart_compute_server_quote( array $items, ?string $coupon_code, bool $as_reseller ): array|WP_Error {
	$subtotal        = 0.0;
	$retail_subtotal = 0.0;
	$resolved_lines  = array();
	$can_resell      = $as_reseller && worgcart_user_has_any_role( array( 'reseller', 'administrator', 'shop_manager' ) );

	foreach ( $items as $item ) {
		$product_id   = absint( $item['product_id'] ?? 0 );
		$variation_id = absint( $item['variation_id'] ?? 0 );
		$qty          = max( 1, min( 100, absint( $item['qty'] ?? 1 ) ) );
		$target_id    = $variation_id > 0 ? $variation_id : $product_id;
		$product      = wc_get_product( $target_id );
		if ( ! $product || ! $product->is_purchasable() ) {
			return new WP_Error( 'worgcart_invalid_product', "Product #{$target_id} is unavailable.", array( 'status' => 400 ) );
		}

		$retail_price = (float) $product->get_price();
		$unit_price   = $retail_price;
		if ( $can_resell ) {
			$meta_res   = get_post_meta( $product->get_id(), '_worgcart_reseller_price', true );
			$unit_price = $meta_res !== '' ? (float) $meta_res : round( $retail_price * 0.85, 2 );
		}

		$retail_subtotal += $retail_price * $qty;
		$subtotal        += $unit_price * $qty;
		$resolved_lines[] = array(
			'product'    => $product,
			'qty'        => $qty,
			'unit_price' => $unit_price,
		);
	}

	if ( empty( $resolved_lines ) ) {
		return new WP_Error( 'worgcart_empty_cart', 'Cart cannot be empty.', array( 'status' => 400 ) );
	}

	$discount       = 0.0;
	$applied_coupon = null;
	if ( ! empty( $coupon_code ) ) {
		$code   = wc_format_coupon_code( sanitize_text_field( $coupon_code ) );
		$coupon = new WC_Coupon( $code );
		if ( $coupon->get_id() > 0 && $coupon->is_valid_for_cart() ) {
			if ( $coupon->get_discount_type() === 'percent' ) {
				$discount = round( $subtotal * ( (float) $coupon->get_amount() / 100.0 ), 2 );
			} else {
				$discount = min( $subtotal, (float) $coupon->get_amount() );
			}
			$applied_coupon = $code;
		}
	}

	$shipping = ( $subtotal - $discount ) >= 999.0 ? 0.0 : 49.0;
	$tax      = 0.0;
	$total    = max( 0.0, round( $subtotal - $discount + $shipping + $tax, 2 ) );

	return array(
		'currency_code'   => get_woocommerce_currency(),
		'subtotal'        => round( $subtotal, 2 ),
		'discount'        => round( $discount, 2 ),
		'shipping'        => round( $shipping, 2 ),
		'tax'             => round( $tax, 2 ),
		'payable_total'   => $total,
		'reseller_margin' => $can_resell ? round( $retail_subtotal - $subtotal, 2 ) : null,
		'applied_coupon'  => $applied_coupon,
		'lines'           => $resolved_lines,
	);
}

function worgcart_get_idempotency_response( int $user_id, string $key, string $route ): ?WP_REST_Response {
	global $wpdb;
	$table = $wpdb->prefix . 'worgcart_idempotency';
	$row   = $wpdb->get_row(
		$wpdb->prepare(
			"SELECT response_json, status_code FROM {$table} WHERE user_id = %d AND idem_key = %s AND route = %s LIMIT 1",
			$user_id,
			$key,
			$route
		)
	);
	if ( ! $row ) {
		return null;
	}
	$decoded = json_decode( (string) $row->response_json, true );
	return new WP_REST_Response( $decoded, (int) $row->status_code );
}

function worgcart_save_idempotency_response( int $user_id, string $key, string $route, array $payload, int $status_code ): void {
	global $wpdb;
	$table = $wpdb->prefix . 'worgcart_idempotency';
	$wpdb->replace(
		$table,
		array(
			'user_id'       => $user_id,
			'idem_key'      => $key,
			'route'         => $route,
			'response_json' => wp_json_encode( $payload ),
			'status_code'   => $status_code,
		),
		array( '%d', '%s', '%s', '%s', '%d' )
	);
}

/* ============================================================================
 * 6. Section A Handlers — Public Catalog, Storefronts, Blog & Config
 * ========================================================================== */

function worgcart_get_categories( WP_REST_Request $request ): WP_REST_Response {
	$terms = get_terms( array(
		'taxonomy'   => 'product_cat',
		'hide_empty' => false,
	) );
	$items = array();
	if ( is_array( $terms ) ) {
		foreach ( $terms as $term ) {
			$thumb_id = (int) get_term_meta( $term->term_id, 'thumbnail_id', true );
			$thumb    = $thumb_id ? wp_get_attachment_image_url( $thumb_id, 'medium' ) : null;
			$items[]  = array(
				'id'         => (int) $term->term_id,
				'name'       => (string) $term->name,
				'slug'       => (string) $term->slug,
				'parent'     => (int) $term->parent,
				'image'      => $thumb ? array( 'id' => $thumb_id, 'src' => esc_url_raw( $thumb ), 'alt' => $term->name ) : null,
				'count'      => (int) $term->count,
				'updated_at' => gmdate( 'c' ),
			);
		}
	}
	return new WP_REST_Response( array( 'items' => $items, 'sync_cursor' => gmdate( 'c' ) ), 200 );
}

function worgcart_get_products( WP_REST_Request $request ): WP_REST_Response {
	$page          = max( 1, absint( $request->get_param( 'page' ) ?: 1 ) );
	$per_page      = max( 1, min( 100, absint( $request->get_param( 'per_page' ) ?: 30 ) ) );
	$category_id   = absint( $request->get_param( 'category' ) );
	$search        = sanitize_text_field( (string) $request->get_param( 'search' ) );
	$vendor_id     = absint( $request->get_param( 'vendor_id' ) );
	$updated_after = sanitize_text_field( (string) $request->get_param( 'updated_after' ) );

	$args = array(
		'status'   => 'publish',
		'limit'    => $per_page,
		'page'     => $page,
		'paginate' => true,
		'orderby'  => 'date',
		'order'    => 'DESC',
	);
	if ( $search !== '' ) {
		$args['s'] = $search;
	}
	if ( $category_id > 0 ) {
		$term = get_term( $category_id, 'product_cat' );
		if ( $term && ! is_wp_error( $term ) ) {
			$args['category'] = array( $term->slug );
		}
	}
	if ( $vendor_id > 0 ) {
		$args['author'] = $vendor_id;
	}
	if ( $updated_after !== '' ) {
		$ts = strtotime( $updated_after );
		if ( $ts ) {
			$args['date_modified'] = '>' . gmdate( 'Y-m-d H:i:s', $ts );
		}
	}

	$results = wc_get_products( $args );
	$items   = array();
	foreach ( $results->products as $product ) {
		$items[] = worgcart_serialize_product( $product, false );
	}

	return new WP_REST_Response( array(
		'items'       => $items,
		'page'        => $page,
		'per_page'    => $per_page,
		'total'       => (int) $results->total,
		'total_pages' => (int) $results->max_num_pages,
		'sync_cursor' => gmdate( 'c' ),
	), 200 );
}

function worgcart_get_product_by_id( WP_REST_Request $request ): WP_REST_Response|WP_Error {
	$product = wc_get_product( absint( $request['id'] ) );
	if ( ! $product || $product->get_status() !== 'publish' ) {
		return new WP_Error( 'worgcart_not_found', 'Product not found.', array( 'status' => 404 ) );
	}
	return new WP_REST_Response( worgcart_serialize_product( $product, false ), 200 );
}

function worgcart_get_vendor_storefront( WP_REST_Request $request ): WP_REST_Response|WP_Error {
	$slug  = sanitize_title( (string) $request['slug'] );
	$users = get_users( array(
		'role'       => 'vendor',
		'meta_key'   => '_worgcart_store_slug',
		'meta_value' => $slug,
		'number'     => 1,
	) );
	$vendor = ! empty( $users ) ? $users[0] : get_user_by( 'slug', $slug );
	if ( ! $vendor || ! in_array( 'vendor', (array) $vendor->roles, true ) ) {
		return new WP_Error( 'worgcart_not_found', 'Vendor storefront not found.', array( 'status' => 404 ) );
	}

	return new WP_REST_Response( array(
		'id'                => (int) $vendor->ID,
		'store_name'        => (string) ( get_user_meta( $vendor->ID, '_worgcart_store_name', true ) ?: $vendor->display_name ),
		'slug'              => $slug,
		'bio'               => wp_kses_post( (string) get_user_meta( $vendor->ID, '_worgcart_store_bio', true ) ),
		'banner_url'        => esc_url_raw( (string) get_user_meta( $vendor->ID, '_worgcart_banner_url', true ) ) ?: null,
		'avatar_url'        => esc_url_raw( (string) get_avatar_url( $vendor->ID ) ),
		'rating'            => (float) ( get_user_meta( $vendor->ID, '_worgcart_store_rating', true ) ?: 4.8 ),
		'review_count'      => (int) get_user_meta( $vendor->ID, '_worgcart_review_count', true ),
		'shipping_policy'   => sanitize_textarea_field( (string) get_user_meta( $vendor->ID, '_worgcart_shipping_policy', true ) ),
		'refund_policy'     => sanitize_textarea_field( (string) get_user_meta( $vendor->ID, '_worgcart_refund_policy', true ) ),
		'products_endpoint' => rest_url( WORGCART_API_NAMESPACE . '/catalog/products?vendor_id=' . $vendor->ID ),
	), 200 );
}

function worgcart_get_blog_posts( WP_REST_Request $request ): WP_REST_Response {
	$page     = max( 1, absint( $request->get_param( 'page' ) ?: 1 ) );
	$per_page = max( 1, min( 50, absint( $request->get_param( 'per_page' ) ?: 20 ) ) );
	$query    = new WP_Query( array(
		'post_type'      => 'post',
		'post_status'    => 'publish',
		'paged'          => $page,
		'posts_per_page' => $per_page,
	) );
	$items = array();
	foreach ( $query->posts as $post ) {
		$items[] = array(
			'id'                 => (int) $post->ID,
			'title'              => (string) get_the_title( $post ),
			'summary'            => wp_strip_all_tags( (string) get_the_excerpt( $post ) ),
			'content_html'       => wp_kses_post( (string) apply_filters( 'the_content', $post->post_content ) ),
			'category'           => (string) ( ( get_the_category( $post->ID )[0]->name ?? 'Journal' ) ),
			'published_at'       => get_the_date( 'c', $post ),
			'read_time'          => max( 1, (int) ceil( str_word_count( wp_strip_all_tags( $post->post_content ) ) / 200 ) ) . ' min read',
			'featured_media_url' => esc_url_raw( (string) get_the_post_thumbnail_url( $post->ID, 'large' ) ) ?: null,
		);
	}
	return new WP_REST_Response( array(
		'items'       => $items,
		'page'        => $page,
		'per_page'    => $per_page,
		'total'       => (int) $query->found_posts,
		'total_pages' => (int) $query->max_num_pages,
	), 200 );
}

function worgcart_get_blog_post_by_id( WP_REST_Request $request ): WP_REST_Response|WP_Error {
	$post = get_post( absint( $request['id'] ) );
	if ( ! $post || $post->post_type !== 'post' || $post->post_status !== 'publish' ) {
		return new WP_Error( 'worgcart_not_found', 'Post not found.', array( 'status' => 404 ) );
	}
	return new WP_REST_Response( array(
		'id'                 => (int) $post->ID,
		'title'              => (string) get_the_title( $post ),
		'summary'            => wp_strip_all_tags( (string) get_the_excerpt( $post ) ),
		'content_html'       => wp_kses_post( (string) apply_filters( 'the_content', $post->post_content ) ),
		'category'           => (string) ( ( get_the_category( $post->ID )[0]->name ?? 'Journal' ) ),
		'published_at'       => get_the_date( 'c', $post ),
		'read_time'          => max( 1, (int) ceil( str_word_count( wp_strip_all_tags( $post->post_content ) ) / 200 ) ) . ' min read',
		'featured_media_url' => esc_url_raw( (string) get_the_post_thumbnail_url( $post->ID, 'large' ) ) ?: null,
	), 200 );
}

function worgcart_get_public_config(): WP_REST_Response {
	$settings = get_option( 'worgcart_store_settings', array() );
	return new WP_REST_Response( array(
		'currency_code'         => get_woocommerce_currency(),
		'currency_symbol'       => html_entity_decode( get_woocommerce_currency_symbol(), ENT_QUOTES, 'UTF-8' ),
		'active_shipping_zones' => array( 'India' ),
		'cod_enabled'           => (bool) ( $settings['cod_enabled'] ?? true ),
		'payment_providers'     => array_values( array_filter( array( ( $settings['cod_enabled'] ?? true ) ? 'cod' : null, 'upi' ) ) ),
		'min_app_version'       => (string) ( $settings['min_app_version'] ?? '1.0.0' ),
		'maintenance_mode'      => (bool) ( $settings['maintenance_mode'] ?? false ),
		'announcement_banner'   => isset( $settings['announcement_banner'] ) ? sanitize_text_field( (string) $settings['announcement_banner'] ) : null,
	), 200 );
}

/* ============================================================================
 * 7. Section B Handlers — Auth, Profile, Addresses & Notifications
 * ========================================================================== */

function worgcart_issue_token_pair_response( WP_User $user, ?string $refresh_token = null ): WP_REST_Response|WP_Error {
	$access = worgcart_issue_access_jwt( $user );
	if ( is_wp_error( $access ) ) {
		return $access;
	}
	$refresh = $refresh_token ?: worgcart_create_session( $user->ID );
	return new WP_REST_Response( array(
		'access_token'  => $access,
		'refresh_token' => $refresh,
		'expires_in'    => WORGCART_ACCESS_TTL,
		'token_type'    => 'Bearer',
		'user'          => worgcart_serialize_user( $user ),
	), 200 );
}

function worgcart_auth_exchange( WP_REST_Request $request ): WP_REST_Response|WP_Error {
	$rl = worgcart_check_rate_limit( 'auth_exchange', 20, 300 );
	if ( is_wp_error( $rl ) ) {
		return $rl;
	}

	$id_token = trim( (string) $request->get_param( 'id_token' ) );
	if ( $id_token === '' ) {
		return new WP_Error( 'worgcart_missing_token', 'Firebase id_token is required.', array( 'status' => 400 ) );
	}

	$claims = worgcart_verify_firebase_id_token( $id_token );
	if ( is_wp_error( $claims ) ) {
		return $claims;
	}

	$firebase_uid = (string) $claims['sub'];
	$email        = sanitize_email( (string) ( $claims['email'] ?? '' ) );
	$verified     = ! empty( $claims['email_verified'] );

	if ( $email === '' || ! $verified ) {
		return new WP_Error( 'worgcart_email_unverified', 'A verified email address is required.', array( 'status' => 401 ) );
	}

	$users = get_users( array(
		'meta_key'   => '_firebase_uid',
		'meta_value' => $firebase_uid,
		'number'     => 1,
	) );
	$user = ! empty( $users ) ? $users[0] : get_user_by( 'email', $email );

	if ( ! $user ) {
		$username = sanitize_user( current( explode( '@', $email ) ) . '_' . substr( wp_generate_password( 6, false ), 0, 6 ), true );
		$user_id  = wp_insert_user( array(
			'user_login'   => $username,
			'user_email'   => $email,
			'user_pass'    => wp_generate_password( 32, true, true ),
			'display_name' => sanitize_text_field( (string) ( $claims['name'] ?? $email ) ),
			'role'         => 'customer',
		) );
		if ( is_wp_error( $user_id ) ) {
			return $user_id;
		}
		update_user_meta( $user_id, '_firebase_uid', $firebase_uid );
		$user = get_userdata( $user_id );
	} else {
		// Prevent hijacking another linked Firebase UID.
		$existing_uid = (string) get_user_meta( $user->ID, '_firebase_uid', true );
		if ( $existing_uid !== '' && ! hash_equals( $existing_uid, $firebase_uid ) ) {
			return new WP_Error( 'worgcart_uid_conflict', 'This email is already linked to a different sign-in identity.', array( 'status' => 409 ) );
		}
		if ( $existing_uid === '' ) {
			update_user_meta( $user->ID, '_firebase_uid', $firebase_uid );
		}
	}

	return worgcart_issue_token_pair_response( $user );
}

function worgcart_auth_login( WP_REST_Request $request ): WP_REST_Response|WP_Error {
	$rl = worgcart_check_rate_limit( 'auth_login', 10, 300 );
	if ( is_wp_error( $rl ) ) {
		return $rl;
	}

	$email    = sanitize_email( (string) $request->get_param( 'email' ) );
	$password = (string) $request->get_param( 'password' );
	if ( $email === '' || $password === '' ) {
		return new WP_Error( 'worgcart_missing_credentials', 'Email and password are required.', array( 'status' => 400 ) );
	}

	$user = wp_authenticate( $email, $password );
	if ( is_wp_error( $user ) ) {
		return new WP_Error( 'worgcart_invalid_credentials', 'Invalid email or password.', array( 'status' => 401 ) );
	}

	return worgcart_issue_token_pair_response( $user );
}

function worgcart_auth_refresh( WP_REST_Request $request ): WP_REST_Response|WP_Error {
	$rl = worgcart_check_rate_limit( 'auth_refresh', 30, 300 );
	if ( is_wp_error( $rl ) ) {
		return $rl;
	}

	$refresh = trim( (string) $request->get_param( 'refresh_token' ) );
	if ( $refresh === '' ) {
		return new WP_Error( 'worgcart_missing_refresh', 'refresh_token is required.', array( 'status' => 400 ) );
	}

	$rotated = worgcart_rotate_session( $refresh );
	if ( is_wp_error( $rotated ) ) {
		return $rotated;
	}

	return worgcart_issue_token_pair_response( $rotated['user'], $rotated['refresh_token'] );
}

function worgcart_auth_logout( WP_REST_Request $request ): WP_REST_Response {
	$refresh = trim( (string) $request->get_param( 'refresh_token' ) );
	if ( $refresh !== '' ) {
		worgcart_revoke_refresh_token( $refresh );
	} else {
		worgcart_revoke_all_user_sessions( get_current_user_id() );
	}
	return new WP_REST_Response( array( 'success' => true, 'message' => 'Signed out.' ), 200 );
}

function worgcart_get_me(): WP_REST_Response {
	return new WP_REST_Response( worgcart_serialize_user( wp_get_current_user() ), 200 );
}

function worgcart_update_me( WP_REST_Request $request ): WP_REST_Response {
	$user_id = get_current_user_id();
	if ( $request->has_param( 'first_name' ) ) {
		update_user_meta( $user_id, 'first_name', sanitize_text_field( (string) $request->get_param( 'first_name' ) ) );
	}
	if ( $request->has_param( 'last_name' ) ) {
		update_user_meta( $user_id, 'last_name', sanitize_text_field( (string) $request->get_param( 'last_name' ) ) );
	}
	if ( $request->has_param( 'phone' ) ) {
		update_user_meta( $user_id, 'billing_phone', sanitize_text_field( (string) $request->get_param( 'phone' ) ) );
	}
	return new WP_REST_Response( worgcart_serialize_user( get_userdata( $user_id ) ), 200 );
}

function worgcart_change_password( WP_REST_Request $request ): WP_REST_Response|WP_Error {
	$user     = wp_get_current_user();
	$current  = (string) $request->get_param( 'current_password' );
	$new_pass = (string) $request->get_param( 'new_password' );

	if ( strlen( $new_pass ) < 8 ) {
		return new WP_Error( 'worgcart_weak_password', 'New password must be at least 8 characters.', array( 'status' => 400 ) );
	}
	if ( ! wp_check_password( $current, $user->user_pass, $user->ID ) ) {
		return new WP_Error( 'worgcart_wrong_password', 'Current password is incorrect.', array( 'status' => 403 ) );
	}

	wp_set_password( $new_pass, $user->ID );
	worgcart_bump_token_version( $user->ID );
	worgcart_revoke_all_user_sessions( $user->ID );
	return new WP_REST_Response( array( 'success' => true, 'message' => 'Password updated. Please sign in again.' ), 200 );
}

function worgcart_get_addresses(): WP_REST_Response {
	$user_id = get_current_user_id();
	$build   = function ( string $prefix ) use ( $user_id ) {
		return array(
			'key'        => $prefix,
			'type'       => $prefix,
			'first_name' => (string) get_user_meta( $user_id, "{$prefix}_first_name", true ),
			'last_name'  => (string) get_user_meta( $user_id, "{$prefix}_last_name", true ),
			'address_1'  => (string) get_user_meta( $user_id, "{$prefix}_address_1", true ),
			'address_2'  => (string) get_user_meta( $user_id, "{$prefix}_address_2", true ),
			'city'       => (string) get_user_meta( $user_id, "{$prefix}_city", true ),
			'state'      => (string) get_user_meta( $user_id, "{$prefix}_state", true ),
			'postcode'   => (string) get_user_meta( $user_id, "{$prefix}_postcode", true ),
			'country'    => (string) ( get_user_meta( $user_id, "{$prefix}_country", true ) ?: 'IN' ),
			'email'      => (string) get_user_meta( $user_id, 'billing_email', true ),
			'phone'      => (string) get_user_meta( $user_id, 'billing_phone', true ),
		);
	};
	return new WP_REST_Response( array( $build( 'shipping' ), $build( 'billing' ) ), 200 );
}

function worgcart_upsert_address( WP_REST_Request $request ): WP_REST_Response|WP_Error {
	$type = sanitize_key( (string) ( $request->get_param( 'type' ) ?: 'shipping' ) );
	if ( ! in_array( $type, array( 'shipping', 'billing' ), true ) ) {
		return new WP_Error( 'worgcart_invalid_type', 'Address type must be shipping or billing.', array( 'status' => 400 ) );
	}
	$user_id = get_current_user_id();
	$fields  = array( 'first_name', 'last_name', 'address_1', 'address_2', 'city', 'state', 'postcode', 'country' );
	foreach ( $fields as $f ) {
		if ( $request->has_param( $f ) ) {
			update_user_meta( $user_id, "{$type}_{$f}", sanitize_text_field( (string) $request->get_param( $f ) ) );
		}
	}
	if ( $type === 'billing' && $request->has_param( 'phone' ) ) {
		update_user_meta( $user_id, 'billing_phone', sanitize_text_field( (string) $request->get_param( 'phone' ) ) );
	}
	return worgcart_get_addresses();
}

function worgcart_delete_address( WP_REST_Request $request ): WP_REST_Response|WP_Error {
	$key = sanitize_key( (string) $request['key'] );
	if ( ! in_array( $key, array( 'shipping', 'billing' ), true ) ) {
		return new WP_Error( 'worgcart_invalid_type', 'Address key must be shipping or billing.', array( 'status' => 400 ) );
	}
	$user_id = get_current_user_id();
	foreach ( array( 'first_name', 'last_name', 'address_1', 'address_2', 'city', 'state', 'postcode' ) as $f ) {
		delete_user_meta( $user_id, "{$key}_{$f}" );
	}
	return new WP_REST_Response( array( 'success' => true, 'message' => 'Address removed.' ), 200 );
}

function worgcart_get_notifications( WP_REST_Request $request ): WP_REST_Response {
	global $wpdb;
	$table    = $wpdb->prefix . 'worgcart_notifications';
	$user_id  = get_current_user_id();
	$page     = max( 1, absint( $request->get_param( 'page' ) ?: 1 ) );
	$per_page = max( 1, min( 50, absint( $request->get_param( 'per_page' ) ?: 20 ) ) );
	$offset   = ( $page - 1 ) * $per_page;

	$total = (int) $wpdb->get_var( $wpdb->prepare( "SELECT COUNT(*) FROM {$table} WHERE user_id = %d", $user_id ) );
	$rows  = $wpdb->get_results(
		$wpdb->prepare(
			"SELECT id, title, body, type, is_read, created_at FROM {$table} WHERE user_id = %d ORDER BY created_at DESC LIMIT %d OFFSET %d",
			$user_id,
			$per_page,
			$offset
		)
	);
	$items = array();
	foreach ( (array) $rows as $r ) {
		$items[] = array(
			'id'         => (string) $r->id,
			'title'      => (string) $r->title,
			'body'       => (string) $r->body,
			'type'       => (string) $r->type,
			'is_read'    => (bool) $r->is_read,
			'created_at' => (string) $r->created_at,
		);
	}
	return new WP_REST_Response( array(
		'items'       => $items,
		'page'        => $page,
		'per_page'    => $per_page,
		'total'       => $total,
		'total_pages' => max( 1, (int) ceil( $total / $per_page ) ),
	), 200 );
}

function worgcart_mark_notification_read( WP_REST_Request $request ): WP_REST_Response|WP_Error {
	global $wpdb;
	$table   = $wpdb->prefix . 'worgcart_notifications';
	$id      = sanitize_text_field( (string) $request['id'] );
	$user_id = get_current_user_id();
	$updated = $wpdb->update(
		$table,
		array( 'is_read' => 1 ),
		array( 'id' => $id, 'user_id' => $user_id ),
		array( '%d' ),
		array( '%s', '%d' )
	);
	if ( $updated === false || $updated === 0 ) {
		return new WP_Error( 'worgcart_not_found', 'Notification not found.', array( 'status' => 404 ) );
	}
	return new WP_REST_Response( array( 'success' => true, 'message' => 'Marked as read.' ), 200 );
}

function worgcart_read_wishlist_ids( int $user_id ): array {
	$raw = get_user_meta( $user_id, '_worgcart_wishlist_ids', true );
	if ( ! is_array( $raw ) ) {
		return array();
	}
	return array_values( array_unique( array_filter( array_map( 'absint', $raw ) ) ) );
}

function worgcart_write_wishlist_ids( int $user_id, array $ids ): array {
	$clean = array_slice( array_values( array_unique( array_filter( array_map( 'absint', $ids ) ) ) ), 0, 200 );
	update_user_meta( $user_id, '_worgcart_wishlist_ids', $clean );
	return $clean;
}

function worgcart_get_wishlist(): WP_REST_Response {
	$ids = worgcart_read_wishlist_ids( get_current_user_id() );
	return new WP_REST_Response( array(
		'product_ids' => $ids,
		'updated_at'  => gmdate( 'c' ),
	), 200 );
}

function worgcart_replace_wishlist( WP_REST_Request $request ): WP_REST_Response {
	$ids = worgcart_write_wishlist_ids( get_current_user_id(), (array) $request->get_param( 'product_ids' ) );
	return new WP_REST_Response( array(
		'product_ids' => $ids,
		'updated_at'  => gmdate( 'c' ),
	), 200 );
}

function worgcart_add_wishlist_item( WP_REST_Request $request ): WP_REST_Response {
	$uid        = get_current_user_id();
	$product_id = absint( $request['product_id'] );
	$ids        = worgcart_read_wishlist_ids( $uid );
	if ( $product_id > 0 && ! in_array( $product_id, $ids, true ) ) {
		$ids[] = $product_id;
	}
	$clean = worgcart_write_wishlist_ids( $uid, $ids );
	return new WP_REST_Response( array(
		'product_ids' => $clean,
		'updated_at'  => gmdate( 'c' ),
	), 200 );
}

function worgcart_remove_wishlist_item( WP_REST_Request $request ): WP_REST_Response {
	$uid        = get_current_user_id();
	$product_id = absint( $request['product_id'] );
	$ids        = array_filter( worgcart_read_wishlist_ids( $uid ), fn( $id ) => $id !== $product_id );
	$clean      = worgcart_write_wishlist_ids( $uid, $ids );
	return new WP_REST_Response( array(
		'product_ids' => $clean,
		'updated_at'  => gmdate( 'c' ),
	), 200 );
}

/* ============================================================================
 * 8. Section C Handlers — Quote, Orders, Invoices & Refunds
 * ========================================================================== */

function worgcart_checkout_quote( WP_REST_Request $request ): WP_REST_Response|WP_Error {
	$quote = worgcart_compute_server_quote(
		(array) $request->get_param( 'items' ),
		$request->get_param( 'coupon_code' ) ? (string) $request->get_param( 'coupon_code' ) : null,
		(bool) $request->get_param( 'as_reseller' )
	);
	if ( is_wp_error( $quote ) ) {
		return $quote;
	}
	unset( $quote['lines'] );
	return new WP_REST_Response( $quote, 200 );
}

function worgcart_create_order_internal( int $user_id, array $items, ?string $coupon_code, array $shipping, string $payment_method, bool $as_reseller, string $idem_key, string $route ): WP_REST_Response|WP_Error {
	$rl = worgcart_check_rate_limit( 'create_order_' . $user_id, 15, 300 );
	if ( is_wp_error( $rl ) ) {
		return $rl;
	}

	if ( $idem_key !== '' ) {
		$cached = worgcart_get_idempotency_response( $user_id, $idem_key, $route );
		if ( $cached !== null ) {
			return $cached;
		}
	}

	$quote = worgcart_compute_server_quote( $items, $coupon_code, $as_reseller );
	if ( is_wp_error( $quote ) ) {
		return $quote;
	}

	$order = wc_create_order( array( 'customer_id' => $user_id ) );
	if ( is_wp_error( $order ) ) {
		return $order;
	}

	foreach ( $quote['lines'] as $line ) {
		$order->add_product( $line['product'], $line['qty'], array(
			'subtotal' => $line['unit_price'] * $line['qty'],
			'total'    => $line['unit_price'] * $line['qty'],
		) );
	}

	$clean_addr = array(
		'first_name' => sanitize_text_field( (string) ( $shipping['first_name'] ?? '' ) ),
		'last_name'  => sanitize_text_field( (string) ( $shipping['last_name'] ?? '' ) ),
		'address_1'  => sanitize_text_field( (string) ( $shipping['address_1'] ?? '' ) ),
		'address_2'  => sanitize_text_field( (string) ( $shipping['address_2'] ?? '' ) ),
		'city'       => sanitize_text_field( (string) ( $shipping['city'] ?? '' ) ),
		'state'      => sanitize_text_field( (string) ( $shipping['state'] ?? '' ) ),
		'postcode'   => sanitize_text_field( (string) ( $shipping['postcode'] ?? '' ) ),
		'country'    => sanitize_text_field( (string) ( $shipping['country'] ?? 'IN' ) ),
		'email'      => sanitize_email( (string) ( $shipping['email'] ?? wp_get_current_user()->user_email ) ),
		'phone'      => sanitize_text_field( (string) ( $shipping['phone'] ?? '' ) ),
	);
	$order->set_address( $clean_addr, 'shipping' );
	$order->set_address( $clean_addr, 'billing' );

	if ( $quote['applied_coupon'] ) {
		$order->apply_coupon( $quote['applied_coupon'] );
	}

	$allowed_methods = array( 'cod', 'upi' );
	$safe_method     = in_array( $payment_method, $allowed_methods, true ) ? $payment_method : 'cod';
	$order->set_payment_method( $safe_method );
	$order->set_payment_method_title( $safe_method === 'cod' ? 'Cash on Delivery' : 'UPI / Online' );
	$order->set_shipping_total( $quote['shipping'] );
	if ( $as_reseller ) {
		$order->update_meta_data( '_worgcart_reseller_id', $user_id );
	}
	$order->calculate_totals();
	$order->set_status( $safe_method === 'cod' ? 'processing' : 'pending' );
	$order->save();

	$payload = array(
		'order_id'          => (int) $order->get_id(),
		'order_number'      => (string) $order->get_order_number(),
		'status'            => (string) $order->get_status(),
		'payable_total'     => (float) $order->get_total(),
		'checkout_url'      => $safe_method === 'cod' ? null : esc_url_raw( $order->get_checkout_payment_url() ),
		'payment_intent_id' => null,
	);

	if ( $idem_key !== '' ) {
		worgcart_save_idempotency_response( $user_id, $idem_key, $route, $payload, 201 );
	}

	return new WP_REST_Response( $payload, 201 );
}

function worgcart_create_order( WP_REST_Request $request ): WP_REST_Response|WP_Error {
	return worgcart_create_order_internal(
		get_current_user_id(),
		(array) $request->get_param( 'items' ),
		$request->get_param( 'coupon_code' ) ? (string) $request->get_param( 'coupon_code' ) : null,
		(array) $request->get_param( 'shipping_address' ),
		sanitize_key( (string) ( $request->get_param( 'payment_method' ) ?: 'cod' ) ),
		(bool) $request->get_param( 'as_reseller' ),
		sanitize_text_field( (string) $request->get_header( 'Idempotency-Key' ) ),
		'POST:/orders'
	);
}

function worgcart_get_orders( WP_REST_Request $request ): WP_REST_Response {
	$page     = max( 1, absint( $request->get_param( 'page' ) ?: 1 ) );
	$per_page = max( 1, min( 50, absint( $request->get_param( 'per_page' ) ?: 20 ) ) );
	$scope    = sanitize_key( (string) $request->get_param( 'scope' ) );
	$user_id  = get_current_user_id();

	$args = array(
		'limit'    => $per_page,
		'page'     => $page,
		'paginate' => true,
		'orderby'  => 'date',
		'order'    => 'DESC',
	);

	if ( $scope === 'admin' && worgcart_user_has_any_role( array( 'administrator', 'shop_manager' ) ) ) {
		// All orders allowed for admin/shop_manager.
	} elseif ( $scope === 'reseller' && worgcart_user_has_any_role( array( 'reseller', 'administrator', 'shop_manager' ) ) ) {
		$args['meta_key']   = '_worgcart_reseller_id';
		$args['meta_value'] = $user_id;
	} else {
		$args['customer_id'] = $user_id;
	}

	$results = wc_get_orders( $args );
	$items   = array();
	foreach ( $results->orders as $order ) {
		if ( $order instanceof WC_Order ) {
			$items[] = worgcart_serialize_order( $order );
		}
	}

	return new WP_REST_Response( array(
		'items'       => $items,
		'page'        => $page,
		'per_page'    => $per_page,
		'total'       => (int) $results->total,
		'total_pages' => (int) $results->max_num_pages,
	), 200 );
}

function worgcart_assert_order_access( int $order_id ): WC_Order|WP_Error {
	$order = wc_get_order( $order_id );
	if ( ! $order instanceof WC_Order ) {
		return new WP_Error( 'worgcart_not_found', 'Order not found.', array( 'status' => 404 ) );
	}
	$user_id = get_current_user_id();
	$is_admin = worgcart_user_has_any_role( array( 'administrator', 'shop_manager' ) );
	$is_owner = (int) $order->get_customer_id() === $user_id;
	$is_reseller_owner = (int) $order->get_meta( '_worgcart_reseller_id' ) === $user_id;
	if ( ! $is_admin && ! $is_owner && ! $is_reseller_owner ) {
		return new WP_Error( 'worgcart_forbidden', 'You do not have access to this order.', array( 'status' => 403 ) );
	}
	return $order;
}

function worgcart_get_order_by_id( WP_REST_Request $request ): WP_REST_Response|WP_Error {
	$order = worgcart_assert_order_access( absint( $request['id'] ) );
	if ( is_wp_error( $order ) ) {
		return $order;
	}
	return new WP_REST_Response( worgcart_serialize_order( $order ), 200 );
}

function worgcart_get_order_invoice( WP_REST_Request $request ): WP_REST_Response|WP_Error {
	$order = worgcart_assert_order_access( absint( $request['id'] ) );
	if ( is_wp_error( $order ) ) {
		return $order;
	}
	$lines = array();
	foreach ( $order->get_items() as $item ) {
		if ( ! $item instanceof WC_Order_Item_Product ) {
			continue;
		}
		$qty     = max( 1, (int) $item->get_quantity() );
		$tot     = (float) $item->get_total();
		$tax     = (float) $item->get_total_tax();
		$lines[] = array(
			'name'             => (string) $item->get_name(),
			'hsn_code'         => null,
			'qty'              => $qty,
			'unit_price'       => round( $tot / $qty, 2 ),
			'tax_rate_percent' => $tot > 0 ? round( ( $tax / $tot ) * 100.0, 2 ) : 0.0,
			'tax_amount'       => round( $tax, 2 ),
			'line_total'       => round( $tot + $tax, 2 ),
		);
	}
	$created = $order->get_date_created();
	return new WP_REST_Response( array(
		'invoice_number' => 'INV-' . $order->get_order_number(),
		'order_id'       => (int) $order->get_id(),
		'issued_at'      => $created ? $created->date( 'c' ) : gmdate( 'c' ),
		'billing'        => null,
		'shipping'       => null,
		'lines'          => $lines,
		'subtotal'       => (float) $order->get_subtotal(),
		'tax_total'      => (float) $order->get_total_tax(),
		'grand_total'    => (float) $order->get_total(),
		'signed_pdf_url' => null,
	), 200 );
}

function worgcart_request_order_refund( WP_REST_Request $request ): WP_REST_Response|WP_Error {
	global $wpdb;
	$order = worgcart_assert_order_access( absint( $request['id'] ) );
	if ( is_wp_error( $order ) ) {
		return $order;
	}
	$reason = sanitize_textarea_field( (string) $request->get_param( 'reason' ) );
	if ( $reason === '' ) {
		return new WP_Error( 'worgcart_reason_required', 'Refund reason is required.', array( 'status' => 400 ) );
	}
	$id    = wp_generate_uuid4();
	$table = $wpdb->prefix . 'worgcart_refunds';
	$wpdb->insert(
		$table,
		array(
			'id'                 => $id,
			'order_id'           => $order->get_id(),
			'user_id'            => get_current_user_id(),
			'reason'             => $reason,
			'evidence_upload_id' => sanitize_text_field( (string) $request->get_param( 'evidence_upload_id' ) ) ?: null,
			'requested_amount'   => (float) $order->get_total(),
			'status'             => 'pending',
		),
		array( '%s', '%d', '%d', '%s', '%s', '%f', '%s' )
	);

	return new WP_REST_Response( array(
		'id'               => $id,
		'order_id'         => (int) $order->get_id(),
		'reason'           => $reason,
		'status'           => 'pending',
		'requested_amount' => (float) $order->get_total(),
		'created_at'       => gmdate( 'c' ),
	), 201 );
}

/* ============================================================================
 * 9. Section D Handlers — Reseller Flow
 * ========================================================================== */

function worgcart_reseller_apply( WP_REST_Request $request ): WP_REST_Response {
	global $wpdb;
	$user = wp_get_current_user();
	if ( ! worgcart_user_has_any_role( array( 'reseller', 'administrator', 'shop_manager' ) ) ) {
		$user->add_role( 'reseller_pending' );
	}
	$biz = sanitize_text_field( (string) $request->get_param( 'business_name' ) );
	$id  = wp_generate_uuid4();
	$wpdb->insert(
		$wpdb->prefix . 'worgcart_applications',
		array(
			'id'            => $id,
			'type'          => 'reseller',
			'user_id'       => $user->ID,
			'business_name' => $biz,
			'payload_json'  => wp_json_encode( array(
				'business_name'           => $biz,
				'social_profile_link'     => esc_url_raw( (string) $request->get_param( 'social_profile_link' ) ),
				'expected_monthly_orders' => sanitize_text_field( (string) $request->get_param( 'expected_monthly_orders' ) ),
				'payout_upi_or_bank'      => sanitize_text_field( (string) $request->get_param( 'payout_upi_or_bank' ) ),
			) ),
			'status'        => 'pending',
		),
		array( '%s', '%s', '%d', '%s', '%s', '%s' )
	);
	return worgcart_reseller_me();
}

function worgcart_reseller_me(): WP_REST_Response {
	global $wpdb;
	$user_id = get_current_user_id();
	$res_id  = (string) get_user_meta( $user_id, '_worgcart_reseller_id', true );
	$status  = (string) $wpdb->get_var(
		$wpdb->prepare(
			"SELECT status FROM {$wpdb->prefix}worgcart_applications WHERE user_id = %d AND type = 'reseller' ORDER BY submitted_at DESC LIMIT 1",
			$user_id
		)
	);
	if ( worgcart_user_has_any_role( array( 'reseller' ) ) ) {
		$status = 'approved';
	}
	return new WP_REST_Response( array(
		'reseller_id'        => $res_id ?: null,
		'application_status' => $status ?: 'none',
		'tier'               => (string) ( get_user_meta( $user_id, '_worgcart_reseller_tier', true ) ?: 'standard' ),
		'available_balance'  => (float) get_user_meta( $user_id, '_worgcart_reseller_balance', true ),
		'pending_balance'    => (float) get_user_meta( $user_id, '_worgcart_reseller_pending', true ),
		'total_sales'        => (float) get_user_meta( $user_id, '_worgcart_reseller_sales', true ),
		'total_profit'       => (float) get_user_meta( $user_id, '_worgcart_reseller_profit', true ),
	), 200 );
}

function worgcart_reseller_catalog_pricing( WP_REST_Request $request ): WP_REST_Response {
	$csv   = (string) $request->get_param( 'product_ids' );
	$ids   = array_slice( array_filter( array_map( 'absint', explode( ',', $csv ) ) ), 0, 100 );
	$items = array();
	foreach ( $ids as $pid ) {
		$product = wc_get_product( $pid );
		if ( ! $product ) {
			continue;
		}
		$retail    = (float) $product->get_price();
		$meta_res  = get_post_meta( $pid, '_worgcart_reseller_price', true );
		$wholesale = $meta_res !== '' ? (float) $meta_res : round( $retail * 0.85, 2 );
		$items[]   = array(
			'product_id'       => $pid,
			'retail_price'     => round( $retail, 2 ),
			'wholesale_price'  => round( $wholesale, 2 ),
			'suggested_margin' => round( $retail - $wholesale, 2 ),
		);
	}
	return new WP_REST_Response( array( 'items' => $items ), 200 );
}

function worgcart_reseller_create_order( WP_REST_Request $request ): WP_REST_Response|WP_Error {
	return worgcart_create_order_internal(
		get_current_user_id(),
		(array) $request->get_param( 'items' ),
		$request->get_param( 'coupon_code' ) ? (string) $request->get_param( 'coupon_code' ) : null,
		(array) $request->get_param( 'buyer_shipping_address' ),
		sanitize_key( (string) ( $request->get_param( 'payment_method' ) ?: 'cod' ) ),
		true,
		sanitize_text_field( (string) $request->get_header( 'Idempotency-Key' ) ),
		'POST:/resellers/me/orders'
	);
}

/* ============================================================================
 * 10. Section E Handlers — Vendor Flow (Scoped to authenticated vendor)
 * ========================================================================== */

function worgcart_vendor_apply( WP_REST_Request $request ): WP_REST_Response {
	global $wpdb;
	$user = wp_get_current_user();
	if ( ! worgcart_user_has_any_role( array( 'vendor', 'administrator', 'shop_manager' ) ) ) {
		$user->add_role( 'vendor_pending' );
	}
	$store = sanitize_text_field( (string) $request->get_param( 'store_name' ) );
	$slug  = sanitize_title( (string) $request->get_param( 'slug' ) );
	$id    = wp_generate_uuid4();
	$wpdb->insert(
		$wpdb->prefix . 'worgcart_applications',
		array(
			'id'            => $id,
			'type'          => 'vendor',
			'user_id'       => $user->ID,
			'business_name' => $store,
			'payload_json'  => wp_json_encode( array(
				'store_name'    => $store,
				'slug'          => $slug,
				'business_info' => sanitize_textarea_field( (string) $request->get_param( 'business_info' ) ),
				'support_email' => sanitize_email( (string) $request->get_param( 'support_email' ) ),
				'phone'         => sanitize_text_field( (string) $request->get_param( 'phone' ) ),
			) ),
			'status'        => 'pending',
		),
		array( '%s', '%s', '%d', '%s', '%s', '%s' )
	);
	return new WP_REST_Response( array(
		'id'         => (int) $user->ID,
		'store_name' => $store,
		'slug'       => $slug,
		'status'     => 'pending',
	), 201 );
}

function worgcart_vendor_get_store(): WP_REST_Response {
	$uid = get_current_user_id();
	return new WP_REST_Response( array(
		'id'              => $uid,
		'store_name'      => (string) get_user_meta( $uid, '_worgcart_store_name', true ),
		'slug'            => (string) get_user_meta( $uid, '_worgcart_store_slug', true ),
		'description'     => (string) get_user_meta( $uid, '_worgcart_store_bio', true ),
		'banner_url'      => esc_url_raw( (string) get_user_meta( $uid, '_worgcart_banner_url', true ) ) ?: null,
		'logo_url'        => esc_url_raw( (string) get_avatar_url( $uid ) ),
		'support_email'   => (string) get_user_meta( $uid, '_worgcart_support_email', true ) ?: null,
		'shipping_policy' => (string) get_user_meta( $uid, '_worgcart_shipping_policy', true ) ?: null,
		'status'          => worgcart_user_has_any_role( array( 'vendor', 'administrator' ) ) ? 'approved' : 'pending',
	), 200 );
}

function worgcart_vendor_update_store( WP_REST_Request $request ): WP_REST_Response {
	$uid = get_current_user_id();
	if ( $request->has_param( 'store_name' ) ) {
		update_user_meta( $uid, '_worgcart_store_name', sanitize_text_field( (string) $request->get_param( 'store_name' ) ) );
	}
	if ( $request->has_param( 'description' ) ) {
		update_user_meta( $uid, '_worgcart_store_bio', wp_kses_post( (string) $request->get_param( 'description' ) ) );
	}
	if ( $request->has_param( 'shipping_policy' ) ) {
		update_user_meta( $uid, '_worgcart_shipping_policy', sanitize_textarea_field( (string) $request->get_param( 'shipping_policy' ) ) );
	}
	if ( $request->has_param( 'support_email' ) ) {
		update_user_meta( $uid, '_worgcart_support_email', sanitize_email( (string) $request->get_param( 'support_email' ) ) );
	}
	return worgcart_vendor_get_store();
}

function worgcart_vendor_get_products( WP_REST_Request $request ): WP_REST_Response {
	$page     = max( 1, absint( $request->get_param( 'page' ) ?: 1 ) );
	$per_page = max( 1, min( 50, absint( $request->get_param( 'per_page' ) ?: 20 ) ) );
	$results  = wc_get_products( array(
		'author'   => get_current_user_id(),
		'limit'    => $per_page,
		'page'     => $page,
		'paginate' => true,
	) );
	$items = array();
	foreach ( $results->products as $p ) {
		$items[] = worgcart_serialize_product( $p, true );
	}
	return new WP_REST_Response( array(
		'items'       => $items,
		'page'        => $page,
		'per_page'    => $per_page,
		'total'       => (int) $results->total,
		'total_pages' => (int) $results->max_num_pages,
	), 200 );
}

function worgcart_vendor_create_product( WP_REST_Request $request ): WP_REST_Response|WP_Error {
	$product = new WC_Product_Simple();
	$product->set_name( sanitize_text_field( (string) $request->get_param( 'name' ) ) );
	$product->set_regular_price( wc_format_decimal( (string) $request->get_param( 'regular_price' ) ) );
	if ( $request->get_param( 'sale_price' ) !== null ) {
		$product->set_sale_price( wc_format_decimal( (string) $request->get_param( 'sale_price' ) ) );
	}
	$product->set_description( wp_kses_post( (string) $request->get_param( 'description' ) ) );
	$stock = sanitize_key( (string) ( $request->get_param( 'stock_status' ) ?: 'instock' ) );
	$product->set_stock_status( in_array( $stock, array( 'instock', 'outofstock', 'onbackorder' ), true ) ? $stock : 'instock' );
	$product->set_category_ids( array_map( 'absint', (array) $request->get_param( 'category_ids' ) ) );
	$product->set_status( 'publish' );
	$pid = $product->save();
	if ( ! $pid ) {
		return new WP_Error( 'worgcart_create_failed', 'Could not create product.', array( 'status' => 500 ) );
	}
	wp_update_post( array( 'ID' => $pid, 'post_author' => get_current_user_id() ) );
	return new WP_REST_Response( worgcart_serialize_product( wc_get_product( $pid ), true ), 201 );
}

function worgcart_assert_vendor_product_owner( int $product_id ): WC_Product|WP_Error {
	$product = wc_get_product( $product_id );
	if ( ! $product ) {
		return new WP_Error( 'worgcart_not_found', 'Product not found.', array( 'status' => 404 ) );
	}
	$author_id = (int) get_post_field( 'post_author', $product_id );
	if ( $author_id !== get_current_user_id() && ! worgcart_user_has_any_role( array( 'administrator', 'shop_manager' ) ) ) {
		return new WP_Error( 'worgcart_forbidden', 'You do not own this product.', array( 'status' => 403 ) );
	}
	return $product;
}

function worgcart_vendor_update_product( WP_REST_Request $request ): WP_REST_Response|WP_Error {
	$product = worgcart_assert_vendor_product_owner( absint( $request['id'] ) );
	if ( is_wp_error( $product ) ) {
		return $product;
	}
	if ( $request->has_param( 'name' ) ) {
		$product->set_name( sanitize_text_field( (string) $request->get_param( 'name' ) ) );
	}
	if ( $request->has_param( 'regular_price' ) ) {
		$product->set_regular_price( wc_format_decimal( (string) $request->get_param( 'regular_price' ) ) );
	}
	if ( $request->has_param( 'sale_price' ) ) {
		$product->set_sale_price( wc_format_decimal( (string) $request->get_param( 'sale_price' ) ) );
	}
	if ( $request->has_param( 'description' ) ) {
		$product->set_description( wp_kses_post( (string) $request->get_param( 'description' ) ) );
	}
	if ( $request->has_param( 'stock_status' ) ) {
		$stock = sanitize_key( (string) $request->get_param( 'stock_status' ) );
		if ( in_array( $stock, array( 'instock', 'outofstock', 'onbackorder' ), true ) ) {
			$product->set_stock_status( $stock );
		}
	}
	$product->save();
	return new WP_REST_Response( worgcart_serialize_product( $product, true ), 200 );
}

function worgcart_vendor_delete_product( WP_REST_Request $request ): WP_REST_Response|WP_Error {
	$product = worgcart_assert_vendor_product_owner( absint( $request['id'] ) );
	if ( is_wp_error( $product ) ) {
		return $product;
	}
	$product->delete( false );
	return new WP_REST_Response( array( 'success' => true, 'message' => 'Product moved to trash.' ), 200 );
}

function worgcart_vendor_get_orders( WP_REST_Request $request ): WP_REST_Response {
	// Filter orders containing items authored by this vendor (override with Dokan/WCFM sub-order query if active).
	$vendor_id = get_current_user_id();
	$orders    = wc_get_orders( array( 'limit' => 50, 'orderby' => 'date', 'order' => 'DESC' ) );
	$items     = array();
	foreach ( $orders as $order ) {
		if ( ! $order instanceof WC_Order ) {
			continue;
		}
		$serialized = worgcart_serialize_order( $order );
		$vendor_lines = array_values( array_filter(
			$serialized['line_items'],
			fn( $l ) => (int) ( $l['vendor_id'] ?? 0 ) === $vendor_id
		) );
		if ( ! empty( $vendor_lines ) ) {
			$serialized['line_items'] = $vendor_lines;
			$items[] = $serialized;
		}
	}
	return new WP_REST_Response( array(
		'items'       => $items,
		'page'        => 1,
		'per_page'    => 50,
		'total'       => count( $items ),
		'total_pages' => 1,
	), 200 );
}

function worgcart_vendor_update_fulfillment( WP_REST_Request $request ): WP_REST_Response|WP_Error {
	$order = wc_get_order( absint( $request['id'] ) );
	if ( ! $order instanceof WC_Order ) {
		return new WP_Error( 'worgcart_not_found', 'Order not found.', array( 'status' => 404 ) );
	}
	$vendor_id = get_current_user_id();
	$owns_line = false;
	foreach ( $order->get_items() as $item ) {
		if ( $item instanceof WC_Order_Item_Product && (int) get_post_field( 'post_author', $item->get_product_id() ) === $vendor_id ) {
			$owns_line = true;
			break;
		}
	}
	if ( ! $owns_line && ! worgcart_user_has_any_role( array( 'administrator', 'shop_manager' ) ) ) {
		return new WP_Error( 'worgcart_forbidden', 'You do not have fulfillment access for this order.', array( 'status' => 403 ) );
	}

	$courier  = sanitize_text_field( (string) $request->get_param( 'courier_name' ) );
	$tracking = sanitize_text_field( (string) $request->get_param( 'tracking_id' ) );
	$order->update_meta_data( '_worgcart_courier_name', $courier );
	$order->update_meta_data( '_worgcart_tracking_id', $tracking );
	$order->add_order_note( sprintf( 'Shipped via %s (Tracking: %s)', $courier, $tracking ), true );
	$order->save();

	return new WP_REST_Response( array( 'success' => true, 'message' => 'Fulfillment updated.' ), 200 );
}

function worgcart_vendor_get_payouts(): WP_REST_Response {
	$uid      = get_current_user_id();
	$settings = get_option( 'worgcart_store_settings', array() );
	return new WP_REST_Response( array(
		'available_balance'       => (float) get_user_meta( $uid, '_worgcart_vendor_balance', true ),
		'pending_balance'         => (float) get_user_meta( $uid, '_worgcart_vendor_pending', true ),
		'commission_rate_percent' => (float) ( $settings['default_vendor_commission_percent'] ?? 15.0 ),
		'ledger'                  => array(),
	), 200 );
}

/* ============================================================================
 * 11. Section F Handlers — Admin & Store Settings
 * ========================================================================== */

function worgcart_admin_dashboard(): WP_REST_Response {
	global $wpdb;
	$apps_table    = $wpdb->prefix . 'worgcart_applications';
	$refunds_table = $wpdb->prefix . 'worgcart_refunds';

	$pending_vendors = (int) $wpdb->get_var( "SELECT COUNT(*) FROM {$apps_table} WHERE type = 'vendor' AND status = 'pending'" );
	$pending_resellers = (int) $wpdb->get_var( "SELECT COUNT(*) FROM {$apps_table} WHERE type = 'reseller' AND status = 'pending'" );
	$open_refunds = (int) $wpdb->get_var( "SELECT COUNT(*) FROM {$refunds_table} WHERE status = 'pending'" );

	$orders    = wc_get_orders( array( 'limit' => 200 ) );
	$revenue   = 0.0;
	$by_status = array();
	foreach ( $orders as $o ) {
		if ( ! $o instanceof WC_Order ) {
			continue;
		}
		$st = $o->get_status();
		$by_status[ $st ] = ( $by_status[ $st ] ?? 0 ) + 1;
		if ( in_array( $st, array( 'processing', 'completed' ), true ) ) {
			$revenue += (float) $o->get_total();
		}
	}

	return new WP_REST_Response( array(
		'total_revenue'                 => round( $revenue, 2 ),
		'orders_by_status'              => (object) $by_status,
		'pending_vendor_applications'   => $pending_vendors,
		'pending_reseller_applications' => $pending_resellers,
		'open_refund_requests'          => $open_refunds,
	), 200 );
}

function worgcart_admin_list_applications( WP_REST_Request $request ): WP_REST_Response {
	global $wpdb;
	$table  = $wpdb->prefix . 'worgcart_applications';
	$type   = sanitize_key( (string) $request->get_param( 'type' ) );
	$status = sanitize_key( (string) ( $request->get_param( 'status' ) ?: 'pending' ) );

	if ( $type !== '' && in_array( $type, array( 'vendor', 'reseller' ), true ) ) {
		$rows = $wpdb->get_results(
			$wpdb->prepare( "SELECT * FROM {$table} WHERE type = %s AND status = %s ORDER BY submitted_at DESC LIMIT 100", $type, $status )
		);
	} else {
		$rows = $wpdb->get_results(
			$wpdb->prepare( "SELECT * FROM {$table} WHERE status = %s ORDER BY submitted_at DESC LIMIT 100", $status )
		);
	}

	$items = array();
	foreach ( (array) $rows as $r ) {
		$u = get_userdata( (int) $r->user_id );
		$items[] = array(
			'id'            => (string) $r->id,
			'type'          => (string) $r->type,
			'user_id'       => (int) $r->user_id,
			'display_name'  => $u ? (string) $u->display_name : '',
			'email'         => $u ? (string) $u->user_email : '',
			'business_name' => (string) $r->business_name,
			'status'        => (string) $r->status,
			'submitted_at'  => (string) $r->submitted_at,
		);
	}

	return new WP_REST_Response( array(
		'items'       => $items,
		'page'        => 1,
		'per_page'    => 100,
		'total'       => count( $items ),
		'total_pages' => 1,
	), 200 );
}

function worgcart_admin_decide_application( WP_REST_Request $request ): WP_REST_Response|WP_Error {
	global $wpdb;
	$table    = $wpdb->prefix . 'worgcart_applications';
	$id       = sanitize_text_field( (string) $request['id'] );
	$decision = sanitize_key( (string) $request->get_param( 'decision' ) );
	$reason   = sanitize_text_field( (string) $request->get_param( 'reason' ) );

	if ( ! in_array( $decision, array( 'approve', 'reject' ), true ) ) {
		return new WP_Error( 'worgcart_invalid_decision', 'Decision must be approve or reject.', array( 'status' => 400 ) );
	}

	$app = $wpdb->get_row( $wpdb->prepare( "SELECT * FROM {$table} WHERE id = %s LIMIT 1", $id ) );
	if ( ! $app ) {
		return new WP_Error( 'worgcart_not_found', 'Application not found.', array( 'status' => 404 ) );
	}

	$new_status = $decision === 'approve' ? 'approved' : 'rejected';
	$wpdb->update(
		$table,
		array(
			'status'     => $new_status,
			'reason'     => $reason ?: null,
			'decided_at' => gmdate( 'Y-m-d H:i:s' ),
			'decided_by' => get_current_user_id(),
		),
		array( 'id' => $id ),
		array( '%s', '%s', '%s', '%d' ),
		array( '%s' )
	);

	$user = get_userdata( (int) $app->user_id );
	if ( $user && $decision === 'approve' ) {
		if ( $app->type === 'vendor' ) {
			$user->remove_role( 'vendor_pending' );
			$user->add_role( 'vendor' );
			update_user_meta( $user->ID, '_worgcart_vendor_id', $user->ID );
			update_user_meta( $user->ID, '_worgcart_store_name', $app->business_name );
			update_user_meta( $user->ID, '_worgcart_store_slug', sanitize_title( $app->business_name ) );
		} elseif ( $app->type === 'reseller' ) {
			$user->remove_role( 'reseller_pending' );
			$user->add_role( 'reseller' );
			update_user_meta( $user->ID, '_worgcart_reseller_id', 'RSL-' . $user->ID );
		}
		// Force JWT refresh so new role takes effect on next call.
		worgcart_bump_token_version( $user->ID );
	}

	return new WP_REST_Response( array( 'success' => true, 'message' => "Application {$new_status}." ), 200 );
}

function worgcart_admin_list_refunds( WP_REST_Request $request ): WP_REST_Response {
	global $wpdb;
	$table  = $wpdb->prefix . 'worgcart_refunds';
	$status = sanitize_key( (string) ( $request->get_param( 'status' ) ?: 'pending' ) );
	$rows   = $wpdb->get_results(
		$wpdb->prepare( "SELECT * FROM {$table} WHERE status = %s ORDER BY created_at DESC LIMIT 100", $status )
	);
	$items = array();
	foreach ( (array) $rows as $r ) {
		$items[] = array(
			'id'               => (string) $r->id,
			'order_id'         => (int) $r->order_id,
			'reason'           => (string) $r->reason,
			'status'           => (string) $r->status,
			'requested_amount' => (float) $r->requested_amount,
			'created_at'       => (string) $r->created_at,
		);
	}
	return new WP_REST_Response( array(
		'items'       => $items,
		'page'        => 1,
		'per_page'    => 100,
		'total'       => count( $items ),
		'total_pages' => 1,
	), 200 );
}

function worgcart_admin_decide_refund( WP_REST_Request $request ): WP_REST_Response|WP_Error {
	global $wpdb;
	$table    = $wpdb->prefix . 'worgcart_refunds';
	$id       = sanitize_text_field( (string) $request['id'] );
	$decision = sanitize_key( (string) $request->get_param( 'decision' ) );
	$reason   = sanitize_text_field( (string) $request->get_param( 'reason' ) );
	if ( ! in_array( $decision, array( 'approve', 'reject' ), true ) ) {
		return new WP_Error( 'worgcart_invalid_decision', 'Decision must be approve or reject.', array( 'status' => 400 ) );
	}
	$ref = $wpdb->get_row( $wpdb->prepare( "SELECT * FROM {$table} WHERE id = %s LIMIT 1", $id ) );
	if ( ! $ref ) {
		return new WP_Error( 'worgcart_not_found', 'Refund request not found.', array( 'status' => 404 ) );
	}
	$new_status = $decision === 'approve' ? 'approved' : 'rejected';
	$wpdb->update(
		$table,
		array( 'status' => $new_status, 'decision_reason' => $reason ?: null ),
		array( 'id' => $id ),
		array( '%s', '%s' ),
		array( '%s' )
	);
	if ( $decision === 'approve' ) {
		wc_create_refund( array(
			'amount'   => (float) $ref->requested_amount,
			'reason'   => $ref->reason,
			'order_id' => (int) $ref->order_id,
		) );
	}
	return new WP_REST_Response( array( 'success' => true, 'message' => "Refund {$new_status}." ), 200 );
}

function worgcart_admin_get_store_settings(): WP_REST_Response {
	$s = get_option( 'worgcart_store_settings', array() );
	return new WP_REST_Response( array(
		'min_app_version'                   => (string) ( $s['min_app_version'] ?? '1.0.0' ),
		'maintenance_mode'                  => (bool) ( $s['maintenance_mode'] ?? false ),
		'default_vendor_commission_percent' => (float) ( $s['default_vendor_commission_percent'] ?? 15.0 ),
		'cod_enabled'                       => (bool) ( $s['cod_enabled'] ?? true ),
		'auto_approve_vendors'              => (bool) ( $s['auto_approve_vendors'] ?? false ),
		'auto_approve_resellers'            => (bool) ( $s['auto_approve_resellers'] ?? false ),
		'announcement_banner'               => isset( $s['announcement_banner'] ) ? (string) $s['announcement_banner'] : null,
	), 200 );
}

function worgcart_admin_update_store_settings( WP_REST_Request $request ): WP_REST_Response {
	$current = get_option( 'worgcart_store_settings', array() );
	$updated = array(
		'min_app_version'                   => sanitize_text_field( (string) ( $request->get_param( 'min_app_version' ) ?? ( $current['min_app_version'] ?? '1.0.0' ) ) ),
		'maintenance_mode'                  => $request->has_param( 'maintenance_mode' ) ? (bool) $request->get_param( 'maintenance_mode' ) : (bool) ( $current['maintenance_mode'] ?? false ),
		'default_vendor_commission_percent' => max( 0.0, min( 90.0, (float) ( $request->get_param( 'default_vendor_commission_percent' ) ?? ( $current['default_vendor_commission_percent'] ?? 15.0 ) ) ) ),
		'cod_enabled'                       => $request->has_param( 'cod_enabled' ) ? (bool) $request->get_param( 'cod_enabled' ) : (bool) ( $current['cod_enabled'] ?? true ),
		'auto_approve_vendors'              => $request->has_param( 'auto_approve_vendors' ) ? (bool) $request->get_param( 'auto_approve_vendors' ) : (bool) ( $current['auto_approve_vendors'] ?? false ),
		'auto_approve_resellers'            => $request->has_param( 'auto_approve_resellers' ) ? (bool) $request->get_param( 'auto_approve_resellers' ) : (bool) ( $current['auto_approve_resellers'] ?? false ),
		'announcement_banner'               => $request->has_param( 'announcement_banner' ) ? sanitize_text_field( (string) $request->get_param( 'announcement_banner' ) ) : ( $current['announcement_banner'] ?? null ),
	);
	update_option( 'worgcart_store_settings', $updated );
	return worgcart_admin_get_store_settings();
}
