# Add project specific ProGuard rules here.
# By default, the flags in this file are applied to all build types (debug and release).

# Keep Room entity classes
-keep class com.balencio.app.data.model.** { *; }

# Keep Kotlin data classes
-keepclassmembers class * {
    public synthetic <methods>;
}

# BCrypt
-keep class at.favre.lib.crypto.bcrypt.** { *; }

# Navigation safe args
-keep class * extends androidx.navigation.NavArgs { *; }
