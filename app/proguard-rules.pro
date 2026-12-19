# Keep class/method names & line numbers so the built-in Crash Log stays readable
-dontobfuscate
-keepattributes SourceFile,LineNumberTable,Signature,InnerClasses,EnclosingMethod

# Keep ViewModel constructor invoked via reflection by Compose viewModel()
-keep class com.imsuvajit.tael.MoneyViewModel {
    public <init>(android.app.Application);
}

# Keep WorkManager Workers instantiated via reflection
-keep class com.imsuvajit.tael.sync.SyncWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}
-keep class com.imsuvajit.tael.sync.CloudBackupWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}

# Keep AppWidget receiver & Room data classes
-keep class com.imsuvajit.tael.widget.QuickAddWidgetProvider { *; }
-keep class com.imsuvajit.tael.data.** { *; }

# Suppress optional TLS provider warnings referenced at runtime by OkHttp
-dontwarn org.bouncycastle.**
-dontwarn org.conscrypt.**
-dontwarn org.openjsse.**
-dontwarn java.lang.invoke.**
