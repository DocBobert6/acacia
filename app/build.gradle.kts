plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "app.acacia"
    compileSdk {
        version = release(37) {
            minorApiLevel = 2
        }
    }

    defaultConfig {
        applicationId = "app.acacia"
        // wpeview declares minSdk 31.
        minSdk = 31
        targetSdk = 37
        versionCode = 6
        versionName = "0.1.0-alpha.6"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables {
            useSupportLibrary = true
        }
        ndk {
            // arm64 only: Robert's Pixel 10a. The wpeview AAR also ships
            // x86_64 native libs; abiFilters keeps them out of the APK.
            abiFilters += "arm64-v8a"
        }
    }

    signingConfigs {
        create("release") {
            // Permanent release key: keystore and passwords arrive from CI
            // secrets; the keystore itself is never committed.
            val keystorePath = System.getenv("KEYSTORE_PATH")
            if (!keystorePath.isNullOrBlank()) {
                storeFile = file(keystorePath)
                storePassword = System.getenv("KEYSTORE_PASSWORD")
                keyAlias = System.getenv("KEY_ALIAS")
                keyPassword = System.getenv("KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            signingConfig = signingConfigs.getByName("release")
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
        debug {
            // R8 in debug as well: unminified Compose methods can exceed
            // the 255-register dex guard.
            isDebuggable = false
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
            // arm64-only build: drop the AAR's x86_64 GStreamer/GIO assets.
            excludes += "assets/gstreamer-1.0/x86_64/**"
            excludes += "assets/gio/x86_64/**"
        }
        jniLibs {
            excludes += "x86_64/**"
            // WPE loads its .so files from the extracted native lib dir.
            useLegacyPackaging = true
        }
    }

    testOptions {
        unitTests {
            isReturnDefaultValues = true
            isIncludeAndroidResources = true
        }
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.material3)
    implementation(libs.kotlinx.coroutines.android)
    // Build 2 engine: source-built fork (DocBobert6/wpe-android-acacia,
    // WPE WebKit 2.55.2.4, arm64). CI downloads the AAR from the fork's
    // engine release and verifies its SHA-256 before building; the AAR
    // is never committed.
    implementation(files("libs/wpeview.aar"))
    // libWPEWebKit-2.0.so links libopenxr_loader.so, which the engine
    // AAR does not ship; upstream wpe-android expects every consumer
    // app to supply the Khronos loader (its minibrowser/mediaplayer/
    // webdriver all do). Without it the app dies at launch with
    // UnsatisfiedLinkError (alpha.5). Version matches upstream's pin.
    runtimeOnly(libs.openxr.loader)
    implementation(libs.androidx.annotation)

    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    androidTestImplementation(libs.androidx.junit)
}

// Permanent release guard: verify no DEX method exceeds 255 registers.
tasks.register<Exec>("checkDexRegisters") {
    group = "verification"
    description = "Scans compiled release APK DEX files to verify every method uses <= 255 registers."
    dependsOn("assembleRelease")
    commandLine(
        "python3",
        "${rootProject.projectDir}/scripts/check_dex_registers.py",
        "${layout.buildDirectory.get()}/outputs/apk/release"
    )
}
