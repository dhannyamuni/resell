package com.example.util

import android.app.DownloadManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Environment
import android.widget.Toast
import com.example.data.model.WooProduct

object ResellerMediaHelper {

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
                setDescription("Saving high-res product photo for reselling")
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
     * Downloads all gallery photos of the product for resellers.
     */
    fun downloadAllGalleryImages(context: Context, product: WooProduct): Int {
        val images = if (product.images.isNotEmpty()) product.images else listOf()
        if (images.isEmpty()) {
            Toast.makeText(context, "No media images available for this product", Toast.LENGTH_SHORT).show()
            return 0
        }

        var count = 0
        val manager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        val cleanTitle = product.cleanName.take(15).replace(Regex("[^a-zA-Z0-9]"), "_")

        images.forEachIndexed { index, img ->
            try {
                val uri = Uri.parse(img.src)
                val fileName = "WORGCART_${cleanTitle}_img${index + 1}_${System.currentTimeMillis()}.jpg"
                val request = DownloadManager.Request(uri).apply {
                    setTitle("${product.cleanName} (Photo ${index + 1}/${images.size})")
                    setDescription("Downloaded from WORGCART for Reselling")
                    setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                    setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, fileName)
                    setAllowedOverMetered(true)
                    setAllowedOverRoaming(true)
                }
                manager.enqueue(request)
                count++
            } catch (_: Exception) {}
        }

        Toast.makeText(
            context,
            "Downloading $count product photos to your Downloads folder! Check your notification bar.",
            Toast.LENGTH_LONG
        ).show()
        return count
    }

    /**
     * Formats an attractive, emoji-rich, ready-to-paste product description
     * designed specifically for WhatsApp status, groups, Telegram, and Instagram resellers.
     */
    fun generateResellerDescription(product: WooProduct): String {
        val category = product.categories.firstOrNull()?.cleanName ?: "Fashion Collection"
        val sizes = product.attributes.find { it.name.contains("Size", ignoreCase = true) }?.options?.joinToString(", ")
            ?: "Standard Free Size"
        val colors = product.attributes.find { it.name.contains("Color", ignoreCase = true) }?.options?.joinToString(", ")
            ?: "Same as picture"
        val cleanDesc = product.cleanDescription.take(240).ifBlank {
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
     * Copies text to system clipboard and displays a user toast.
     */
    fun copyToClipboard(context: Context, text: String, toastMessage: String = "Description copied to clipboard! Ready to paste.") {
        try {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            val clip = ClipData.newPlainText("WORGCART Reseller Kit", text)
            clipboard.setPrimaryClip(clip)
            Toast.makeText(context, toastMessage, Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            Toast.makeText(context, "Failed to copy: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    /**
     * Shares formatted text directly to WhatsApp if installed, or opens system chooser.
     */
    fun shareToWhatsApp(context: Context, text: String) {
        val whatsappIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
            setPackage("com.whatsapp")
        }
        try {
            context.startActivity(whatsappIntent)
        } catch (_: Exception) {
            // WhatsApp not installed, open standard chooser
            val chooser = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, text)
            }
            context.startActivity(Intent.createChooser(chooser, "Share Reseller Kit via"))
        }
    }
}
