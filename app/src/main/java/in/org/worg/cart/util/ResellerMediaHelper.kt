package `in`.org.worg.cart.util

import android.app.DownloadManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.widget.Toast
import androidx.core.content.FileProvider
import `in`.org.worg.cart.data.model.WooProduct
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.max
import kotlin.math.roundToInt

object ResellerMediaHelper {

    const val SHARED_IMAGES_DIR = "shared_images"
    const val ONE_HOUR_MILLIS = 60L * 60L * 1000L
    const val MAX_IMAGE_DIMENSION_PX = 1600
    const val JPEG_QUALITY = 92

    const val PKG_WHATSAPP = "com.whatsapp"
    const val PKG_WHATSAPP_BUSINESS = "com.whatsapp.w4b"
    const val PKG_INSTAGRAM = "com.instagram.android"

    enum class ShareTarget {
        WHATSAPP,
        WHATSAPP_BUSINESS,
        INSTAGRAM,
        CHOOSER
    }

    data class ShareImagesResult(
        val totalRequested: Int,
        val uris: List<Uri>,
        val failedCount: Int,
        val files: List<File>,
        val note: String? = null
    ) {
        val sharedCount: Int get() = uris.size
    }

    private val upiRegex = Regex("^[a-zA-Z0-9.\\-_]{2,256}@[a-zA-Z]{2,64}$")
    private val ifscRegex = Regex("^[A-Z]{4}0[A-Z0-9]{6}$")
    private val bankAccountRegex = Regex("^[0-9]{9,18}$")

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(18, TimeUnit.SECONDS)
            .writeTimeout(12, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()
    }

    /**
     * Validates Indian UPI IDs such as `name@okaxis`, `shop.in@ybl`.
     */
    fun isValidUpiId(raw: String): Boolean = upiRegex.matches(raw.trim())

    /**
     * Validates Indian Bank IFSC codes (11 chars, 5th char must be '0').
     */
    fun isValidIfsc(raw: String): Boolean = ifscRegex.matches(raw.trim().uppercase())

    /**
     * Validates Indian bank account numbers (9 to 18 digits).
     */
    fun isValidBankAccount(raw: String): Boolean = bankAccountRegex.matches(raw.filter { it.isDigit() })

    /**
     * Computes net reseller profit per unit from wholesale/reseller price and customer selling price.
     */
    fun calculateResellerMargin(resellerPrice: Double, customerPrice: Double): Double {
        return (customerPrice - resellerPrice).coerceAtLeast(0.0)
    }

    /**
     * Validates that a reseller's final customer price is never below the reseller/wholesale cost.
     * Returns null when valid, or a friendly error message when invalid.
     */
    fun validateResellerPrice(resellerPrice: Double, customerPrice: Double): String? {
        return when {
            customerPrice.isNaN() || customerPrice <= 0.0 -> "Enter a valid selling price"
            customerPrice < resellerPrice -> "Selling price cannot be below ${formatInr(resellerPrice)}"
            else -> null
        }
    }

    /**
     * Computes order-level customer collect price from order total plus a quick margin chip.
     */
    fun applyQuickMarginChip(orderTotal: Double, chipAmount: Int): Double {
        return (orderTotal + chipAmount).coerceAtLeast(orderTotal)
    }

    /**
     * Computes net order-level reseller margin (profit) from order cost total and customer collect total.
     */
    fun calculateOrderResellerMargin(orderTotal: Double, customerCollectTotal: Double): Double {
        return (customerCollectTotal - orderTotal).coerceAtLeast(0.0)
    }

    /**
     * Validates the reseller's "Cash to Collect from Customer (₹)" input against the order cost total.
     * Returns null when valid, or an inline error message when invalid.
     */
    fun validateCustomerCollectTotal(orderTotal: Double, customerCollectTotal: Double?): String? {
        return when {
            customerCollectTotal == null || customerCollectTotal.isNaN() || customerCollectTotal <= 0.0 ->
                "Enter the cash amount to collect from customer"
            customerCollectTotal < orderTotal - 0.001 ->
                "Amount cannot be less than your order total (${formatInr(orderTotal)})"
            else -> null
        }
    }

    /**
     * Singular/plural formatter for bag & price-detail counts ("1 item" vs "2 items").
     */
    fun formatItemCountLabel(count: Int): String = if (count == 1) "1 item" else "$count items"

    /**
     * Collects featured image, every gallery image, and every unique variation image URL
     * in order, deduplicated, skipping blank or non-http(s) URLs.
     */
    fun collectAllProductImageUrls(
        product: WooProduct,
        extraVariationImageUrls: List<String> = emptyList()
    ): List<String> {
        val ordered = LinkedHashSet<String>()
        fun addIfValid(raw: String?) {
            val clean = raw?.trim().orEmpty()
            if (clean.startsWith("http://", ignoreCase = true) || clean.startsWith("https://", ignoreCase = true)) {
                ordered.add(clean)
            }
        }
        addIfValid(product.featuredImageUrl)
        product.images.forEach { addIfValid(it.src) }
        product.variationImageUrls.forEach { addIfValid(it) }
        extraVariationImageUrls.forEach { addIfValid(it) }
        return ordered.toList()
    }

    /**
     * Formats a subtle user-facing status note when some or all images fail to download.
     * Returns null when every requested image succeeded.
     */
    fun buildPartialShareNote(sharedCount: Int, totalCount: Int): String? {
        if (totalCount <= 0) return "No product images available — shared caption only"
        val failed = (totalCount - sharedCount).coerceAtLeast(0)
        return when {
            failed == 0 -> null
            sharedCount == 0 -> "Couldn't download images — caption copied & shared"
            else -> "Shared $sharedCount of $totalCount images — $failed failed"
        }
    }

    /**
     * Deletes temp JPEG files inside `cacheDir/shared_images/` older than [maxAgeMillis] (default 1 hour).
     */
    fun cleanupOldSharedImages(cacheDir: File, maxAgeMillis: Long = ONE_HOUR_MILLIS): Int {
        val dir = File(cacheDir, SHARED_IMAGES_DIR)
        if (!dir.exists() || !dir.isDirectory) return 0
        val cutoff = System.currentTimeMillis() - maxAgeMillis
        var deleted = 0
        dir.listFiles()?.forEach { file ->
            if (file.isFile && file.lastModified() < cutoff) {
                if (runCatching { file.delete() }.getOrDefault(false)) {
                    deleted++
                }
            }
        }
        return deleted
    }

    /**
     * Pure-Kotlin HTML stripper that preserves bullet/paragraph readability across Android and JVM unit tests.
     */
    fun stripHtmlClean(raw: String): String {
        if (raw.isBlank()) return ""
        return raw
            .replace(Regex("(?is)<(script|style)[^>]*>.*?</\\1>"), " ")
            .replace(Regex("(?i)<br\\s*/?>"), "\n")
            .replace(Regex("(?i)</(p|div|h[1-6]|tr)>"), "\n")
            .replace(Regex("(?i)<li[^>]*>"), "• ")
            .replace(Regex("(?i)</li>"), "\n")
            .replace(Regex("<[^>]*>"), "")
            .replace("&amp;", "&")
            .replace("&quot;", "\"")
            .replace("&#039;", "'")
            .replace("&#39;", "'")
            .replace("&#8217;", "'")
            .replace("&#8211;", "-")
            .replace("&#8212;", "—")
            .replace("&nbsp;", " ")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .lines()
            .map { it.replace(Regex("[ \\t]+"), " ").trim() }
            .filter { it.isNotEmpty() }
            .joinToString("\n")
    }

    /**
     * Downloads a single URL using OkHttp with 1 automatic retry on failure.
     */
    private fun downloadImageBytesWithRetry(url: String): ByteArray? {
        repeat(2) { attempt ->
            try {
                val request = Request.Builder()
                    .url(url)
                    .header("Accept", "image/jpeg,image/png,image/webp,image/*;q=0.8")
                    .header("User-Agent", "WORGCART-Android/1.0")
                    .build()
                httpClient.newCall(request).execute().use { response ->
                    if (response.isSuccessful) {
                        val bytes = response.body?.bytes()
                        if (bytes != null && bytes.isNotEmpty()) {
                            return bytes
                        }
                    }
                }
            } catch (_: Exception) {
                if (attempt == 1) return null
            }
        }
        return null
    }

    /**
     * Decodes JPEG/PNG/WebP/AVIF bytes into a capped Bitmap (max dimension [MAX_IMAGE_DIMENSION_PX])
     * and composites any transparency onto a solid white background.
     */
    private fun decodeAndNormalizeBitmap(bytes: ByteArray): Bitmap? {
        val rawBitmap: Bitmap = try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
            if (bounds.outWidth > 0 && bounds.outHeight > 0) {
                val sampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, MAX_IMAGE_DIMENSION_PX)
                val decodeOpts = BitmapFactory.Options().apply {
                    inSampleSize = sampleSize
                    inPreferredConfig = Bitmap.Config.ARGB_8888
                }
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decodeOpts)
            } else {
                decodeWithImageDecoder(bytes)
            }
        } catch (_: Throwable) {
            decodeWithImageDecoder(bytes)
        } ?: return null

        val scaledBitmap = scaleDownIfNeeded(rawBitmap, MAX_IMAGE_DIMENSION_PX)
        val whiteBgBitmap = try {
            Bitmap.createBitmap(scaledBitmap.width, scaledBitmap.height, Bitmap.Config.ARGB_8888).also { out ->
                val canvas = Canvas(out)
                canvas.drawColor(Color.WHITE)
                canvas.drawBitmap(scaledBitmap, 0f, 0f, null)
            }
        } catch (_: OutOfMemoryError) {
            if (scaledBitmap !== rawBitmap) rawBitmap.recycle()
            return scaledBitmap
        }

        if (scaledBitmap !== rawBitmap) rawBitmap.recycle()
        if (whiteBgBitmap !== scaledBitmap) scaledBitmap.recycle()
        return whiteBgBitmap
    }

    private fun decodeWithImageDecoder(bytes: ByteArray): Bitmap? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return null
        return try {
            val source = ImageDecoder.createSource(ByteBuffer.wrap(bytes))
            ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                val maxDim = max(info.size.width, info.size.height)
                if (maxDim > MAX_IMAGE_DIMENSION_PX) {
                    val ratio = MAX_IMAGE_DIMENSION_PX.toFloat() / maxDim.toFloat()
                    decoder.setTargetSize(
                        (info.size.width * ratio).roundToInt().coerceAtLeast(1),
                        (info.size.height * ratio).roundToInt().coerceAtLeast(1)
                    )
                }
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            }
        } catch (_: Throwable) {
            null
        }
    }

    private fun calculateInSampleSize(width: Int, height: Int, maxDim: Int): Int {
        var inSampleSize = 1
        while ((width / inSampleSize) > maxDim * 2 || (height / inSampleSize) > maxDim * 2) {
            inSampleSize *= 2
        }
        return inSampleSize
    }

    private fun scaleDownIfNeeded(bitmap: Bitmap, maxDim: Int): Bitmap {
        val largest = max(bitmap.width, bitmap.height)
        if (largest <= maxDim) return bitmap
        val ratio = maxDim.toFloat() / largest.toFloat()
        val targetW = (bitmap.width * ratio).roundToInt().coerceAtLeast(1)
        val targetH = (bitmap.height * ratio).roundToInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
    }

    /**
     * Downloads all supplied image URLs concurrently on [Dispatchers.IO], normalizes them to JPEG
     * (quality 92, white background, max 1600px) under `cacheDir/shared_images/`, cleans files older
     * than 1 hour, and returns FileProvider content URIs.
     */
    suspend fun downloadAndNormalizeImages(
        context: Context,
        imageUrls: List<String>,
        productTitle: String,
        productSku: String? = null,
        onProgress: (completed: Int, total: Int) -> Unit = { _, _ -> }
    ): ShareImagesResult = withContext(Dispatchers.IO) {
        cleanupOldSharedImages(context.cacheDir)

        val uniqueUrls = imageUrls.map { it.trim() }
            .filter { it.startsWith("http://", ignoreCase = true) || it.startsWith("https://", ignoreCase = true) }
            .distinct()

        if (uniqueUrls.isEmpty()) {
            return@withContext ShareImagesResult(
                totalRequested = 0,
                uris = emptyList(),
                failedCount = 0,
                files = emptyList(),
                note = buildPartialShareNote(0, 0)
            )
        }

        val shareDir = File(context.cacheDir, SHARED_IMAGES_DIR).apply { mkdirs() }
        val safeBase = buildSafeImageFilePrefix(productSku = productSku, productTitle = productTitle)
        val authority = "${context.packageName}.fileprovider"
        val semaphore = Semaphore(permits = 4)
        val completedCount = AtomicInteger(0)

        val indexedFiles: List<Pair<Int, File?>> = coroutineScope {
            uniqueUrls.mapIndexed { index, url ->
                async {
                    val savedFile = semaphore.withPermit {
                        val bytes = downloadImageBytesWithRetry(url)
                        val bitmap = bytes?.let { decodeAndNormalizeBitmap(it) }
                        if (bitmap != null) {
                            val file = File(shareDir, "$safeBase-${index + 1}.jpg")
                            val ok = try {
                                FileOutputStream(file).use { out ->
                                    bitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)
                                }
                            } catch (_: Exception) {
                                false
                            } finally {
                                bitmap.recycle()
                            }
                            if (ok && file.exists() && file.length() > 0L) file else {
                                runCatching { file.delete() }
                                null
                            }
                        } else {
                            null
                        }
                    }
                    val done = completedCount.incrementAndGet()
                    withContext(Dispatchers.Main) {
                        onProgress(done, uniqueUrls.size)
                    }
                    index to savedFile
                }
            }.awaitAll()
        }

        val files = indexedFiles.sortedBy { it.first }.mapNotNull { it.second }
        val uris = files.mapNotNull { file ->
            runCatching { FileProvider.getUriForFile(context, authority, file) }.getOrNull()
        }
        val failedCount = (uniqueUrls.size - uris.size).coerceAtLeast(0)
        ShareImagesResult(
            totalRequested = uniqueUrls.size,
            uris = uris,
            failedCount = failedCount,
            files = files,
            note = buildPartialShareNote(uris.size, uniqueUrls.size)
        )
    }

    /**
     * Shares ALL unique product images (featured + gallery + variations) as normalized JPEGs via
     * FileProvider to WhatsApp, WhatsApp Business, or the Android Share Sheet.
     * Automatically copies the clean white-label caption to the clipboard beforehand.
     */
    suspend fun shareAllProductImages(
        context: Context,
        product: WooProduct,
        customSellingPrice: Double? = null,
        hideBrandAndWholesale: Boolean = true,
        target: ShareTarget = ShareTarget.WHATSAPP,
        extraVariationImageUrls: List<String> = emptyList(),
        onProgress: (completed: Int, total: Int) -> Unit = { _, _ -> }
    ): ShareImagesResult {
        val caption = generateCustomerShareCaption(
            product = product,
            customSellingPrice = customSellingPrice,
            hideBrandAndWholesale = hideBrandAndWholesale
        )

        // Automatically copy clean white-label description so resellers can paste into WhatsApp/Instagram
        withContext(Dispatchers.Main) {
            copyToClipboard(context, caption, toastMessage = "", showToast = false)
        }

        val allUrls = collectAllProductImageUrls(product, extraVariationImageUrls)
        val result = downloadAndNormalizeImages(
            context = context,
            imageUrls = allUrls,
            productTitle = product.cleanName,
            productSku = product.sku,
            onProgress = onProgress
        )

        withContext(Dispatchers.Main) {
            launchMultiImageShareIntent(context = context, caption = caption, uris = result.uris, target = target)
            val feedbackToast = buildString {
                if (result.note != null) {
                    append(result.note)
                } else if (result.sharedCount > 0) {
                    append("Sharing all ${result.sharedCount} photo(s) • caption copied!")
                } else {
                    append("Caption copied & ready to share!")
                }
            }
            Toast.makeText(context, feedbackToast, Toast.LENGTH_LONG).show()
        }

        return result
    }

    /**
     * Shares only the user-selected image URLs with the user's (optionally edited) caption,
     * copying the caption to Clipboard first and granting read URI permissions via both Intent flags
     * and ClipData for Android 12+ compatibility.
     */
    suspend fun shareSelectedProductImages(
        context: Context,
        selectedUrls: List<String>,
        caption: String,
        productTitle: String,
        productSku: String? = null,
        target: ShareTarget = ShareTarget.WHATSAPP,
        onProgress: (completed: Int, total: Int) -> Unit = { _, _ -> }
    ): ShareImagesResult {
        val clipboardToast = when (target) {
            ShareTarget.WHATSAPP, ShareTarget.WHATSAPP_BUSINESS -> "Caption copied — paste in WhatsApp!"
            ShareTarget.INSTAGRAM -> "Caption copied — paste in Instagram!"
            ShareTarget.CHOOSER -> "Caption copied!"
        }
        withContext(Dispatchers.Main) {
            copyToClipboard(context, caption, toastMessage = clipboardToast, showToast = true)
        }

        val result = downloadAndNormalizeImages(
            context = context,
            imageUrls = selectedUrls,
            productTitle = productTitle,
            productSku = productSku,
            onProgress = onProgress
        )

        withContext(Dispatchers.Main) {
            launchMultiImageShareIntent(context = context, caption = caption, uris = result.uris, target = target)
            if (result.note != null) {
                Toast.makeText(context, result.note, Toast.LENGTH_LONG).show()
            }
        }
        return result
    }

    internal fun buildSafeImageFilePrefix(productSku: String?, productTitle: String): String {
        val cleanedSku = productSku?.trim().orEmpty()
            .replace(Regex("[^a-zA-Z0-9_-]"), "-")
            .replace(Regex("-+"), "-")
            .trim('-')
            .take(24)
        if (cleanedSku.isNotBlank()) return cleanedSku
        return productTitle.trim()
            .replace(Regex("[^a-zA-Z0-9]+"), "_")
            .trim('_')
            .take(20)
            .ifBlank { "product" }
    }

    private fun launchMultiImageShareIntent(
        context: Context,
        caption: String,
        uris: List<Uri>,
        target: ShareTarget
    ) {
        val baseIntent = if (uris.size > 1) {
            Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                type = "image/jpeg"
                putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(uris))
                putExtra(Intent.EXTRA_TEXT, caption)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                clipData = ClipData.newUri(context.contentResolver, "product_images", uris.first()).also { clip ->
                    uris.drop(1).forEach { uri -> clip.addItem(ClipData.Item(uri)) }
                }
            }
        } else if (uris.size == 1) {
            Intent(Intent.ACTION_SEND).apply {
                type = "image/jpeg"
                putExtra(Intent.EXTRA_STREAM, uris.first())
                putExtra(Intent.EXTRA_TEXT, caption)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                clipData = ClipData.newUri(context.contentResolver, "product_image", uris.first())
            }
        } else {
            Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, caption)
            }
        }

        val packageOrder = when (target) {
            ShareTarget.WHATSAPP -> listOf(PKG_WHATSAPP, PKG_WHATSAPP_BUSINESS)
            ShareTarget.WHATSAPP_BUSINESS -> listOf(PKG_WHATSAPP_BUSINESS, PKG_WHATSAPP)
            ShareTarget.INSTAGRAM -> listOf(PKG_INSTAGRAM)
            ShareTarget.CHOOSER -> emptyList()
        }

        for (pkg in packageOrder) {
            val targeted = Intent(baseIntent).apply { setPackage(pkg) }
            try {
                context.startActivity(targeted)
                return
            } catch (_: Exception) {
                // Try next package or fall back to chooser
            }
        }

        try {
            val chooser = Intent.createChooser(baseIntent, "Share ${uris.size.takeIf { it > 0 } ?: ""} product photo(s) via".trim())
                .apply { addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            context.startActivity(chooser)
        } catch (e: Exception) {
            Toast.makeText(context, "Unable to open share sheet: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    /**
     * Downloads a single image via Android DownloadManager to external Downloads directory.
     */
    fun downloadSingleImage(context: Context, imageUrl: String, productTitle: String): Boolean {
        return try {
            val uri = Uri.parse(imageUrl)
            val cleanTitle = productTitle.take(20).replace(Regex("[^a-zA-Z0-9]"), "_")
            val fileName = "WORGCART_${cleanTitle}_${System.currentTimeMillis()}.jpg"

            val request = DownloadManager.Request(uri).apply {
                setTitle("Downloading Photo: $productTitle")
                setDescription("Saving product photo for reselling")
                setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, fileName)
                setAllowedOverMetered(true)
                setAllowedOverRoaming(true)
            }

            val manager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
            manager.enqueue(request)
            Toast.makeText(context, "Downloading photo to Downloads folder...", Toast.LENGTH_SHORT).show()
            true
        } catch (e: Exception) {
            Toast.makeText(context, "Could not start download: ${e.message}", Toast.LENGTH_LONG).show()
            false
        }
    }

    /**
     * Saves ALL unique product images (featured + gallery + variations) directly to device
     * Photos/Gallery as clean JPEGs using zero-permission MediaStore on Android 10+ (API 29+),
     * falling back to DownloadManager on older versions.
     */
    suspend fun saveImagesToGallery(
        context: Context,
        product: WooProduct,
        extraVariationImageUrls: List<String> = emptyList(),
        selectedUrls: List<String>? = null,
        onProgress: (completed: Int, total: Int) -> Unit = { _, _ -> }
    ): Int = withContext(Dispatchers.IO) {
        val targetUrls = (selectedUrls ?: collectAllProductImageUrls(product, extraVariationImageUrls))
            .map { it.trim() }
            .filter { it.startsWith("http://", ignoreCase = true) || it.startsWith("https://", ignoreCase = true) }
            .distinct()
        if (targetUrls.isEmpty()) return@withContext 0

        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            return@withContext withContext(Dispatchers.Main) {
                downloadAllGalleryImages(context, product)
            }
        }

        val normalized = downloadAndNormalizeImages(
            context = context,
            imageUrls = targetUrls,
            productTitle = product.cleanName,
            productSku = product.sku,
            onProgress = onProgress
        )

        val resolver = context.contentResolver
        val safeFolder = buildSafeImageFilePrefix(productSku = null, productTitle = product.cleanName)
        val safePrefix = buildSafeImageFilePrefix(productSku = product.sku, productTitle = product.cleanName)
        var savedCount = 0

        normalized.files.forEachIndexed { index, file ->
            var insertedUri: Uri? = null
            try {
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, "$safePrefix-${index + 1}-${System.currentTimeMillis()}.jpg")
                    put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/WORGCART/$safeFolder")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
                insertedUri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                if (insertedUri != null) {
                    resolver.openOutputStream(insertedUri)?.use { out ->
                        file.inputStream().use { input -> input.copyTo(out) }
                    }
                    values.clear()
                    values.put(MediaStore.Images.Media.IS_PENDING, 0)
                    resolver.update(insertedUri, values, null, null)
                    savedCount++
                }
            } catch (_: Exception) {
                if (insertedUri != null) {
                    runCatching { resolver.delete(insertedUri, null, null) }
                }
            }
        }
        savedCount
    }

    /**
     * Downloads all unique images of the product via DownloadManager (legacy API < 29 fallback).
     */
    fun downloadAllGalleryImages(context: Context, product: WooProduct): Int {
        val urls = collectAllProductImageUrls(product)
        if (urls.isEmpty()) {
            Toast.makeText(context, "No media images available for this product", Toast.LENGTH_SHORT).show()
            return 0
        }

        var count = 0
        val manager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        val cleanTitle = product.cleanName.take(15).replace(Regex("[^a-zA-Z0-9]"), "_")

        urls.forEachIndexed { index, url ->
            try {
                val uri = Uri.parse(url)
                val fileName = "CATALOG_${cleanTitle}_img${index + 1}_${System.currentTimeMillis()}.jpg"
                val request = DownloadManager.Request(uri).apply {
                    setTitle("${product.cleanName} (Photo ${index + 1}/${urls.size})")
                    setDescription("Saved product photo")
                    setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                    setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, fileName)
                    setAllowedOverMetered(true)
                    setAllowedOverRoaming(true)
                }
                manager.enqueue(request)
                count++
            } catch (_: Exception) {}
        }

        Toast.makeText(context, "Saving $count product photo(s)...", Toast.LENGTH_SHORT).show()
        return count
    }

    /**
     * Legacy formatted description retained for existing callers/tests.
     */
    fun generateResellerDescription(product: WooProduct): String {
        val category = product.categories.firstOrNull()?.cleanName ?: "Fashion Collection"
        val sizes = product.attributes.find { it.name.contains("Size", ignoreCase = true) }?.options?.joinToString(", ")
            ?: "Standard Free Size"
        val colors = product.attributes.find { it.name.contains("Color", ignoreCase = true) }?.options?.joinToString(", ")
            ?: "Same as picture"
        val cleanDesc = stripHtmlClean(product.description.ifBlank { product.shortDescription }).take(240).ifBlank {
            "Premium handcrafted quality product with genuine materials and long-lasting durability."
        }

        return """
🛍️ *${product.cleanName}*
━━━━━━━━━━━━━━━━━━━━
✨ *Category:* $category
📏 *Available Sizes:* $sizes
🎨 *Color/Variants:* $colors
🧵 *Product Details:*
$cleanDesc

🌟 *Why Customers Love It:*
✔️ 100% Premium Quality Guaranteed
✔️ Fast All-India Doorstep Delivery 🚚
✔️ Cash on Delivery (COD) Available 💵
✔️ 7 Days Easy Return & Replacement Guarantee 🔄
✔️ Safe Sanitized Packaging

📩 *Send message with your size to order now!*
━━━━━━━━━━━━━━━━━━━━
#WORGCART #Reseller #OnlineShopping #TrendingFashion #BestQuality
        """.trimIndent()
    }

    /**
     * Clean, white-label-safe customer share caption (HTML-stripped, specs/sizes/colors, SKU code,
     * and optional custom selling price). When [hideBrandAndWholesale] is true (default), strictly
     * omits WORGCART/supplier brand names and never includes wholesale/reseller cost prices.
     */
    fun generateCustomerShareCaption(
        product: WooProduct,
        customSellingPrice: Double? = null,
        hideBrandAndWholesale: Boolean = true
    ): String {
        val category = product.categories.firstOrNull()?.cleanName ?: "Collection"
        val sizes = product.attributes.find { it.name.contains("Size", ignoreCase = true) }?.options?.joinToString(", ")
            ?: "Free Size"
        val colors = product.attributes.find { it.name.contains("Color", ignoreCase = true) }?.options?.joinToString(", ")
            ?: "As shown in photo"
        val fabric = product.attributes.find {
            it.name.contains("Fabric", ignoreCase = true) || it.name.contains("Material", ignoreCase = true)
        }?.options?.joinToString(", ")

        val rawDesc = product.description.ifBlank { product.shortDescription }
        var cleanDesc = stripHtmlClean(rawDesc).take(320).ifBlank {
            "Premium quality finish designed for everyday comfort and lasting durability."
        }

        val wholesale = product.resellerPrice ?: product.price
        val skuText = if (hideBrandAndWholesale) {
            stripBrandAndWholesaleTokens(product.sku, product.vendorName, wholesale)
        } else {
            product.sku.trim()
        }

        if (hideBrandAndWholesale) {
            cleanDesc = stripBrandAndWholesaleTokens(cleanDesc, product.vendorName, wholesale)
        }

        val specs = buildString {
            if (skuText.isNotBlank()) appendLine("• Code / SKU: $skuText")
            appendLine("• Category: $category")
            if (!fabric.isNullOrBlank()) appendLine("• Fabric/Material: $fabric")
            appendLine("• Sizes: $sizes")
            appendLine("• Colors: $colors")
            appendLine("• Care: Gentle wash / follow label instructions")
        }.trimEnd()

        val priceLine = customSellingPrice?.takeIf { it > 0.0 }?.let {
            "\n\n💰 *Price:* ${formatInr(it)} (Free delivery on eligible orders)"
        }.orEmpty()

        val footer = if (hideBrandAndWholesale) {
            "📩 Reply with your preferred size & PIN code to place your order!"
        } else {
            "📩 Reply with your preferred size & PIN code to order!\n#WORGCART #TrendingStyle"
        }

        val headerTitle = if (hideBrandAndWholesale) {
            stripBrandAndWholesaleTokens(product.cleanName, product.vendorName, wholesale)
        } else {
            product.cleanName
        }

        return buildString {
            appendLine("✨ *$headerTitle*")
            appendLine()
            appendLine(specs)
            appendLine()
            appendLine(cleanDesc)
            if (priceLine.isNotEmpty()) append(priceLine)
            appendLine()
            appendLine()
            appendLine("✔️ Cash on Delivery (COD) available")
            appendLine("✔️ Easy 7-day return & exchange")
            appendLine("✔️ Pan-India doorstep shipping")
            appendLine()
            append(footer)
        }.trim()
    }

    /**
     * Structured Share Product caption builder matching:
     * *<Product Name>*
     * Price: ₹<displayPrice> (Incl. taxes)
     * SKU: <sku> | Fabric: <fabric>
     * Work: <pattern/work> | Neck: <neckline> | Sleeve: <sleeve>
     * <short description>
     * COD Available • Express delivery (2–3 days) • 7-day easy returns
     * Order now: <productUrl>   (omitted when hideBrandAndWholesale is ON)
     * #<category> #EthnicWear #Kurti #Fashion
     *
     * Omits blank spec attributes cleanly (never renders empty labels like "Work: | Neck:").
     */
    fun generateProductShareCaption(
        product: WooProduct,
        customSellingPrice: Double? = null,
        hideBrandAndWholesale: Boolean = true,
        isReseller: Boolean = false,
        productUrl: String? = null
    ): String {
        val wholesale = product.resellerPrice ?: product.price
        val rawTitle = if (hideBrandAndWholesale) {
            stripBrandAndWholesaleTokens(product.cleanName, product.vendorName, wholesale)
        } else {
            product.cleanName
        }
        val title = rawTitle.ifBlank { product.cleanName.trim() }

        fun findAttr(vararg keywords: String): String {
            return product.attributes.firstOrNull { attr ->
                keywords.any { kw -> attr.name.contains(kw, ignoreCase = true) }
            }?.options?.map { it.trim() }?.filter { it.isNotEmpty() }?.joinToString(", ").orEmpty()
        }

        val rawSku = product.sku.trim()
        val sku = if (hideBrandAndWholesale) {
            stripBrandAndWholesaleTokens(rawSku, product.vendorName, wholesale)
        } else {
            rawSku
        }
        val fabric = findAttr("fabric", "material")
        val work = findAttr("work", "pattern", "embroidery", "print")
        val neck = findAttr("neck", "neckline")
        val sleeve = findAttr("sleeve")

        val line1Parts = buildList {
            if (sku.isNotBlank()) add("SKU: $sku")
            if (fabric.isNotBlank()) add("Fabric: $fabric")
        }
        val line2Parts = buildList {
            if (work.isNotBlank()) add("Work: $work")
            if (neck.isNotBlank()) add("Neck: $neck")
            if (sleeve.isNotBlank()) add("Sleeve: $sleeve")
        }

        val rawDesc = product.shortDescription.ifBlank { product.description }
        var cleanDesc = stripHtmlClean(rawDesc).take(260)
        if (hideBrandAndWholesale && cleanDesc.isNotBlank()) {
            cleanDesc = stripBrandAndWholesaleTokens(cleanDesc, product.vendorName, wholesale)
        }

        val resolvedPrice: Double? = when {
            customSellingPrice != null && customSellingPrice > 0.0 -> customSellingPrice
            hideBrandAndWholesale && isReseller -> null // Never leak wholesale cost
            product.price > 0.0 -> product.price
            else -> null
        }

        val resolvedUrl = productUrl?.takeIf { it.isNotBlank() }
            ?: product.slug.takeIf { it.isNotBlank() }?.let { "https://worg.org.in/product/$it" }

        val categoryTag = product.categories.firstOrNull()?.cleanName
            ?.replace(Regex("[^a-zA-Z0-9]"), "")
            ?.takeIf { it.isNotBlank() }
        val hashtags = buildList {
            if (categoryTag != null) add("#$categoryTag")
            add("#EthnicWear")
            add("#Kurti")
            add("#Fashion")
        }.distinctBy { it.lowercase() }.joinToString(" ")

        return buildString {
            appendLine("*$title*")
            if (resolvedPrice != null) {
                appendLine("Price: ${formatInr(resolvedPrice)} (Incl. taxes)")
            }
            if (line1Parts.isNotEmpty()) {
                appendLine(line1Parts.joinToString(" | "))
            }
            if (line2Parts.isNotEmpty()) {
                appendLine(line2Parts.joinToString(" | "))
            }
            if (cleanDesc.isNotBlank()) {
                appendLine(cleanDesc)
            }
            appendLine("COD Available • Express delivery (2–3 days) • 7-day easy returns")
            if (!hideBrandAndWholesale && !resolvedUrl.isNullOrBlank()) {
                appendLine("Order now: $resolvedUrl")
            }
            append(hashtags)
        }.trim()
    }

    private fun stripBrandAndWholesaleTokens(
        input: String,
        vendorName: String?,
        wholesalePrice: Double
    ): String {
        var result = input
            .replace(Regex("(?i)\\bworgcart\\b"), "")
            .replace(Regex("(?i)\\bworg\\.org\\.in\\b"), "")
            .replace(Regex("(?i)\\bmercado\\s+pro\\b"), "")
            .replace(Regex("(?i)\\bwholesale\\s*(price|cost|rate)?\\s*[:\\-]?\\s*₹?\\s*\\d+[.,]?\\d*"), "")
            .replace(Regex("(?i)\\breseller\\s*(price|cost|rate)?\\s*[:\\-]?\\s*₹?\\s*\\d+[.,]?\\d*"), "")
        if (!vendorName.isNullOrBlank()) {
            result = result.replace(Regex("(?i)${Regex.escape(vendorName)}"), "")
        }
        if (wholesalePrice > 0.0) {
            val intPrice = wholesalePrice.toInt()
            result = result.replace(Regex("(?i)₹\\s*$intPrice(\\b|\\.00)"), "")
        }
        return result
            .lines()
            .map { it.replace(Regex("[ \\t]{2,}"), " ").trim() }
            .filter { it.isNotEmpty() }
            .joinToString("\n")
            .trim()
    }

    /**
     * Copies text to system clipboard and optionally displays a user toast.
     */
    fun copyToClipboard(
        context: Context,
        text: String,
        toastMessage: String = "Copied to clipboard!",
        showToast: Boolean = true
    ) {
        try {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            val clip = ClipData.newPlainText("Shared Product Info", text)
            clipboard.setPrimaryClip(clip)
            if (showToast && toastMessage.isNotBlank()) {
                Toast.makeText(context, toastMessage, Toast.LENGTH_SHORT).show()
            }
        } catch (e: Exception) {
            if (showToast) {
                Toast.makeText(context, "Failed to copy: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    /**
     * Shares formatted caption (and optional image URIs) directly to WhatsApp if installed,
     * otherwise opens the standard Android Share Sheet.
     */
    fun shareProductToSocial(
        context: Context,
        caption: String,
        preferWhatsApp: Boolean = true,
        imageUris: List<Uri> = emptyList()
    ) {
        launchMultiImageShareIntent(
            context = context,
            caption = caption,
            uris = imageUris,
            target = if (preferWhatsApp) ShareTarget.WHATSAPP else ShareTarget.CHOOSER
        )
    }

    /**
     * Shares formatted text directly to WhatsApp if installed, or opens system chooser.
     */
    fun shareToWhatsApp(context: Context, text: String) {
        shareProductToSocial(context = context, caption = text, preferWhatsApp = true)
    }
}
