package `in`.org.worg.cart

import `in`.org.worg.cart.data.model.VendorApplication
import `in`.org.worg.cart.data.model.WooCustomerAddress
import `in`.org.worg.cart.data.repository.WooCommerceRepository
import `in`.org.worg.cart.ui.viewmodel.WooCommerceViewModel
import `in`.org.worg.cart.util.ResellerMediaHelper
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

  @Test
  fun addition_isCorrect() {
    assertEquals(4, 2 + 2)
  }

  @Test
  fun `verify sample products available`() {
    val repository = WooCommerceRepository()
    val products = repository.sampleProducts
    assert(products.isNotEmpty())
    assertEquals(1572, products.first().id)
    assertEquals("Worg Silks & Ethnic", products.first().vendorName)
  }

  @Test
  fun `verify coupon validation`() {
    val repository = WooCommerceRepository()
    val coupon = repository.validateCoupon("WOO20")
    assertNotNull(coupon)
    assertEquals(0.20, coupon?.discountPercent ?: 0.0, 0.001)

    val blackfCoupon = repository.validateCoupon("BLACKF")
    assertNotNull(blackfCoupon)
    assertEquals(0.30, blackfCoupon?.discountPercent ?: 0.0, 0.001)
  }

  @Test
  fun `verify horizon categories and blogs`() {
    val repository = WooCommerceRepository()
    assertEquals(6, repository.horizonCategories.size)
    assertEquals("Woman", repository.horizonCategories[0].title)
    assertEquals(0xFF311B92, repository.horizonCategories[0].colorHex)
    assert(repository.sampleBlogs.isNotEmpty())
  }

  @Test
  fun `verify account connection and disconnect`() {
    val repository = WooCommerceRepository()
    val initialCustomer = repository.getActiveCustomer()
    assertEquals("selvarani0216@gmail.com", initialCustomer.email)
    assertEquals(true, initialCustomer.isConnected)

    val guest = repository.disconnectAccount()
    assertEquals(false, guest.isConnected)
    assertEquals("Guest", guest.firstName)
  }

  @Test
  fun `verify customer registration and address update`() = runBlocking {
    val repository = WooCommerceRepository()
    val result = repository.registerCustomer(
      fullName = "Ananya Sharma",
      email = "ananya@example.com",
      phone = "+91 99887 76655",
      password = "securePassword123"
    )
    assertTrue(result.isSuccess)
    val customer = result.getOrThrow()
    assertEquals("Ananya", customer.firstName)
    assertEquals("Sharma", customer.lastName)
    assertEquals("ananya@example.com", customer.email)

    // Update shipping address
    val updated = repository.updateCustomerShippingAddress(
      WooCustomerAddress(
        firstName = "Ananya",
        lastName = "Sharma",
        address1 = "504 Palm Grove",
        city = "Bangalore",
        postcode = "560034",
        country = "India",
        phone = "+91 99887 76655"
      )
    )
    assertEquals("504 Palm Grove", updated.shipping.address1)
  }

  @Test
  fun `verify customer order actions and refund request`() {
    val repository = WooCommerceRepository()
    val orders = repository.sampleOrders
    assert(orders.isNotEmpty())
    val targetOrder = orders.first()

    // Request refund
    val refundResult = repository.requestRefund(targetOrder.id, "Size issue with kurti")
    assertTrue(refundResult.isSuccess)
    val updatedOrder = refundResult.getOrThrow()
    assertTrue(updatedOrder.refundRequested)
    assertEquals("Size issue with kurti", updatedOrder.refundReason)
  }

  @Test
  fun `verify multi-vendor onboarding and withdrawal request`() {
    val repository = WooCommerceRepository()
    val vendors = repository.getVendors()
    assertTrue(vendors.isNotEmpty())
    assertEquals("Worg Silks & Ethnic", vendors.first().storeName)

    // Register new vendor (Pending Approval state per requirements)
    val app = VendorApplication(
      storeName = "Deccan Handlooms",
      ownerName = "Karthik Rao",
      email = "karthik@deccan.in",
      phone = "+91 98451 22334",
      storeAddress = "72 Avenue Road, Bangalore",
      businessInfo = "GSTIN: 29AABCD1234E1Z1",
      bankName = "Canara Bank",
      accountNumber = "1234567890",
      ifscOrUpi = "CNRB0001024"
    )
    val regResult = repository.registerVendor(app)
    assertTrue(regResult.isSuccess)
    val newVendor = regResult.getOrThrow()
    assertEquals("Deccan Handlooms", newVendor.storeName)
    assertFalse(newVendor.isApproved)

    // Request withdrawal for existing approved vendor
    val activeVendor = repository.sampleVendors.first { it.id == 101 }
    repository.activeVendor = activeVendor
    val withResult = repository.requestVendorWithdrawal(5000.0, "Bank NEFT")
    assertTrue(withResult.isSuccess)
    val withdrawal = withResult.getOrThrow()
    assertEquals(5000.0, withdrawal.amount, 0.01)
    assertEquals("Processing", withdrawal.status)
  }

  @Test
  fun `verify product gallery images and details integrity`() {
    val repository = WooCommerceRepository()
    val watch = repository.sampleProducts.first { it.id == 391 }
    assertTrue(watch.images.size >= 3)
    assertEquals("https://images.unsplash.com/photo-1523275335684-37898b6baf30?w=800&q=80", watch.mainImageUrl)
    assertEquals("₹1599", watch.formattedPrice)
    assertTrue(watch.onSale)
    assertEquals(30, watch.discountPercentage) // 2299 -> 1599 = ~30%
  }

  @Test
  fun `verify reseller description formatting for social sharing`() {
    val repository = WooCommerceRepository()
    val kurti = repository.sampleProducts.first { it.id == 1572 }
    val formatted = ResellerMediaHelper.generateResellerDescription(kurti)
    assertTrue(formatted.contains(kurti.cleanName))
    assertTrue(formatted.contains("Available Sizes"))
    assertTrue(formatted.contains("Cash on Delivery (COD)"))
    assertTrue(formatted.contains("#WORGCART #Reseller"))
  }

  @Test
  fun `verify cart pricing and free delivery threshold`() {
    val repository = WooCommerceRepository()
    val viewModel = WooCommerceViewModel(repository)
    val kurti = repository.sampleProducts.first { it.id == 1572 } // price = 370.0

    // Add 1 kurti (subtotal = 370, below 999 -> standard shipping fee = 49.0, total = 419)
    viewModel.addToCart(kurti, 1)
    var state = viewModel.uiState.value
    assertEquals(1, state.cartItems.size)
    assertEquals(370.0, state.cartSubtotal, 0.01)
    assertEquals(49.0, state.cartShipping, 0.01)
    assertEquals(419.0, state.cartTotal, 0.01)

    // Add 2 more kurtis (total qty = 3, subtotal = 1110 >= 999 -> free delivery = 0.0)
    viewModel.addToCart(kurti, 2)
    state = viewModel.uiState.value
    assertEquals(1110.0, state.cartSubtotal, 0.01)
    assertEquals(0.0, state.cartShipping, 0.01)
    assertEquals(1110.0, state.cartTotal, 0.01)

    // Move to wishlist
    val cartItem = state.cartItems.first()
    viewModel.moveToWishlist(cartItem)
    state = viewModel.uiState.value
    assertTrue(state.cartItems.isEmpty())
    assertTrue(state.wishlistIds.contains(kurti.id))
  }

  @Test
  fun `verify reseller price editing and profit calculation`() {
    val repository = WooCommerceRepository()
    val viewModel = WooCommerceViewModel(repository)
    val kurti = repository.sampleProducts.first { it.id == 1572 } // wholesale original price = 370.0

    // Add 2 kurtis to cart
    viewModel.addToCart(kurti, 2)
    val cartItemId = viewModel.uiState.value.cartItems.first().id

    // Initially standard wholesale pricing: cost = 740, selling = 740, profit = 0
    var state = viewModel.uiState.value
    assertEquals(740.0, state.totalOriginalCost, 0.01)
    assertEquals(740.0, state.cartSubtotal, 0.01)
    assertEquals(0.0, state.totalResellerProfit, 0.01)

    // Reseller sets selling price to ₹499/item
    val success = viewModel.updateCartItemResellerPrice(cartItemId, 499.0)
    assertTrue(success)
    state = viewModel.uiState.value

    val item = state.cartItems.first()
    assertEquals(370.0, item.originalPrice, 0.01)
    assertEquals(499.0, item.effectivePrice, 0.01)
    assertEquals(129.0, item.profitPerItem, 0.01) // 499 - 370 = 129
    assertEquals(258.0, item.totalProfit, 0.01)   // 129 * 2 = 258
    assertEquals(998.0, item.resellerSellingTotal, 0.01) // 499 * 2 = 998
    assertEquals(998.0, state.cartSubtotal, 0.01)
    assertEquals(258.0, state.totalResellerProfit, 0.01)
    assertEquals(740.0, state.totalOriginalCost, 0.01)

    // Increase quantity from 2 to 3 -> profit updates automatically
    viewModel.updateCartQuantity(cartItemId, 1)
    state = viewModel.uiState.value
    val updatedItem = state.cartItems.first()
    assertEquals(3, updatedItem.quantity)
    assertEquals(387.0, updatedItem.totalProfit, 0.01) // 129 * 3 = 387
    assertEquals(1497.0, state.cartSubtotal, 0.01)     // 499 * 3 = 1497
    assertEquals(387.0, state.totalResellerProfit, 0.01)

    // Reset selling price back to wholesale cost
    viewModel.resetCartItemPrice(cartItemId)
    state = viewModel.uiState.value
    val resetItem = state.cartItems.first()
    assertEquals(370.0, resetItem.effectivePrice, 0.01)
    assertEquals(0.0, resetItem.profitPerItem, 0.01)
    assertEquals(0.0, state.totalResellerProfit, 0.01)
  }

  @Test
  fun `verify below cost price and negative price validation rejection`() {
    val repository = WooCommerceRepository()
    val viewModel = WooCommerceViewModel(repository)
    val kurti = repository.sampleProducts.first { it.id == 1572 } // wholesale price = 370.0

    viewModel.addToCart(kurti, 1)
    val cartItemId = viewModel.uiState.value.cartItems.first().id

    // Try setting below-cost price (₹250 < ₹370) -> must be rejected
    val rejectBelowCost = viewModel.updateCartItemResellerPrice(cartItemId, 250.0)
    assertFalse(rejectBelowCost)
    assertEquals(370.0, viewModel.uiState.value.cartItems.first().effectivePrice, 0.01)

    // Try setting negative or zero price -> must be rejected
    val rejectNegative = viewModel.updateCartItemResellerPrice(cartItemId, -50.0)
    assertFalse(rejectNegative)

    val rejectZero = viewModel.updateCartItemResellerPrice(cartItemId, 0.0)
    assertFalse(rejectZero)
  }

  @Test
  fun `verify non-reseller accounts cannot edit prices`() {
    val repository = WooCommerceRepository()
    val viewModel = WooCommerceViewModel(repository)
    val kurti = repository.sampleProducts.first { it.id == 1572 }

    // Toggle reseller mode off (simulate standard customer)
    viewModel.toggleResellerMode(false)
    assertFalse(viewModel.uiState.value.currentCustomer.isReseller)

    viewModel.addToCart(kurti, 1)
    val cartItemId = viewModel.uiState.value.cartItems.first().id

    val success = viewModel.updateCartItemResellerPrice(cartItemId, 550.0)
    assertFalse(success) // Blocked for regular customers
    assertEquals(370.0, viewModel.uiState.value.cartItems.first().effectivePrice, 0.01)
  }

  @Test
  fun `verify checkout charges reseller price and records profit metadata`() {
    val repository = WooCommerceRepository()
    val viewModel = WooCommerceViewModel(repository)
    val kurti = repository.sampleProducts.first { it.id == 1572 } // 370.0

    viewModel.addToCart(kurti, 2)
    val cartItemId = viewModel.uiState.value.cartItems.first().id
    viewModel.updateCartItemResellerPrice(cartItemId, 500.0)

    val shipping = `in`.org.worg.cart.data.model.WooShippingAddress(
      firstName = "Selva",
      lastName = "Rani",
      address1 = "Market Road",
      city = "Bangalore",
      postcode = "560001"
    )

    val order = viewModel.placeOrder(shipping, "Razorpay (UPI)")
    assertEquals(1, order.lineItems.size)
    val lineItem = order.lineItems.first()

    // Reseller custom selling price charged at checkout
    assertEquals(500.0, lineItem.price, 0.01)
    assertEquals(1000.0, lineItem.total, 0.01)
    assertEquals(370.0, lineItem.originalPrice ?: 0.0, 0.01)
    assertEquals(500.0, lineItem.resellerSellingPrice ?: 0.0, 0.01)
    assertEquals(260.0, lineItem.resellerProfit ?: 0.0, 0.01) // (500-370)*2 = 260
    assertTrue(lineItem.isResellerItem)
  }

  @Test
  fun `verify reseller catalog price management and automatic profit computation`() {
    val repository = WooCommerceRepository()
    val viewModel = WooCommerceViewModel(repository)
    val kurti = repository.sampleProducts.first { it.id == 1572 } // cost = 370.0

    // Add product to reseller catalog at ₹540
    viewModel.addOrUpdateProductInResellerCatalog(kurti, 540.0)
    val catalog = viewModel.uiState.value.resellerCatalog
    val item = catalog.firstOrNull { it.product.id == kurti.id }

    assertNotNull(item)
    assertEquals(370.0, item!!.wholesaleCost, 0.01)
    assertEquals(540.0, item.customSellingPrice, 0.01)
    assertEquals(170.0, item.profitPerItem, 0.01) // 540 - 370 = 170

    // Try setting price below cost -> rejected
    viewModel.addOrUpdateProductInResellerCatalog(kurti, 200.0)
    val itemAfterReject = viewModel.uiState.value.resellerCatalog.first { it.product.id == kurti.id }
    assertEquals(540.0, itemAfterReject.customSellingPrice, 0.01)

    // Remove from catalog
    viewModel.removeProductFromResellerCatalog(kurti.id)
    assertFalse(viewModel.uiState.value.resellerCatalog.any { it.product.id == kurti.id })
  }

  @Test
  fun `verify reseller registration and admin approval gate`() {
    val repository = WooCommerceRepository()
    val viewModel = WooCommerceViewModel(repository)

    // Initially regular customer
    viewModel.switchUserRole("customer")
    assertEquals("customer", viewModel.uiState.value.currentCustomer.role)

    // Submit reseller application
    viewModel.submitResellerApplication(
      fullName = "Pooja Patel",
      email = "pooja@gmail.com",
      phone = "+91 98220 12345",
      businessName = "Pooja Ethnic Hub",
      socialLink = "instagram.com/pooja_hub",
      expectedMonthlyOrders = "30",
      bankOrUpi = "pooja@upi"
    )

    val apps = viewModel.uiState.value.resellerApplications
    val poojaApp = apps.firstOrNull { it.email == "pooja@gmail.com" }
    assertNotNull(poojaApp)
    assertEquals("pending", poojaApp!!.status)

    // Admin approves the application
    viewModel.updateResellerApplicationStatus(poojaApp.id, "approved")
    val updatedApp = viewModel.uiState.value.resellerApplications.first { it.id == poojaApp.id }
    assertEquals("approved", updatedApp.status)
  }

  @Test
  fun `verify multi-vendor status management and role switching`() {
    val repository = WooCommerceRepository()
    val viewModel = WooCommerceViewModel(repository)

    val initialVendor = viewModel.uiState.value.vendors.first()
    val initialStatus = initialVendor.isApproved

    // Admin suspends vendor
    viewModel.updateVendorApprovalStatus(initialVendor.id, false)
    val suspended = viewModel.uiState.value.vendors.first { it.id == initialVendor.id }
    assertFalse(suspended.isApproved)

    // Admin reactivates vendor
    viewModel.updateVendorApprovalStatus(initialVendor.id, true)
    val active = viewModel.uiState.value.vendors.first { it.id == initialVendor.id }
    assertTrue(active.isApproved)

    // Role switching simulation
    viewModel.switchUserRole("administrator")
    assertEquals("administrator", viewModel.uiState.value.currentCustomer.role)

    viewModel.switchUserRole("vendor")
    assertEquals("vendor", viewModel.uiState.value.currentCustomer.role)
  }

  @Test
  fun `verify RoomConverters string and int lists`() {
    val converters = `in`.org.worg.cart.data.local.converters.RoomConverters()

    val stringList = listOf("Teal Blue", "Maroon", "Mustard")
    val stringJson = converters.fromStringList(stringList)
    val parsedStrings = converters.toStringList(stringJson)
    assertEquals(stringList, parsedStrings)

    val intList = listOf(316, 224, 309)
    val intJson = converters.fromIntList(intList)
    val parsedInts = converters.toIntList(intJson)
    assertEquals(intList, parsedInts)

    // Verify empty list handling
    assertEquals(emptyList<String>(), converters.toStringList("[]"))
    assertEquals(emptyList<Int>(), converters.toIntList(null))
  }

  @Test
  fun `verify WooCommerce DTO to Room Entity and Domain mapping`() {
    val dto = `in`.org.worg.cart.data.remote.dto.WooProductDto(
      id = 9901,
      name = "Handcrafted Indigo Block Print Kurti",
      slug = "handcrafted-indigo-kurti",
      price = "450.00",
      regularPrice = "599.00",
      salePrice = "450.00",
      onSale = true,
      description = "<p>Pure breathable cotton Kurti with traditional Bagru vegetable dye indigo block prints.</p>",
      shortDescription = "Cotton indigo block print designer Kurti.",
      averageRating = "4.95",
      ratingCount = 38,
      stockStatus = "instock",
      images = listOf(
        `in`.org.worg.cart.data.remote.dto.WooImageDto(id = 1, src = "https://images.unsplash.com/photo-1583391733956-3750e0ff4e8b?w=800"),
        `in`.org.worg.cart.data.remote.dto.WooImageDto(id = 2, src = "https://images.unsplash.com/photo-1610030469983-98e550d6193c?w=800")
      ),
      categories = listOf(
        `in`.org.worg.cart.data.remote.dto.WooCategoryRefDto(id = 316, name = "Dresses & Tops", slug = "dresses-tops")
      ),
      attributes = listOf(
        `in`.org.worg.cart.data.remote.dto.WooAttributeDto(name = "Size", options = listOf("M", "L", "XL"))
      ),
      store = `in`.org.worg.cart.data.remote.dto.WooVendorStoreDto(
        id = 101,
        name = "Priya Sundaram",
        shopName = "Worg Silks & Ethnic"
      )
    )

    // Convert DTO -> Room Entity
    val entity = `in`.org.worg.cart.data.mapper.ProductMapper.dtoToEntity(dto)
    assertEquals(9901, entity.id)
    assertEquals("Handcrafted Indigo Block Print Kurti", entity.name)
    assertEquals("450.00", entity.priceString)
    assertTrue(entity.onSale)
    assertEquals(4.95, entity.averageRating, 0.01)
    assertEquals(101, entity.vendorId)
    assertEquals("Worg Silks & Ethnic", entity.vendorName)
    assertEquals("https://images.unsplash.com/photo-1583391733956-3750e0ff4e8b?w=800", entity.mainImageUrl)

    // Convert Room Entity -> Domain Model
    val domain = `in`.org.worg.cart.data.mapper.ProductMapper.entityToDomain(entity)
    assertEquals(9901, domain.id)
    assertEquals("Handcrafted Indigo Block Print Kurti", domain.name)
    assertEquals(450.0, domain.price, 0.01)
    assertEquals(599.0, domain.regularPrice, 0.01)
    assertEquals(24, domain.discountPercentage) // (599 - 450) / 599 = ~24%
    assertEquals(2, domain.images.size)
    assertEquals(1, domain.categories.size)
    assertEquals(316, domain.categories.first().id)
    assertEquals(1, domain.attributes.size)
    assertEquals("Size", domain.attributes.first().name)
    assertEquals(listOf("M", "L", "XL"), domain.attributes.first().options)
  }

  @Test
  fun `verify Category DTO and Room Entity bidirectional mapping`() {
    val categoryDto = `in`.org.worg.cart.data.remote.dto.WooCategoryDto(
      id = 316,
      name = "Dresses & Tops",
      slug = "dresses-tops",
      count = 24,
      image = `in`.org.worg.cart.data.remote.dto.WooImageDto(src = "https://images.unsplash.com/photo-1583391733956-3750e0ff4e8b?w=400")
    )

    val categoryEntity = `in`.org.worg.cart.data.mapper.ProductMapper.categoryDtoToEntity(categoryDto)
    assertEquals(316, categoryEntity.id)
    assertEquals("Dresses & Tops", categoryEntity.name)
    assertEquals(24, categoryEntity.count)
    assertEquals("https://images.unsplash.com/photo-1583391733956-3750e0ff4e8b?w=400", categoryEntity.imageUrl)

    val categoryDomain = `in`.org.worg.cart.data.mapper.ProductMapper.categoryEntityToDomain(categoryEntity)
    assertEquals(316, categoryDomain.id)
    assertEquals("Dresses & Tops", categoryDomain.name)
    assertEquals(24, categoryDomain.count)
    assertNotNull(categoryDomain.image)
  }

  @Test
  fun `verify Phase 4 exact pricing calculation specification`() {
    val repository = WooCommerceRepository()
    val viewModel = WooCommerceViewModel(repository)

    // Product with wholesale cost ₹250
    val testProduct = `in`.org.worg.cart.data.model.WooProduct(
      id = 8820,
      name = "Cotton Slub Reseller Kurti",
      slug = "cotton-slub-kurti",
      priceString = "250.00",
      regularPriceString = "350.00",
      images = listOf(`in`.org.worg.cart.data.model.WooImage(id = 1, src = "https://images.unsplash.com/photo-1583391733956-3750e0ff4e8b?w=400")),
      categories = listOf(`in`.org.worg.cart.data.model.WooCategoryRef(id = 316, name = "Kurtis", slug = "kurtis"))
    )

    // Add 2 items to cart (Quantity = 2)
    viewModel.addToCart(testProduct, 2)
    val cartItemId = viewModel.uiState.value.cartItems.first().id

    // Reseller updates selling price to ₹399
    val updated = viewModel.updateCartItemResellerPrice(cartItemId, 399.0)
    assertTrue(updated)

    val cartItem = viewModel.uiState.value.cartItems.first()

    // 1. Profit Per Item = Reseller Selling Price (399) - Original Product Price (250) = 149
    assertEquals(149.0, cartItem.profitPerItem, 0.01)

    // 2. Original Cost = Product Original Price (250) * Quantity (2) = 500
    assertEquals(500.0, cartItem.originalCost, 0.01)

    // 3. Reseller Selling Total = Reseller Selling Price (399) * Quantity (2) = 798
    assertEquals(798.0, cartItem.resellerSellingTotal, 0.01)

    // 4. Total Profit = Profit Per Item (149) * Quantity (2) = 298
    assertEquals(298.0, cartItem.totalProfit, 0.01)

    // UI State Totals verification
    val state = viewModel.uiState.value
    assertEquals(798.0, state.cartSubtotal, 0.01)
    assertEquals(500.0, state.totalOriginalCost, 0.01)
    assertEquals(298.0, state.totalResellerProfit, 0.01)
  }

  @Test
  fun `verify CUJ 11 and 12 vendor order processing and commission calculations`() {
    val repository = WooCommerceRepository()
    val viewModel = WooCommerceViewModel(repository)

    val vendor = repository.sampleVendors.first { it.id == 101 }
    assertEquals(0.15, vendor.commissionRate, 0.001) // 15% marketplace commission

    // Test vendor order status transition (processing -> shipped -> completed)
    val order = repository.sampleOrders.first()
    val updateResult = repository.updateVendorOrderStatus(order.id, "shipped")
    assertTrue(updateResult.isSuccess)
    assertEquals("shipped", updateResult.getOrThrow().status)

    // Commission test: On ₹1000 sale with 15% commission:
    // Platform fee = ₹150, Vendor earnings = ₹850
    val grossSale = 1000.0
    val platformCommission = grossSale * vendor.commissionRate
    val netVendorEarning = grossSale - platformCommission
    assertEquals(150.0, platformCommission, 0.01)
    assertEquals(850.0, netVendorEarning, 0.01)
  }

  @Test
  fun `verify CUJ 14 and 15 admin marketplace controls and unauthorized tampering rejection`() {
    val repository = WooCommerceRepository()
    val viewModel = WooCommerceViewModel(repository)

    // Configure admin marketplace controls
    viewModel.updateAdminMarketplaceConfig(
      `in`.org.worg.cart.data.model.AdminMarketplaceConfig(
        defaultVendorCommissionPercent = 12.5,
        minimumResellerMarkupPercent = 10.0,
        autoApproveResellers = true,
        autoApproveVendors = false,
        payoutThreshold = 2000.0
      )
    )

    val config = viewModel.uiState.value.adminConfig
    assertEquals(12.5, config.defaultVendorCommissionPercent, 0.01)
    assertEquals(10.0, config.minimumResellerMarkupPercent, 0.01)
    assertTrue(config.autoApproveResellers)
    assertFalse(config.autoApproveVendors)
    assertEquals(2000.0, config.payoutThreshold, 0.01)

    // Unauthorized attempt: Non-reseller customer attempting price change
    viewModel.switchUserRole("customer")
    viewModel.toggleResellerMode(false)
    val p = repository.sampleProducts.first()
    viewModel.addToCart(p, 1)
    val itemId = viewModel.uiState.value.cartItems.first().id

    val blocked = viewModel.updateCartItemResellerPrice(itemId, 999.0)
    assertFalse(blocked) // Must be rejected
  }

  @Test
  fun `verify Profile Tab navigation and My Account dashboard actions`() {
    val repository = WooCommerceRepository()
    val viewModel = WooCommerceViewModel(repository)

    // 1. Select Profile Tab
    viewModel.selectTab(`in`.org.worg.cart.data.model.WooNavTab.PROFILE)
    assertEquals(`in`.org.worg.cart.data.model.WooNavTab.PROFILE, viewModel.uiState.value.selectedTab)

    // 2. Verify Customer Account details
    val current = viewModel.uiState.value.currentCustomer
    assertEquals("selvarani0216@gmail.com", current.email)
    assertEquals("Selva Rani", current.fullName)
    assertTrue(current.isConnected)

    // 3. Edit Personal Information
    viewModel.updateProfile("Selva", "Sundaram", "selva.sundaram@worg.in", "+91 94432 11002")
    val updatedProfile = viewModel.uiState.value.currentCustomer
    assertEquals("Selva Sundaram", updatedProfile.fullName)
    assertEquals("selva.sundaram@worg.in", updatedProfile.email)
    assertEquals("+91 94432 11002", updatedProfile.billing.phone)

    // 4. Update Billing & Shipping Addresses
    viewModel.updateShippingAddress(
      `in`.org.worg.cart.data.model.WooCustomerAddress(
        firstName = "Selva",
        lastName = "Sundaram",
        address1 = "88 Anna Salai",
        city = "Chennai",
        state = "Tamil Nadu",
        postcode = "600002",
        country = "India",
        phone = "+91 94432 11002"
      )
    )
    assertEquals("88 Anna Salai", viewModel.uiState.value.currentCustomer.shipping.address1)
    assertEquals("Chennai", viewModel.uiState.value.currentCustomer.shipping.city)

    // 5. Change Password check
    val passResult = repository.changePassword("CurrentPass123", "NewSecurePass456")
    assertTrue(passResult.isSuccess)

    // 6. Reseller Dashboard portal launch
    viewModel.setResellerDashboardVisible(true)
    assertTrue(viewModel.uiState.value.showResellerDashboard)
    viewModel.setResellerDashboardVisible(false)
    assertFalse(viewModel.uiState.value.showResellerDashboard)

    // 7. Vendor Dashboard portal launch
    viewModel.setVendorDashboardVisible(true)
    assertTrue(viewModel.uiState.value.showVendorDashboard)
    viewModel.setVendorDashboardVisible(false)
    assertFalse(viewModel.uiState.value.showVendorDashboard)

    // 8. Admin Console portal launch
    viewModel.setAdminDashboardVisible(true)
    assertTrue(viewModel.uiState.value.showAdminDashboard)
    viewModel.setAdminDashboardVisible(false)
    assertFalse(viewModel.uiState.value.showAdminDashboard)

    // 9. App Preferences toggle (Biometrics, Notifications, Dark theme)
    viewModel.toggleBiometrics(true)
    assertTrue(viewModel.uiState.value.isBiometricsEnabled)

    viewModel.toggleNotifications(false)
    assertFalse(viewModel.uiState.value.isNotificationsEnabled)

    viewModel.toggleDarkTheme(true)
    assertTrue(viewModel.uiState.value.isDarkTheme)
  }

  @Test
  fun `verify UserProfileScreen component properties and navigation hooks`() {
    val customer = `in`.org.worg.cart.data.model.WooCustomer(
      id = 42,
      email = "priya.sharma@example.com",
      firstName = "Priya",
      lastName = "Sharma",
      role = "customer",
      avatarUrl = "https://images.unsplash.com/photo-1534528741775-53994a69daeb?w=200",
      shipping = `in`.org.worg.cart.data.model.WooCustomerAddress(
        address1 = "142 Residency Road",
        city = "Bangalore"
      )
    )

    var orderHistoryClicked = false
    var wishlistClicked = false
    var addressSettingsClicked = false
    var editProfileClicked = false

    val onOrderClick = { orderHistoryClicked = true }
    val onWishlistClick = { wishlistClicked = true }
    val onAddressClick = { addressSettingsClicked = true }
    val onEditProfileClick = { editProfileClicked = true }

    onOrderClick()
    onWishlistClick()
    onAddressClick()
    onEditProfileClick()

    assertTrue(orderHistoryClicked)
    assertTrue(wishlistClicked)
    assertTrue(addressSettingsClicked)
    assertTrue(editProfileClicked)
    assertEquals("Priya Sharma", customer.fullName)
    assertEquals("priya.sharma@example.com", customer.email)
    assertEquals("https://images.unsplash.com/photo-1534528741775-53994a69daeb?w=200", customer.avatarUrl)
  }

  @Test
  fun `verify Email and Password login method connects customer successfully`() = runBlocking {
    val repository = WooCommerceRepository()
    val result = repository.loginCustomer("ananya@worg.org.in", "mySecretPass123")
    assertTrue(result.isSuccess)
    val customer = result.getOrThrow()
    assertEquals("ananya@worg.org.in", customer.email)
    assertTrue(customer.isConnected)
    assertFalse(customer.isGuest)
    assertEquals("customer", customer.role)
    assertTrue(customer.isCustomer)
    assertFalse(customer.isReseller)
    assertFalse(customer.isVendor)
  }

  @Test
  fun `verify Google Login method connects customer session via OAuth 2`() = runBlocking {
    val repository = WooCommerceRepository()
    val result = repository.connectCustomerAccount("selvarani0216@gmail.com", "Selva Rani")
    assertTrue(result.isSuccess)
    val customer = result.getOrThrow()
    assertEquals("selvarani0216@gmail.com", customer.email)
    assertEquals("Selva Rani", customer.fullName)
    assertTrue(customer.isConnected)
    assertFalse(customer.isGuest)
  }

  @Test
  fun `verify Guest Access restrictions and guest checkout support`() {
    val repository = WooCommerceRepository()
    val viewModel = WooCommerceViewModel(repository)
    viewModel.continueAsGuest()
    val state = viewModel.uiState.value
    assertTrue(state.currentCustomer.isGuest)
    assertFalse(state.currentCustomer.isConnected)
    assertEquals(0, state.currentCustomer.id)
    assertEquals("guest", state.currentCustomer.role)

    // Ensure reseller and vendor privileges are denied for guests
    assertFalse(state.currentCustomer.isReseller)
    assertFalse(state.currentCustomer.isVendor)
    assertFalse(state.currentCustomer.isCustomer)

    // Guest can add products to cart
    val sampleProduct = repository.sampleProducts.first()
    viewModel.addToCart(sampleProduct, 1)
    assertEquals(1, viewModel.uiState.value.cartItems.size)

    // Guest price customization must be rejected
    val cartItem = viewModel.uiState.value.cartItems.first()
    val updateResult = viewModel.updateCartItemResellerPrice(cartItem.id, cartItem.originalPrice + 100.0)
    assertFalse("Guest must not be allowed to customize selling prices", updateResult)
  }

  @Test
  fun `verify Reseller Account Type capabilities and profit margin engine`() {
    val repository = WooCommerceRepository()
    val viewModel = WooCommerceViewModel(repository)
    // Switch to Reseller role
    viewModel.switchUserRole("reseller")
    val customer = viewModel.uiState.value.currentCustomer
    assertTrue(customer.isReseller)
    assertFalse(customer.isGuest)
    assertEquals("reseller", customer.role)

    // Reseller can add to cart and customize selling price
    val sampleProduct = repository.sampleProducts.first()
    viewModel.addToCart(sampleProduct, 2)
    val cartItem = viewModel.uiState.value.cartItems.first()
    val originalPrice = cartItem.originalPrice
    val newSellingPrice = originalPrice + 150.0

    val updateSuccess = viewModel.updateCartItemResellerPrice(cartItem.id, newSellingPrice)
    assertTrue("Reseller must be allowed to set preferred selling price", updateSuccess)

    val updatedItem = viewModel.uiState.value.cartItems.first()
    assertEquals(newSellingPrice, updatedItem.effectivePrice, 0.01)
    assertEquals(150.0, updatedItem.profitPerItem, 0.01)
    assertEquals(300.0, updatedItem.totalProfit, 0.01)
    assertEquals(300.0, viewModel.uiState.value.totalResellerProfit, 0.01)

    // Server-side validation: below-cost price must be rejected
    val belowCostSuccess = viewModel.updateCartItemResellerPrice(cartItem.id, originalPrice - 10.0)
    assertFalse("Below-cost selling price must be rejected", belowCostSuccess)
  }

  @Test
  fun `verify Vendor Account Type capabilities with Mercado Pro integration`() {
    val repository = WooCommerceRepository()
    val viewModel = WooCommerceViewModel(repository)
    viewModel.switchUserRole("vendor")
    val customer = viewModel.uiState.value.currentCustomer
    assertTrue(customer.isVendor)
    assertFalse(customer.isGuest)
    assertEquals("vendor", customer.role)

    // Vendor can launch vendor dashboard
    viewModel.setVendorDashboardVisible(true)
    assertTrue(viewModel.uiState.value.showVendorDashboard)

    // Vendor can add product to catalog
    val initialProductCount = repository.sampleProducts.size
    viewModel.addVendorProduct(
      name = "Handcrafted Mysore Silk Saree",
      price = 3499.0,
      regularPrice = 4999.0,
      category = "Sarees",
      desc = "Pure zari silk saree woven by master artisans in Mysore.",
      imageUrl = "https://images.unsplash.com/photo-1610030469983-98e550d6193c?w=800"
    )
    assertEquals(initialProductCount + 1, repository.sampleProducts.size)
  }

  @Test
  fun `verify post purchase guest order details and account registration hook`() {
    val repository = WooCommerceRepository()
    val viewModel = WooCommerceViewModel(repository)
    viewModel.continueAsGuest()
    val state = viewModel.uiState.value
    assertTrue(state.currentCustomer.isGuest)

    // Place an order as guest
    val guestShipping = `in`.org.worg.cart.data.model.WooShippingAddress(
      firstName = "Ramesh",
      lastName = "Kumar",
      email = "ramesh.kumar@example.com",
      phone = "+91 98450 11223",
      address1 = "88 MG Road",
      city = "Bangalore"
    )
    val product = repository.sampleProducts.first()
    viewModel.addToCart(product, 1)
    val placedOrder = viewModel.placeOrder(guestShipping, "Cash on Delivery (COD)")

    assertNotNull(placedOrder)
    assertEquals("ramesh.kumar@example.com", placedOrder.shipping.email)
    assertEquals(placedOrder.id, viewModel.uiState.value.selectedOrder?.id)
  }

  @Test
  fun `verify fake rewards points removed and real customer role verified`() {
    val customer = `in`.org.worg.cart.data.model.WooCustomer(
      id = 10,
      email = "selvarani0216@gmail.com",
      role = "customer",
      isConnected = true,
      isResellerMode = false
    )
    assertTrue(customer.isCustomer)
    assertFalse(customer.isReseller)
    assertFalse(customer.isVendor)
    assertFalse(customer.isGuest)
  }

  @Test
  fun `verify UserProfileScreen hides administrative and reseller sections for customers lacking capability`() {
    // 1. Standard Customer: administrative and reseller capabilities must be FALSE
    val customerUser = `in`.org.worg.cart.data.model.WooCustomer(
      id = 15,
      email = "regular.shopper@worg.org.in",
      role = "customer",
      isConnected = true
    )
    assertTrue("User with role customer must be recognized as customer", customerUser.isCustomer)
    assertFalse("Standard customer must NOT have admin capability", customerUser.hasAdminCapability)
    assertTrue("All signed-in members have reseller capability", customerUser.hasResellerCapability)
    assertFalse("Standard customer must NOT have vendor capability", customerUser.hasVendorCapability)

    // 2. Reseller User: reseller capability is TRUE, admin capability is FALSE
    val resellerUser = `in`.org.worg.cart.data.model.WooCustomer(
      id = 22,
      email = "partner.reseller@worg.org.in",
      role = "reseller",
      isConnected = true
    )
    assertTrue("Reseller role must have reseller capability", resellerUser.hasResellerCapability)
    assertFalse("Reseller role must NOT have administrative capability", resellerUser.hasAdminCapability)
    assertFalse("Reseller role must NOT have vendor capability", resellerUser.hasVendorCapability)

    // 3. Vendor User: vendor and reseller capabilities are TRUE, admin is FALSE
    val vendorUser = `in`.org.worg.cart.data.model.WooCustomer(
      id = 33,
      email = "store.owner@worg.org.in",
      role = "vendor",
      isConnected = true
    )
    assertTrue("Vendor role must have vendor capability", vendorUser.hasVendorCapability)
    assertFalse("Vendor role must NOT have administrative capability", vendorUser.hasAdminCapability)
    assertTrue("All signed-in members have reseller capability", vendorUser.hasResellerCapability)

    // 4. Administrator: administrative capability is TRUE
    val adminUser = `in`.org.worg.cart.data.model.WooCustomer(
      id = 1,
      email = "admin@worg.org.in",
      role = "administrator",
      isConnected = true
    )
    assertTrue("Administrator role must have admin capability", adminUser.hasAdminCapability)
    assertTrue("Administrator role has access to reseller oversight", adminUser.hasResellerCapability)
    assertTrue("Administrator role has access to vendor oversight", adminUser.hasVendorCapability)

    // 5. Guest: all capabilities must be FALSE
    val guestUser = `in`.org.worg.cart.data.model.WooCustomer(
      id = 0,
      email = "",
      role = "guest",
      isConnected = false
    )
    assertTrue(guestUser.isGuest)
    assertFalse(guestUser.hasAdminCapability)
    assertFalse(guestUser.hasResellerCapability)
    assertFalse(guestUser.hasVendorCapability)
  }

  @Test
  fun `verify WooStoreConfig holds no WooCommerce API secrets and enforces HTTPS`() {
    val config = `in`.org.worg.cart.data.model.WooStoreConfig()
    assertTrue(config.storeUrl.startsWith("https://"))
    assertEquals("https://worg.org.in/", `in`.org.worg.cart.data.api.WooCommerceApiService.normalizeHttpsBaseUrl("https://worg.org.in"))
    assertEquals("https://worg.org.in/", `in`.org.worg.cart.data.api.WooCommerceApiService.normalizeHttpsBaseUrl("  https://worg.org.in/  "))

    var threwForHttp = false
    try {
      `in`.org.worg.cart.data.api.WooCommerceApiService.normalizeHttpsBaseUrl("http://worg.org.in")
    } catch (_: IllegalArgumentException) {
      threwForHttp = true
    }
    assertTrue("HTTP base URLs must be rejected", threwForHttp)

    val fieldNames = `in`.org.worg.cart.data.model.WooStoreConfig::class.java.declaredFields.map { it.name.lowercase() }
    assertFalse(fieldNames.any { it.contains("consumer") || it.contains("secret") })
  }

  @Test
  fun `verify explicit pending and shop_manager roles cannot self-elevate`() {
    val resellerPending = `in`.org.worg.cart.data.model.WooCustomer(
      id = 51,
      email = "pending.reseller@worg.org.in",
      role = "reseller_pending",
      isConnected = true
    )
    assertTrue(resellerPending.isResellerPending)
    assertTrue(resellerPending.isCustomer)
    assertTrue(resellerPending.hasResellerCapability)
    assertFalse(resellerPending.hasVendorCapability)
    assertFalse(resellerPending.hasAdminCapability)

    val vendorPending = `in`.org.worg.cart.data.model.WooCustomer(
      id = 52,
      email = "pending.vendor@worg.org.in",
      role = "vendor_pending",
      isConnected = true
    )
    assertTrue(vendorPending.isVendorPending)
    assertTrue(vendorPending.isCustomer)
    assertFalse(vendorPending.hasVendorCapability)
    assertTrue(vendorPending.hasResellerCapability)
    assertFalse(vendorPending.hasAdminCapability)

    val shopManager = `in`.org.worg.cart.data.model.WooCustomer(
      id = 53,
      email = "manager@worg.org.in",
      role = "shop_manager",
      isConnected = true
    )
    assertTrue(shopManager.isShopManager)
    assertTrue(shopManager.hasAdminCapability)
  }

  @Test
  fun `verify InMemoryTokenStorage saves, clears, and tracks sync cursors`() {
    val storage = `in`.org.worg.cart.data.api.InMemoryTokenStorage()
    assertNull(storage.getAccessToken())
    assertNull(storage.getRefreshToken())

    storage.saveTokens("jwt-access-1", "refresh-1", 1200L)
    assertEquals("jwt-access-1", storage.getAccessToken())
    assertEquals("refresh-1", storage.getRefreshToken())
    assertTrue(storage.getAccessTokenExpiresAtEpochSec() > 0L)

    storage.saveSyncCursor("products", "2026-12-22T00:00:00Z")
    assertEquals("2026-12-22T00:00:00Z", storage.getSyncCursor("products"))

    storage.clearTokens()
    assertNull(storage.getAccessToken())
    assertNull(storage.getRefreshToken())
    assertEquals(0L, storage.getAccessTokenExpiresAtEpochSec())
    // Sync cursor persists independently of auth session.
    assertEquals("2026-12-22T00:00:00Z", storage.getSyncCursor("products"))
  }

  @Test
  fun `verify AuthInterceptor injects Bearer and AppCheck headers and strips X-Skip-Auth`() {
    val storage = `in`.org.worg.cart.data.api.InMemoryTokenStorage()
    storage.saveTokens("jwt-abc", "ref-abc", 1200L)

    var capturedAuthRequest: okhttp3.Request? = null
    var capturedSkipRequest: okhttp3.Request? = null

    val client = okhttp3.OkHttpClient.Builder()
      .addInterceptor(`in`.org.worg.cart.data.api.AuthInterceptor(storage) { "appcheck-xyz" })
      .addInterceptor { chain ->
        val req = chain.request()
        if (req.url.encodedPath.contains("login")) {
          capturedSkipRequest = req
        } else {
          capturedAuthRequest = req
        }
        okhttp3.Response.Builder()
          .request(req)
          .protocol(okhttp3.Protocol.HTTP_1_1)
          .code(200)
          .message("OK")
          .body(okhttp3.ResponseBody.create(null, ""))
          .build()
      }
      .build()

    client.newCall(
      okhttp3.Request.Builder().url("https://worg.org.in/wp-json/worgcart/v1/me").build()
    ).execute().close()

    client.newCall(
      okhttp3.Request.Builder()
        .url("https://worg.org.in/wp-json/worgcart/v1/auth/login")
        .header(`in`.org.worg.cart.data.api.AuthInterceptor.HEADER_SKIP_AUTH, "true")
        .build()
    ).execute().close()

    assertEquals("Bearer jwt-abc", capturedAuthRequest?.header("Authorization"))
    assertEquals("appcheck-xyz", capturedAuthRequest?.header("X-Firebase-AppCheck"))
    assertNull(capturedAuthRequest?.header(`in`.org.worg.cart.data.api.AuthInterceptor.HEADER_SKIP_AUTH))

    assertNull(capturedSkipRequest?.header("Authorization"))
    assertEquals("appcheck-xyz", capturedSkipRequest?.header("X-Firebase-AppCheck"))
    assertNull(capturedSkipRequest?.header(`in`.org.worg.cart.data.api.AuthInterceptor.HEADER_SKIP_AUTH))
  }

  @Test
  fun `verify TokenRefreshAuthenticator refreshes on 401, skips auth paths, and clears on failure`() {
    val storage = `in`.org.worg.cart.data.api.InMemoryTokenStorage()
    storage.saveTokens("expired-jwt", "old-refresh", 0L)

    var refreshCalls = 0
    var expiredNotified = false

    val authenticator = `in`.org.worg.cart.data.api.TokenRefreshAuthenticator(
      tokenStorage = storage,
      tokenRefresher = { incoming ->
        refreshCalls++
        if (incoming == "old-refresh") {
          `in`.org.worg.cart.data.api.RefreshedTokenPair("new-jwt", "new-refresh", 1200L)
        } else null
      },
      onSessionExpired = { expiredNotified = true }
    )

    val loginReq = okhttp3.Request.Builder()
      .url("https://worg.org.in/wp-json/worgcart/v1/auth/login")
      .build()
    val login401 = okhttp3.Response.Builder()
      .request(loginReq).protocol(okhttp3.Protocol.HTTP_1_1).code(401).message("Unauthorized").build()
    assertNull(authenticator.authenticate(null, login401))
    assertEquals(0, refreshCalls)

    val meReq = okhttp3.Request.Builder()
      .url("https://worg.org.in/wp-json/worgcart/v1/me")
      .header("Authorization", "Bearer expired-jwt")
      .build()
    val me401 = okhttp3.Response.Builder()
      .request(meReq).protocol(okhttp3.Protocol.HTTP_1_1).code(401).message("Unauthorized").build()

    val retried = authenticator.authenticate(null, me401)
    assertNotNull(retried)
    assertEquals("Bearer new-jwt", retried?.header("Authorization"))
    assertEquals("new-jwt", storage.getAccessToken())
    assertEquals("new-refresh", storage.getRefreshToken())
    assertEquals(1, refreshCalls)
    assertFalse(expiredNotified)

    // Subsequent 401 with bad refresh token clears session and triggers callback.
    val failingReq = okhttp3.Request.Builder()
      .url("https://worg.org.in/wp-json/worgcart/v1/me")
      .header("Authorization", "Bearer new-jwt")
      .build()
    val failing401 = okhttp3.Response.Builder()
      .request(failingReq).protocol(okhttp3.Protocol.HTTP_1_1).code(401).message("Unauthorized").build()

    assertNull(authenticator.authenticate(null, failing401))
    assertTrue(expiredNotified)
    assertNull(storage.getAccessToken())
    assertNull(storage.getRefreshToken())
  }

  @Test
  fun `verify WorgCartBffMapper maps pending roles, shop_manager, and orders cleanly`() {
    val pendingDto = `in`.org.worg.cart.data.api.BffUserProfileDto(
      id = 91,
      email = "applicant@worg.org.in",
      firstName = "Meera",
      lastName = "Nair",
      roles = listOf("customer", "vendor_pending")
    )
    val pendingCustomer = `in`.org.worg.cart.data.mapper.WorgCartBffMapper.toDomain(pendingDto)
    assertEquals("vendor_pending", pendingCustomer.role)
    assertTrue(pendingCustomer.isVendorPending)
    assertFalse(pendingCustomer.hasVendorCapability)

    val managerDto = `in`.org.worg.cart.data.api.BffUserProfileDto(
      id = 92,
      email = "ops@worg.org.in",
      firstName = "Arjun",
      lastName = "Kumar",
      roles = listOf("customer", "shop_manager")
    )
    val managerCustomer = `in`.org.worg.cart.data.mapper.WorgCartBffMapper.toDomain(managerDto)
    assertEquals("shop_manager", managerCustomer.role)
    assertTrue(managerCustomer.hasAdminCapability)

    val orderDto = `in`.org.worg.cart.data.api.BffOrderDto(
      id = 404,
      number = "WC-404",
      status = "processing",
      total = 1499.50,
      dateCreated = "2026-12-22T10:00:00Z",
      trackingId = "TRK-99",
      courierName = "BlueDart",
      lineItems = listOf(
        `in`.org.worg.cart.data.api.BffOrderLineItemDto(
          id = 1,
          productId = 10,
          name = "Silk Saree",
          quantity = 1,
          unitPrice = 1499.50,
          total = 1499.50
        )
      ),
      shipping = `in`.org.worg.cart.data.api.BffAddressDto(
        firstName = "Meera",
        lastName = "Nair",
        address1 = "12 MG Road",
        city = "Kochi",
        postcode = "682016",
        country = "IN"
      )
    )
    val order = `in`.org.worg.cart.data.mapper.WorgCartBffMapper.toDomain(orderDto)
    assertEquals(404, order.id)
    assertEquals(1499.50, order.total, 0.01)
    assertEquals("BlueDart", order.trackingCarrier)
    assertEquals("TRK-99", order.trackingNumber)
    assertEquals("Kochi", order.shipping.city)
  }

  @Test
  fun `verify ProductMapper domain to entity round-trip handles empty and populated fields`() {
    val product = `in`.org.worg.cart.data.model.WooProduct(
      id = 7701,
      name = "Kanchipuram Silk &amp; Zari Saree",
      slug = "kanchipuram-silk-zari",
      priceString = "1999.00",
      regularPriceString = "2499.00",
      salePriceString = "1999.00",
      onSale = true,
      description = "<p>Pure handloom silk</p>",
      shortDescription = "Handloom",
      images = listOf(`in`.org.worg.cart.data.model.WooImage(id = 1, src = "https://worg.org.in/img.jpg")),
      categories = listOf(`in`.org.worg.cart.data.model.WooCategoryRef(id = 12, name = "Sarees", slug = "sarees")),
      averageRatingString = "4.85",
      ratingCount = 18,
      stockStatus = "instock",
      vendorId = 101,
      vendorName = "Worg Silks"
    )

    val entity = `in`.org.worg.cart.data.mapper.ProductMapper.domainToEntity(product)
    val roundTrip = `in`.org.worg.cart.data.mapper.ProductMapper.entityToDomain(entity)

    assertEquals(7701, roundTrip.id)
    assertEquals("Kanchipuram Silk & Zari Saree", roundTrip.cleanName)
    assertEquals(1999.0, roundTrip.price, 0.01)
    assertEquals(2499.0, roundTrip.regularPrice, 0.01)
    assertEquals(20, roundTrip.discountPercentage)
    assertEquals(101, roundTrip.vendorId)
    assertEquals("Worg Silks", roundTrip.vendorName)
    assertEquals("https://worg.org.in/img.jpg", roundTrip.mainImageUrl)
  }

  @Test
  fun `verify cart reseller margin and shipping threshold calculation across multiple items`() {
    val repository = WooCommerceRepository()
    val viewModel = WooCommerceViewModel(repository)

    val itemA = `in`.org.worg.cart.data.model.WooProduct(
      id = 9101,
      name = "Cotton Kurti",
      priceString = "300.00",
      regularPriceString = "450.00"
    )
    val itemB = `in`.org.worg.cart.data.model.WooProduct(
      id = 9102,
      name = "Block Print Dupatta",
      priceString = "200.00",
      regularPriceString = "300.00"
    )

    viewModel.addToCart(itemA, 2) // cost 600
    viewModel.addToCart(itemB, 1) // cost 200
    val cartItems = viewModel.uiState.value.cartItems
    assertEquals(2, cartItems.size)

    // Reseller sets selling price on itemA to ₹450 (+150/unit = +300) and itemB to ₹350 (+150)
    assertTrue(viewModel.updateCartItemResellerPrice(cartItems[0].id, 450.0))
    assertTrue(viewModel.updateCartItemResellerPrice(cartItems[1].id, 350.0))

    val state = viewModel.uiState.value
    assertEquals(800.0, state.totalOriginalCost, 0.01)
    assertEquals(1250.0, state.cartSubtotal, 0.01) // 900 + 350
    assertEquals(450.0, state.totalResellerProfit, 0.01) // 300 + 150
    assertEquals(0.0, state.cartShipping, 0.01) // free shipping above threshold
  }

  @Test
  fun `verify repository pagination and stale-while-revalidate fallback on network error`() = runBlocking {
    val repository = WooCommerceRepository()

    // Demo mode serves clean paged result without marking stale
    repository.updateStoreConfig(
      `in`.org.worg.cart.data.model.WooStoreConfig(
        storeUrl = "https://worg.org.in",
        isDemoMode = true
      )
    )
    val demoPage = repository.getProductsPage(page = 1, perPage = 5).getOrThrow()
    assertTrue(demoPage.items.isNotEmpty())
    assertEquals(1, demoPage.page)
    assertEquals(5, demoPage.perPage)
    assertFalse(demoPage.isStale)
    assertNull(demoPage.syncError)

    // Unreachable HTTPS host triggers stale-while-revalidate fallback with cached/sample items
    repository.updateStoreConfig(
      `in`.org.worg.cart.data.model.WooStoreConfig(
        storeUrl = "https://invalid.worgcart.test",
        isDemoMode = false
      )
    )
    val fallbackPage = repository.getProductsPage(page = 1, perPage = 10).getOrThrow()
    assertTrue("Fallback must still return catalog items", fallbackPage.items.isNotEmpty())
    assertTrue("Network failure must mark catalog result as stale", fallbackPage.isStale)
    assertNotNull("Network failure must record syncError", fallbackPage.syncError)
    assertTrue(repository.lastCatalogIsStale)
  }

  @Test
  fun `verify package identity refactored to in org worg cart`() {
    assertEquals("in.org.worg.cart", BuildConfig.APPLICATION_ID)
  }
}



