# ProGuard / R8 safety rules for PSU Pulse Personal APK
# Ensures Firestore DTOs, Room Entities, and Domain Models survive release shrinking/minification.

-keepattributes Signature,InnerClasses,EnclosingMethod,RuntimeVisibleAnnotations,SourceFile,LineNumberTable

# Keep classes/members explicitly annotated with @Keep
-keep @androidx.annotation.Keep class * { *; }
-keepclassmembers class * {
    @androidx.annotation.Keep *;
}

# Keep Room entities & DAOs
-keep class com.example.data.local.** { *; }

# Keep domain models & Firestore sync payloads
-keep class com.example.data.** { *; }

# Keep Firebase Firestore & Auth reflection metadata
-keepattributes *Annotation*
-keepclassmembers class * {
    @com.google.firebase.firestore.PropertyName *;
    @com.google.firebase.firestore.DocumentId *;
    @com.google.firebase.firestore.ServerTimestamp *;
}
