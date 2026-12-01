# Rules shipped inside the AAR and applied to the host app's R8 build (also in full mode).
# The module must not depend on the rules each library version happens to bundle.

# SDK classes: models (Gson reflection), Retrofit service interfaces and public API.
-keepclasseswithmembers class com.diverger.mig_android_sdk.** { *; }
-keep class com.diverger.mig_android_sdk.** { *; }
-keep interface com.diverger.mig_android_sdk.** { *; }

# Generic signatures and annotations are read at runtime by Retrofit and Gson.
-keepattributes Signature, InnerClasses, EnclosingMethod, Exceptions
-keepattributes RuntimeVisibleAnnotations, RuntimeVisibleParameterAnnotations, AnnotationDefault

# Retrofit + suspend functions: without this R8 full mode strips the type argument of the
# Continuation parameter and Retrofit fails with
# "ClassCastException: java.lang.Class cannot be cast to java.lang.reflect.ParameterizedType".
-keep,allowobfuscation,allowshrinking class kotlin.coroutines.Continuation
-keep,allowobfuscation,allowshrinking interface retrofit2.Call
-keep,allowobfuscation,allowshrinking class retrofit2.Response

# Gson TypeToken subclasses keep their generic signature.
-keep,allowobfuscation,allowshrinking class com.google.gson.reflect.TypeToken
-keep,allowobfuscation,allowshrinking class * extends com.google.gson.reflect.TypeToken

# Optional TLS providers referenced by OkHttp; not present on Android.
-dontwarn org.bouncycastle.jsse.**
-dontwarn org.conscrypt.**
-dontwarn org.openjsse.**
