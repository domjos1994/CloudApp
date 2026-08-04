plugins {
    alias(libs.plugins.androidLibrary)
    alias(libs.plugins.hiltLibrary)
    alias(libs.plugins.kaptLibrary)
}

android {
    namespace = "de.domjos.cloudapp2.sync"
    compileSdk = rootProject.extra["sdk_compile"] as Int

    defaultConfig {
        minSdk = rootProject.extra["sdk_min"] as Int

        testInstrumentationRunner = "de.domjos.cloudapp2.sync.CustomTestRunner"
        consumerProguardFiles("consumer-rules.pro")
    }

    buildTypes {
        release {
            isMinifyEnabled = rootProject.extra["minify"] as Boolean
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
    kotlin {
        jvmToolchain((rootProject.extra["java_jvm"] as JavaVersion).majorVersion.toInt())
    }
}

dependencies {
    implementation(project(":Core-Data"))
    implementation(project(":Core-DB"))

    // general
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.material)

    // hilt
    ksp(libs.hilt.android.compiler)
    implementation(libs.hilt.android)

    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.rules)
    androidTestImplementation(libs.hilt.android.test)
    androidTestImplementation(libs.androidx.espresso.core)
}

registerTasks()