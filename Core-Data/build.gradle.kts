plugins {
    alias(libs.plugins.androidLibrary)
    alias(libs.plugins.kaptLibrary)
    alias(libs.plugins.serializationLibrary)
    alias(libs.plugins.hiltLibrary)
}

android {
    namespace = "de.domjos.cloudapp2.core.data"
    compileSdk {
        version = release(rootProject.extra["sdk_compile"] as Int) {
            minorApiLevel = (rootProject.extra["sdk_compile_minor"] as Int).takeIf { it != 0 }
        }
    }

    defaultConfig {
        minSdk = rootProject.extra["sdk_min"] as Int

        testInstrumentationRunner = "de.domjos.cloudapp2.core.data.CustomTestRunner"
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
    implementation(kotlin("reflect"))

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