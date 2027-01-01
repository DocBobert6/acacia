# The fork AAR ships consumer ProGuard rules; keep the whole engine
# surface unobfuscated as well, since its JNI layer resolves Java
# classes/methods by name from native code.
-keep class org.wpewebkit.** { *; }
-keep class org.freedesktop.** { *; }
-dontwarn org.robolectric.**
