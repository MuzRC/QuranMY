# QuranMY R8 / ProGuard Rules (Semakan Akhir Fasa 7)
-keepattributes SourceFile,LineNumberTable

# Model data & updater
-keep class com.muzrc.quranmy.model.** { *; }
-keep class com.muzrc.quranmy.updater.RemoteVersionInfo { *; }
-keep class com.muzrc.quranmy.updater.DownloadSnapshot { *; }
-keep class com.muzrc.quranmy.updater.DownloadState { *; }

# Komponen Android yang dirujuk oleh Manifest & FileProvider
-keep class androidx.core.content.FileProvider { *; }
-keep class com.muzrc.quranmy.reminder.DailyReminderReceiver { *; }
-keep class com.muzrc.quranmy.updater.ApkDownloadService { *; }
