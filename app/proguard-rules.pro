# Keep line numbers for crash diagnostics
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Kotlin reflection / Moshi KotlinJsonAdapterFactory / Retrofit generic signatures
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod,Exceptions
-keep class kotlin.Metadata { *; }
-keep class kotlin.reflect.** { *; }
-keep class com.squareup.moshi.** { *; }
-keepclassmembers class * {
    @com.squareup.moshi.Json <fields>;
    @com.squareup.moshi.Json <methods>;
}
-keepclassmembers enum * {
    public static **[] values();
    public static ** valueOf(java.lang.String);
    public static ** getEntries();
}

# Keep domain weather/radar/alert models & Retrofit DTOs serialized via Moshi reflection
-keep class com.example.domain.model.** { *; }
-keep class com.example.core.network.** { *; }

# Keep Retrofit service interfaces and suspend Continuation signatures
-keep,allowobfuscation,allowshrinking interface retrofit2.Call
-keep,allowobfuscation,allowshrinking class retrofit2.Response
-keep,allowobfuscation,allowshrinking class kotlin.coroutines.Continuation
-keep interface com.example.core.network.*Api { *; }

# Keep Room database entities & generated implementations
-keep class * extends androidx.room.RoomDatabase { *; }
-keep @androidx.room.Entity class * { *; }

# Keep WorkManager worker constructors
-keep class com.example.background.WeatherSyncWorker { *; }

# Keep Glance widget receivers
-keep class com.example.widget.** { *; }

# Retrofit / OkHttp / Kotlin reflect safe defaults
-dontwarn okhttp3.**
-dontwarn retrofit2.**
-dontwarn okio.**
-dontwarn javax.annotation.**
-dontwarn kotlin.reflect.**
-dontwarn org.codehaus.mojo.animal_sniffer.IgnoreJRERequirement
