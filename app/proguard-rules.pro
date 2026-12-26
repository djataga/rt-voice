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

# GeckoView's C++ engine calls back into these Java classes by reflection
# over JNI — by field/method NAME, including static final constants that
# R8 would otherwise drop as provably unused (GeckoThread.FLAG_*, …).
# Losing them crashes the Gecko launcher thread with SIGSEGV, so keep
# every member, not just the @WrapForJNI-annotated ones.
-keep class org.mozilla.gecko.** { *; }
