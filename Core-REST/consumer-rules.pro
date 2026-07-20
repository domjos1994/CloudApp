-keepclassmembers class **$Companion {
    <fields>;
    <methods>;
}

# Keep all data classes
-keep class de.domjos.cloudapp2.** { *; }

# Keep Hilt modules and ViewModels
-keep class de.domjos.cloudapp2.**_HiltModules* { *; }
-keep class * extends androidx.lifecycle.ViewModel { *; }
-keep class androidx.compose.** { *; }
-keep class kotlin.Unit { *; }

-keep class kotlinx.serialization.** { *; }
-keepclassmembers class kotlinx.serialization.** { *; }