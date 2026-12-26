package `in`.org.worg.cart.ui.components.reseller

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import `in`.org.worg.cart.data.model.WooProduct
import `in`.org.worg.cart.ui.components.shared.WorgRadius
import `in`.org.worg.cart.ui.theme.WooSharePurple
import `in`.org.worg.cart.ui.theme.WooSuccessGreen
import `in`.org.worg.cart.util.ResellerMediaHelper
import `in`.org.worg.cart.util.formatInr
import kotlinx.coroutines.launch

/**
 * Full **Share Product** modal bottom sheet supporting both regular shoppers and approved resellers:
 * - Horizontal multi-image selector across all unique images (featured + gallery + variation) with
 *   per-image checkboxes, "Select All" toggle, and live selected count.
 * - White-label toggle (default ON for approved resellers): "Hide supplier name & order link".
 * - Editable caption preview (HTML stripped, omitting blank spec lines and wholesale prices).
 * - Direct Share to WhatsApp, Share to Instagram, More Apps (Share All), Copy Caption Only, and
 *   Save Selected Images (MediaStore -> Pictures/WORGCART/<safe_name>).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShareToEarnSheet(
    product: WooProduct,
    customSellingPrice: Double?,
    onDismiss: () -> Unit,
    onFeedback: (String) -> Unit = {},
    extraVariationImageUrls: List<String> = emptyList(),
    isReseller: Boolean = true,
    productUrl: String? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val allImageUrls = remember(product, extraVariationImageUrls) {
        ResellerMediaHelper.collectAllProductImageUrls(product, extraVariationImageUrls)
    }
    val selectedMap = remember(product.id, allImageUrls) {
        mutableStateMapOf<String, Boolean>().apply {
            allImageUrls.forEach { put(it, true) }
        }
    }
    val selectedUrls = allImageUrls.filter { selectedMap[it] == true }
    val allSelected = allImageUrls.isNotEmpty() && selectedUrls.size == allImageUrls.size

    var hideBrandAndWholesale by remember(product.id, isReseller) { mutableStateOf(isReseller) }
    var captionManuallyEdited by remember(product.id) { mutableStateOf(false) }
    val generatedCaption = remember(product, customSellingPrice, hideBrandAndWholesale, isReseller, productUrl) {
        ResellerMediaHelper.generateProductShareCaption(
            product = product,
            customSellingPrice = customSellingPrice,
            hideBrandAndWholesale = hideBrandAndWholesale,
            isReseller = isReseller,
            productUrl = productUrl
        )
    }
    var editableCaption by remember(product.id) { mutableStateOf(generatedCaption) }
    LaunchedEffect(generatedCaption) {
        if (!captionManuallyEdited) {
            editableCaption = generatedCaption
        }
    }

    var isSharingImages by remember { mutableStateOf(false) }
    var isSavingImages by remember { mutableStateOf(false) }
    var activeTarget by remember { mutableStateOf<ResellerMediaHelper.ShareTarget?>(null) }
    var progressDone by remember { mutableIntStateOf(0) }
    var progressTotal by remember { mutableIntStateOf(0) }
    var statusNote by remember { mutableStateOf<String?>(null) }
    val isBusy = isSharingImages || isSavingImages

    val selectedCountLabel = if (selectedUrls.size == 1) "1 image selected" else "${selectedUrls.size} images selected"

    fun triggerShare(target: ResellerMediaHelper.ShareTarget) {
        if (isBusy) return
        statusNote = null
        activeTarget = target
        progressDone = 0
        progressTotal = selectedUrls.size
        isSharingImages = true
        scope.launch {
            val result = ResellerMediaHelper.shareSelectedProductImages(
                context = context,
                selectedUrls = selectedUrls,
                caption = editableCaption.trim(),
                productTitle = product.cleanName,
                productSku = product.sku,
                target = target,
                onProgress = { done, total ->
                    progressDone = done
                    progressTotal = total
                }
            )
            isSharingImages = false
            activeTarget = null
            statusNote = result.note
            val msg = result.note ?: if (result.sharedCount > 0) {
                "Shared ${result.sharedCount} image(s) — caption copied!"
            } else {
                "Caption copied & ready to share"
            }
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
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Share Product",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = product.cleanName,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (isReseller && customSellingPrice != null && customSellingPrice > (product.resellerPrice ?: product.price)) {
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

            // 1. Horizontal Image Selector (All unique images)
            if (allImageUrls.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = selectedCountLabel,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.testTag("share_selected_count_label")
                        )
                        TextButton(
                            onClick = {
                                val next = !allSelected
                                allImageUrls.forEach { selectedMap[it] = next }
                            },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            modifier = Modifier.testTag("share_select_all_toggle")
                        ) {
                            Text(
                                text = if (allSelected) "Deselect All" else "Select All",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = WooSharePurple
                            )
                        }
                    }

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("share_image_selector_row")
                    ) {
                        itemsIndexed(allImageUrls) { index, url ->
                            val isSelected = selectedMap[url] == true
                            Box(
                                modifier = Modifier
                                    .size(72.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .border(
                                        width = if (isSelected) 2.5.dp else 1.dp,
                                        color = if (isSelected) WooSharePurple else MaterialTheme.colorScheme.outlineVariant,
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                    .clickable(enabled = !isBusy) {
                                        selectedMap[url] = !isSelected
                                    }
                                    .testTag("share_image_thumb_$index")
                            ) {
                                AsyncImage(
                                    model = url,
                                    contentDescription = "Product image ${index + 1}",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(4.dp)
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(if (isSelected) WooSharePurple else Color.Black.copy(alpha = 0.45f))
                                        .border(1.5.dp, Color.White, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = "Selected",
                                            tint = Color.White,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 2. White-label Toggle
            Surface(
                shape = RoundedCornerShape(WorgRadius.md),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(
                            text = "Hide supplier name & order link",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (hideBrandAndWholesale) {
                                "Clean white-label caption (no wholesale cost or WORGCART link)"
                            } else {
                                "Includes product order link"
                            },
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = hideBrandAndWholesale,
                        onCheckedChange = {
                            hideBrandAndWholesale = it
                            captionManuallyEdited = false
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = WooSharePurple
                        ),
                        modifier = Modifier.testTag("share_hide_brand_switch")
                    )
                }
            }

            // 3. Editable Caption Preview
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Caption Preview (Editable)",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (captionManuallyEdited) {
                        TextButton(
                            onClick = {
                                captionManuallyEdited = false
                                editableCaption = generatedCaption
                            },
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Text("Reset", fontSize = 11.sp, color = WooSharePurple, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                OutlinedTextField(
                    value = editableCaption,
                    onValueChange = {
                        editableCaption = it
                        captionManuallyEdited = true
                    },
                    minLines = 5,
                    maxLines = 8,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = WooSharePurple,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("share_caption_input")
                )
            }

            // Inline status / partial failure note
            if (!statusNote.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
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

            // Progress banner when downloading/preparing images
            if (isBusy) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = WooSharePurple.copy(alpha = 0.1f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CircularProgressIndicator(
                            color = WooSharePurple,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(16.dp)
                        )
                        val label = when {
                            isSavingImages && progressTotal > 0 -> "Saving $progressDone/$progressTotal images..."
                            isSavingImages -> "Saving images..."
                            progressTotal > 0 -> "Preparing $progressDone/$progressTotal images..."
                            else -> "Preparing caption..."
                        }
                        Text(
                            text = label,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = WooSharePurple
                        )
                    }
                }
            }

            // 4. Primary Action Buttons (Purple #7C3AED rounded styling)
            Button(
                enabled = !isBusy,
                onClick = { triggerShare(ResellerMediaHelper.ShareTarget.WHATSAPP) },
                colors = ButtonDefaults.buttonColors(containerColor = WooSharePurple),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("share_option_whatsapp")
            ) {
                if (isSharingImages && activeTarget == ResellerMediaHelper.ShareTarget.WHATSAPP) {
                    CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Preparing $progressDone/$progressTotal images...", fontWeight = FontWeight.Bold, maxLines = 1)
                } else {
                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Share to WhatsApp",
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    enabled = !isBusy,
                    onClick = { triggerShare(ResellerMediaHelper.ShareTarget.INSTAGRAM) },
                    colors = ButtonDefaults.buttonColors(containerColor = WooSharePurple.copy(alpha = 0.9f)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("share_option_instagram")
                ) {
                    if (isSharingImages && activeTarget == ResellerMediaHelper.ShareTarget.INSTAGRAM) {
                        CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                    } else {
                        Text(
                            text = "Share to Instagram",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                OutlinedButton(
                    enabled = !isBusy,
                    onClick = { triggerShare(ResellerMediaHelper.ShareTarget.CHOOSER) },
                    border = BorderStroke(1.dp, WooSharePurple),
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
                        color = WooSharePurple,
                        maxLines = 1
                    )
                }
            }

            // 5. Secondary Row: Copy Caption Only + Save Selected Images
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    enabled = !isBusy,
                    onClick = {
                        ResellerMediaHelper.copyToClipboard(
                            context = context,
                            text = editableCaption.trim(),
                            toastMessage = "Caption copied to clipboard!"
                        )
                        onFeedback("Caption copied to clipboard")
                    },
                    border = BorderStroke(1.dp, WooSharePurple.copy(alpha = 0.7f)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("share_option_copy")
                ) {
                    Icon(Icons.Default.ContentCopy, contentDescription = null, tint = WooSharePurple, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Copy Caption",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = WooSharePurple,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                OutlinedButton(
                    enabled = !isBusy && selectedUrls.isNotEmpty(),
                    onClick = {
                        statusNote = null
                        progressDone = 0
                        progressTotal = selectedUrls.size
                        isSavingImages = true
                        scope.launch {
                            val saved = ResellerMediaHelper.saveImagesToGallery(
                                context = context,
                                product = product,
                                selectedUrls = selectedUrls,
                                onProgress = { done, total ->
                                    progressDone = done
                                    progressTotal = total
                                }
                            )
                            isSavingImages = false
                            val note = ResellerMediaHelper.buildPartialShareNote(saved, selectedUrls.size)
                            val msg = note ?: "Saved $saved image(s) to Pictures/WORGCART"
                            statusNote = note
                            android.widget.Toast.makeText(context, msg, android.widget.Toast.LENGTH_SHORT).show()
                            onFeedback(msg)
                        }
                    },
                    border = BorderStroke(1.dp, WooSharePurple.copy(alpha = 0.7f)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("share_option_save_gallery")
                ) {
                    Icon(Icons.Default.Download, contentDescription = null, tint = WooSharePurple, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Save Images",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = WooSharePurple,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
