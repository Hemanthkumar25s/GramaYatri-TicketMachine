# Firebase
-keep class com.google.firebase.** { *; }
-keep class com.google.android.gms.** { *; }

# Kotlin serialization
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class com.gramayatri.ticketmachine.data.model.** {
    *** Companion;
}
-keepclasseswithmembers class com.gramayatri.ticketmachine.data.model.** {
    kotlinx.serialization.KSerializer serializer(...);
}
