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

# Keep Jetpack Credential Manager, Google Identity, and Firebase Auth reflection targets
-keep class androidx.credentials.** { *; }
-keep class com.google.android.libraries.identity.googleid.** { *; }
-keep class com.google.firebase.auth.** { *; }
-keep class androidx.lifecycle.AndroidViewModel
-keepnames class * extends androidx.lifecycle.ViewModel
-keepclassmembers class * extends androidx.lifecycle.ViewModel {
    <init>(...);
}
