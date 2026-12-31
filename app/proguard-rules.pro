# WPE Android ships no consumer ProGuard rules in the 0.3.3 AAR, and its
# JNI layer resolves Java classes/methods by name from native code.
# Keep the whole engine surface unobfuscated.
-keep class org.wpewebkit.** { *; }
-keep class org.freedesktop.** { *; }
-dontwarn org.robolectric.**
