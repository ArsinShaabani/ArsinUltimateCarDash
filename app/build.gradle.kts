import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

val localProps = Properties().apply {
    val lpFile = rootProject.file("local.properties")
    if (lpFile.exists()) lpFile.inputStream().use { load(it) }
}
val cartoApiKey: String = (
    System.getenv("ARSIN_CARTO_API_KEY")
        ?: localProps.getProperty("carto.api.key")
        ?: ""
).trim().replace("\"", "")

android {
    namespace = "ir.arsin.ultimatecardash"
    compileSdk = 35

    defaultConfig {
        applicationId = "ir.arsin.ultimatecardash"
        minSdk = 26 // Android 8.0 Oreo — wide compatibility with Chinese aftermarket head units
        targetSdk = 35
        versionCode = 320
        versionName = "3.2.0"

        buildConfigField("String", "CARTO_BASEMAPS_KEY", "\"$cartoApiKey\"")

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables {
            useSupportLibrary = true
        }
    }

    splits {
        abi {
            isEnable = true
            reset()
            include("armeabi-v7a", "arm64-v8a", "x86_64")
            isUniversalApk = true
        }
    }

    signingConfigs {
        create("release") {
            // Unified open-source signing keystore so EVERY local & GitHub Actions release APK
            // shares the exact same certificate and overwrites cleanly in-place with zero conflict!
            val ksFile = file(System.getenv("ARSIN_KEYSTORE_PATH") ?: "arsin-release.keystore")
            storeFile = ksFile
            storePassword = System.getenv("ARSIN_STORE_PASS") ?: "arsin_dash_open_2026"
            keyAlias = System.getenv("ARSIN_KEY_ALIAS") ?: "arsin_car_dash"
            keyPassword = System.getenv("ARSIN_KEY_PASS") ?: "arsin_dash_open_2026"
        }
    }

    buildTypes {
        debug {
            isMinifyEnabled = false
            applicationIdSuffix = ".debug"
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            signingConfig = signingConfigs.getByName("release")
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

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.10.01")
    implementation(composeBom)

    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.activity:activity-compose:1.9.3")

    // Jetpack Compose UI (lightweight, hardware-accelerated, zero heavy blur on low-end GPUs)
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")

    // Coroutines
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")

    // Dual-Engine Automotive Navigation:
    // 1. MapLibre Native GL 3D (60 FPS hardware vector maps + REAL 3D extruded buildings + CARTO Vector GL & OpenFreeMap Liberty 3D!)
    // 2. OSMDroid HD (128 MB offline SQLite Persian street cache + guaranteed zero-crash fallback for legacy GLES 2.0 head units!)
    implementation("org.maplibre.gl:android-sdk:11.12.0")
    implementation("org.osmdroid:osmdroid-android:6.1.20")

    // Media3 ExoPlayer (hardware-accelerated music, video & live HLS/MP3 radio streams)
    implementation("androidx.media3:media3-exoplayer:1.4.1")
    implementation("androidx.media3:media3-exoplayer-hls:1.4.1")
    implementation("androidx.media3:media3-ui:1.4.1")
    implementation("androidx.media3:media3-session:1.4.1")

    // CameraX (rear/front/USB cameras + REAL MP4 Loop Dashcam VideoCapture on API 26+)
    implementation("androidx.camera:camera-core:1.4.0")
    implementation("androidx.camera:camera-camera2:1.4.0")
    implementation("androidx.camera:camera-lifecycle:1.4.0")
    implementation("androidx.camera:camera-video:1.4.0")
    implementation("androidx.camera:camera-view:1.4.0")

    // ZXing Core (pure-Java ISO QR Code generator for 1-scan iPhone AirPlay/Cast pairing, ~400KB)
    implementation("com.google.zxing:core:3.5.3")

    // Unit testing
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20240303")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.9.0")
    debugImplementation("androidx.compose.ui:ui-tooling")
}
