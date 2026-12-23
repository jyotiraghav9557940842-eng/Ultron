# AJ ULTRON ProGuard / R8 Rules

# JNA (required by Vosk)
-keepclassmembers class * extends com.sun.jna.Structure {
    protected <fields>;
}
-keep class com.sun.jna.** { *; }
-dontwarn com.sun.jna.**

# Vosk offline speech engine
-keep class org.vosk.** { *; }
-keepclassmembers class org.vosk.** {
    native <methods>;
    *;
}

# Gson serialization
-keepattributes Signature
-keepattributes *Annotation*
-keep class com.aj.ultron.data.** { *; }
-keep class com.aj.ultron.live.** { *; }

# OkHttp
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn javax.annotation.**
-dontwarn org.conscrypt.**

# AndroidX Security Crypto / Tink
-keep class androidx.security.crypto.** { *; }
-keepclassmembers class * extends com.google.crypto.tink.shaded.protobuf.GeneratedMessageLite {
    <fields>;
}
