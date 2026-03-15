# Hilt requires these
-keep,allowobfuscation class * extends dagger.hilt.android.internal.managers.ViewComponentManager$FragmentContextWrapper { *; }

# Keep Wear Ongoing Activity metadata
-keep class androidx.wear.ongoing.** { *; }
