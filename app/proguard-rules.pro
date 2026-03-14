# AMSolution ProGuard Rules

# Keep data models
-keep class com.amsolution.data.models.** { *; }

# Keep Moshi generated adapters
-keep class com.squareup.moshi.** { *; }
-keepclassmembers class ** {
    @com.squareup.moshi.FromJson *;
    @com.squareup.moshi.ToJson *;
}

# Keep Hilt generated classes
-keep class dagger.hilt.** { *; }
-keep class javax.inject.** { *; }

# Keep Retrofit
-keep class retrofit2.** { *; }
-keepattributes Signature
-keepattributes Exceptions

# Keep OkHttp
-keep class okhttp3.** { *; }

# Keep Room
-keep class androidx.room.** { *; }

# MPAndroidChart
-keep class com.github.mikephil.charting.** { *; }
