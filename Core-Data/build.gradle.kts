plugins {
    alias(libs.plugins.androidLibrary)
    alias(libs.plugins.kaptLibrary)
    alias(libs.plugins.serializationLibrary)
    alias(libs.plugins.hiltLibrary)
}

android {
    namespace = "de.domjos.cloudapp2.core.data"
    compileSdk = rootProject.extra["sdk_compile"] as Int

    defaultConfig {
        minSdk = rootProject.extra["sdk_min"] as Int

        testInstrumentationRunner = "de.domjos.cloudapp2.core.data.CustomTestRunner"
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
        release {
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        sourceCompatibility = rootProject.extra["java_jvm"] as JavaVersion
        targetCompatibility = rootProject.extra["java_jvm"] as JavaVersion
    }
    buildFeatures {
        buildConfig = true
    }
    kotlin {
        jvmToolchain((rootProject.extra["java_jvm"] as JavaVersion).majorVersion.toInt())
    }
}

dependencies {
    implementation(project(":Core-UI"))
    implementation(project(":Core-DB"))
    implementation(project(":Core-REST"))
    implementation(project(":Core-Dav"))

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.material)
    implementation(libs.androidx.media3.common)
    implementation(libs.compose.preference)
    implementation(libs.androidx.preference)

    // hilt
    ksp(libs.hilt.android.compiler)
    implementation(libs.hilt.android)

    // serialization
    implementation(libs.kotlin.serialization)
    implementation(libs.kotlin.serialization.json)

    // testing
    androidTestImplementation(libs.androidx.rules)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.hilt.android.test)
    androidTestImplementation(libs.kotlinx.coroutine.test)
}

registerTasks()