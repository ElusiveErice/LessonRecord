# Add project specific ProGuard rules here.
# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.
#
# For more details, see
#   http://developer.android.com/guide/developing/tools/proguard.html

# If your project uses WebView with JS, uncomment the following
# and specify the fully qualified class name to the JavaScript interface
# class:
#-keepclassmembers class fqcn.of.javascript.interface.for.webview {
#   public *;
#}

# Uncomment this to preserve the line number information for
# debugging stack traces.
#-keepattributes SourceFile,LineNumberTable

# If you keep the line number information, uncomment this to
# hide the original source file name.
#-renamesourcefileattribute SourceFile

# ===== release 需要的保留规则 =====

# Room：RoomDatabase 的生成实现类是按类名反射查找的（AppDatabase -> AppDatabase_Impl），
# 被混淆改名会在运行时抛 "cannot find implementation"，所以整个 db 包保留。
-keep class com.ark.lessonrecord.db.** { *; }
-keepclassmembers class * extends androidx.room.RoomDatabase { <init>(); }

# 枚举 / Serializable 这类按名字序列化的成员别裁掉（备份与导出目前没用到反射，留作保险）
-keepclassmembers enum * { *; }
-keepclassmembers class * implements java.io.Serializable { *; }

# 保留行号，release 崩溃栈还能定位到具体行
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile