package `in`.org.worg.cart.ui.components.reseller

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import `in`.org.worg.cart.data.model.WooProduct
import `in`.org.worg.cart.ui.components.shared.WorgRadius
import `in`.org.worg.cart.ui.theme.WooPurple
import `in`.org.worg.cart.ui.theme.WooSuccessGreen
import `in`.org.worg.cart.util.ResellerMediaHelper
import `in`.org.worg.cart.util.formatInr
import kotlinx.coroutines.launch

/**
 * Clean "Share to Earn" modal bottom sheet for approved resellers.
 * Collects ALL unique product images (featured + gallery + variations), normalizes them to JPEG
 * via OkHttp + FileProvider, auto-copies a clean white-label caption, and supports WhatsApp,
 * WhatsApp Business, Android Share Sheet, Copy, and zero-permission Gallery saving.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShareToEarnSheet(
    product: WooProduct,
    customSellingPrice: Double?,
    onDismiss: () -> Unit,
    onFeedback: (String) -> Unit = {},
    extraVariationImageUrls: List<String> = emptyList(),
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var hideBrandAndWholesale by remember { mutableStateOf(true) }
    var includeSellingPrice by remember { mutableStateOf(customSellingPrice != null && customSellingPrice > 0.0) }
    var isSharingImages by remember { mutableStateOf(false) }
    var isSavingImages by remember { mutableStateOf(false) }
    var progressDone by remember { mutableIntStateOf(0) }
    var progressTotal by remember { mutableIntStateOf(0) }
    var statusNote by remember { mutableStateOf<String?>(null) }

    val allImageUrls = remember(product, extraVariationImageUrls) {
        ResellerMediaHelper.collectAllProductImageUrls(product, extraVariationImageUrls)
    }
    val totalImages = allImageUrls.size
    val isBusy = isSharingImages || isSavingImages

    val effectivePrice = if (includeSellingPrice) customSellingPrice else null
    val previewCaption = remember(product, effectivePrice, hideBrandAndWholesale) {
        ResellerMediaHelper.generateCustomerShareCaption(
            product = product,
            customSellingPrice = effectivePrice,
            hideBrandAndWholesale = hideBrandAndWholesale
        )
    }

    fun triggerShareAll(target: ResellerMediaHelper.ShareTarget) {
        if (isBusy) return
        statusNote = null
        progressDone = 0
        progressTotal = totalImages
        isSharingImages = true
        scope.launch {
            val result = ResellerMediaHelper.shareAllProductImages(
                context = context,
                product = product,
                customSellingPrice = effectivePrice,
                hideBrandAndWholesale = hideBrandAndWholesale,
                target = target,
                extraVariationImageUrls = extraVariationImageUrls,
                onProgress = { done, total ->
                    progressDone = done
                    progressTotal = total
                }
            )
            isSharingImages = false
            val msg = result.note ?: if (result.sharedCount > 0) {
                "Shared ${result.sharedCount} image(s) — description copied!"
            } else {
                "Description copied & ready to share"
            }
            statusNote = result.note
            onFeedback(msg)
        }
    }

    BackHandler(enabled = true) { onDismiss() }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = WorgRadius.sheet, topEnd = WorgRadius.sheet),
        containerColor = MaterialTheme.colorScheme.surface,
        modifier = modifier.testTag("share_to_earn_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Share to Earn",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${product.cleanName} • $totalImages unique photo(s)",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (customSellingPrice != null && customSellingPrice > (product.resellerPrice ?: product.price)) {
                    val margin = ResellerMediaHelper.calculateResellerMargin(
                        product.resellerPrice ?: product.price,
                        customSellingPrice
                    )
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = WooSuccessGreen.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = "Earn ${formatInr(margin)}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = WooSuccessGreen,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            // White-label privacy toggle (ON by default)
            Surface(
                shape = RoundedCornerShape(WorgRadius.md),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(
                                text = "Hide my wholesale price / brand name",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Auto-copies clean white-label caption when sharing",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = hideBrandAndWholesale,
                            onCheckedChange = { hideBrandAndWholesale = it },
                            colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = WooPurple),
                            modifier = Modifier.testTag("share_hide_brand_switch")
                        )
                    }

                    if (customSellingPrice != null && customSellingPrice > 0.0) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Include my price (${formatInr(customSellingPrice)})",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.weight(1f)
                            )
                            Switch(
                                checked = includeSellingPrice,
                                onCheckedChange = { includeSellingPrice = it },
                                colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = WooSuccessGreen),
                                modifier = Modifier.testTag("share_include_price_switch")
                            )
                        }
                    }
                }
            }

            // Live caption preview
            Surface(
                shape = RoundedCornerShape(WorgRadius.md),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = previewCaption,
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 7,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(12.dp)
                )
            }

            // Subtle partial-failure / status note
            if (!statusNote.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("share_status_note")
                ) {
                    Text(
                        text = statusNote.orEmpty(),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            // Primary: Share ALL images on WhatsApp (auto-copies clean caption)
            Button(
                enabled = !isBusy,
                onClick = { triggerShareAll(ResellerMediaHelper.ShareTarget.WHATSAPP) },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF16A34A)),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("share_option_whatsapp")
            ) {
                if (isSharingImages) {
                    CircularProgressIndicator(
                        color = Color.White,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (progressTotal > 0) "Preparing images ($progressDone/$progressTotal)..." else "Preparing caption...",
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                } else {
                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (totalImages > 1) "Share All $totalImages Photos (WhatsApp)" else "Share on WhatsApp",
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Secondary row: WhatsApp Business + More Apps (Instagram / Android Share Sheet)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    enabled = !isBusy,
                    onClick = { triggerShareAll(ResellerMediaHelper.ShareTarget.WHATSAPP_BUSINESS) },
                    border = BorderStroke(1.dp, Color(0xFF16A34A)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("share_option_whatsapp_business")
                ) {
                    Text(
                        text = "WA Business",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF16A34A),
                        maxLines = 1
                    )
                }
                OutlinedButton(
                    enabled = !isBusy,
                    onClick = { triggerShareAll(ResellerMediaHelper.ShareTarget.CHOOSER) },
                    border = BorderStroke(1.dp, WooPurple),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("share_option_chooser")
                ) {
                    Text(
                        text = "More Apps",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = WooPurple,
                        maxLines = 1
                    )
                }
            }

            // Copy Description & Specs
            OutlinedButton(
                enabled = !isBusy,
                onClick = {
                    ResellerMediaHelper.copyToClipboard(
                        context = context,
                        text = previewCaption,
                        toastMessage = "Description & specs copied!"
                    )
                    onFeedback("Description & specs copied to clipboard")
                },
                border = BorderStroke(1.dp, WooPurple.copy(alpha = 0.7f)),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("share_option_copy")
            ) {
                Icon(Icons.Default.ContentCopy, contentDescription = null, tint = WooPurple, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Copy Description & Specs", fontWeight = FontWeight.Bold, color = WooPurple)
            }

            // Save ALL Gallery Images to Photos
            OutlinedButton(
                enabled = !isBusy && totalImages > 0,
                onClick = {
                    statusNote = null
                    progressDone = 0
                    progressTotal = totalImages
                    isSavingImages = true
                    scope.launch {
                        val saved = ResellerMediaHelper.saveImagesToGallery(
                            context = context,
                            product = product,
                            extraVariationImageUrls = extraVariationImageUrls,
                            onProgress = { done, total ->
                                progressDone = done
                                progressTotal = total
                            }
                        )
                        isSavingImages = false
                        val note = ResellerMediaHelper.buildPartialShareNote(saved, totalImages)
                        val msg = note ?: "Saved all $saved photo(s) to Photos / Gallery"
                        statusNote = note
                        onFeedback(msg)
                        if (saved > 0 && note == null) {
                            onDismiss()
                        }
                    }
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("share_option_save_gallery")
            ) {
                if (isSavingImages) {
                    CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Saving to Photos ($progressDone/$progressTotal)...", maxLines = 1)
                } else {
                    Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Save All $totalImages Photo(s) to Gallery",
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
