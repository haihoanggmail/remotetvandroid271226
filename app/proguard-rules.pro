# ProGuard / R8 rules for HCH Remote (Google Play release builds)

# Preserve readable stack traces in Play Console crash reports
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
-keepattributes Signature,InnerClasses,EnclosingMethod,Annotation

# Keep Android OS-instantiated components declared in AndroidManifest.xml
-keep public class com.hch.remote.MainActivity { public *; }
-keep public class com.hch.remote.network.CastForegroundService { public *; }
-keep public class com.hch.remote.scheduling.ScheduleReceiver { public *; }
-keep public class com.hch.remote.scheduling.BootReceiver { public *; }

# Keep TV brand drivers and data models used across JSON/serialization boundaries
-keep class com.hch.remote.brands.** { *; }
-keep class com.hch.remote.data.DeviceMode { *; }
-keep class com.hch.remote.data.ConnectionState { *; }
-keep class com.hch.remote.data.ThemeMode { *; }
-keep class com.hch.remote.data.AppLang { *; }
-keep class com.hch.remote.data.RemoteSkin { *; }
-keep class com.hch.remote.data.RemoteLayout { *; }
-keep class com.hch.remote.data.TvDevice { *; }
-keep class com.hch.remote.data.DeviceLockRule { *; }
-keep class com.hch.remote.data.DiscoveredDevice { *; }

# Keep TLS/ASN.1 and protobuf framing helpers
-keep class com.hch.remote.network.CertUtils** { *; }
-keep class com.hch.remote.network.RemoteProto** { *; }
-keep class com.hch.remote.network.DiscoveryCache** { *; }

# OkHttp & Okio
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn javax.annotation.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**
-keepnames class okhttp3.internal.publicsuffix.PublicSuffixDatabase

# Strip verbose/debug logs in minified release builds (keep warn/error for crash diagnostics)
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
}
