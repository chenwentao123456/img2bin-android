# Keep Java/Kotlin reflection metadata for AndroidX & Kotlin libraries
-keepattributes *Annotation*, Signature, InnerClasses, EnclosingMethod

# AndroidX FileProvider / ExifInterface are covered by consumer rules; keep app models as safety
-keep class cc.eu.iamcwt.img2bin.core.** { *; }
