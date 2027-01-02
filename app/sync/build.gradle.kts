plugins {
    alias(libs.plugins.androidLibrary)
    alias(libs.plugins.hiltLibrary)
    alias(libs.plugins.kaptLibrary)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.serializationLibrary)
}

android {
    namespace = "de.domjos.cloudapp2.sync"
    compileSdk {
        version = release(rootProject.extra["sdk_compile"] as Int) {
            minorApiLevel = (rootProject.extra["sdk_compile_minor"] as Int).takeIf { it != 0 }
        }
    }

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
        create("releaseDebuggable") {
            initWith(getByName("release"))
            isJniDebuggable = true
            signingConfig = signingConfigs.getByName("debug")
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
    implementation(project(":Core:Data"))
    implementation(project(":Core:DB"))
    implementation(project(":Core:UI"))
    implementation(project(":Core:REST"))
    implementation(project(":Feature:Chat"))

    // general
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.material)
    implementation(libs.androidx.work.runtime.ktx)
    implementation(libs.compose.preference)
    implementation(libs.androidx.preference)

    // compose
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.material3.icons)
    implementation(libs.androidx.ui.navigation)

    // hilt
    ksp(libs.hilt.android.compiler)
    ksp(libs.hilt.compiler)
    implementation(libs.hilt.android)
    implementation(libs.hilt.navigation.compose)
    implementation(libs.hilt.common)
    implementation(libs.hilt.work)

    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.rules)
    androidTestImplementation(libs.hilt.android.test)
    androidTestImplementation(libs.androidx.espresso.core)

    // serialization
    implementation(libs.kotlin.serialization)
    implementation(libs.kotlin.serialization.json)
}

registerTasks()