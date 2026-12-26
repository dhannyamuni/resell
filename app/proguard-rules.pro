# WorgCart Release R8 / ProGuard Keep Rules

# Preserve source line numbers for readable crash reports without exposing filenames
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Kotlin reflection & runtime annotations (needed by Moshi + Retrofit)
-keepattributes Signature,InnerClasses,EnclosingMethod,RuntimeVisibleAnnotations,RuntimeVisibleParameterAnnotations,*Annotation*
-keep class kotlin.Metadata { *; }

# Retrofit interfaces & generic service signatures
-keep,allowobfuscation,allowshrinking interface retrofit2.Call
-keep,allowobfuscation,allowshrinking class retrofit2.Response
-keep,allowobfuscation,allowshrinking class kotlin.coroutines.Continuation
-keep interface in.org.worg.cart.data.api.WooCommerceApiService { *; }
-keep interface in.org.worg.cart.data.auth.WorgCartAuthApi { *; }
-keepclasseswithmembers interface * {
    @retrofit2.http.* <methods>;
}
-dontwarn retrofit2.**
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn javax.annotation.**

# Moshi generated adapters & DTO / domain models
-keepclassmembers class * {
    @com.squareup.moshi.Json <fields>;
    @com.squareup.moshi.JsonClass <init>(...);
}
-keep @com.squareup.moshi.JsonClass class * { *; }
-keep class * extends com.squareup.moshi.JsonAdapter {
    public <init>(com.squareup.moshi.Moshi);
}
-keep class **JsonAdapter { *; }
-keep class in.org.worg.cart.data.api.** { *; }
-keep class in.org.worg.cart.data.auth.** { *; }
-keep class in.org.worg.cart.data.remote.dto.** { *; }
-keep class in.org.worg.cart.data.model.** { *; }

# Room entities, DAOs, converters & generated database implementations
-keep class * extends androidx.room.RoomDatabase { *; }
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao interface * { *; }
-keep class in.org.worg.cart.data.local.** { *; }
-dontwarn androidx.room.paging.**

# Firebase Auth, App Check & AndroidX Credentials / GoogleID
-keep class com.google.firebase.** { *; }
-keep class com.google.android.gms.auth.** { *; }
-keep class androidx.credentials.** { *; }
-keep class com.google.android.libraries.identity.googleid.** { *; }
-dontwarn com.google.firebase.**
-dontwarn com.google.android.libraries.identity.googleid.**
-dontwarn com.google.android.play.**

# Android Keystore & EncryptedSharedPreferences crypto safety
-keep class in.org.worg.cart.data.api.KeystoreEncryptedTokenStorage { *; }
-keep class in.org.worg.cart.data.auth.EncryptedWorgCartTokenStore { *; }
-keep class androidx.security.crypto.** { *; }
-keep class com.google.crypto.tink.** { *; }
-dontwarn com.google.crypto.tink.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**
