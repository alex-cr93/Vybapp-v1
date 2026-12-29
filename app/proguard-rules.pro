# VYB Production Release ProGuard / R8 Security Rules

# Preserve Firestore / domain models annotated with @Keep
-keep @androidx.annotation.Keep class * { *; }
-keepclassmembers class * {
    @androidx.annotation.Keep *;
}

# Preserve Kotlinx Serialization generated serializers & companions
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.example.**$$serializer { *; }
-keepclassmembers class com.example.** {
    *** Companion;
}
-keepclasseswithmembers class com.example.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Preserve WebView JavascriptInterface bridge in YouTubeEmbedComponents
-keepclassmembers class com.example.ui.components.** {
    @android.webkit.JavascriptInterface <methods>;
}

# Preserve WebRTC JNI native bindings
-keep class org.webrtc.** { *; }
-dontwarn org.webrtc.**

# Strip verbose debug logs in minified release builds to prevent metadata leakage
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
}

# Keep line numbers for crash diagnostics while obfuscating internal symbols
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute VYB
