/*
 * Copyright (c) 2024 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

plugins {
    alias(libs.plugins.androidLibrary)
    alias(libs.plugins.hiltLibrary)
    alias(libs.plugins.kaptLibrary)
    jacoco
}

android {
    namespace = "de.domjos.cloudapp2.core.db"
    compileSdk {
        version = release(rootProject.extra["sdk_compile"] as Int) {
            minorApiLevel = (rootProject.extra["sdk_compile_minor"] as Int).takeIf { it != 0 }
        }
    }

    defaultConfig {
        minSdk = rootProject.extra["sdk_min"] as Int

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        consumerProguardFiles("consumer-rules.pro")

        val properties = project.readProperties()
        val version = project.findProperty("profile")?.toString() ?: rootProject.extra["default_nc"].toString()
        val defaultVersion = version.replace("nextcloud", "n", true)

        buildConfigField("String", "version", "\"$defaultVersion\"")
        buildConfigField("String", "url", "\"https://${defaultVersion}.${properties.getProperty("NC_BASE_URL")}\"")
        buildConfigField("String", "username", "\"${properties.getProperty("NC_USER")}\"")
        buildConfigField("String", "password", "\"${properties.getProperty("NC_PASSWORD")}\"")
        buildConfigField("String", "username2", "\"${properties.getProperty("NC_USER2")}\"")
        buildConfigField("String", "password2", "\"${properties.getProperty("NC_PASSWORD2")}\"")
        buildConfigField("String", "name2", "${properties.getProperty("NC_NAME2")}")
    }

    ksp {
        arg("room.schemaLocation", "$projectDir/schemas")
    }

    buildTypes {
        debug {
            enableAndroidTestCoverage = true
        }
        release {
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )

            buildFeatures {
                buildConfig = true
            }
        }
    }
    compileOptions {
        sourceCompatibility = rootProject.extra["java_jvm"] as JavaVersion
        targetCompatibility = rootProject.extra["java_jvm"] as JavaVersion
    }
    kotlin {
        jvmToolchain((rootProject.extra["java_jvm"] as JavaVersion).majorVersion.toInt())
    }
}

dependencies {
    // room
    ksp(libs.room.compiler)
    implementation(libs.room.runtime)
    implementation(libs.room.ktx)
    annotationProcessor(libs.room.compiler)

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.material)

    // hilt
    ksp(libs.hilt.android.compiler)
    implementation(libs.hilt.android)

    // testing
    androidTestImplementation(libs.androidx.rules)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.room.testing)
}

registerTasks()