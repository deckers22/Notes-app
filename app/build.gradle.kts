plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
}

android {
    namespace = "com.deckers22.notes"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.deckers22.notes"
        minSdk = 26
        targetSdk = 35
        versionCode = 3
        versionName = "1.2"
    }

    // Android only installs an update over the app when both have the same signature. GitHub
    // makes a new debug key for every build, so the workflow passes in a fixed one.
    val fixedKeystore = System.getenv("NOTES_KEYSTORE_FILE")
    if (!fixedKeystore.isNullOrEmpty()) {
        signingConfigs.getByName("debug") {
            storeFile = file(fixedKeystore)
            storeType = "pkcs12"
            storePassword = "notes-app"
            keyAlias = "notes"
            keyPassword = "notes-app"
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
        freeCompilerArgs += listOf(
            "-opt-in=androidx.compose.material3.ExperimentalMaterial3Api",
            "-opt-in=androidx.compose.foundation.ExperimentalFoundationApi",
        )
    }
    buildFeatures {
        compose = true
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.fragment.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.process)
    implementation(libs.androidx.navigation.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)
    implementation(libs.androidx.biometric)

    testImplementation(libs.junit)
    // Android has org.json built in; plain JVM unit tests need the library.
    testImplementation(libs.json)
}
