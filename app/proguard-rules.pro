# R8 rules for release. Keep annotations for Compose/serialization.
-keepattributes *Annotation*, InnerClasses, EnclosingMethod
# kotlinx.serialization: generated serializers are found by reflection
# on the @Serializable classes. Keep those classes and their fields.
-keepclassmembers class id.zayi.launcher.data.GithubAsset { *; }
-keepclassmembers class id.zayi.launcher.data.GithubRelease { *; }
-keep class id.zayi.launcher.data.GithubAsset$$serializer { *; }
-keep class id.zayi.launcher.data.GithubRelease$$serializer { *; }
-dontwarn kotlinx.serialization.**
