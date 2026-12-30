# Dropora ProGuard / R8 Rules

# Keep Kotlinx Serialization generated serializers and annotations
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.dropora.app.data.**$$serializer { *; }
-keepclassmembers class com.dropora.app.data.** {
    *** Companion;
}
-keepclasseswithmembers class com.dropora.app.data.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Keep Firebase Auth / Firestore reflection-safe models
-keepclassmembers class com.google.firebase.** { *; }
-keepattributes Signature, EnclosingMethod

# Keep Google Play Services Maps & Location callbacks
-keepclassmembers class com.google.android.gms.** { *; }
-dontwarn com.google.android.gms.**
