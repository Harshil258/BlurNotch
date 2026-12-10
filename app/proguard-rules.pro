# Readable Crashlytics stack traces (the Crashlytics plugin uploads the mapping file).
-keepattributes SourceFile,LineNumberTable,*Annotation*,Signature,InnerClasses,EnclosingMethod
-renamesourcefileattribute SourceFile

# Manifest components are kept by AAPT; these are bound by the system by name, keep them explicit.
-keep class * extends android.accessibilityservice.AccessibilityService
-keep class * extends android.service.notification.NotificationListenerService
-keep class * extends android.telecom.CallScreeningService
-keep class * extends android.content.BroadcastReceiver

# Nav3 saves the back stack through kotlinx.serialization, looking serializers up by class.
-keepattributes RuntimeVisibleAnnotations,AnnotationDefault
-keep,includedescriptorclasses class com.blur.notch.notificationbar.ui.navigation.AppKey { *; }
-keep,includedescriptorclasses class com.blur.notch.notificationbar.ui.navigation.AppKey$* { *; }
-keepclassmembers @kotlinx.serialization.Serializable class com.blur.notch.notificationbar.** {
    static **$* *;
    static ** Companion;
    kotlinx.serialization.KSerializer serializer(...);
}
-keep class com.blur.notch.notificationbar.ui.screens.BlacklistMode { *; }

# Enums are persisted by name and read back with valueOf().
-keepclassmembers enum com.blur.notch.notificationbar.** {
    <fields>;
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# Play Billing, AdMob Next-Gen, UMP, Firebase, Play Review and Lottie ship their own consumer rules.
-keep class com.android.vending.billing.** { *; }

# Play review-ktx references a compile-only GMS annotation.
-dontwarn com.google.android.gms.common.annotation.NoNullnessRewrite
# R8 full mode drops no-arg constructors that Firebase ComponentDiscovery instantiates reflectively.
-keep class * implements com.google.firebase.components.ComponentRegistrar { <init>(); }
