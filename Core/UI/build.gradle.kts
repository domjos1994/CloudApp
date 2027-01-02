plugins {
    alias(libs.plugins.androidLibrary)
    alias(libs.plugins.hiltLibrary)
    alias(libs.plugins.kaptLibrary)
    alias(libs.plugins.compose.compiler)
}

android {
    namespace = "de.domjos.cloudapp2.core.ui"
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
        compose = true
        buildConfig = true
    }
    kotlin {
        jvmToolchain((rootProject.extra["java_jvm"] as JavaVersion).majorVersion.toInt())
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)

    // compose
    implementation(libs.material.compose)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.constraint)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.material3.icons)
    implementation(libs.androidx.runtime.android)
    implementation(libs.coil)

    // hilt
    ksp(libs.hilt.android.compiler)
    implementation(libs.hilt.android)
    implementation(libs.hilt.navigation.compose)

    // adaptive
    implementation(libs.androidx.material3.adaptive)
    implementation(libs.androidx.material3.adaptive.layout)
    implementation(libs.androidx.material3.adaptive.navigation)

    implementation(libs.androidx.appcompat)
    implementation(libs.material)

    // camera
    implementation(libs.camera)
    implementation(libs.camera.lifecycle)
    implementation(libs.camera.view)
    implementation(libs.camera.barcode)
    implementation(libs.camera.guava)

    // rte
    implementation(libs.rte.compose)

    // emojis
    implementation(libs.androidx.emoji.picker)

    // testing
    androidTestImplementation(libs.androidx.rules)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)

    // debug
    debugImplementation(libs.androidx.ui.tooling)
    debugImplementation(libs.androidx.ui.test.manifest)
}

registerTasks()