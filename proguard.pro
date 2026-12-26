# ProGuard configuration for CrolClient 1.21.11 (Fabric / Intermediary after remapJar)
-dontshrink
-dontoptimize
-dontusemixedcaseclassnames
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod,Exceptions,SourceFile,LineNumberTable
-printmapping build/proguard/mapping.txt

# Allow repackaging of internal non-Mixin classes while keeping Mixins & entrypoints safe
-repackageclasses 'crolclient.a'
-allowaccessmodification

# Do not fail on Intermediary-remapped Minecraft / Fabric / LWJGL / Android references
-dontwarn net.minecraft.**
-dontwarn net.fabricmc.**
-dontwarn org.spongepowered.**
-dontwarn com.llamalad7.**
-dontwarn org.lwjgl.**
-dontwarn org.joml.**
-dontwarn com.mojang.**
-dontwarn com.google.gson.**
-dontwarn javax.sound.**
-ignorewarnings

# 1. Fabric entrypoints (fabric.mod.json)
-keep public class crolclient.CrolClientMod { *; }
-keep public class crolclient.client.CrolClient { *; }

# 2. All Mixins & injectors (must match crolclient.client.mixins.json & descriptors)
-keep class crolclient.client.mixin.** { *; }

# 3. Gson DTOs serialized by field name
-keep class crolclient.client.waypoints.WaypointManager$Waypoint { *; }

# 4. Enums (values() / valueOf(String) used by config/theme lookups)
-keepclassmembers enum * {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# 5. Preserve Fabric/Mixin/ModInitializer implementations
-keep class * implements net.fabricmc.api.ModInitializer { *; }
-keep class * implements net.fabricmc.api.ClientModInitializer { *; }
-keep class * implements org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin { *; }

# 6. Keep module & setting public metadata readable for config persistence
-keepclassmembers class crolclient.client.module.Module {
    public final java.lang.String name;
    public final java.lang.String description;
    public final crolclient.client.module.Category category;
    public final java.util.List settings;
    public final crolclient.client.bind.Bind bind;
    public boolean enabled;
}
