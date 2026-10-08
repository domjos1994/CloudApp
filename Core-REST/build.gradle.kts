plugins {
    alias(libs.plugins.androidLibrary)
    alias(libs.plugins.serializationLibrary)
}

android {
    namespace = "de.domjos.cloudapp2.rest"
    compileSdk = rootProject.extra["sdk_compile"] as Int

    defaultConfig {
        minSdk = rootProject.extra["sdk_min"] as Int

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        consumerProguardFiles("consumer-rules.pro")

        val properties = project.readProperties()
        val version = project.findProperty("profile")?.toString() ?: rootProject.extra["default_nc"].toString()
        buildConfigField("String", "url", "\"${properties.getProperty(version)}\"")
        buildConfigField("String", "username", "\"${properties.getProperty("username")}\"")
        buildConfigField("String", "password", "\"${properties.getProperty("password")}\"")
        buildConfigField("String", "username2", "\"${properties.getProperty("username2")}\"")
        buildConfigField("String", "password2", "\"${properties.getProperty("password2")}\"")
        buildConfigField("String", "name2", "\"${properties.getProperty("name2")}\"")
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
        }
    }
    buildFeatures {
        buildConfig = true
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
    implementation(project(":Core-DB"))
    implementation(project(":Core-UI"))

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.material)

    // request
    implementation(libs.okhttp3)
    implementation(libs.kotlin.serialization)
    implementation(libs.kotlin.serialization.json)
    implementation(libs.lombok)
    implementation(libs.coil)
    implementation(libs.coil.svg)

    // testing
    androidTestImplementation(libs.androidx.rules)
    androidTestImplementation(libs.androidx.junit)
}

registerTasks()