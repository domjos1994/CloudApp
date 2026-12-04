plugins {
    alias(libs.plugins.androidLibrary)
    alias(libs.plugins.serializationLibrary)
}

android {
    namespace = "de.domjos.cloudapp2.dav"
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
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)

    // dav
    implementation(libs.ical4j)
    implementation(libs.sardine) {
        exclude(group = "xpp3", module = "xpp3")
    }
    implementation(libs.ez.vcard)

    implementation(libs.material)

    implementation(libs.kotlin.serialization)
    implementation(libs.kotlin.serialization.json)

    // testing
    androidTestImplementation(libs.androidx.rules)
    androidTestImplementation(libs.androidx.junit)
}

registerTasks()