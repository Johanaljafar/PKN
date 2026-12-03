# Keep annotations, generic signatures, and metadata required by Kotlin/Firestore
-keepattributes Signature,InnerClasses,EnclosingMethod,*Annotation*

# Preserve Firestore data models and enums from obfuscation/stripping
-keep class com.example.data.** { *; }
-keepclassmembers class com.example.data.** { *; }

# Keep @Keep annotated classes and members
-keep class androidx.annotation.Keep
-keep @androidx.annotation.Keep class * { *; }
-keepclassmembers class * {
    @androidx.annotation.Keep *;
}
