# Keep rules for the release build. Add rules here as libraries that need them are added.

# The note, book and article pages call these from JavaScript (feature/reader); keep them through R8.
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}
