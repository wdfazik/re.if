# Preserve annotations & generic metadata needed by Kotlinx Serialization & Navigation 3 in R8 Full Mode
-keepattributes *Annotation*, InnerClasses, Signature, EnclosingMethod

# Kotlinx Serialization (R8 Full Mode)
-dontnote kotlinx.serialization.AnnotationsKt

-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Keep all serializable models, enums, Companions, and generated serializers in app data & navigation
-keep,includedescriptorclasses class dev.wdfazik.kasaneru.**$$serializer { *; }
-keep class dev.wdfazik.kasaneru.data.** { *; }
-keepclassmembers @kotlinx.serialization.Serializable class dev.wdfazik.kasaneru.** {
    static *** Companion;
    public static ** INSTANCE;
    kotlinx.serialization.KSerializer serializer(...);
}
-keep class dev.wdfazik.kasaneru.**$Companion {
    kotlinx.serialization.KSerializer serializer(...);
}

# AndroidX Navigation 3 runtime, UI, and NavKey serializable destinations
-keep class androidx.navigation3.** { *; }
-keep class androidx.lifecycle.viewmodel.navigation3.** { *; }
-keep class * implements androidx.navigation3.runtime.NavKey { *; }

# ViewModel constructors
-keepclassmembers class * extends androidx.lifecycle.ViewModel {
    public <init>(...);
}
-keepclassmembers class * extends androidx.lifecycle.AndroidViewModel {
    public <init>(...);
}

# WorkManager & Room (AGP 9 strict R8 Full Mode requires explicit <init>() for RoomDatabase_Impl)
-keep class * extends androidx.room.RoomDatabase {
    public <init>();
}
-keep class androidx.work.impl.WorkDatabase_Impl { *; }
-keep class * implements androidx.startup.Initializer {
    public <init>();
}
-keep class * extends androidx.work.ListenableWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}
-keep class * extends androidx.work.CoroutineWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}
-keep class * extends androidx.work.InputMerger {
    public <init>();
}
