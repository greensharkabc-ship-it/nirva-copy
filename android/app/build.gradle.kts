plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.nirva.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.nirva.app"
        minSdk = 28
        targetSdk = 35
        versionCode = 4
        versionName = "0.4.0-supabase"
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

    buildTypes {
        debug {
            supabase("tzgfbyopqggipovotdlg", "sb_publishable_EShFW59cZgWIfcAhhe3Cfw_omZ3_JXS")
        }
        release {
            isMinifyEnabled = false
            supabase("kycufmbbkyhlluuxofkl", "sb_publishable_oWi-BHKre18Ebz3QWe5VkQ_rShz-SNz")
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
}
