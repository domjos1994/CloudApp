# ==============================================================================
# Allgemeine Attribute & Annotations
# ==============================================================================
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod,SourceFile,LineNumberTable
-dontwarn javax.annotation.**
-dontwarn org.checkerframework.**

# ==============================================================================
# 1. Eigene Datenmodelle (DTOs) & Dav-Klassen vor Minifizierung schützen
# ==============================================================================
-keep class de.domjos.cloudapp2.dav.** { *; }
-keep class de.domjos.cloudapp2.core.dav.** { *; }
-keep class de.domjos.cloudapp2.core.db.model.** { *; }
-keep class de.domjos.cloudapp2.sync.model.** { *; }
-keep class de.domjos.cloudapp2.sync.work.** { *; }

# ==============================================================================
# 2. WorkManager & Hilt
# ==============================================================================
-keepclasseswithmembers class * extends androidx.work.Worker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}
-keepclasseswithmembers class * extends androidx.work.ListenableWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}
-keep class * extends androidx.hilt.work.HiltWorkerFactory

# ==============================================================================
# 3. iCal4j (CalDAV Parsing)
# ==============================================================================
-keep class net.fortuna.ical4j.** { *; }
-dontwarn net.fortuna.ical4j.**
-dontwarn org.apache.commons.logging.**
-dontwarn org.apache.commons.lang3.**
-dontwarn org.apache.commons.codec.**

# Simple Logging Facade (SLF4J) / Groovy Warnungen ignorieren
-dontwarn org.slf4j.**
-dontwarn groovy.**
-dontwarn org.codehaus.groovy.**

# ==============================================================================
# 4. Sardine (WebDAV / OkHttpSardine) & SimpleXML / Jackson
# ==============================================================================
-keep class com.thegrizzlylabs.sardineandroid.** { *; }
-keep class com.github.lookfirst.sardine.** { *; }

# SimpleXML / XML-Parser, den Sardine verwendet
-keep class org.simpleframework.xml.** { *; }
-keepclassmembers class * {
    @org.simpleframework.xml.* <fields>;
    @org.simpleframework.xml.* <methods>;
}
-dontwarn org.simpleframework.xml.**

# ==============================================================================
# 5. ez-vcard (CardDAV Contact Parsing)
# ==============================================================================
-keep class ezvcard.** { *; }
-dontwarn ezvcard.**

# ==============================================================================
# 6. OkHttp / Retrofit (Netzwerk-Layer von Sardine)
# ==============================================================================
-keep class okhttp3.** { *; }
-dontwarn okhttp3.**
-dontwarn okio.**