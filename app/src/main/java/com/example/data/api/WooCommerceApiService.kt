package com.example.data.api

import com.example.data.model.WooCategory
import com.example.data.model.WooOrder
import com.example.data.model.WooProduct
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.Credentials
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Path
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

/**
 * Retrofit Service Interface for the WooCommerce REST API (v3).
 * Provides endpoints for fetching products, categories, and orders.
 */
interface WooCommerceApiService {

    /**
     * Fetch a paginated list of products with optional filtering, search, and sorting.
     */
    @GET("wp-json/wc/v3/products")
    suspend fun getProducts(
        @Query("page") page: Int = 1,
        @Query("per_page") perPage: Int = 30,
        @Query("category") categoryId: Int? = null,
        @Query("search") search: String? = null,
        @Query("featured") featured: Boolean? = null,
        @Query("on_sale") onSale: Boolean? = null,
        @Query("status") status: String? = "publish",
        @Query("orderby") orderBy: String? = null, // date, id, title, slug, price, popularity, rating
        @Query("order") order: String? = null,     // asc, desc
        @Query("min_price") minPrice: String? = null,
        @Query("max_price") maxPrice: String? = null,
        @Header("Authorization") authHeader: String? = null
    ): List<WooProduct>

    /**
     * Fetch a single product by its unique WooCommerce Product ID.
     */
    @GET("wp-json/wc/v3/products/{id}")
    suspend fun getProductById(
        @Path("id") productId: Int,
        @Header("Authorization") authHeader: String? = null
    ): WooProduct

    /**
     * Fetch all product categories.
     */
    @GET("wp-json/wc/v3/products/categories")
    suspend fun getCategories(
        @Query("per_page") perPage: Int = 50,
        @Query("hide_empty") hideEmpty: Boolean = true,
        @Header("Authorization") authHeader: String? = null
    ): List<WooCategory>

    /**
     * Fetch customer orders.
     */
    @GET("wp-json/wc/v3/orders")
    suspend fun getOrders(
        @Query("page") page: Int = 1,
        @Query("per_page") perPage: Int = 20,
        @Query("customer") customerId: Int? = null,
        @Header("Authorization") authHeader: String? = null
    ): List<WooOrder>

    /**
     * Fetch customers or lookup customer by email.
     */
    @GET("wp-json/wc/v3/customers")
    suspend fun getCustomers(
        @Query("email") email: String? = null,
        @Query("per_page") perPage: Int = 10,
        @Header("Authorization") authHeader: String? = null
    ): List<com.example.data.model.WooCustomer>

    /**
     * Fetch customer profile by ID.
     */
    @GET("wp-json/wc/v3/customers/{id}")
    suspend fun getCustomerById(
        @Path("id") customerId: Int,
        @Header("Authorization") authHeader: String? = null
    ): com.example.data.model.WooCustomer

    companion object {

        /**
         * Builds and configures a Moshi instance with Kotlin reflection adapter support.
         */
        fun provideMoshi(): Moshi {
            return Moshi.Builder()
                .add(KotlinJsonAdapterFactory())
                .build()
        }

        /**
         * Builds an OkHttpClient configured with timeout, logging, and optional basic auth.
         */
        fun provideOkHttpClient(
            consumerKey: String? = null,
            consumerSecret: String? = null
        ): OkHttpClient {
            val loggingInterceptor = HttpLoggingInterceptor().apply {
                level = HttpLoggingInterceptor.Level.BASIC
            }

            val builder = OkHttpClient.Builder()
                .addInterceptor(loggingInterceptor)
                .connectTimeout(20, TimeUnit.SECONDS)
                .readTimeout(25, TimeUnit.SECONDS)

            // Automatically inject Basic Auth header if credentials are supplied
            if (!consumerKey.isNullOrBlank() && !consumerSecret.isNullOrBlank()) {
                val authInterceptor = Interceptor { chain ->
                    val original = chain.request()
                    val authHeader = createAuthHeader(consumerKey, consumerSecret)
                    val requestWithAuth = original.newBuilder()
                        .header("Authorization", authHeader)
                        .header("User-Agent", "WooCommerce-Android-App/1.0")
                        .build()
                    chain.proceed(requestWithAuth)
                }
                builder.addInterceptor(authInterceptor)
            }

            return builder.build()
        }

        /**
         * Creates a fully configured WooCommerceApiService Retrofit client.
         */
        fun create(
            baseUrl: String,
            consumerKey: String? = null,
            consumerSecret: String? = null,
            moshi: Moshi = provideMoshi()
        ): WooCommerceApiService {
            val formattedBaseUrl = if (baseUrl.endsWith("/")) baseUrl else "$baseUrl/"
            val okHttpClient = provideOkHttpClient(consumerKey, consumerSecret)

            return Retrofit.Builder()
                .baseUrl(formattedBaseUrl)
                .client(okHttpClient)
                .addConverterFactory(MoshiConverterFactory.create(moshi))
                .build()
                .create(WooCommerceApiService::class.java)
        }

        /**
         * Generates standard RFC 7617 HTTP Basic authentication credentials header
         * for WooCommerce REST API consumer keys and secrets.
         */
        fun createAuthHeader(consumerKey: String, consumerSecret: String): String {
            return Credentials.basic(consumerKey.trim(), consumerSecret.trim())
        }
    }
}
