# Keep line numbers for crash diagnostics
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Kotlin reflection / Moshi KotlinJsonAdapterFactory models
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod
-keep class kotlin.Metadata { *; }

# Keep domain weather/radar/alert models & Retrofit DTOs serialized via Moshi
-keep class com.example.domain.model.** { *; }
-keep class com.example.core.network.** { *; }

# Keep Room database entities & generated implementations
-keep class * extends androidx.room.RoomDatabase { *; }
-keep @androidx.room.Entity class * { *; }

# Keep WorkManager worker constructors
-keep class com.example.background.WeatherSyncWorker { *; }

# Keep Glance widget receivers
-keep class com.example.widget.** { *; }

# Retrofit / OkHttp safe defaults
-dontwarn okhttp3.**
-dontwarn retrofit2.**
-dontwarn okio.**
-dontwarn javax.annotation.**
-dontwarn org.codehaus.mojo.animal_sniffer.IgnoreJRERequirement
