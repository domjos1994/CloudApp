import com.android.build.api.dsl.LibraryExtension

plugins {
    alias(libs.plugins.androidApplication) apply false
    alias(libs.plugins.androidLibrary) apply false
    alias(libs.plugins.kaptLibrary) apply false
    alias(libs.plugins.hiltLibrary) apply false
    alias(libs.plugins.serializationLibrary) apply false
    alias(libs.plugins.compose.compiler) apply false
    alias(libs.plugins.sonarqube)
    jacoco
}

sonar {
    properties {
        property("sonar.projectKey", "domjos1994_CloudApp_309c55c5-b178-4f48-93f9-65a560c154ed")
        property("sonar.projectName", "CloudApp")
        property("sonar.host.url", "https://v25563.1blu.de/sonarqube")
        property("sonar.token", "sqp_26467aff7dce9a684d4d5124e31dae00431145dd")
        property("sonar.coverage.jacoco.xmlReportPaths", "${project.rootDir.absolutePath}/Reports/**/Xml")
        property("sonar.android.skipVariants", "false")
        property("sonar.sources", "src/main/java,src/main/kotlin")
        property("sonar.binaries", "build/intermediates/javac/debug/classes")
    }
}

val jacocoVersion = "0.8.12"
jacoco {
    toolVersion = jacocoVersion
}

allprojects {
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
        set("sdk_compile", 36)
        set("sdk_min", 26)
        set("compose_version", "1.5.8")
        set("version", 40)
        set("version_name", "1.2.0")
        set("minify", true)
        set("default_nc", "nextcloud29")
    }
}

registerTasks()