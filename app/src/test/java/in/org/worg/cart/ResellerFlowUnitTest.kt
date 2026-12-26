package `in`.org.worg.cart

import `in`.org.worg.cart.data.model.WooAttribute
import `in`.org.worg.cart.data.model.WooCategoryRef
import `in`.org.worg.cart.data.model.WooCustomer
import `in`.org.worg.cart.data.model.WooImage
import `in`.org.worg.cart.data.model.WooProduct
import `in`.org.worg.cart.util.ResellerMediaHelper
import `in`.org.worg.cart.util.isValidIndianPhone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class ResellerFlowUnitTest {

    private fun sampleProduct(
        name: String = "WORGCART Royal Banarasi Silk Saree",
        description: String = "Handwoven by Heritage Weavers on worg.org.in. Wholesale price: ₹899. Reseller cost ₹899. Soft pure silk drape.",
        price: String = "1499.00",
        resellerPriceString: String? = "899.00",
        vendorName: String = "Heritage Weavers"
    ): WooProduct {
        return WooProduct(
            id = 501,
            name = name,
            description = description,
            shortDescription = "Pure Banarasi silk saree",
            priceString = price,
            regularPriceString = "1999.00",
            salePriceString = price,
            resellerPriceString = resellerPriceString,
            vendorName = vendorName,
            categories = listOf(WooCategoryRef(id = 12, name = "Ethnic Wear")),
            attributes = listOf(
                WooAttribute(name = "Size", options = listOf("Free Size")),
                WooAttribute(name = "Color", options = listOf("Royal Maroon", "Gold")),
                WooAttribute(name = "Fabric", options = listOf("Banarasi Silk"))
            )
        )
    }

    @Test
    fun `margin calculation returns positive difference and clamps negative to zero`() {
        assertEquals(600.0, ResellerMediaHelper.calculateResellerMargin(899.0, 1499.0), 0.001)
        assertEquals(0.0, ResellerMediaHelper.calculateResellerMargin(899.0, 899.0), 0.001)
        assertEquals(0.0, ResellerMediaHelper.calculateResellerMargin(899.0, 750.0), 0.001)
    }

    @Test
    fun `quick margin chip additions produce valid reseller prices`() {
        val wholesale = 899.0
        val quickChips = listOf(100, 200, 300, 500)
        quickChips.forEach { add ->
            val customerPrice = wholesale + add
            assertNull(ResellerMediaHelper.validateResellerPrice(wholesale, customerPrice))
            assertEquals(add.toDouble(), ResellerMediaHelper.calculateResellerMargin(wholesale, customerPrice), 0.001)
        }
    }

    @Test
    fun `price validation rejects below wholesale and zero or NaN values`() {
        val wholesale = 899.0
        assertNotNull(ResellerMediaHelper.validateResellerPrice(wholesale, 898.0))
        assertNotNull(ResellerMediaHelper.validateResellerPrice(wholesale, 0.0))
        assertNotNull(ResellerMediaHelper.validateResellerPrice(wholesale, -100.0))
        assertNotNull(ResellerMediaHelper.validateResellerPrice(wholesale, Double.NaN))
        assertNull(ResellerMediaHelper.validateResellerPrice(wholesale, 899.0))
        assertNull(ResellerMediaHelper.validateResellerPrice(wholesale, 1299.0))
    }

    @Test
    fun `white label share caption strips brand vendor and wholesale price`() {
        val product = sampleProduct()
        val caption = ResellerMediaHelper.generateCustomerShareCaption(
            product = product,
            customSellingPrice = 1599.0,
            hideBrandAndWholesale = true
        )

        assertFalse("Must not leak WORGCART brand", caption.contains("worgcart", ignoreCase = true))
        assertFalse("Must not leak domain", caption.contains("worg.org.in", ignoreCase = true))
        assertFalse("Must not leak vendor name", caption.contains("Heritage Weavers", ignoreCase = true))
        assertFalse("Must not leak wholesale keyword", caption.contains("wholesale", ignoreCase = true))
        assertFalse("Must not leak reseller keyword", caption.contains("reseller", ignoreCase = true))
        assertFalse("Must not leak wholesale price 899", caption.contains("899"))

        assertTrue("Must include custom selling price", caption.contains("1,599") || caption.contains("1599"))
        assertTrue("Must include spec bullets", caption.contains("• Category: Ethnic Wear"))
        assertTrue("Must include fabric spec", caption.contains("• Fabric/Material: Banarasi Silk"))
        assertTrue("Must include sizes spec", caption.contains("• Sizes: Free Size"))
    }

    @Test
    fun `share caption without custom price omits price line and keeps white label safety`() {
        val product = sampleProduct()
        val caption = ResellerMediaHelper.generateCustomerShareCaption(
            product = product,
            customSellingPrice = null,
            hideBrandAndWholesale = true
        )

        assertFalse(caption.contains("Price:"))
        assertFalse(caption.contains("899"))
        assertFalse(caption.contains("worgcart", ignoreCase = true))
    }

    @Test
    fun `non hidden share caption may include brand hashtag`() {
        val product = sampleProduct()
        val caption = ResellerMediaHelper.generateCustomerShareCaption(
            product = product,
            customSellingPrice = 1499.0,
            hideBrandAndWholesale = false
        )

        assertTrue(caption.contains("#WORGCART"))
        assertTrue(caption.contains("1,499") || caption.contains("1499"))
    }

    @Test
    fun `reseller capability strictly gates guest customer and pending roles`() {
        val guest = WooCustomer(id = 0, email = "", firstName = "Guest", role = "guest", isConnected = false)
        val customer = WooCustomer(id = 1, email = "c@example.com", firstName = "Priya", role = "customer", isConnected = true)
        val customerWithToggle = WooCustomer(id = 2, email = "c2@example.com", firstName = "Priya", role = "customer", isConnected = true, isResellerMode = true)
        val pendingReseller = WooCustomer(id = 3, email = "p@example.com", firstName = "Asha", role = "reseller_pending", isConnected = true)
        val approvedReseller = WooCustomer(id = 4, email = "r@example.com", firstName = "Meera", role = "reseller", isConnected = true)
        val admin = WooCustomer(id = 5, email = "a@example.com", firstName = "Admin", role = "administrator", isConnected = true)

        assertFalse(guest.hasResellerCapability)
        assertTrue(customer.hasResellerCapability)
        assertTrue(customerWithToggle.hasResellerCapability)
        assertTrue(pendingReseller.hasResellerCapability)
        assertTrue(pendingReseller.isResellerPending)
        assertTrue(approvedReseller.hasResellerCapability)
        assertTrue(admin.hasResellerCapability)
    }

    @Test
    fun `onboarding validators accept valid Indian formats and reject invalid ones`() {
        assertTrue(ResellerMediaHelper.isValidUpiId("shop.name@okaxis"))
        assertTrue(ResellerMediaHelper.isValidUpiId("9876543210@ybl"))
        assertFalse(ResellerMediaHelper.isValidUpiId("invalid-upi"))
        assertFalse(ResellerMediaHelper.isValidUpiId("@okaxis"))

        assertTrue(ResellerMediaHelper.isValidIfsc("HDFC0001234"))
        assertTrue(ResellerMediaHelper.isValidIfsc("sbin0000456"))
        assertFalse(ResellerMediaHelper.isValidIfsc("HDFC1001234"))
        assertFalse(ResellerMediaHelper.isValidIfsc("HDFC00012"))

        assertTrue(ResellerMediaHelper.isValidBankAccount("123456789012"))
        assertFalse(ResellerMediaHelper.isValidBankAccount("12345"))
        assertFalse(ResellerMediaHelper.isValidBankAccount("1234567890123456789"))

        assertTrue(isValidIndianPhone("9876543210"))
        assertTrue(isValidIndianPhone("+91 98765 43210"))
        assertFalse(isValidIndianPhone("1234567890"))
        assertFalse(isValidIndianPhone("98765"))
    }

    @Test
    fun `collectAllProductImageUrls merges featured gallery and variation images deduplicated in order`() {
        val product = WooProduct(
            id = 777,
            name = "Silk Kurta Set",
            featuredImageUrl = "https://cdn.example.com/featured.webp",
            images = listOf(
                WooImage(id = 1, src = "https://cdn.example.com/featured.webp"),
                WooImage(id = 2, src = "  https://cdn.example.com/gallery1.png  "),
                WooImage(id = 3, src = ""),
                WooImage(id = 4, src = "ftp://invalid.example.com/skip.jpg"),
                WooImage(id = 5, src = "https://cdn.example.com/gallery2.jpg")
            ),
            variationImageUrls = listOf(
                "https://cdn.example.com/gallery2.jpg",
                "https://cdn.example.com/var_red.avif",
                "   "
            )
        )

        val collected = ResellerMediaHelper.collectAllProductImageUrls(
            product = product,
            extraVariationImageUrls = listOf("https://cdn.example.com/var_blue.jpg", "https://cdn.example.com/var_red.avif")
        )

        assertEquals(
            listOf(
                "https://cdn.example.com/featured.webp",
                "https://cdn.example.com/gallery1.png",
                "https://cdn.example.com/gallery2.jpg",
                "https://cdn.example.com/var_red.avif",
                "https://cdn.example.com/var_blue.jpg"
            ),
            collected
        )
        assertEquals(product.allUniqueImageUrls + "https://cdn.example.com/var_blue.jpg", collected)
    }

    @Test
    fun `buildPartialShareNote reports exact partial failure and null on full success`() {
        assertNull(ResellerMediaHelper.buildPartialShareNote(sharedCount = 5, totalCount = 5))
        assertEquals(
            "Shared 4 of 5 images — 1 failed",
            ResellerMediaHelper.buildPartialShareNote(sharedCount = 4, totalCount = 5)
        )
        assertEquals(
            "Couldn't download images — caption copied & shared",
            ResellerMediaHelper.buildPartialShareNote(sharedCount = 0, totalCount = 3)
        )
        assertEquals(
            "No product images available — shared caption only",
            ResellerMediaHelper.buildPartialShareNote(sharedCount = 0, totalCount = 0)
        )
    }

    @Test
    fun `white label share caption strips html includes sku and hides wholesale price`() {
        val product = sampleProduct(
            description = "<p><strong>Handwoven</strong> soft silk drape.</p><ul><li>Includes blouse piece</li><li>Zari border</li></ul><p>Wholesale price: ₹899 on WORGCART</p>"
        ).copy(sku = "BS-501-MRN")

        val caption = ResellerMediaHelper.generateCustomerShareCaption(
            product = product,
            customSellingPrice = 1699.0,
            hideBrandAndWholesale = true
        )

        assertFalse("HTML tags must be stripped", caption.contains("<p>") || caption.contains("<strong>") || caption.contains("<li>"))
        assertTrue("SKU must be included", caption.contains("• Code / SKU: BS-501-MRN"))
        assertTrue("Bullet item text must remain readable", caption.contains("Includes blouse piece"))
        assertTrue("Custom selling price must be included", caption.contains("1,699") || caption.contains("1699"))
        assertFalse("Must not leak wholesale price", caption.contains("899"))
        assertFalse("Must not leak brand", caption.contains("worgcart", ignoreCase = true))
    }

    @Test
    fun `cleanupOldSharedImages removes files older than one hour and keeps recent ones`() {
        val tempCache = createTempDir(prefix = "worg_share_test")
        try {
            val sharedDir = File(tempCache, ResellerMediaHelper.SHARED_IMAGES_DIR).apply { mkdirs() }
            val oldFile = File(sharedDir, "old.jpg").apply {
                writeBytes(byteArrayOf(1, 2, 3))
                setLastModified(System.currentTimeMillis() - (2 * ResellerMediaHelper.ONE_HOUR_MILLIS))
            }
            val freshFile = File(sharedDir, "fresh.jpg").apply {
                writeBytes(byteArrayOf(4, 5, 6))
                setLastModified(System.currentTimeMillis() - (5 * 60 * 1000L))
            }

            val deleted = ResellerMediaHelper.cleanupOldSharedImages(tempCache)

            assertEquals(1, deleted)
            assertFalse("Old cached image should be deleted", oldFile.exists())
            assertTrue("Recent cached image should remain", freshFile.exists())
        } finally {
            tempCache.deleteRecursively()
        }
    }

    @Test
    fun `order level reseller margin calculates profit and clamps below cost to zero`() {
        assertEquals(350.0, ResellerMediaHelper.calculateOrderResellerMargin(orderTotal = 1250.0, customerCollectTotal = 1600.0), 0.001)
        assertEquals(0.0, ResellerMediaHelper.calculateOrderResellerMargin(orderTotal = 1250.0, customerCollectTotal = 1250.0), 0.001)
        assertEquals(0.0, ResellerMediaHelper.calculateOrderResellerMargin(orderTotal = 1250.0, customerCollectTotal = 999.0), 0.001)
    }

    @Test
    fun `order level quick margin chips update customer collect total accurately`() {
        val orderTotal = 1250.0
        listOf(100, 200, 300, 500).forEach { chip ->
            val updatedCollect = ResellerMediaHelper.applyQuickMarginChip(orderTotal, chip)
            assertEquals(orderTotal + chip, updatedCollect, 0.001)
            assertNull(ResellerMediaHelper.validateCustomerCollectTotal(orderTotal, updatedCollect))
            assertEquals(chip.toDouble(), ResellerMediaHelper.calculateOrderResellerMargin(orderTotal, updatedCollect), 0.001)
        }
    }

    @Test
    fun `customer collect total validation rejects invalid and below cost values`() {
        val orderTotal = 1250.0
        assertNotNull(ResellerMediaHelper.validateCustomerCollectTotal(orderTotal, null))
        assertNotNull(ResellerMediaHelper.validateCustomerCollectTotal(orderTotal, 0.0))
        assertNotNull(ResellerMediaHelper.validateCustomerCollectTotal(orderTotal, -50.0))
        assertNotNull(ResellerMediaHelper.validateCustomerCollectTotal(orderTotal, Double.NaN))
        assertNotNull(ResellerMediaHelper.validateCustomerCollectTotal(orderTotal, 1249.99))
        assertNull(ResellerMediaHelper.validateCustomerCollectTotal(orderTotal, 1250.0))
        assertNull(ResellerMediaHelper.validateCustomerCollectTotal(orderTotal, 1550.0))
    }

    @Test
    fun `item count label handles singular and plural cleanly`() {
        assertEquals("0 items", ResellerMediaHelper.formatItemCountLabel(0))
        assertEquals("1 item", ResellerMediaHelper.formatItemCountLabel(1))
        assertEquals("2 items", ResellerMediaHelper.formatItemCountLabel(2))
        assertEquals("12 items", ResellerMediaHelper.formatItemCountLabel(12))
    }

    @Test
    fun `product share caption strips html omits blank specs and hides brand link when white label on`() {
        val product = WooProduct(
            id = 901,
            name = "WORGCART Festive Kurti",
            slug = "festive-kurti",
            sku = "FK-901",
            shortDescription = "<p>Soft <b>breathable</b> kurti. Wholesale price: ₹450 on worg.org.in</p>",
            priceString = "450.00",
            resellerPriceString = "450.00",
            vendorName = "Jaipur Looms",
            categories = listOf(WooCategoryRef(id = 1, name = "Ethnic Wear")),
            attributes = listOf(
                WooAttribute(name = "Fabric", options = listOf("Pure Cotton")),
                WooAttribute(name = "Work", options = listOf("Hand Embroidery"))
                // Intentionally omitting Neck and Sleeve
            )
        )

        val whiteLabelCaption = ResellerMediaHelper.generateProductShareCaption(
            product = product,
            customSellingPrice = 899.0,
            hideBrandAndWholesale = true,
            isReseller = true
        )

        assertTrue(whiteLabelCaption.contains("*Festive Kurti*"))
        assertTrue(whiteLabelCaption.contains("Price: ₹899 (Incl. taxes)"))
        assertTrue(whiteLabelCaption.contains("SKU: FK-901 | Fabric: Pure Cotton"))
        assertTrue(whiteLabelCaption.contains("Work: Hand Embroidery"))
        assertFalse("Must omit blank Neck label", whiteLabelCaption.contains("Neck:"))
        assertFalse("Must omit blank Sleeve label", whiteLabelCaption.contains("Sleeve:"))
        assertFalse("Must strip HTML tags", whiteLabelCaption.contains("<p>") || whiteLabelCaption.contains("<b>"))
        assertFalse("Must omit Order now link in white-label mode", whiteLabelCaption.contains("Order now:"))
        assertFalse("Must omit WORGCART brand", whiteLabelCaption.contains("worgcart", ignoreCase = true))
        assertFalse("Must omit domain", whiteLabelCaption.contains("worg.org.in", ignoreCase = true))
        assertFalse("Must omit wholesale cost", whiteLabelCaption.contains("450"))
        assertTrue(whiteLabelCaption.contains("#EthnicWear #Kurti #Fashion"))

        val brandedCaption = ResellerMediaHelper.generateProductShareCaption(
            product = product,
            customSellingPrice = null,
            hideBrandAndWholesale = false,
            isReseller = false
        )
        assertTrue("Branded mode should include order link", brandedCaption.contains("Order now: https://worg.org.in/product/festive-kurti"))
        assertTrue("Branded mode should show product price", brandedCaption.contains("Price: ₹450 (Incl. taxes)"))
    }

    @Test
    fun `reseller white label caption omits price when no custom selling price is set`() {
        val product = sampleProduct(price = "799.00", resellerPriceString = "599.00")
        val caption = ResellerMediaHelper.generateProductShareCaption(
            product = product,
            customSellingPrice = null,
            hideBrandAndWholesale = true,
            isReseller = true
        )
        assertFalse("Must not leak wholesale price line", caption.contains("Price:"))
        assertFalse("Must not leak 599", caption.contains("599"))
    }

    @Test
    fun `safe image file prefix prefers sanitized sku and falls back to title`() {
        assertEquals("FK-901_M", ResellerMediaHelper.buildSafeImageFilePrefix("FK 901_M", "Some Title"))
        assertEquals("Festive_Silk_Kurti", ResellerMediaHelper.buildSafeImageFilePrefix("  ", "Festive Silk Kurti!"))
    }

    @Test
    fun `multi role customer containing reseller grants capability regardless of case or primary role`() {
        val dualRoleVendorPrimary = WooCustomer(
            id = 42,
            email = "dual@example.com",
            firstName = "Meera",
            role = "vendor",
            roles = listOf("vendor", "Reseller"),
            isConnected = true
        )
        assertTrue(dualRoleVendorPrimary.hasVendorCapability)
        assertTrue(dualRoleVendorPrimary.hasResellerCapability)

        val pendingOnly = WooCustomer(
            id = 43,
            email = "pending@example.com",
            firstName = "Asha",
            role = "customer",
            roles = listOf("customer", "reseller_pending"),
            isConnected = true
        )
        assertTrue(pendingOnly.hasResellerCapability)
        assertTrue(pendingOnly.isResellerPending)
    }

    @Test
    fun `store config exposes consistent free shipping threshold and standard fee defaults`() {
        val cfg = `in`.org.worg.cart.data.model.WooStoreConfig()
        assertEquals(999.0, cfg.freeShippingThreshold, 0.001)
        assertEquals(49.0, cfg.standardShippingFee, 0.001)
    }
}
