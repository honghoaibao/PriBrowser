# Gecko's native code calls back into these classes by name, so R8 must not
# rename or remove them. The engine's size is in native libraries, not here.
-keep class org.mozilla.** { *; }

# SnakeYAML, a GeckoView dependency, references desktop Java APIs that Android lacks.
-dontwarn java.beans.**

# Keep crash stack traces readable together with the uploaded mapping file.
-keepattributes SourceFile,LineNumberTable
