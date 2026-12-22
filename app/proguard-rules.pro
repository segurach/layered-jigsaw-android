# Add project specific ProGuard rules here.
# Keep kotlinx.serialization generated serializers
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt

-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.layeredjigsaw.app.**$$serializer { *; }
-keepclassmembers class com.layeredjigsaw.app.** {
    *** Companion;
}
-keepclasseswithmembers class com.layeredjigsaw.app.** {
    kotlinx.serialization.KSerializer serializer(...);
}
