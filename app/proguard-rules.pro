# Phone Master Ultra ProGuard Rules

# Kotlin
-keep class kotlin.** { *; }
-keep class kotlinx.** { *; }

# Koin
-keep class org.koin.** { *; }

# Room
-keep class androidx.room.** { *; }
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao class * { *; }
-keep @androidx.room.Database class * { *; }

# Compose
-keep class androidx.compose.** { *; }
-dontwarn androidx.compose.**

# App models
-keep class com.phonemaster.ultra.core.domain.model.** { *; }
-keep class com.phonemaster.ultra.core.data.local.entities.** { *; }

# Device Admin
-keep class com.phonemaster.ultra.admin.PhoneMasterDeviceAdmin { *; }

# Services and receivers
-keep class com.phonemaster.ultra.services.** { *; }
-keep class com.phonemaster.ultra.receivers.** { *; }

# Timber
-dontwarn org.jetbrains.annotations.**
