# Keep release shrinking & obfuscation fast to prevent cloud bundling timeouts
-dontoptimize
-dontobfuscate

-keepattributes SourceFile,LineNumberTable
-keepattributes Signature,InnerClasses,EnclosingMethod,*Annotation*

# App data models, Room entities/DAOs, ViewModels, and JSON storage helpers
-keep class com.example.data.** { *; }
-keep class com.example.cloud.** { *; }
-keep class com.example.drive.** { *; }
-keep class com.example.security.** { *; }
-keep class com.example.ui.viewmodel.** { *; }

# Keep AndroidManifest components and FileProvider
-keep class * extends android.app.Activity
-keep class * extends android.content.BroadcastReceiver
-keep class * extends android.app.Application

# Keep SAX XML handlers used in LocalBackupManager (.xlsx parser)
-keep class * extends org.xml.sax.helpers.DefaultHandler {
    <methods>;
}

# Firebase / Firestore / Auth / Credential Manager
-dontwarn com.google.errorprone.annotations.**
-dontwarn javax.annotation.**
-dontwarn org.codehaus.mojo.animal_sniffer.**
-dontwarn com.google.firebase.**
-dontwarn com.google.android.gms.**
-dontwarn androidx.credentials.**

# Kotlin Coroutines
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}
-keepclassmembernames class kotlinx.** {
    volatile <fields>;
}

