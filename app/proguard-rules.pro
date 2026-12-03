# JNI entry points are looked up by name from native code.
# kotlinx.serialization
-keepattributes *Annotation*, InnerClasses
-keepclassmembers class com.boldblot.backgammonplyground.** { *** Companion; }
-keepclasseswithmembers class com.boldblot.backgammonplyground.** { kotlinx.serialization.KSerializer serializer(...); }
