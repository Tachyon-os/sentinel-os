# kotlinx.serialization: keep generated serializers for the settings model
-keepattributes *Annotation*, InnerClasses
-keep,includedescriptorclasses class dev.tachyon.sentinel.**$$serializer { *; }
-keepclassmembers class dev.tachyon.sentinel.** { *** Companion; }
-keepclasseswithmembers class dev.tachyon.sentinel.** { kotlinx.serialization.KSerializer serializer(...); }
