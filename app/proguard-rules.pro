-keep class com.haxad.ai.engine.** { *; }
-keep class com.haxad.ai.utils.** { *; }
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}
-dontwarn okhttp3.**
-dontwarn okio.**
