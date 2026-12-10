# Keep rules for the release build. Add rules here as libraries that need them are added.

# The note, book and article pages call these from JavaScript (feature/reader); keep them through R8.
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}

# Article reading (jsoup, Readability4J): optional annotations and logging backends that are not shipped
-dontwarn org.jspecify.annotations.**
-dontwarn org.slf4j.**
-dontwarn javax.annotation.**
-keep class net.dankito.readability4j.** { *; }
