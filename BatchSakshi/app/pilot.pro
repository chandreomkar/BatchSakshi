# ML Kit discovers Firebase registrar constructors by class name from the merged manifest.
-keep class * implements com.google.firebase.components.ComponentRegistrar { *; }
-keep class com.google.mlkit.** { *; }
-keep class com.google.android.gms.internal.mlkit_vision_text_common.** { *; }
-keep class com.google.android.gms.internal.mlkit_vision_common.** { *; }
-keep class androidx.camera.camera2.Camera2Config$DefaultProvider { *; }
-keepattributes Signature,InnerClasses,EnclosingMethod
