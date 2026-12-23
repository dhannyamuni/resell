package `in`.org.worg.cart.ui.components.catalog

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateContentSize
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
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
import `in`.org.worg.cart.util.ResellerMediaHelper
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DividerDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import `in`.org.worg.cart.data.model.WooProduct
import `in`.org.worg.cart.ui.components.reseller.ShareToEarnSheet
import `in`.org.worg.cart.ui.theme.WooAccentOrange
import `in`.org.worg.cart.ui.theme.WooPurple
import `in`.org.worg.cart.ui.theme.WooStarYellow
import `in`.org.worg.cart.ui.theme.WooSuccessGreen
import `in`.org.worg.cart.util.formatInr
import `in`.org.worg.cart.util.isValidIndianPincode
import `in`.org.worg.cart.util.pincodeDeliveryEstimate
import kotlinx.coroutines.launch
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
    isReseller: Boolean = false,
    resellerSellingPrice: Double? = null,
    onSaveResellerPrice: ((Double) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val coroutineScope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var quantity by remember(product.id) { mutableIntStateOf(1) }
    var pincodeInput by remember { mutableStateOf("560001") }
    var pincodeChecked by remember { mutableStateOf(true) }
    var pincodeError by remember { mutableStateOf<String?>(null) }
    var showSizeGuideDialog by remember { mutableStateOf(false) }
    var showShareToEarnSheet by remember { mutableStateOf(false) }

    val resellerCost = product.resellerPrice ?: product.price
    val defaultSuggestedRetail = resellerSellingPrice
        ?: product.regularPrice.takeIf { it > resellerCost }
        ?: (resellerCost + 250.0)
    var marginInput by remember(product.id, resellerSellingPrice) {
        mutableStateOf(((defaultSuggestedRetail - resellerCost).coerceAtLeast(0.0)).toInt().toString())
    }
    val parsedMargin = marginInput.toDoubleOrNull()
    val finalCustomerPrice = if (parsedMargin != null) resellerCost + parsedMargin else resellerCost
    val marginValidationError = if (parsedMargin == null) {
        "Enter a valid margin amount (₹0 or higher)"
    } else {
        ResellerMediaHelper.validateResellerPrice(resellerCost, finalCustomerPrice)
    }
    val effectiveResellerSell = if (marginValidationError == null) finalCustomerPrice else defaultSuggestedRetail
    val resellerMargin = ResellerMediaHelper.calculateResellerMargin(resellerCost, effectiveResellerSell)

    val imageUrls = remember(product) {
        ResellerMediaHelper.collectAllProductImageUrls(product).ifEmpty {
            listOfNotNull(product.mainImageUrl.takeIf { it.isNotBlank() })
        }
    }
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { imageUrls.size.coerceAtLeast(1) })
    val currentImageUrl = imageUrls.getOrElse(pagerState.currentPage) { product.mainImageUrl }
    val lowStockCount = product.stockQuantity?.takeIf { it in 1..5 }

    val selectedAttributes = remember(product.id) {
        mutableStateMapOf<String, String>().apply {
            product.attributes.forEach { attr ->
                attr.options.firstOrNull()?.let { firstOpt ->
                    put(attr.name, firstOpt)
                }
            }
        }
    }

    BackHandler(enabled = true) {
        if (showSizeGuideDialog) showSizeGuideDialog = false else onDismiss()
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
                .imePadding()
        ) {
        Column(
            modifier = Modifier
                .weight(1f, fill = false)
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .verticalScroll(rememberScrollState())
        ) {
            // 1. SWIPEABLE HERO GALLERY WITH CONTROLS (Wishlist, Share, Close)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1.12f)
                    .clip(RoundedCornerShape(20.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                    .testTag("product_image_container")
            ) {
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.fillMaxSize().testTag("product_image_pager")
                ) { page ->
                    AsyncImage(
                        model = imageUrls[page],
                        contentDescription = "${product.cleanName} photo ${page + 1}",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                // Top action icons
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                        shape = CircleShape,
                        modifier = Modifier.size(48.dp)
                    ) {
                        IconButton(onClick = onDismiss, modifier = Modifier.testTag("product_close_button")) {
                            Icon(Icons.Default.Close, contentDescription = "Close", modifier = Modifier.size(20.dp))
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (isReseller) {
                            Surface(
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                                shape = CircleShape,
                                modifier = Modifier.size(48.dp)
                            ) {
                                IconButton(
                                    onClick = {
                                        coroutineScope.launch {
                                            val total = imageUrls.size
                                            val saved = ResellerMediaHelper.saveImagesToGallery(context, product)
                                            val note = ResellerMediaHelper.buildPartialShareNote(saved, total)
                                            val toastText = note ?: "Saved all $saved photo(s) to Photos / Gallery"
                                            android.widget.Toast.makeText(context, toastText, android.widget.Toast.LENGTH_SHORT).show()
                                        }
                                    },
                                    modifier = Modifier.testTag("product_download_media_button")
                                ) {
                                    Icon(Icons.Default.Download, contentDescription = "Save All Product Images", tint = WooPurple, modifier = Modifier.size(19.dp))
                                }
                            }
                        }

                        // Share Button
                        Surface(
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                            shape = CircleShape,
                            modifier = Modifier.size(48.dp)
                        ) {
                            IconButton(
                                onClick = {
                                    if (isReseller) {
                                        showShareToEarnSheet = true
                                    } else {
                                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(
                                                Intent.EXTRA_TEXT,
                                                "Check out ${product.cleanName} (${formatInr(product.price)}) on WORGCART: https://worg.org.in/product/${product.slug}"
                                            )
                                        }
                                        context.startActivity(Intent.createChooser(shareIntent, "Share Product"))
                                    }
                                },
                                modifier = Modifier.testTag("product_share_button")
                            ) {
                                Icon(Icons.Default.Share, contentDescription = "Share", modifier = Modifier.size(18.dp))
                            }
                        }

                        // Wishlist Button
                        Surface(
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                            shape = CircleShape,
                            modifier = Modifier.size(48.dp)
                        ) {
                            IconButton(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onToggleWishlist()
                                },
                                modifier = Modifier.testTag("product_wishlist_button")
                            ) {
                                Icon(
                                    imageVector = if (isWishlisted) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                                    contentDescription = if (isWishlisted) "Remove from wishlist" else "Save to wishlist",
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

                // Page count & dot indicator
                if (imageUrls.size > 1) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 12.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.Black.copy(alpha = 0.45f))
                            .padding(horizontal = 8.dp, vertical = 5.dp)
                            .animateContentSize()
                    ) {
                        repeat(imageUrls.size) { index ->
                            val selected = pagerState.currentPage == index
                            Box(
                                modifier = Modifier
                                    .height(6.dp)
                                    .width(if (selected) 16.dp else 6.dp)
                                    .clip(CircleShape)
                                    .background(if (selected) Color.White else Color.White.copy(alpha = 0.5f))
                            )
                        }
                    }
                    Surface(
                        color = Color.Black.copy(alpha = 0.6f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(10.dp)
                    ) {
                        Text(
                            text = "${pagerState.currentPage + 1} / ${imageUrls.size}",
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            // 2. MULTI-IMAGE THUMBNAIL STRIP
            if (imageUrls.size > 1) {
                Spacer(modifier = Modifier.height(10.dp))
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth().testTag("product_gallery_thumbnails")
                ) {
                    itemsIndexed(imageUrls) { index, imgUrl ->
                        val isSelected = index == pagerState.currentPage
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
                                .clickable { coroutineScope.launch { pagerState.animateScrollToPage(index) } }
                        ) {
                            AsyncImage(
                                model = imgUrl,
                                contentDescription = "Thumbnail ${index + 1}",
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

                val stockBadgeColor = when {
                    !product.isInStock -> Color(0xFFD32F2F)
                    lowStockCount != null -> Color(0xFFEF6C00)
                    else -> WooSuccessGreen
                }
                val stockBadgeText = when {
                    !product.isInStock -> "Out of Stock"
                    lowStockCount != null -> "Only $lowStockCount left"
                    else -> "In Stock • 24h dispatch"
                }
                Surface(
                    color = stockBadgeColor.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = stockBadgeColor,
                            modifier = Modifier.size(6.dp)
                        ) {}
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stockBadgeText,
                            color = stockBadgeColor,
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

            // 6b. RESELLER TOOLKIT (Only shown for verified Resellers)
            if (isReseller) {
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
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Reseller Margin Calculator", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = WooPurple)
                                Text(
                                    "Wholesale ${formatInr(resellerCost)} • Suggested Retail ${formatInr(defaultSuggestedRetail)}",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Surface(shape = RoundedCornerShape(6.dp), color = WooSuccessGreen.copy(alpha = 0.15f)) {
                                Text(
                                    text = "Earn ${formatInr(resellerMargin)}",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = WooSuccessGreen,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Interactive Set Your Margin input + quick chips (+₹100, +₹200, +₹300, +₹500)
                        Text("Set Your Margin (₹)", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(100, 200, 300, 500).forEach { chipAmount ->
                                val isSelected = marginInput.toIntOrNull() == chipAmount
                                FilterChip(
                                    selected = isSelected,
                                    onClick = {
                                        marginInput = chipAmount.toString()
                                        onSaveResellerPrice?.invoke(resellerCost + chipAmount)
                                    },
                                    label = { Text("+₹$chipAmount", fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = WooPurple,
                                        selectedLabelColor = Color.White
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .testTag("margin_chip_$chipAmount")
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        OutlinedTextField(
                            value = marginInput,
                            onValueChange = { raw ->
                                if (raw.isEmpty() || raw.matches(Regex("^-?\\d*(\\.\\d{0,2})?$"))) {
                                    marginInput = raw
                                }
                            },
                            label = { Text("Custom Margin (₹ per item)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            isError = marginValidationError != null,
                            supportingText = {
                                if (marginValidationError != null) {
                                    Text(marginValidationError, color = MaterialTheme.colorScheme.error)
                                } else {
                                    Text(
                                        "Final Customer Price: ${formatInr(finalCustomerPrice)}  •  Net Profit: +${formatInr(resellerMargin)}",
                                        color = WooSuccessGreen,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("reseller_margin_input")
                        )

                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    if (marginValidationError == null) {
                                        onSaveResellerPrice?.invoke(finalCustomerPrice)
                                    }
                                    showShareToEarnSheet = true
                                },
                                enabled = marginValidationError == null,
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF16A34A)),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("reseller_whatsapp_share_button")
                            ) {
                                Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Share to Earn", fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                            if (onSaveResellerPrice != null) {
                                OutlinedButton(
                                    onClick = { onSaveResellerPrice(finalCustomerPrice) },
                                    enabled = marginValidationError == null,
                                    border = BorderStroke(1.dp, WooPurple),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("reseller_save_margin_button")
                                ) {
                                    Text("Save", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = WooPurple)
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
            }

            if (showShareToEarnSheet) {
                ShareToEarnSheet(
                    product = product,
                    customSellingPrice = if (marginValidationError == null) finalCustomerPrice else null,
                    onDismiss = { showShareToEarnSheet = false }
                )
            }

            // 7. PRICING ROW & SAVINGS BADGE
            Row(
                verticalAlignment = Alignment.Bottom
            ) {
                Text(
                    text = formatInr(product.price),
                    fontSize = 26.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (product.onSale) WooAccentOrange else MaterialTheme.colorScheme.onSurface
                )
                if (product.onSale && product.regularPrice > product.price) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = formatInr(product.regularPrice),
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
                            text = "Save ${formatInr(product.regularPrice - product.price)} (${product.discountPercentage}% OFF)",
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
                        val optionOutOfStock = !product.isInStock
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = when {
                                optionOutOfStock -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                                isOptionSelected -> WooPurple
                                else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                            },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clickable(enabled = !optionOutOfStock) { selectedAttributes[attribute.name] = option }
                                .testTag("attr_${attribute.name}_$option")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (isOptionSelected && !optionOutOfStock) {
                                    Icon(Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                }
                                Text(
                                    text = option,
                                    color = when {
                                        optionOutOfStock -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                                        isOptionSelected -> Color.White
                                        else -> MaterialTheme.colorScheme.onSurface
                                    },
                                    textDecoration = if (optionOutOfStock) TextDecoration.LineThrough else TextDecoration.None,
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
                        text = "Total: ${formatInr(product.price * quantity)}",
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
                            .minimumInteractiveComponentSize()
                            .size(38.dp)
                            .clickable(enabled = quantity > 1 && product.isInStock) { if (quantity > 1) quantity-- }
                            .testTag("decrease_quantity_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.Remove, contentDescription = "Decrease quantity", modifier = Modifier.size(16.dp))
                        }
                    }

                    Text(
                        text = quantity.toString(),
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        modifier = Modifier.padding(horizontal = 14.dp)
                    )

                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(38.dp)
                            .clickable(enabled = product.isInStock) {
                                val maxQty = product.stockQuantity ?: 99
                                if (quantity < maxQty) quantity++
                            }
                            .testTag("increase_quantity_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.Add, contentDescription = "Increase quantity", modifier = Modifier.size(16.dp))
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
                            onValueChange = {
                                if (it.length <= 6 && it.all { c -> c.isDigit() }) {
                                    pincodeInput = it
                                    pincodeError = null
                                    pincodeChecked = false
                                }
                            },
                            placeholder = { Text("Enter 6-digit PIN code", fontSize = 12.sp) },
                            singleLine = true,
                            isError = pincodeError != null,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            shape = RoundedCornerShape(8.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = WooPurple,
                                unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("pincode_input")
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = {
                                if (isValidIndianPincode(pincodeInput)) {
                                    pincodeError = null
                                    pincodeChecked = true
                                } else {
                                    pincodeChecked = false
                                    pincodeError = "Enter a valid 6-digit Indian PIN code"
                                }
                            },
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = WooPurple),
                            modifier = Modifier.height(52.dp).testTag("check_pincode_button")
                        ) {
                            Text("Check", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    if (pincodeError != null) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = pincodeError ?: "",
                            color = MaterialTheme.colorScheme.error,
                            fontSize = 11.sp
                        )
                    }

                    if (pincodeChecked && isValidIndianPincode(pincodeInput)) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Check, contentDescription = null, tint = Color(0xFF10B981), modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(pincodeDeliveryEstimate(pincodeInput), fontSize = 12.sp, fontWeight = FontWeight.Medium)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Check, contentDescription = null, tint = Color(0xFF10B981), modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Cash on Delivery (COD) Available", fontSize = 12.sp)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Check, contentDescription = null, tint = Color(0xFF10B981), modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Easy 7-day returns & exchanges", fontSize = 12.sp)
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // 11. COLLAPSIBLE PRODUCT SPECIFICATIONS, FABRIC & CARE
            ProductDescriptionTable(
                product = product,
                collapsible = true,
                initiallyExpanded = false,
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

            Spacer(modifier = Modifier.height(16.dp))
        }

        // 16. STICKY BOTTOM ACTION BAR
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            shadowElevation = 8.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.padding(end = 4.dp)) {
                    Text(
                        text = formatInr(product.price * quantity),
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 18.sp,
                        color = WooPurple
                    )
                    Text(
                        text = if (product.isInStock) "Incl. taxes" else "Unavailable",
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                OutlinedButton(
                    enabled = product.isInStock,
                    onClick = {
                        onAddToCart(quantity, selectedAttributes.toMap())
                        onDismiss()
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = WooPurple),
                    contentPadding = PaddingValues(horizontal = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("modal_add_to_cart_button")
                ) {
                    Icon(Icons.Default.ShoppingCart, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Add", fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1)
                }

                Button(
                    enabled = product.isInStock,
                    onClick = {
                        onBuyNow(quantity, selectedAttributes.toMap())
                        onDismiss()
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = WooPurple),
                    contentPadding = PaddingValues(horizontal = 10.dp),
                    modifier = Modifier
                        .weight(1.25f)
                        .height(50.dp)
                        .testTag("modal_buy_now_button")
                ) {
                    Text(
                        text = if (product.isInStock) "Buy Now" else "Out of Stock",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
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
                    text = formatInr(product.price),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = WooPurple
                )
            }
        }
    }
}
