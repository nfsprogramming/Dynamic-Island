# Keep the classes invoked only via the AndroidManifest / reflection-free
# Kotlin entry points intact while R8 shrinks the release build.
-keep class com.example.dynamic_island.service.IslandService { *; }
-keep class com.example.dynamic_island.service.BootReceiver { *; }
-keep class com.example.dynamic_island.producers.IslandNotificationListener { *; }

# Suppress R8 warnings about the optional androidx dependencies referenced
# only from the overlay window code.
-dontwarn android.view.DisplayCutout
