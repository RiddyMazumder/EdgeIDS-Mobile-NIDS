plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.research.edgeids"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.research.edgeids"
        minSdk = 26          // Covers ~97%+ of active Android phones (Android 8.0+)
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"

        ndk {
            // Supports both 64-bit modern phones and older 32-bit budget phones
            abiFilters += listOf("arm64-v8a", "armeabi-v7a")
        }
    }

    packaging {
        jniLibs {
            // Required for 16 KB page-size alignment on Android 15/16 devices
            useLegacyPackaging = false
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("debug") // Easy sideloading for research
        }
        debug {
            isMinifyEnabled = false
        }
    }
    lint {
        checkReleaseBuilds = false
        abortOnError = false
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}

dependencies {
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.appcompat:appcompat:1.7.0")
    implementation("com.google.android.material:material:1.12.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")
    // ONNX Runtime Mobile (ARM64 NEON / XNNPACK + NNAPI fallback)
    implementation("com.microsoft.onnxruntime:onnxruntime-android:1.17.1")
}
