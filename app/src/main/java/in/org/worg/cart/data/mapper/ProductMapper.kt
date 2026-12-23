package `in`.org.worg.cart.data.mapper

import `in`.org.worg.cart.data.local.entity.CategoryEntity
import `in`.org.worg.cart.data.local.entity.ProductEntity
import `in`.org.worg.cart.data.model.WooAttribute
import `in`.org.worg.cart.data.model.WooCategory
import `in`.org.worg.cart.data.model.WooCategoryRef
import `in`.org.worg.cart.data.model.WooImage
import `in`.org.worg.cart.data.model.WooProduct
import `in`.org.worg.cart.data.remote.dto.WooCategoryDto
import `in`.org.worg.cart.data.remote.dto.WooProductDto
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types

/**
 * Mappers bridging Network DTOs, Room Database Entities, and Domain UI Models.
 * Uses Moshi for reliable cross-platform serialization in Android runtime and unit tests.
 */
object ProductMapper {

    private val moshi: Moshi = Moshi.Builder().build()

    private val stringListType = Types.newParameterizedType(List::class.java, String::class.java)
    private val stringListAdapter = moshi.adapter<List<String>>(stringListType)

    private val intListType = Types.newParameterizedType(List::class.java, java.lang.Integer::class.java)
    private val intListAdapter = moshi.adapter<List<Int>>(intListType)

    private val attrListType = Types.newParameterizedType(List::class.java, WooAttribute::class.java)
    private val attrListAdapter = moshi.adapter<List<WooAttribute>>(attrListType)

    // -------------------------------------------------------------
    // Product Mappings
    // -------------------------------------------------------------

    fun dtoToEntity(dto: WooProductDto): ProductEntity {
        val imageUrls = dto.images?.mapNotNull { it.src } ?: emptyList()
        val catIds = dto.categories?.mapNotNull { it.id } ?: emptyList()
        val catNames = dto.categories?.mapNotNull { it.name } ?: emptyList()

        val jsonImages = stringListAdapter.toJson(imageUrls)
        val jsonCatIds = intListAdapter.toJson(catIds)
        val jsonCatNames = stringListAdapter.toJson(catNames)

        val domainAttributes = dto.attributes?.map { attr ->
            WooAttribute(name = attr.name ?: "", options = attr.options ?: emptyList())
        } ?: emptyList()
        val jsonAttrs = attrListAdapter.toJson(domainAttributes)

        return ProductEntity(
            id = dto.id,
            name = dto.name ?: "",
            slug = dto.slug ?: "",
            priceString = dto.price ?: "0.0",
            regularPriceString = dto.regularPrice ?: dto.price ?: "0.0",
            salePriceString = dto.salePrice,
            onSale = dto.onSale ?: false,
            description = dto.description ?: "",
            shortDescription = dto.shortDescription ?: "",
            averageRating = dto.averageRating?.toDoubleOrNull() ?: 5.0,
            ratingCount = dto.ratingCount ?: 0,
            stockStatus = dto.stockStatus ?: "instock",
            mainImageUrl = imageUrls.firstOrNull() ?: "",
            imageUrlsJson = jsonImages,
            categoryIdsJson = jsonCatIds,
            categoryNamesJson = jsonCatNames,
            attributesJson = jsonAttrs,
            vendorId = dto.store?.id,
            vendorName = dto.store?.shopName ?: dto.store?.name,
            cachedAt = System.currentTimeMillis()
        )
    }

    fun domainToEntity(domain: WooProduct): ProductEntity {
        val imageUrls = domain.images.map { it.src }
        val catIds = domain.categories.map { it.id }
        val catNames = domain.categories.map { it.name }

        val jsonImages = stringListAdapter.toJson(imageUrls)
        val jsonCatIds = intListAdapter.toJson(catIds)
        val jsonCatNames = stringListAdapter.toJson(catNames)
        val jsonAttrs = attrListAdapter.toJson(domain.attributes)

        return ProductEntity(
            id = domain.id,
            name = domain.name,
            slug = domain.slug,
            priceString = domain.priceString,
            regularPriceString = domain.regularPriceString,
            salePriceString = domain.salePriceString,
            onSale = domain.onSale,
            description = domain.description,
            shortDescription = domain.shortDescription,
            averageRating = domain.averageRating,
            ratingCount = domain.ratingCount,
            stockStatus = domain.stockStatus,
            mainImageUrl = domain.mainImageUrl,
            imageUrlsJson = jsonImages,
            categoryIdsJson = jsonCatIds,
            categoryNamesJson = jsonCatNames,
            attributesJson = jsonAttrs,
            vendorId = domain.vendorId,
            vendorName = domain.vendorName,
            cachedAt = System.currentTimeMillis()
        )
    }

    fun entityToDomain(entity: ProductEntity): WooProduct {
        val imageUrls = try {
            stringListAdapter.fromJson(entity.imageUrlsJson) ?: emptyList()
        } catch (e: Exception) {
            emptyList()
        }
        val images = if (imageUrls.isNotEmpty()) {
            imageUrls.mapIndexed { index, url -> WooImage(id = index + 1, src = url) }
        } else if (entity.mainImageUrl.isNotBlank()) {
            listOf(WooImage(id = 1, src = entity.mainImageUrl))
        } else {
            emptyList()
        }

        val catIds = try {
            intListAdapter.fromJson(entity.categoryIdsJson) ?: emptyList()
        } catch (e: Exception) {
            emptyList()
        }
        val catNames = try {
            stringListAdapter.fromJson(entity.categoryNamesJson) ?: emptyList()
        } catch (e: Exception) {
            emptyList()
        }

        val categories = mutableListOf<WooCategoryRef>()
        val maxLen = minOf(catIds.size, catNames.size)
        for (i in 0 until maxLen) {
            categories.add(
                WooCategoryRef(
                    id = catIds[i],
                    name = catNames[i],
                    slug = catNames[i].lowercase().replace(" ", "-")
                )
            )
        }

        val attributes = try {
            attrListAdapter.fromJson(entity.attributesJson) ?: emptyList()
        } catch (e: Exception) {
            emptyList()
        }

        return WooProduct(
            id = entity.id,
            name = entity.name,
            slug = entity.slug,
            priceString = entity.priceString,
            regularPriceString = entity.regularPriceString,
            salePriceString = entity.salePriceString,
            onSale = entity.onSale,
            description = entity.description,
            shortDescription = entity.shortDescription,
            images = images,
            categories = categories,
            averageRatingString = entity.averageRating.toString(),
            ratingCount = entity.ratingCount,
            stockStatus = entity.stockStatus,
            attributes = attributes,
            vendorId = entity.vendorId,
            vendorName = entity.vendorName
        )
    }

    fun dtoToDomain(dto: WooProductDto): WooProduct {
        val images = dto.images?.mapIndexed { index, img ->
            WooImage(id = img.id ?: (index + 1), src = img.src ?: "", alt = img.alt)
        } ?: emptyList()

        val categories = dto.categories?.map { cat ->
            WooCategoryRef(id = cat.id ?: 0, name = cat.name ?: "", slug = cat.slug ?: "")
        } ?: emptyList()

        val attributes = dto.attributes?.map { attr ->
            WooAttribute(name = attr.name ?: "", options = attr.options ?: emptyList())
        } ?: emptyList()

        return WooProduct(
            id = dto.id,
            name = dto.name ?: "",
            slug = dto.slug ?: "",
            priceString = dto.price ?: "0.0",
            regularPriceString = dto.regularPrice ?: dto.price ?: "0.0",
            salePriceString = dto.salePrice,
            onSale = dto.onSale ?: false,
            description = dto.description ?: "",
            shortDescription = dto.shortDescription ?: "",
            images = images,
            categories = categories,
            averageRatingString = dto.averageRating ?: "5.0",
            ratingCount = dto.ratingCount ?: 0,
            stockStatus = dto.stockStatus ?: "instock",
            attributes = attributes,
            vendorId = dto.store?.id,
            vendorName = dto.store?.shopName ?: dto.store?.name
        )
    }

    // -------------------------------------------------------------
    // Category Mappings
    // -------------------------------------------------------------

    fun categoryDtoToEntity(dto: WooCategoryDto): CategoryEntity {
        return CategoryEntity(
            id = dto.id,
            name = dto.name ?: "",
            slug = dto.slug ?: "",
            count = dto.count ?: 0,
            imageUrl = dto.image?.src,
            cachedAt = System.currentTimeMillis()
        )
    }

    fun categoryDomainToEntity(domain: WooCategory): CategoryEntity {
        return CategoryEntity(
            id = domain.id,
            name = domain.name,
            slug = domain.slug,
            count = domain.count,
            imageUrl = domain.image?.src,
            cachedAt = System.currentTimeMillis()
        )
    }

    fun categoryEntityToDomain(entity: CategoryEntity): WooCategory {
        return WooCategory(
            id = entity.id,
            name = entity.name,
            slug = entity.slug,
            count = entity.count,
            image = entity.imageUrl?.let { WooImage(id = 0, src = it) }
        )
    }

    fun categoryDtoToDomain(dto: WooCategoryDto): WooCategory {
        return WooCategory(
            id = dto.id,
            name = dto.name ?: "",
            slug = dto.slug ?: "",
            count = dto.count ?: 0,
            image = dto.image?.src?.let { WooImage(id = dto.image.id ?: 0, src = it, alt = dto.image.alt) }
        )
    }
}
