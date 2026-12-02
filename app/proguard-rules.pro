# ProGuard Rules for P4 Mindset Tutorial App
# Security-focused configuration for release builds

# ============================================================================
# General Android Rules
# ============================================================================

# Keep line numbers for better crash reports
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Keep annotations
-keepattributes *Annotation*

# Keep native methods
-keepclasseswithmembernames class * {
    native <methods>;
}

# ============================================================================
# Security: Obfuscate Sensitive Classes
# ============================================================================

# Keep but obfuscate authentication classes (to prevent reverse engineering)
-keep,allowobfuscation class com.p4mindset.tutorials.auth.** { *; }
-keep,allowobfuscation class com.p4mindset.tutorials.api.** { *; }

# ============================================================================
# Room Database Rules
# ============================================================================

# Keep Room database classes
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *
-dontwarn androidx.room.paging.**

# Keep DAO interfaces
-keep interface * extends androidx.room.Dao { *; }

# Keep entity classes (needed for Room reflection)
-keep class com.p4mindset.tutorials.Student { *; }
-keep class com.p4mindset.tutorials.Teacher { *; }
-keep class com.p4mindset.tutorials.Batch { *; }
-keep class com.p4mindset.tutorials.FeeRecord { *; }
-keep class com.p4mindset.tutorials.Attendance { *; }
-keep class com.p4mindset.tutorials.School { *; }
-keep class com.p4mindset.tutorials.Expense { *; }

# ============================================================================
# Retrofit & OkHttp Rules
# ============================================================================

# Retrofit
-keepattributes Signature
-keepattributes Exceptions
-keepattributes RuntimeVisibleAnnotations
-keepattributes RuntimeInvisibleAnnotations
-keepattributes RuntimeVisibleParameterAnnotations
-keepattributes RuntimeInvisibleParameterAnnotations

-keepclassmembers,allowshrinking,allowobfuscation interface * {
    @retrofit2.http.* <methods>;
}

-dontwarn org.codehaus.mojo.animal_sniffer.IgnoreJRERequirement
-dontwarn javax.annotation.**
-dontwarn kotlin.Unit
-dontwarn retrofit2.KotlinExtensions
-dontwarn retrofit2.KotlinExtensions$*

# OkHttp
-dontwarn okhttp3.**
-dontwarn okio.**
-keepnames class okhttp3.internal.publicsuffix.PublicSuffixDatabase

# ============================================================================
# Gson Rules
# ============================================================================

# Keep Gson annotations
-keepattributes Signature
-keepattributes *Annotation*

# Keep API model classes (used with Gson)
-keep class com.p4mindset.tutorials.api.** { *; }

# Gson uses generic type information stored in a class file when working with fields
-keepattributes Signature

# Gson specific classes
-dontwarn sun.misc.**
-keep class com.google.gson.stream.** { *; }

# Prevent proguard from stripping interface information from TypeAdapter, JsonSerializer, JsonDeserializer
-keep class * implements com.google.gson.TypeAdapter
-keep class * implements com.google.gson.TypeAdapterFactory
-keep class * implements com.google.gson.JsonSerializer
-keep class * implements com.google.gson.JsonDeserializer

# ============================================================================
# Kotlin Coroutines Rules
# ============================================================================

-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}
-keepclassmembernames class kotlinx.** {
    volatile <fields>;
}

# ============================================================================
# Material Components Rules
# ============================================================================

-keep class com.google.android.material.** { *; }
-dontwarn com.google.android.material.**

# ============================================================================
# WorkManager Rules
# ============================================================================

-keep class * extends androidx.work.Worker
-keep class * extends androidx.work.InputMerger
-keep class androidx.work.impl.WorkManagerInitializer
-keep class com.p4mindset.tutorials.sync.SyncWorker { *; }

# ============================================================================
# Security: Android Security Crypto
# ============================================================================

-keep class androidx.security.crypto.** { *; }
-keep class com.google.crypto.tink.** { *; }

# ============================================================================
# iText PDF Library Rules
# ============================================================================

-keep class com.itextpdf.** { *; }
-dontwarn com.itextpdf.**

# ============================================================================
# Keep BuildConfig
# ============================================================================

-keep class com.p4mindset.tutorials.BuildConfig { *; }

# ============================================================================
# Crashlytics (if added in future)
# ============================================================================

# -keepattributes SourceFile,LineNumberTable
# -keep public class * extends java.lang.Exception

# ============================================================================
# General Optimization Rules
# ============================================================================

# Remove logging in release builds (security)
-assumenosideeffects class android.util.Log {
    public static *** d(...);
    public static *** v(...);
    public static *** i(...);
}

# Aggressive optimization
-optimizationpasses 5
-dontusemixedcaseclassnames
-dontskipnonpubliclibraryclasses
-dontpreverify
-verbose

# ============================================================================
# Preserve Enum Classes
# ============================================================================

-keepclassmembers enum * {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# ============================================================================
# Keep Parcelable implementations
# ============================================================================

-keep class * implements android.os.Parcelable {
    public static final android.os.Parcelable$Creator *;
}

# ============================================================================
# Keep Serializable classes
# ============================================================================

-keepclassmembers class * implements java.io.Serializable {
    static final long serialVersionUID;
    private static final java.io.ObjectStreamField[] serialPersistentFields;
    private void writeObject(java.io.ObjectOutputStream);
    private void readObject(java.io.ObjectInputStream);
    java.lang.Object writeReplace();
    java.lang.Object readResolve();
}
