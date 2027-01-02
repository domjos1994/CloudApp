# WorkManager & Hilt Workers
-keepclassmembers class * extends androidx.work.Worker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}
-keepclasseswithmembers class * extends androidx.work.ListenableWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}
-keep class * extends androidx.hilt.work.HiltWorkerFactory

# Keep App-Sync Workers and Models
-keep class de.domjos.cloudapp2.sync.work.** { *; }
-keepclassmembers class de.domjos.cloudapp2.sync.work.** {
    @dagger.assisted.AssistedInject <init>(...);
}
-keep class de.domjos.cloudapp2.sync.model.** { *; }
-keep class de.domjos.cloudapp2.sync.models.** { *; }
-keep class de.domjos.cloudapp2.sync.repositories.** { *; }
