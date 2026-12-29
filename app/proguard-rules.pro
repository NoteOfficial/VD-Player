# Keep MainActivity and project model classes safe under R8
-keep class com.tkofficial.javaandroid.MainActivity { *; }
-keep class * extends android.app.Activity { *; }
-keepattributes Signature,InnerClasses,EnclosingMethod
