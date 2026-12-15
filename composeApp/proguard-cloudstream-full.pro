# Full builds can load Android CloudStream .cs3 packages dynamically.
# Keep shrinking/obfuscation enabled, but skip R8 optimization passes that become
# prohibitively slow with the CloudStream compatibility runtime dependency graph.
-dontoptimize

# Some CloudStream providers are compiled against fuzzywuzzy and resolve this
# package by its original JVM name from dynamically loaded .cs3 dex files.
-keep class me.xdrop.fuzzywuzzy.** { *; }
-dontwarn me.xdrop.fuzzywuzzy.**

# Dynamic CloudStream providers can link directly against kotlinx.serialization
# ABI classes, so their JVM names must remain available in full release builds.
-keep class kotlinx.serialization.** { *; }
-keep interface kotlinx.serialization.** { *; }
-dontwarn kotlinx.serialization.**

# Several providers also call CloudStream cryptography helpers directly.
-keep class dev.whyoleg.cryptography.** { *; }
-keep interface dev.whyoleg.cryptography.** { *; }
-dontwarn dev.whyoleg.cryptography.**

-keepattributes Signature,InnerClasses,EnclosingMethod,*Annotation*
-keep class com.lagradost.** { *; }
-dontwarn com.lagradost.**
-keep class okhttp3.** { *; }
-dontwarn okhttp3.**
-keep class okio.** { *; }
-dontwarn okio.**
-keep class org.jsoup.** { *; }
-dontwarn org.jsoup.**
-keep class com.fleeksoft.ksoup.** { *; }
-dontwarn com.fleeksoft.ksoup.**
-keep class com.fasterxml.jackson.** { *; }
-dontwarn com.fasterxml.jackson.**
-keep class com.google.gson.** { *; }
-dontwarn com.google.gson.**
-keep class org.mozilla.javascript.** { *; }
-dontwarn org.mozilla.javascript.**
-keep class org.schabi.newpipe.** { *; }
-dontwarn org.schabi.newpipe.**
-keep class com.uwetrottmann.tmdb2.** { *; }
-dontwarn com.uwetrottmann.tmdb2.**

# Dynamically loaded .cs3 providers resolve host classes by their original JVM
# names through the app classloader (PathClassLoader parent). Without these
# keeps, R8 renames kotlin-stdlib / coroutines / AndroidX classes in release
# builds and every provider fails with "Failed resolution of: ..." (verified
# on device: kotlin.text.Regex, kotlin.collections.SetsKt,
# kotlinx.coroutines.SupervisorKt, androidx.appcompat.app.AppCompatActivity
# were absent from the release dex while present in debug builds).
-keep class kotlin.** { *; }
-keep interface kotlin.** { *; }
-dontwarn kotlin.**
-keep class kotlinx.coroutines.** { *; }
-keep interface kotlinx.coroutines.** { *; }
-dontwarn kotlinx.coroutines.**
-keep class androidx.** { *; }
-keep interface androidx.** { *; }
-dontwarn androidx.**
