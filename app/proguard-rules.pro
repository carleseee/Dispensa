# Keep Moshi generated adapters and reflective models
-keep class com.carlese.dispensa.app.data.model.** { *; }
-keep class com.carlese.dispensa.app.data.remote.** { *; }
-keepclassmembers class ** {
    @com.squareup.moshi.Json <fields>;
}

# Keep Firebase / Google Play Services entrypoints
-keep class com.google.firebase.** { *; }
-keep class com.google.android.gms.** { *; }

# Keep stacktrace line numbers for readable crash reports
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
