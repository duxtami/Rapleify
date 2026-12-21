# Shizuku UserService, AIDL Binder, newProcess reflection & BinderWrapper classes
-keep class com.duxtami.rapleify.shizuku.** { *; }
-keep class rikka.shizuku.Shizuku { *; }
-keep class rikka.shizuku.Shizuku$** { *; }
-keep class rikka.shizuku.ShizukuRemoteProcess { *; }
-keep class rikka.shizuku.ShizukuBinderWrapper { *; }
-keep class rikka.shizuku.SystemServiceHelper { *; }
-keep class rikka.shizuku.** { *; }
-keep class moe.shizuku.** { *; }

# Broker Instrumentation invoked by am instrument
-keep class com.duxtami.rapleify.carrier.RapleifyBrokerInstrumentation { *; }
-keep class com.duxtami.rapleify.carrier.CarrierConfigKeys { *; }

# HiddenApiBypass
-keep class org.lsposed.hiddenapibypass.** { *; }

# Reflected Android framework classes
-dontwarn android.os.ServiceManager
-dontwarn com.android.internal.telephony.**
