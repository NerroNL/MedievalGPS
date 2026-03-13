# Retrofit & OkHttp
-dontwarn okhttp3.**
-dontwarn retrofit2.**
-keep class retrofit2.** { *; }

# Gson – keep model classes used for JSON parsing
-keep class com.medievalgps.api.** { *; }
-keepattributes Signature
-keepattributes *Annotation*
