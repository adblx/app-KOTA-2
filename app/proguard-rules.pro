# Project-specific R8 rules. Keep empty unless runtime reflection requires explicit rules.
-keepclassmembers class * { @android.webkit.JavascriptInterface <methods>; }
