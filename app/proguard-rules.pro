# Reglas ProGuard / R8 para RecuerdaME
-keep class net.delraf.recuerdame.data.local.** { *; }
-keep class net.delraf.recuerdame.data.remote.** { *; }
-keep class net.delraf.recuerdame.backup.** { *; }

# Room
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *
-dontwarn androidx.room.paging.**

# OkHttp
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn javax.annotation.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**

# CommonMark
-keep class org.commonmark.** { *; }
-dontwarn org.commonmark.**
