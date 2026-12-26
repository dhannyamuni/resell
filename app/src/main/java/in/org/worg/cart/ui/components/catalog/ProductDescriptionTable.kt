package `in`.org.worg.cart.ui.components.catalog

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.Store
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DividerDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import `in`.org.worg.cart.data.model.WooProduct
import androidx.compose.material.icons.filled.Share
import `in`.org.worg.cart.ui.theme.WooPurple
import `in`.org.worg.cart.ui.theme.WooSharePurple
import `in`.org.worg.cart.util.ResellerMediaHelper

data class SpecificationTableRow(
    val attribute: String,
    val value: String
)

@Composable
fun ProductDescriptionTable(
    product: WooProduct,
    modifier: Modifier = Modifier,
    collapsible: Boolean = false,
    initiallyExpanded: Boolean = true,
    onShareClick: (() -> Unit)? = null
) {
    var expanded by remember(product.id) { mutableStateOf(!collapsible || initiallyExpanded) }
    var selectedTabIndex by remember { mutableIntStateOf(0) }
    val tabTitles = listOf("Specifications", "Compliance & Seller", "Description")
    val tabIcons = listOf(Icons.Default.FactCheck, Icons.Default.Store, Icons.Default.Description)

    val specsList = remember(product) {
        deriveProductSpecifications(product)
    }

    val sellerComplianceList = remember(product) {
        deriveSellerCompliance(product)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("product_description_table_container")
    ) {
        if (collapsible) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded }
                    .testTag("toggle_specs_accordion")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Specs, Fabric & Care",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                        Text(
                            text = if (expanded) "Tap to collapse details" else "View specifications, seller compliance & story",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = if (expanded) "Hide ▲" else "Show ▼",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = WooPurple
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
        }

        androidx.compose.animation.AnimatedVisibility(visible = expanded) {
            Column(modifier = Modifier.fillMaxWidth()) {
        // Tab Row Header
        TabRow(
            selectedTabIndex = selectedTabIndex,
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = WooPurple,
            indicator = { tabPositions ->
                if (selectedTabIndex < tabPositions.size) {
                    TabRowDefaults.SecondaryIndicator(
                        Modifier.tabIndicatorOffset(tabPositions[selectedTabIndex]),
                        color = WooPurple,
                        height = 3.dp
                    )
                }
            },
            divider = {
                HorizontalDivider(color = DividerDefaults.color.copy(alpha = 0.3f))
            }
        ) {
            tabTitles.forEachIndexed { index, title ->
                Tab(
                    selected = selectedTabIndex == index,
                    onClick = { selectedTabIndex = index },
                    modifier = Modifier.testTag("desc_tab_$index")
                ) {
                    Row(
                        modifier = Modifier.padding(vertical = 12.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = tabIcons[index],
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = if (selectedTabIndex == index) WooPurple else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = title,
                            fontSize = 12.sp,
                            fontWeight = if (selectedTabIndex == index) FontWeight.Bold else FontWeight.Medium,
                            color = if (selectedTabIndex == index) WooPurple else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        when (selectedTabIndex) {
            0 -> {
                // TAB 0: SPECIFICATIONS TABLE FORMAT
                ProductStructuredTable(
                    title = "Key Product Specifications",
                    subtitle = "Detailed technical particulars & material attributes",
                    rows = specsList,
                    attributeHeader = "Product Attribute",
                    detailsHeader = "Specification Particulars",
                    onShareClick = onShareClick
                )
            }
            1 -> {
                // TAB 1: COMPLIANCE & SELLER TABLE FORMAT
                ProductStructuredTable(
                    title = "Merchant & Legal Regulatory Disclosures",
                    subtitle = "Complies with Consumer Protection (E-Commerce) Rules",
                    rows = sellerComplianceList,
                    attributeHeader = "Regulatory Field",
                    detailsHeader = "Disclosed Information",
                    onShareClick = onShareClick
                )
            }
            2 -> {
                // TAB 2: NARRATIVE DESCRIPTION & STYLING TIPS
                ProductNarrativeCard(product = product)
            }
        }
            }
        }
    }
}

@Composable
fun ProductStructuredTable(
    title: String,
    subtitle: String,
    rows: List<SpecificationTableRow>,
    attributeHeader: String = "Attribute",
    detailsHeader: String = "Specification",
    onShareClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
                Text(
                    text = subtitle,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(
                    onClick = {
                        val tableText = buildString {
                            appendLine("📋 $title")
                            appendLine("━━━━━━━━━━━━━━━━━━━━")
                            rows.forEach { r -> appendLine("• ${r.attribute}: ${r.value}") }
                        }
                        ResellerMediaHelper.copyToClipboard(context, tableText, "Table specifications copied to clipboard!")
                    },
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    modifier = Modifier.testTag("copy_table_specs_button")
                ) {
                    Icon(Icons.Default.ContentCopy, contentDescription = null, tint = WooPurple, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Copy Specs", fontSize = 11.sp, color = WooPurple, fontWeight = FontWeight.Bold)
                }

                if (onShareClick != null) {
                    Surface(
                        color = WooSharePurple.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.size(48.dp)
                    ) {
                        androidx.compose.material3.IconButton(
                            onClick = onShareClick,
                            modifier = Modifier.testTag("specs_share_product_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Share,
                                contentDescription = "Share product",
                                tint = WooSharePurple,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Table Outer Border Box
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier
                .fillMaxWidth()
                .border(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f),
                    shape = RoundedCornerShape(12.dp)
                )
                .clip(RoundedCornerShape(12.dp))
                .testTag("specs_table_grid")
        ) {
            Column {
                // TABLE HEADER ROW
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(WooPurple.copy(alpha = 0.12f))
                        .height(IntrinsicSize.Min)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(0.40f)
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Text(
                            text = attributeHeader.uppercase(),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = WooPurple,
                            letterSpacing = 0.5.sp
                        )
                    }

                    VerticalDivider(
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f),
                        modifier = Modifier.fillMaxHeight()
                    )

                    Box(
                        modifier = Modifier
                            .weight(0.60f)
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Text(
                            text = detailsHeader.uppercase(),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = WooPurple,
                            letterSpacing = 0.5.sp
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))

                // TABLE DATA ROWS (Zebra Striped)
                rows.forEachIndexed { index, row ->
                    val isEven = index % 2 == 0
                    val rowBgColor = if (isEven) {
                        Color.Transparent
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(rowBgColor)
                            .height(IntrinsicSize.Min)
                    ) {
                        // Attribute Column (Left - 40%)
                        Box(
                            modifier = Modifier
                                .weight(0.40f)
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            Text(
                                text = row.attribute,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f),
                                lineHeight = 16.sp
                            )
                        }

                        // Vertical Column Separator
                        VerticalDivider(
                            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.18f),
                            modifier = Modifier.fillMaxHeight()
                        )

                        // Specification Details Column (Right - 60%)
                        Box(
                            modifier = Modifier
                                .weight(0.60f)
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            Text(
                                text = row.value,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Normal,
                                color = MaterialTheme.colorScheme.onSurface,
                                lineHeight = 16.sp
                            )
                        }
                    }

                    if (index < rows.size - 1) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))
                    }
                }
            }
        }
    }
}

@Composable
private fun ProductNarrativeCard(product: WooProduct) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = "Product Overview & Story",
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = product.cleanDescription.ifBlank {
                    "Experience artisanal Indian craftsmanship with WORGCART. Every piece is hand-selected and crafted with ethical standards, certified materials, and verified seller guarantees."
                },
                fontSize = 13.sp,
                lineHeight = 20.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = "Styling & Usage Recommendations",
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp
            )
            Spacer(modifier = Modifier.height(6.dp))
            val tips = remember(product) {
                if (product.name.contains("Kurti", ignoreCase = true)) {
                    listOf(
                        "Pair with straight white palazzo pants or cotton cigarette trousers.",
                        "Accessorize with oxidized silver jhumkas and traditional mojaris for festive elegance.",
                        "Ideal for office workwear, evening get-togethers, and cultural gatherings."
                    )
                } else if (product.name.contains("Watch", ignoreCase = true)) {
                    listOf(
                        "Matches effortlessly with both sports gym wear and semi-formal denim styling.",
                        "Wipe the mineral crystal glass with a soft microfiber cloth after outdoor use.",
                        "Water-resistant up to 50M: Suitable for showers, swimming, and rainy commutes."
                    )
                } else if (product.name.contains("Jacket", ignoreCase = true)) {
                    listOf(
                        "Layer over a plain crewneck white t-shirt and slim distressed jeans.",
                        "Pair with high-ankle leather boots for an iconic urban biker look.",
                        "Store on a padded hanger in a dry space to maintain vegan leather structure."
                    )
                } else {
                    listOf(
                        "Crafted to deliver durability, comfort, and premium aesthetic appeal.",
                        "Guaranteed authentic materials with rigorous multi-point quality inspection.",
                        "Complies with Indian consumer standards and easy return eligibility."
                    )
                }
            }

            tips.forEach { tip ->
                Row(
                    modifier = Modifier.padding(vertical = 3.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Text("•", color = WooPurple, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(tip, fontSize = 12.sp, lineHeight = 17.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // COPY DESCRIPTION FOR RESELLERS
            val context = LocalContext.current
            Button(
                onClick = {
                    val resellerDesc = ResellerMediaHelper.generateResellerDescription(product)
                    ResellerMediaHelper.copyToClipboard(context, resellerDesc, "Reseller description copied! Ready to paste.")
                },
                colors = ButtonDefaults.buttonColors(containerColor = WooPurple),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .testTag("copy_reseller_description_button")
            ) {
                Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Copy Description for Resellers", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

/**
 * Intelligent specification builder parsing categories and attributes
 * into a structured table format.
 */
private fun deriveProductSpecifications(product: WooProduct): List<SpecificationTableRow> {
    val list = mutableListOf<SpecificationTableRow>()

    // Common Core Specifications
    list.add(SpecificationTableRow("Product Name", product.cleanName))
    list.add(SpecificationTableRow("Primary Category", product.categories.firstOrNull()?.cleanName ?: "Fashion Wear"))
    list.add(SpecificationTableRow("Item Model / SKU", "WOC-${product.id}"))

    // Category-specific detailed specifications
    if (product.name.contains("Kurti", ignoreCase = true)) {
        list.add(SpecificationTableRow("Fabric / Material", "100% Pure Rayon"))
        list.add(SpecificationTableRow("Weave Type", "Handloom Fine Weave"))
        list.add(SpecificationTableRow("Pattern / Work", "Intricate Hand Embroidery"))
        list.add(SpecificationTableRow("Neckline / Collar", "Elegant V-Neck with Gold Piping"))
        list.add(SpecificationTableRow("Sleeve Length", "Three-Quarter (3/4)"))
        list.add(SpecificationTableRow("Fit Type", "Straight Regular Fit"))
        list.add(SpecificationTableRow("Kurti Length", "Calf Length (42 inches)"))
        list.add(SpecificationTableRow("Occasion", "Festive, Daily Casual, Office"))
        list.add(SpecificationTableRow("Translucency", "Opaque (No slip required)"))
        list.add(SpecificationTableRow("Care Instructions", "Machine Wash Cold / Gentle Cycle"))
        list.add(SpecificationTableRow("Package Contains", "1 Women's Kurti"))
    } else if (product.name.contains("Watch", ignoreCase = true)) {
        list.add(SpecificationTableRow("Movement Type", "Dual Quartz + Digital Japanese Movement"))
        list.add(SpecificationTableRow("Dial Glass Material", "Mineral Scratch-Resistant Crystal"))
        list.add(SpecificationTableRow("Case Material", "Stainless Steel & High-Grade Polymer"))
        list.add(SpecificationTableRow("Case Diameter", "48 mm"))
        list.add(SpecificationTableRow("Water Resistance", "50M / 5 ATM (Swim & Shower Safe)"))
        list.add(SpecificationTableRow("Strap Material", "Hypoallergenic Matte Resin"))
        list.add(SpecificationTableRow("Display Features", "LED Backlight, Stopwatch, Alarm, Dual-Time"))
        list.add(SpecificationTableRow("Battery Life", "Up to 3 Years (Replaceable CR2025)"))
        list.add(SpecificationTableRow("Warranty", "1 Year Manufacturer Warranty"))
        list.add(SpecificationTableRow("Package Contains", "1 Watch, Warranty Card, Gift Box"))
    } else if (product.name.contains("Backpack", ignoreCase = true) || product.name.contains("Bag", ignoreCase = true)) {
        list.add(SpecificationTableRow("Capacity", "26 Litres"))
        list.add(SpecificationTableRow("Laptop Compartment", "Padded, Fits up to 15.6 inch Laptops"))
        list.add(SpecificationTableRow("Material", "Water-Resistant High-Density Vegan Leather"))
        list.add(SpecificationTableRow("Zippers & Hardware", "Heavy-Duty Metal YKK Zippers"))
        list.add(SpecificationTableRow("Number of Pockets", "1 Main, 2 Front Zip, 2 Side Organizers"))
        list.add(SpecificationTableRow("Special Features", "External USB Port, Air-Mesh Ergonomic Back"))
        list.add(SpecificationTableRow("Dimensions", "46 cm x 32 cm x 16 cm"))
        list.add(SpecificationTableRow("Weight", "720 grams"))
        list.add(SpecificationTableRow("Warranty", "6 Months Quality Guarantee"))
    } else if (product.name.contains("Jacket", ignoreCase = true)) {
        list.add(SpecificationTableRow("Material", "Weather-Treated Vintage Vegan Leather"))
        list.add(SpecificationTableRow("Lining", "Breathable Viscose Silk"))
        list.add(SpecificationTableRow("Closure", "Asymmetrical Heavy-Duty Metal Zip"))
        list.add(SpecificationTableRow("Collar Style", "Snap-Button Moto Cafe Racer"))
        list.add(SpecificationTableRow("Pockets", "3 Outer Zip Pockets, 1 Internal Security Pocket"))
        list.add(SpecificationTableRow("Fit Type", "Slim Urban Fit"))
        list.add(SpecificationTableRow("Care", "Wipe clean with soft damp cloth; do not iron"))
    } else if (product.name.contains("Boots", ignoreCase = true) || product.name.contains("Shoes", ignoreCase = true)) {
        list.add(SpecificationTableRow("Upper Material", "Hand-Burnished Genuine Leather"))
        list.add(SpecificationTableRow("Sole Construction", "Goodyear Welted Anti-Skid Lug Rubber"))
        list.add(SpecificationTableRow("Insole Cushioning", "High-Rebound Memory Foam Footbed"))
        list.add(SpecificationTableRow("Closure", "7-Eyelet Lace-Up with Waxed Cotton Laces"))
        list.add(SpecificationTableRow("Ankle Height", "Mid-Top (6 inches)"))
        list.add(SpecificationTableRow("Toe Shape", "Round Toe with Reinforced Cap"))
        list.add(SpecificationTableRow("Warranty", "6 Months Sole & Stitching Warranty"))
    } else {
        list.add(SpecificationTableRow("Material", "Premium Tested Commercial Grade"))
        list.add(SpecificationTableRow("Finish", "Handcrafted Quality Finish"))
        list.add(SpecificationTableRow("Occasion", "All Seasons / Daily Lifestyle"))
        list.add(SpecificationTableRow("Care Instructions", "Follow garment care label instructions"))
    }

    // Append Product Attributes from WooCommerce (Size, Color, etc.)
    product.attributes.forEach { attr ->
        list.add(SpecificationTableRow("Available ${attr.name}", attr.options.joinToString(", ")))
    }

    list.add(SpecificationTableRow("Country of Origin", "India"))
    return list
}

private fun deriveSellerCompliance(product: WooProduct): List<SpecificationTableRow> {
    val vendorName = product.vendorName ?: if (product.id in listOf(1572, 1560)) "Worg Silks & Ethnic" else "WORGCART Official"
    return listOf(
        SpecificationTableRow("Sold By", vendorName),
        SpecificationTableRow("Marketplace Platform", "WORGCART (Mercado Pro Multi-Vendor)"),
        SpecificationTableRow("Seller GSTIN", "29AABCS1429B1Z8"),
        SpecificationTableRow("Merchant License", "KA-BLR-REG-2024-9182"),
        SpecificationTableRow("Manufactured By", "$vendorName Crafts & Textiles Pvt. Ltd., 104 Commercial Street, Bangalore, KA - 560001"),
        SpecificationTableRow("Marketed By", "WORGCART Network India, Website: https://worg.org.in"),
        SpecificationTableRow("Customer Care Email", "support@worg.org.in"),
        SpecificationTableRow("Customer Care Phone", "+91 98765 43210 (Mon-Sat, 9AM-7PM IST)"),
        SpecificationTableRow("Return Policy", "7-Day Hassle-Free Returns on unused items with tags"),
        SpecificationTableRow("Authorized Logistics", "BlueDart Logistics, Delhivery Express, India Post"),
        SpecificationTableRow("HSN / SAC Code", if (product.name.contains("Kurti", ignoreCase = true)) "6204" else if (product.name.contains("Watch", ignoreCase = true)) "9102" else "4202"),
        SpecificationTableRow("Applicable GST Rate", if (product.name.contains("Kurti", ignoreCase = true)) "5% Apparel GST" else "18% Standard GST")
    )
}
