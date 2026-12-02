import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.nirva.app"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.nirva.app"
        minSdk = 28
        targetSdk = 36 // Google Play requires a recent target for new apps and updates
        versionCode = 5
        versionName = "1.0.0"
    }

    // Two Supabase projects (Mumbai). Publishable keys are public by design: row-level security protects the data.
    //   debug   -> nirva-dev     (you, the emulator, test phones)
    //   release -> nirva-mumbai  (real users, through Google Play)
    // For quick prompt testing against server/dev-server.mjs, set NIRVA_SERVER to "http://127.0.0.1:8787" (plus adb reverse).
    fun com.android.build.api.dsl.ApplicationBuildType.supabase(ref: String, key: String) {
        val url = "https://$ref.supabase.co"
        buildConfigField("String", "SUPABASE_URL", "\"$url\"")
        buildConfigField("String", "SUPABASE_KEY", "\"$key\"")
        buildConfigField("String", "NIRVA_SERVER", "\"$url/functions/v1/help\"")
    }

    // Release signing: android/keystore.properties + android/nirva-release.jks (both git-ignored; back them up,
    // a lost key means the installed app can never be updated, only uninstalled and installed again).
    val keyProps = Properties()
    rootProject.file("keystore.properties").takeIf { it.exists() }?.inputStream()?.use { keyProps.load(it) }
    signingConfigs {
        if (keyProps.isNotEmpty()) create("release") {
            storeFile = file(keyProps.getProperty("storeFile"))
            storePassword = keyProps.getProperty("storePassword")
            keyAlias = keyProps.getProperty("keyAlias")
            keyPassword = keyProps.getProperty("keyPassword")
        }
    }

    buildTypes {
        debug {
            // Own app id, so it installs next to any other Nirva build on the same phone.
            applicationIdSuffix = ".usb"
            supabase("tzgfbyopqggipovotdlg", "sb_publishable_EShFW59cZgWIfcAhhe3Cfw_omZ3_JXS")
            // Local: help requests go to server/dev-server.mjs (your own Sarvam + Bedrock keys) through `adb reverse tcp:8787 tcp:8787`.
            buildConfigField("String", "NIRVA_SERVER", "\"http://127.0.0.1:8787\"")
            // Local server: no Supabase sign-in or device row (the phone talks only to your laptop).
            buildConfigField("boolean", "LOCAL_SERVER", "true")
        }
        release {
            isMinifyEnabled = false
            // Your own project: "nirva" (lowmmotaetjdpjilnqdr, Mumbai). Sarvam and Bedrock keys are its secrets.
            supabase("lowmmotaetjdpjilnqdr", "sb_publishable_98NsDazGroNG3VmmS4yWZQ_EfvaW6zN")
            // Own app id, so it installs next to the older Nirva build already on the phone.
            applicationIdSuffix = ".cloud"
            signingConfigs.findByName("release")?.let { signingConfig = it }
            // Phones only (ARM): drops the emulator copies of the text-recognition library.
            ndk { abiFilters += listOf("arm64-v8a", "armeabi-v7a") }
            buildConfigField("boolean", "LOCAL_SERVER", "false")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.activity:activity-ktx:1.9.3")
    implementation("androidx.activity:activity-compose:1.9.3")

    implementation(platform("androidx.compose:compose-bom:2024.12.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.ui:ui-tooling-preview")
    debugImplementation("androidx.compose.ui:ui-tooling")

    // On-phone text recognition (bundled model: works offline, nothing is sent to Google). See help/ScreenOcr.kt.
    implementation("com.google.mlkit:text-recognition-devanagari:16.0.1")

    testImplementation("junit:junit:4.13.2")
}
