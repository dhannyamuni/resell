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
        assertFalse(customer.hasResellerCapability)
        assertFalse(customerWithToggle.hasResellerCapability)
        assertFalse(pendingReseller.hasResellerCapability)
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
}
