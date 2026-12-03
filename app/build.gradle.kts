plugins {
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.hiltLibrary)
    alias(libs.plugins.kaptLibrary)
    alias(libs.plugins.serializationLibrary)
    alias(libs.plugins.compose.compiler)
}

android {
    namespace = "de.domjos.cloudapp2"
    compileSdk {
        version = release(rootProject.extra["sdk_compile"] as Int) {
            minorApiLevel = (rootProject.extra["sdk_compile_minor"] as Int).takeIf { it != 0 }
        }
    }

    defaultConfig {
        applicationId = "de.domjos.cloudapp2"
        minSdk = rootProject.extra["sdk_min"] as Int
        targetSdk = rootProject.extra["sdk_compile"] as Int
        versionCode = rootProject.extra["version"] as Int
        versionName = rootProject.extra["version_name"] as String

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables {
            useSupportLibrary = true
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = rootProject.extra["minify"] as Boolean
            isShrinkResources = rootProject.extra["minify"] as Boolean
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
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
            excludes += "/META-INF/DEPENDENCIES"
            excludes += "/META-INF/LICENSE.md"
            excludes += "/META-INF/NOTICE.md"
        }
        jniLibs {
            excludes += "/META-INF/groovy/**"
            excludes += "/zoneinfo-global/**"
        }
    }

    configurations.all {
        this.exclude(group = "commons-logging")
        this.exclude(group = "org.hamcrest")
    }
}

dependencies {
    // extension of app
    implementation(project(":app-sync"))

    implementation(project(":Core-Data"))
    implementation(project(":Core-DB"))
    implementation(project(":Core-Dav"))
    implementation(project(":Core-REST"))
    implementation(project(":Core-UI"))

    implementation(project(":Feature-Bookmark"))
    implementation(project(":Feature-Calendar"))
    implementation(project(":Feature-ToDo"))
    implementation(project(":Feature-Chat"))
    implementation(project(":Feature-Contact"))
    implementation(project(":Feature-Data"))
    implementation(project(":Feature-Notification"))
    implementation(project(":Feature-Notes"))
    implementation(project(":Feature-Export"))
    implementation(project(":Feature-Administration"))

    implementation(libs.androidx.work.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.process)
    implementation(libs.androidx.material3.adaptive.navigation.suite)

    ksp(libs.room.compiler)
    implementation(libs.room.runtime)
    implementation(libs.room.ktx)
    annotationProcessor(libs.room.compiler)

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.constraint)
    implementation(libs.accompanist.permissions)
    implementation(libs.compose.preference)
    implementation(libs.androidx.preference)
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
    implementation(libs.androidx.ui.navigation)
    implementation(libs.material)

    // splash
    implementation(libs.androidx.splash.screen)

    // glance
    implementation(libs.glance.appwidget)
    implementation(libs.glance.material)
    implementation(libs.kotlin.serialization)
    implementation(libs.kotlin.serialization.json)

    // hilt
    ksp(libs.hilt.android.compiler)
    implementation(libs.hilt.android)
    implementation(libs.hilt.work)
    implementation(libs.hilt.navigation.compose)

    // color picker
    implementation(libs.skydoves.colorpicker)

    // debug
    debugImplementation(libs.androidx.ui.tooling)
    debugImplementation(libs.androidx.ui.test.manifest)
}

registerTasks()