plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.baselineprofile)
}

android {
    namespace = "dev.tachyon.sentinel"
    compileSdk = 36

    defaultConfig {
        applicationId = "dev.tachyon.sentinel"
        minSdk = 31
        targetSdk = 36
        // the release this source is: F-Droid builds a tag as it is, so each release sets these two (1.4.3 is 10403)
        versionCode = 10403
        versionName = "1.4.3"
        // CI numbers its own builds instead: every run gets a higher code, and SENTINEL_VERSION names it ("1.4.3", "1.4.3-beta.N")
        System.getenv("GITHUB_RUN_NUMBER")?.toIntOrNull()?.let { versionCode = it }
        System.getenv("SENTINEL_VERSION")?.let { versionName = it }
        // F-Droid brings its own updates: its build passes -PnoUpdateCheck and Sentinel never asks GitHub
        buildConfigField("boolean", "UPDATE_CHECK", (!project.hasProperty("noUpdateCheck")).toString())
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    // The release key never lives in the repo: CI writes it from Actions secrets, and on your own machine you point
    // SENTINEL_KEYSTORE at the .jks. Without it the release build falls back to the debug key, and CI won't publish it.
    val releaseKey = System.getenv("SENTINEL_KEYSTORE")?.let(::file)?.takeIf { it.exists() }
    signingConfigs {
        if (releaseKey != null) create("release") {
            storeFile = releaseKey; storePassword = System.getenv("SENTINEL_KEYSTORE_PASSWORD")
            keyAlias = "sentinel"; keyPassword = System.getenv("SENTINEL_KEYSTORE_PASSWORD")
        }
    }
    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.getByName(if (releaseKey != null) "release" else "debug")
        }
    }

    buildFeatures { compose = true; buildConfig = true }
    // the code goes into the APK compressed: about 2 MB smaller to download, and Android unpacks it once on install
    packaging { dex { useLegacyPackaging = true } }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}

dependencies {
    implementation(libs.core.ktx)
    implementation(libs.activity.compose)
    implementation(libs.lifecycle.runtime.compose)
    implementation(libs.lifecycle.viewmodel.compose)
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.foundation)
    implementation(libs.compose.material3)
    implementation(libs.compose.ui.tooling.preview)
    debugImplementation(libs.compose.ui.tooling)
    implementation(libs.datastore.preferences)
    implementation(libs.serialization.json)
    implementation(libs.zxing.core)
    implementation(libs.androidsvg)
    implementation(libs.shizuku.api)
    implementation(libs.shizuku.provider)
    // installs the baseline profile on APKs that don't come from Play (GitHub, Orion), so their first start is quick too
    implementation(libs.profileinstaller)
    // the profile comes from :baselineprofile walking through the app on an emulator (the "profile" workflow)
    baselineProfile(project(":baselineprofile"))

    testImplementation(libs.junit)
    testImplementation(libs.kotlin.test)
    androidTestImplementation(platform(libs.compose.bom))
    androidTestImplementation(libs.compose.ui.test)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.test.runner)
    debugImplementation(libs.compose.ui.test.manifest)
}

// The "profile" workflow records it and the result is committed; builds just pick up src/release/generated/baselineProfiles.
// The startup part also orders the dex files, so the code the first frame needs is read first.
baselineProfile { automaticGenerationDuringBuild = false; dexLayoutOptimization = true }

tasks.withType<Test> { testLogging { events("passed", "failed", "skipped"); exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL } }
