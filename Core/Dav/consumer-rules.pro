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

# Room DAOs und Entity-Klassen schützen (wichtig für Insert / Query!)
-keep class de.domjos.cloudapp2.core.db.model.** { *; }
-keep class de.domjos.cloudapp2.core.db.dao.** { *; }

# DAV Models und Sync Repositories
-keep class de.domjos.cloudapp2.core.dav.model.** { *; }
-keep class de.domjos.cloudapp2.core.data.sync.** { *; }

# iCal4j Property-Getter vor R8 schützen (wichtig für uid, summary, etc.)
-keepclassmembers class * extends net.fortuna.ical4j.model.Property { *; }
-keepclassmembers class * extends net.fortuna.ical4j.model.Component { *; }