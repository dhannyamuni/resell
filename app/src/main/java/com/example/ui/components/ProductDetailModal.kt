package com.example.ui.components

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Store
import androidx.compose.material.icons.filled.Verified
import com.example.util.ResellerMediaHelper
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DividerDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.model.WooProduct
import com.example.ui.theme.WooAccentOrange
import com.example.ui.theme.WooPurple
import com.example.ui.theme.WooStarYellow
import com.example.ui.theme.WooSuccessGreen
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductDetailModal(
    product: WooProduct,
    isWishlisted: Boolean,
    onDismiss: () -> Unit,
    onAddToCart: (quantity: Int, selectedAttributes: Map<String, String>) -> Unit,
    onBuyNow: (quantity: Int, selectedAttributes: Map<String, String>) -> Unit,
    onToggleWishlist: () -> Unit,
    onOpenStorefront: (vendorId: Int) -> Unit = {},
    relatedProducts: List<WooProduct> = emptyList(),
    onSelectProduct: (WooProduct) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var quantity by remember { mutableIntStateOf(1) }
    var selectedImageIndex by remember(product.id) { mutableIntStateOf(0) }
    var pincodeInput by remember { mutableStateOf("560001") }
    var pincodeChecked by remember { mutableStateOf(true) }
    var showSizeGuideDialog by remember { mutableStateOf(false) }

    val allImages = remember(product) {
        if (product.images.isNotEmpty()) product.images else listOf()
    }
    val currentImageUrl = remember(product, selectedImageIndex) {
        allImages.getOrNull(selectedImageIndex)?.src ?: product.mainImageUrl
    }

    val selectedAttributes = remember(product.id) {
        mutableStateMapOf<String, String>().apply {
            product.attributes.forEach { attr ->
                attr.options.firstOrNull()?.let { firstOpt ->
                    put(attr.name, firstOpt)
                }
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        modifier = modifier.testTag("product_detail_modal")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 20.dp)
                .verticalScroll(rememberScrollState())
        ) {
            // 1. HERO IMAGE WITH CONTROLS (Wishlist, Share, Close)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1.15f)
                    .clip(RoundedCornerShape(20.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                    .testTag("product_image_container")
            ) {
                AsyncImage(
                    model = currentImageUrl,
                    contentDescription = product.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )

                // Top action icons
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                        shape = CircleShape,
                        modifier = Modifier.size(38.dp)
                    ) {
                        IconButton(onClick = onDismiss, modifier = Modifier.testTag("product_close_button")) {
                            Icon(Icons.Default.Close, contentDescription = "Close", modifier = Modifier.size(20.dp))
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        // Media Download Button (Enabled for Reseller Image Downloading)
                        Surface(
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                            shape = CircleShape,
                            modifier = Modifier.size(38.dp)
                        ) {
                            IconButton(
                                onClick = {
                                    ResellerMediaHelper.downloadSingleImage(
                                        context = context,
                                        imageUrl = currentImageUrl,
                                        productTitle = product.cleanName
                                    )
                                },
                                modifier = Modifier.testTag("product_download_media_button")
                            ) {
                                Icon(Icons.Default.Download, contentDescription = "Download Media", tint = WooPurple, modifier = Modifier.size(19.dp))
                            }
                        }

                        // Share Button
                        Surface(
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                            shape = CircleShape,
                            modifier = Modifier.size(38.dp)
                        ) {
                            IconButton(
                                onClick = {
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(
                                            Intent.EXTRA_TEXT,
                                            "Check out ${product.cleanName} on WORGCART: https://worg.org.in/product/${product.slug}"
                                        )
                                    }
                                    context.startActivity(Intent.createChooser(shareIntent, "Share Product"))
                                },
                                modifier = Modifier.testTag("product_share_button")
                            ) {
                                Icon(Icons.Default.Share, contentDescription = "Share", modifier = Modifier.size(18.dp))
                            }
                        }

                        // Wishlist Button
                        Surface(
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                            shape = CircleShape,
                            modifier = Modifier.size(38.dp)
                        ) {
                            IconButton(onClick = onToggleWishlist, modifier = Modifier.testTag("product_wishlist_button")) {
                                Icon(
                                    imageVector = if (isWishlisted) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                                    contentDescription = "Wishlist",
                                    tint = if (isWishlisted) WooAccentOrange else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }

                // Discount Pill
                if (product.onSale) {
                    Surface(
                        color = WooAccentOrange,
                        shape = RoundedCornerShape(bottomEnd = 14.dp),
                        modifier = Modifier.align(Alignment.BottomStart)
                    ) {
                        Text(
                            text = "SALE -${product.discountPercentage}%",
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }

                // Image count indicator
                if (allImages.size > 1) {
                    Surface(
                        color = Color.Black.copy(alpha = 0.6f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(10.dp)
                    ) {
                        Text(
                            text = "${selectedImageIndex + 1} / ${allImages.size}",
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            // 2. MULTI-IMAGE THUMBNAIL STRIP
            if (allImages.size > 1) {
                Spacer(modifier = Modifier.height(10.dp))
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth().testTag("product_gallery_thumbnails")
                ) {
                    itemsIndexed(allImages) { index, img ->
                        val isSelected = index == selectedImageIndex
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .size(56.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .border(
                                    width = if (isSelected) 2.dp else 1.dp,
                                    color = if (isSelected) WooPurple else MaterialTheme.colorScheme.outline.copy(alpha = 0.2f),
                                    shape = RoundedCornerShape(10.dp)
                                )
                                .clickable { selectedImageIndex = index }
                        ) {
                            AsyncImage(
                                model = img.src,
                                contentDescription = "Thumb ${index + 1}",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 3. CATEGORY & STOCK STATUS
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = (product.categories.firstOrNull()?.cleanName ?: "Store").uppercase(),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = WooPurple,
                    letterSpacing = 1.sp
                )

                Surface(
                    color = if (product.isInStock) WooSuccessGreen.copy(alpha = 0.15f) else Color(0xFFFFEBEE),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = if (product.isInStock) WooSuccessGreen else Color(0xFFD32F2F),
                            modifier = Modifier.size(6.dp)
                        ) {}
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (product.isInStock) "In Stock (Dispatch in 24h)" else "Out of Stock",
                            color = if (product.isInStock) WooSuccessGreen else Color(0xFFD32F2F),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // 4. TITLE
            Text(
                text = product.cleanName,
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp,
                lineHeight = 26.sp,
                modifier = Modifier.testTag("product_detail_title")
            )

            Spacer(modifier = Modifier.height(8.dp))

            // 5. RATING & REVIEWS SUMMARY
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = Color(0xFFFFF8E1),
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = null,
                            tint = WooStarYellow,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = String.format(Locale.US, "%.1f", product.averageRating),
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = Color(0xFF8D6E63)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "${product.ratingCount} Ratings & Verified Customer Reviews",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // 6. MULTI-VENDOR MERCADO PRO ATTRIBUTION
            val vendorDisplayName = product.vendorName ?: if (product.id in listOf(1572, 1560)) "Worg Silks & Ethnic" else "WORGCART Official"
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = WooPurple.copy(alpha = 0.08f),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        onDismiss()
                        onOpenStorefront(product.vendorId ?: 101)
                    }
                    .testTag("product_vendor_banner")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Store, contentDescription = null, tint = WooPurple, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Sold by ", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(vendorDisplayName, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = WooPurple)
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(Icons.Default.Verified, contentDescription = "Verified Vendor", tint = Color(0xFF10B981), modifier = Modifier.size(13.dp))
                        }
                        Text("Mercado Pro Marketplace Verified Seller", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text("Visit Store ›", fontSize = 12.sp, color = WooPurple, fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // 6b. RESELLER TOOLKIT (Download Media & Copy Product Description for Resellers)
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)),
                border = BorderStroke(1.dp, WooPurple.copy(alpha = 0.25f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("reseller_toolkit_card")
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                shape = CircleShape,
                                color = WooPurple.copy(alpha = 0.15f),
                                modifier = Modifier.size(32.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Default.Store, contentDescription = null, tint = WooPurple, modifier = Modifier.size(17.dp))
                                }
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "Reseller Toolkit",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        color = WooPurple
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Surface(
                                        shape = RoundedCornerShape(4.dp),
                                        color = Color(0xFF10B981).copy(alpha = 0.15f)
                                    ) {
                                        Text(
                                            text = "SHARE & EARN",
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF059669),
                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = "Download clean media & copy descriptions for your buyers",
                                    fontSize = 10.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // 1. Download Media / Photos Button
                        Button(
                            onClick = {
                                ResellerMediaHelper.downloadAllGalleryImages(context, product)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = WooPurple),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                                .testTag("reseller_download_media_button")
                        ) {
                            Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text("Download Media", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }

                        // 2. Copy Description Button
                        OutlinedButton(
                            onClick = {
                                val text = ResellerMediaHelper.generateResellerDescription(product)
                                ResellerMediaHelper.copyToClipboard(context, text, "Reseller description copied! Ready to paste.")
                            },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = WooPurple),
                            border = BorderStroke(1.dp, WooPurple),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                                .testTag("reseller_copy_description_button")
                        ) {
                            Icon(Icons.Default.ContentCopy, contentDescription = null, tint = WooPurple, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text("Copy Description", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 7. PRICING ROW & SAVINGS BADGE
            Row(
                verticalAlignment = Alignment.Bottom
            ) {
                Text(
                    text = product.formattedPrice,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (product.onSale) WooAccentOrange else MaterialTheme.colorScheme.onSurface
                )
                if (product.onSale && product.regularPrice > product.price) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = product.formattedRegularPrice,
                        fontSize = 16.sp,
                        textDecoration = TextDecoration.LineThrough,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = Color(0xFFE8F5E9)
                    ) {
                        Text(
                            text = "Save ₹${(product.regularPrice - product.price).toInt()} (${product.discountPercentage}% OFF)",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF2E7D32),
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }
            Text(
                text = "Inclusive of all taxes & GST",
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
            )

            Spacer(modifier = Modifier.height(16.dp))
            HorizontalDivider(color = DividerDefaults.color.copy(alpha = 0.4f))
            Spacer(modifier = Modifier.height(16.dp))

            // 8. PRODUCT ATTRIBUTES (Size, Color, etc.)
            product.attributes.forEach { attribute ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Select ${attribute.name}:",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp
                    )
                    if (attribute.name.contains("Size", ignoreCase = true)) {
                        TextButton(
                            onClick = { showSizeGuideDialog = true },
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            Text("Size Chart", color = WooPurple, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val currentSelected = selectedAttributes[attribute.name]
                    items(attribute.options) { option ->
                        val isOptionSelected = currentSelected == option
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isOptionSelected) WooPurple else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                            modifier = Modifier
                                .clickable { selectedAttributes[attribute.name] = option }
                                .testTag("attr_${attribute.name}_$option")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (isOptionSelected) {
                                    Icon(Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                }
                                Text(
                                    text = option,
                                    color = if (isOptionSelected) Color.White else MaterialTheme.colorScheme.onSurface,
                                    fontSize = 13.sp,
                                    fontWeight = if (isOptionSelected) FontWeight.Bold else FontWeight.Normal
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
            }

            // 9. QUANTITY SELECTOR
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    Text(
                        text = "Quantity",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp
                    )
                    Text(
                        text = "Total: ₹${(product.price * quantity).toInt()}",
                        fontSize = 12.sp,
                        color = WooPurple,
                        fontWeight = FontWeight.Bold
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .size(36.dp)
                            .clickable { if (quantity > 1) quantity-- }
                            .testTag("decrease_quantity_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.Remove, contentDescription = "Decrease", modifier = Modifier.size(16.dp))
                        }
                    }

                    Text(
                        text = quantity.toString(),
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )

                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .size(36.dp)
                            .clickable { quantity++ }
                            .testTag("increase_quantity_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.Add, contentDescription = "Increase", modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // 10. DELIVERY & PINCODE CHECK
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth().testTag("delivery_pincode_card")
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.LocalShipping, contentDescription = null, tint = WooPurple, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Delivery & Service Options", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = pincodeInput,
                            onValueChange = { if (it.length <= 6 && it.all { c -> c.isDigit() }) pincodeInput = it },
                            placeholder = { Text("Enter 6-digit Pincode", fontSize = 12.sp) },
                            singleLine = true,
                            shape = RoundedCornerShape(8.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = WooPurple,
                                unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("pincode_input")
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = { pincodeChecked = true },
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = WooPurple),
                            modifier = Modifier.height(48.dp).testTag("check_pincode_button")
                        ) {
                            Text("Check", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    if (pincodeChecked && pincodeInput.length == 6) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Check, contentDescription = null, tint = Color(0xFF10B981), modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Express Delivery by BlueDart (2-3 Business Days)", fontSize = 12.sp)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Check, contentDescription = null, tint = Color(0xFF10B981), modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Cash on Delivery (COD) Available", fontSize = 12.sp)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Check, contentDescription = null, tint = Color(0xFF10B981), modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Free Shipping on orders above ₹999", fontSize = 12.sp)
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // 11. PRODUCT SPECIFICATIONS & DESCRIPTION TABLE FORMAT
            ProductDescriptionTable(
                product = product,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(18.dp))

            // 13. TRUST BADGES
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceAround
            ) {
                TrustBadge(icon = Icons.Default.Verified, title = "100% Authentic", subtitle = "Direct from brand")
                TrustBadge(icon = Icons.Default.Replay, title = "7-Day Returns", subtitle = "Hassle-free")
                TrustBadge(icon = Icons.Default.Lock, title = "Secure Payment", subtitle = "SSL Protected")
            }

            Spacer(modifier = Modifier.height(20.dp))

            // 14. CUSTOMER REVIEWS & RATINGS BREAKDOWN
            Text(
                text = "Customer Reviews & Ratings",
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp
            )
            Spacer(modifier = Modifier.height(10.dp))

            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(end = 16.dp)
                    ) {
                        Text(
                            text = String.format(Locale.US, "%.1f", product.averageRating),
                            fontSize = 32.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = WooPurple
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            repeat(5) {
                                Icon(Icons.Default.Star, contentDescription = null, tint = WooStarYellow, modifier = Modifier.size(14.dp))
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${product.ratingCount} reviews",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        RatingBarRow(stars = 5, percentage = 0.85f, label = "85%")
                        RatingBarRow(stars = 4, percentage = 0.10f, label = "10%")
                        RatingBarRow(stars = 3, percentage = 0.03f, label = "3%")
                        RatingBarRow(stars = 2, percentage = 0.01f, label = "1%")
                        RatingBarRow(stars = 1, percentage = 0.01f, label = "1%")
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Sample Verified Reviews
            ReviewCard(
                author = "Priya Sharma",
                city = "Bangalore",
                rating = 5,
                date = "2 days ago",
                comment = "Fabric is exceptionally soft and the teal shade looks even more rich in person. Fitting is true to size!"
            )
            Spacer(modifier = Modifier.height(8.dp))
            ReviewCard(
                author = "Ananya Murthy",
                city = "Chennai",
                rating = 5,
                date = "1 week ago",
                comment = "Fast delivery by BlueDart in 2 days. The hand embroidery on the neckline is top-notch quality."
            )

            // 15. YOU MAY ALSO LIKE (RELATED PRODUCTS)
            if (relatedProducts.isNotEmpty()) {
                Spacer(modifier = Modifier.height(24.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "You May Also Like",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "More from store",
                        fontSize = 11.sp,
                        color = WooPurple,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("related_products_row")
                ) {
                    items(relatedProducts) { related ->
                        RelatedProductCard(
                            product = related,
                            onClick = {
                                onSelectProduct(related)
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(26.dp))

            // 16. FIXED/STICKY BOTTOM ACTION BUTTONS
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = {
                        onAddToCart(quantity, selectedAttributes.toMap())
                        onDismiss()
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = WooPurple),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("modal_add_to_cart_button")
                ) {
                    Icon(Icons.Default.ShoppingCart, contentDescription = null, tint = WooPurple, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Add to Cart", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }

                Button(
                    onClick = {
                        onBuyNow(quantity, selectedAttributes.toMap())
                        onDismiss()
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = WooPurple),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("modal_buy_now_button")
                ) {
                    Text("Buy Now • ₹${(product.price * quantity).toInt()}", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }
            }
        }
    }

    // Size Guide Dialog
    if (showSizeGuideDialog) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showSizeGuideDialog = false },
            title = { Text("Standard Size Guide", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("All measurements are in inches (Bust / Chest / Length):", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("• S (Small): Bust 36\" | Waist 32\" | Length 42\"", fontSize = 12.sp)
                    Text("• M (Medium): Bust 38\" | Waist 34\" | Length 42\"", fontSize = 12.sp)
                    Text("• L (Large): Bust 40\" | Waist 36\" | Length 43\"", fontSize = 12.sp)
                    Text("• XL (Extra Large): Bust 42\" | Waist 38\" | Length 43\"", fontSize = 12.sp)
                    Text("• XXL: Bust 44\" | Waist 40\" | Length 44\"", fontSize = 12.sp)
                }
            },
            confirmButton = {
                TextButton(onClick = { showSizeGuideDialog = false }) {
                    Text("Close", fontWeight = FontWeight.Bold, color = WooPurple)
                }
            }
        )
    }
}

@Composable
private fun TrustBadge(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.padding(horizontal = 4.dp)
    ) {
        Surface(
            shape = CircleShape,
            color = WooPurple.copy(alpha = 0.1f),
            modifier = Modifier.size(38.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = null, tint = WooPurple, modifier = Modifier.size(20.dp))
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(title, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        Text(subtitle, fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun RatingBarRow(
    stars: Int,
    percentage: Float,
    label: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text("$stars★", fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(20.dp))
        LinearProgressIndicator(
            progress = { percentage },
            modifier = Modifier
                .weight(1f)
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp)),
            color = WooStarYellow,
            trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.15f)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(label, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(28.dp))
    }
}

@Composable
private fun ReviewCard(
    author: String,
    city: String,
    rating: Int,
    date: String,
    comment: String
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = CircleShape,
                        color = WooPurple.copy(alpha = 0.15f),
                        modifier = Modifier.size(28.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(author.take(1), fontWeight = FontWeight.Bold, color = WooPurple, fontSize = 12.sp)
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(author, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        Text("$city • Verified Buyer", fontSize = 10.sp, color = Color(0xFF10B981))
                    }
                }
                Text(date, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                repeat(rating) {
                    Icon(Icons.Default.Star, contentDescription = null, tint = WooStarYellow, modifier = Modifier.size(12.dp))
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
            Text(comment, fontSize = 12.sp, lineHeight = 16.sp)
        }
    }
}

@Composable
private fun RelatedProductCard(
    product: WooProduct,
    onClick: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)),
        modifier = Modifier
            .width(130.dp)
            .clickable(onClick = onClick)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(110.dp)
            ) {
                AsyncImage(
                    model = product.mainImageUrl,
                    contentDescription = product.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Column(modifier = Modifier.padding(8.dp)) {
                Text(
                    text = product.cleanName,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = product.formattedPrice,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = WooPurple
                )
            }
        }
    }
}
