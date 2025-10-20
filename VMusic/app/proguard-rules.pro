# Add any project specific ProGuard rules here.

# Room Database
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *
-keepclassmembers class * {
    @androidx.room.* *;
}

# ExoPlayer/Media3
-keep class androidx.media3.** { *; }
-keep class com.google.android.exoplayer2.** { *; }

# Model classes
-keep class com.example.vmusic.model.** { *; }

# Keep - Applications. Keep all application classes, as they are accessed dynamically.
-keep public class * extends android.app.Application

# Keep - Native methods. Keep all native methods that might be used.
-keepclasseswithmembernames class * {
    native <methods>;
}

# Keep - Parcelable. Keep all classes that implement Parcelable.
-keep class * implements android.os.Parcelable {
    public static final android.os.Parcelable$Creator *;
}

# Keep - Serializable. Keep all classes that implement Serializable.
-keepclassmembers class * implements java.io.Serializable {
    static final long serialVersionUID;
    private static final java.io.ObjectStreamField[] serialPersistentFields;
    private void writeObject(java.io.ObjectOutputStream);
    private void readObject(java.io.ObjectInputStream);
    java.lang.Object writeReplace();
    java.lang.Object readResolve();
}

# Keep - Enum classes. Keep the special static methods that are required in enumeration classes.
-keepclassmembers enum * {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# Keep - View bindings. Keep the view bindings to avoid them being obfuscated.
-keep class * implements androidx.viewbinding.ViewBinding

# Android specific rules
-keep public class * extends android.app.Activity
-keep public class * extends androidx.fragment.app.Fragment
-keep public class * extends android.app.Service
-keep public class * extends android.content.BroadcastReceiver
-keep public class * extends android.content.ContentProvider
-keep public class * extends android.view.View
-keep public class * extends android.view.ViewGroup

# For custom views
-keep public class * extends android.view.View {
    public <init>(android.content.Context);
    public <init>(android.content.Context, android.util.AttributeSet);
    public <init>(android.content.Context, android.util.AttributeSet, int);
    public void set*(...);
}

# Keep - Layout managers for RecyclerView
-keep public class * extends androidx.recyclerview.widget.RecyclerView$LayoutManager {
    public <init>(...);
}

# Remove debug logs in release build
-assumenosideeffects class android.util.Log {
    public static boolean isLoggable(java.lang.String, int);
    public static int v(...);
    public static int i(...);
    public static int w(...);
    public static int d(...);
    public static int e(...);
}

# CORREÇÕES ESPECÍFICAS PARA O PROJETO VMusic:

# Keep - All activities (usando wildcard para evitar erro de classe específica)
-keep class com.example.vmusic.*Activity { *; }

# Keep - Music Service
-keep class com.example.vmusic.servico.MusicService { *; }

# Keep - Presenter
-keep class com.example.vmusic.presenter.Presenter { *; }

# Keep - Repository
-keep class com.example.vmusic.repositorio.MusicRepository { *; }

# Keep - Adapters
-keep class com.example.vmusic.adapter.** { *; }

# Keep - DAOs
-keep class com.example.vmusic.data.** { *; }

# Keep - View interfaces
-keep class com.example.vmusic.view.** { *; }

# Keep - All model classes
-keep class com.example.vmusic.model.** { *; }

# Keep - Service connection and callbacks
-keep class * implements android.content.ServiceConnection { *; }
-keep class * implements com.example.vmusic.servico.MusicService$MusicServiceCallback { *; }

# Keep - RecyclerView ViewHolders
-keep class * extends androidx.recyclerview.widget.RecyclerView$ViewHolder { *; }

# Keep - Click listeners
-keep class * implements android.view.View$OnClickListener { *; }
-keep class * implements com.example.vmusic.adapter.SongAdapter$OnSongInteractionListener { *; }
-keep class * implements com.example.vmusic.adapter.PlaylistAdapter$OnPlaylistClickListener { *; }

# Keep - Repository callbacks
-keep class * implements com.example.vmusic.repositorio.MusicRepository$RepositoryCallback { *; }

# General warnings suppression
-dontwarn android.support.**
-dontwarn androidx.**
-dontwarn com.google.**
-dontwarn org.jetbrains.**
-dontwarn kotlin.**
-dontwarn kotlinx.**
-dontwarn org.jetbrains.kotlin.**
-dontwarn java.lang.invoke.**
-dontwarn sun.misc.**
-dontwarn com.android.tools.proguard.**

# Optimizations
-optimizations !code/simplification/cast,!field/*,!class/merging/*
-optimizationpasses 5
-allowaccessmodification
-mergeinterfacesaggressively

# Keep generic signatures
-keepattributes Signature
-keepattributes InnerClasses
-keepattributes EnclosingMethod
-keepattributes RuntimeVisibleAnnotations, RuntimeVisibleParameterAnnotations

# Keep line numbers for stack traces
-keepattributes SourceFile, LineNumberTable

# If your project uses WebView with JS, uncomment the following
#-keepclassmembers class fqcn.of.javascript.interface.for.webview {
#   public *;
#}
#-keep class * extends android.webkit.WebChromeClient {
#   public *;
#}

# Keep resource classes
-keepclassmembers class **.R$* {
    public static <fields>;
}

# Don't warn about missing support library classes
-dontwarn android.support.v4.**
-dontwarn androidx.loader.**

# OkHttp (se for usar no futuro)
-keepattributes Signature, *Annotation*
-keep class okhttp3.** { *; }
-keep interface okhttp3.** { *; }
-dontwarn okhttp3.**
-dontwarn okio.**

# Retrofit (se for usar no futuro)
-keepattributes Signature, InnerClasses, EnclosingMethod
-keepclasseswithmembers class * {
    @retrofit2.http.* <methods>;
}

# GSON/Jackson (se for usar no futuro)
-keepattributes *Annotation*

# ButterKnife (se for usar no futuro)
-keep class butterknife.** { *; }
-dontwarn butterknife.internal.**
-keep class **$$ViewBinder { *; }
-keepclasseswithmembernames class * {
    @butterknife.* <fields>;
}
-keepclasseswithmembernames class * {
    @butterknife.* <methods>;
}