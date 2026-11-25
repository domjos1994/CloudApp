plugins {
    alias(libs.plugins.androidLibrary)
    alias(libs.plugins.hiltLibrary)
    alias(libs.plugins.kaptLibrary)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.serializationLibrary)
}

android {
    namespace = "de.dojodev.cloudapp2.features.exportfeature"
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
    implementation(project(":Core-UI"))
    implementation(project(":Core-DB"))
    implementation(project(":Core-REST"))
    implementation(project(":Core-Dav"))

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.constraint)

    // serialization
    implementation(libs.kotlin.serialization)
    implementation(libs.kotlin.serialization.json)

    // icf, vcf
    implementation(libs.ical4j)
    implementation(libs.ez.vcard)

    // coil
    implementation(libs.coil)
    implementation(libs.coil.svg)

    // compose
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.material3.icons)
    implementation(libs.androidx.lifecycle.runtime.compose)

    // hilt
    ksp(libs.hilt.android.compiler)
    implementation(libs.hilt.android)
    implementation(libs.hilt.navigation.compose)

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