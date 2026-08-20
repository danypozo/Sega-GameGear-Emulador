# Add project specific ProGuard rules here.
-keep class com.example.data.model.** { *; }
-keep class com.example.emulator.core.** { *; }
-keep class com.example.service.** { *; }
-keep class com.example.data.db.** { *; }
-keepattributes *Annotation*
-dontwarn okio.**
-dontwarn com.google.mlkit.**
-dontwarn org.apache.commons.compress.**
-dontwarn org.tukaani.xz.**
