# Keep OkHttp/SSE and serialization for release builds
-keepattributes Signature
-keepattributes *Annotation*

# kotlinx.serialization
-keep,includedescriptorclasses class com.example.aichat.data.remote.dto.**$$serializer { *; }
-keepclassmembers class com.example.aichat.data.remote.dto.** {
    *** Companion;
}
-keepclasseswithmembers class com.example.aichat.data.remote.dto.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# OkHttp
-dontwarn okhttp3.**
-dontwarn okio.**
