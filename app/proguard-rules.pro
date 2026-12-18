# Mutate — ProGuard / R8 rules

# ---- WebView JavaScript interface ----
-keep class com.serhiizbarazkyi.mutate.ui.components.SelectorJsBridge {
    @android.webkit.JavascriptInterface <methods>;
}

# ---- Room Database & Converters ----
-keep class * extends androidx.room.RoomDatabase {
    <init>();
}
-keep @androidx.room.Entity class * {
    <init>(...);
}
-keep class com.serhiizbarazkyi.mutate.Converters { *; }
-keep class com.serhiizbarazkyi.mutate.TriggerType { *; }
-keep class com.serhiizbarazkyi.mutate.PageSnapshotTimestamp { *; }
-dontwarn androidx.room.paging.**

# ---- Jetpack Glance ----
-keep class com.serhiizbarazkyi.mutate.widget.MutateGlanceWidget { *; }
-keep class com.serhiizbarazkyi.mutate.widget.MutateAppWidgetReceiver { *; }
-keep class * extends androidx.glance.appwidget.GlanceAppWidget {
    <init>();
}
-keep class * extends androidx.glance.appwidget.GlanceAppWidgetReceiver {
    <init>();
}

# ---- WorkManager ----
-keep class * extends androidx.work.Worker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}
-keep class * extends androidx.work.ListenableWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}

# ---- Jsoup, OkHttp & Okio ----
-dontwarn org.jsoup.**
-dontwarn okhttp3.**
-dontwarn okio.**
-keepattributes Signature
-keepattributes *Annotation*
-keepclassmembers class okhttp3.internal.publicsuffix.PublicSuffixDatabase {
    native <methods>;
}

# ---- Kotlin Coroutines ----
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}
-keepclassmembers class kotlinx.coroutines.** {
    volatile <fields>;
}

# ---- Enums ----
-keepclassmembers enum * {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# ---- Removing logs from Release builds ----
-assumenosideeffects class android.util.Log {
    public static boolean isLoggable(java.lang.String, int);
    public static int v(...);
    public static int d(...);
    public static int i(...);
    public static int w(...);
    public static int e(...);
}