plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

// ---- Version (single source of truth: gradle.properties, overridable with -P on CI) ----
val appVersionName = (findProperty("sonicglass.versionName") as String?) ?: "1.0.0"
val appVersionCode = ((findProperty("sonicglass.versionCode") as String?) ?: "10000").toInt()

// ---- Signing: read ONLY from environment variables. Nothing secret lives in the repo. ----
val ksPath: String? = System.getenv("SONICGLASS_KEYSTORE_PATH")
val ksPassword: String? = System.getenv("SONICGLASS_KEYSTORE_PASSWORD")
val ksAlias: String? = System.getenv("SONICGLASS_KEY_ALIAS")
val ksKeyPassword: String? = System.getenv("SONICGLASS_KEY_PASSWORD")
val hasSigning = ksPath != null && file(ksPath).isFile &&
    ksPassword != null && ksAlias != null && ksKeyPassword != null

android {
    namespace = "com.sonicglass.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.sonicglass.app"
        minSdk = 26
        targetSdk = 35
        versionCode = appVersionCode
        versionName = appVersionName
        // Optional build-time default for the free Jamendo Client ID (public identifier, not a secret).
        val jamendoId = (System.getenv("JAMENDO_CLIENT_ID") ?: "").replace(Regex("[^A-Za-z0-9_-]"), "")
        buildConfigField("String", "JAMENDO_CLIENT_ID", "\"$jamendoId\"")
    }

    signingConfigs {
        if (hasSigning) {
            create("release") {
                storeFile = file(ksPath!!)
                storePassword = ksPassword
                keyAlias = ksAlias
                keyPassword = ksKeyPassword
            }
        }
    }

    buildTypes {
        release {
            // Kept off for 1.0.0: not yet verified on a device with R8. Revisit in 1.1.0.
            isMinifyEnabled = false
            if (hasSigning) signingConfig = signingConfigs.getByName("release")
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }

    lint {
        // Lint still runs and reports; it just must not block producing an APK.
        abortOnError = false
    }

    testOptions { unitTests.isReturnDefaultValues = true }

    packaging { resources { excludes += "/META-INF/{AL2.0,LGPL2.1}" } }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.12.01"))
    implementation("androidx.activity:activity-compose:1.10.0")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.lifecycle:lifecycle-viewmodel-ktx:2.8.7")
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.media3:media3-exoplayer:1.5.1")
    implementation("androidx.media3:media3-session:1.5.1")
    implementation("androidx.media3:media3-common:1.5.1")
    debugImplementation("androidx.compose.ui:ui-tooling")

    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20240303")
}
