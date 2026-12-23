# WorgCart Release R8 / ProGuard Keep Rules

# Preserve source line numbers for readable crash reports without exposing filenames
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Kotlin reflection & runtime annotations (needed by Moshi + Retrofit)
-keepattributes Signature,InnerClasses,EnclosingMethod,RuntimeVisibleAnnotations,RuntimeVisibleParameterAnnotations
-keep class kotlin.Metadata { *; }

# Retrofit interfaces & generic service signatures
-keepattributes *Annotation*
-keep,allowobfuscation,allowshrinking interface retrofit2.Call
-keep,allowobfuscation,allowshrinking class retrofit2.Response
-keep,allowobfuscation,allowshrinking class kotlin.coroutines.Continuation
-keep interface in.org.worg.cart.data.api.WooCommerceApiService { *; }
-dontwarn retrofit2.**
-dontwarn okhttp3.**
-dontwarn okio.**

# Moshi generated adapters & DTO / domain models
-keepclassmembers class * {
    @com.squareup.moshi.Json <fields>;
    @com.squareup.moshi.JsonClass <init>(...);
}
-keep @com.squareup.moshi.JsonClass class * { *; }
-keep class * extends com.squareup.moshi.JsonAdapter {
    public <init>(com.squareup.moshi.Moshi);
}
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

# Android Keystore & EncryptedSharedPreferences crypto safety
-keep class in.org.worg.cart.data.api.KeystoreEncryptedTokenStorage { *; }
-keep class androidx.security.crypto.** { *; }
-keep class com.google.crypto.tink.** { *; }
-dontwarn com.google.crypto.tink.**
