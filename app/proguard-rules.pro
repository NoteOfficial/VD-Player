# TK Studio R8 rules
# Keep line numbers so crash reports stay readable.
-keepattributes SourceFile,LineNumberTable,*Annotation*,Signature,InnerClasses,EnclosingMethod
-renamesourcefileattribute SourceFile

# Room / DataStore / OkHttp / Compose ship their own consumer rules.
# Optional classes referenced by OkHttp and logging-interceptor that are not on Android.
-dontwarn org.bouncycastle.**
-dontwarn org.conscrypt.**
-dontwarn org.openjsse.**
-dontwarn javax.annotation.**

# Framework-class probe used by the toolchain self-test.
-keep class com.example.data.AndroidSdkRegistryEngine { *; }
