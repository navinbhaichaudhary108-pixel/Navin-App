# Navin App R8 / ProGuard keep rules for release builds

# Preserve line numbers for readable release crash stack traces
-keepattributes SourceFile,LineNumberTable,*Annotation*,Signature,InnerClasses,EnclosingMethod
-renamesourcefileattribute SourceFile

# Firestore reflective model deserialization (keep constructors and fields)
-keep class com.example.core.orchestrator.*Doc { *; }
-keep class com.example.core.specialists.*Doc { *; }
-keep class com.example.core.specialists.*Item { *; }
-keep class com.example.core.model.** { *; }
-keepclassmembers class * {
    @com.google.firebase.firestore.DocumentId <fields>;
    @com.google.firebase.firestore.PropertyName <fields>;
    @com.google.firebase.firestore.PropertyName <methods>;
    @com.google.firebase.firestore.ServerTimestamp <fields>;
}

# Firebase Auth, App Check, Recaptcha, AI Logic & Play Services Credentials
-keep class com.google.firebase.appcheck.** { *; }
-keep class com.google.firebase.components.** { *; }
-keep class com.google.firebase.firestore.** { *; }
-keep class com.google.firebase.ai.** { *; }
-keep class com.google.android.recaptcha.** { *; }
-keep class com.google.android.gms.recaptchabase.** { *; }
-keep class androidx.credentials.** { *; }
-keep class com.google.android.libraries.identity.googleid.** { *; }
-keep class androidx.datastore.** { *; }
-keepclassmembers class * extends com.google.protobuf.GeneratedMessageLite { <fields>; }
-dontwarn com.google.errorprone.annotations.**
-dontwarn io.grpc.**

# pdfbox-android (uses reflective font/cmap loading)
-keep class com.tom_roush.pdfbox.** { *; }
-keep class com.tom_roush.fontbox.** { *; }
-keep class com.tom_roush.harmony.** { *; }
-dontwarn org.bouncycastle.**
-dontwarn org.apache.commons.**
-dontwarn com.gemalto.jp2.**

# OkHttp / Retrofit / Moshi
-dontwarn okhttp3.**
-dontwarn okio.**
-keep class retrofit2.** { *; }
-keepclasseswithmembers class * {
    @retrofit2.http.* <methods>;
}
-keepclassmembers class * {
    @com.squareup.moshi.Json <fields>;
}
-keep class com.squareup.moshi.** { *; }

# Keep BuildConfig fields cleanly
-keep class com.example.BuildConfig { *; }
