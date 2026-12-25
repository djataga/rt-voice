# Retrofit/OkHttp/Gson reflection models
-keepattributes Signature, InnerClasses, EnclosingMethod
-keep class com.rtvvoice.app.data.api.** { *; }
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn retrofit2.**

# snakeyaml (GeckoView's config-file parser) references the desktop JDK
# beans introspection API, which does not exist on Android and is never
# reached by the code paths GeckoView uses.
-dontwarn java.beans.**
