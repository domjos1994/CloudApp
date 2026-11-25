import com.android.build.api.dsl.LibraryExtension

plugins {
    alias(libs.plugins.androidApplication) apply false
    alias(libs.plugins.androidLibrary) apply false
    alias(libs.plugins.kaptLibrary) apply false
    alias(libs.plugins.hiltLibrary) apply false
    alias(libs.plugins.serializationLibrary) apply false
    alias(libs.plugins.compose.compiler) apply false
    jacoco
}

val jacocoVersion = "0.8.12"
jacoco {
    toolVersion = jacocoVersion
}

allprojects {
    @Suppress("AvoidApplyPluginMethod")
    apply(plugin = "jacoco")

    jacoco {
        toolVersion = jacocoVersion
    }

    plugins.withId("com.android.library") {
        configure<LibraryExtension> {
            buildTypes.getByName("debug") {
                enableAndroidTestCoverage = true
            }
        }
    }

    plugins.withId("com.android.library") {
        configure<LibraryExtension> {
            testOptions {

                unitTests.isReturnDefaultValues = true
                unitTests.all { it.ignoreFailures = true }
            }
        }
    }
}

allprojects {
    repositories {
        google()
        mavenCentral()
        maven(url = "https://jitpack.io")
        maven(url = "https://oss.sonatype.org/content/repositories/snapshots/")
    }
}

buildscript {
    extra.apply {
        set("java_jvm", JavaVersion.VERSION_21)
        set("sdk_compile", 37)
        set("sdk_compile_minor", 1)
        set("sdk_min", 26)
        set("compose_version", "1.5.8")
        set("version", 67)
        set("version_name", "1.3.2-alpha.2")
        set("minify", false)
        set("default_nc", "nextcloud35")
    }
}

registerTasks()