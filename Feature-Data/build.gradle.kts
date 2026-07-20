plugins {
    alias(libs.plugins.androidLibrary)
    alias(libs.plugins.hiltLibrary)
    alias(libs.plugins.kaptLibrary)
    alias(libs.plugins.compose.compiler)
}

android {
    namespace = "de.domjos.cloudapp2.features.data"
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
    implementation(project(":Core-UI"))
    implementation(project(":Core-Data"))
    implementation(project(":Core-Dav"))
    implementation(project(":Core-REST"))

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.constraint)
    implementation(libs.androidx.preference)
    implementation(libs.compose.preference.datastore)

    // compose
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.material3.icons)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.media3.ui)

    // hilt
    ksp(libs.hilt.android.compiler)
    implementation(libs.hilt.android)
    implementation(libs.hilt.navigation.compose)

    // markdown
    implementation(libs.markdown.renderer)
    implementation(libs.markdown.renderer.m3)

    // media
    implementation(libs.androidx.media.exo)
    implementation(libs.androidx.media.ui)

    implementation(libs.androidx.appcompat)
    implementation(libs.material)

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