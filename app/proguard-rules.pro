# Outloop R8 / ProGuard Rules

-keepattributes Signature,InnerClasses,EnclosingMethod,RuntimeVisibleAnnotations,RuntimeVisibleParameterAnnotations

# Keep Android entry points registered in AndroidManifest.xml
-keep class com.example.FeedSurgeonApp { *; }
-keep class com.example.MainActivity { *; }
-keep class com.example.service.OutloopService { *; }
-keep class com.example.service.ProtectionActionReceiver { *; }

# Moshi reflection/codegen adapters & JSON DTOs
# Kotlin metadata is required by KotlinJsonAdapterFactory (used as a fallback to generated adapters).
-keep class kotlin.Metadata { *; }
-keep class *JsonAdapter {
    public <init>(com.squareup.moshi.Moshi);
}
-keep class com.example.data.model.** { *; }
-keep class com.example.data.repository.OutloopBackupPayload { *; }
-keep class com.example.data.repository.BackupPreferencesDto { *; }
-keep class com.example.data.repository.BackupRuleDto { *; }
-keep class com.example.data.repository.BackupEventDto { *; }
-keepclassmembers class * {
    @com.squareup.moshi.Json <fields>;
}

# Room entities, converters, and database
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class * { *; }
-keepclassmembers class com.example.data.local.** { *; }

# Optional annotations referenced by dependencies
-dontwarn javax.annotation.**
