import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.moth.app"
    compileSdk {
        version = release(37) { minorApiLevel = 1 }
    }
    buildToolsVersion = "36.0.0"
    defaultConfig {
        applicationId = "com.moth.app"
        minSdk = 30
        targetSdk = 36
        // A release pipeline passes -Pmoth.versionCode / -Pmoth.versionName; local builds keep the checked-in values.
        versionCode = providers.gradleProperty("moth.versionCode").orNull?.toInt() ?: 1
        versionName = providers.gradleProperty("moth.versionName").orNull ?: "0.1.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }
    // Moth Tester key: a stable, local, self-signed key for the capture build only, so a rebuilt tester APK installs
    // over the previous one. Material lives in the gitignored signing/ folder; without it (CI, a fresh clone) the
    // capture build falls back to the ordinary debug key. It is not a release or production key.
    val testerSigning = rootProject.file("signing/tester-signing.properties")
        .takeIf { it.isFile }
        ?.let { file -> Properties().apply { file.inputStream().use(::load) } }
    if (testerSigning != null) {
        signingConfigs {
            create("tester") {
                storeFile = rootProject.file("signing/" + testerSigning.getProperty("storeFile"))
                storeType = testerSigning.getProperty("storeType", "pkcs12")
                storePassword = testerSigning.getProperty("storePassword")
                keyAlias = testerSigning.getProperty("keyAlias")
                keyPassword = testerSigning.getProperty("keyPassword")
                // minSdk 30 makes AGP emit a v2-only signature. Some sideload installers (third-party APK
                // installers, older file managers) still verify the v1 JAR signature and reject a v2-only APK
                // with a bare "App not installed". Sign with every scheme so any installer accepts the tester.
                enableV1Signing = true
                enableV2Signing = true
                enableV3Signing = true
            }
        }
    }
    // Release (upload) key: read from MOTH_RELEASE_* environment variables, or from the gitignored
    // signing/release-signing.properties. Without either, the release build stays unsigned, as before.
    val releaseSigning = rootProject.file("signing/release-signing.properties")
        .takeIf { it.isFile }
        ?.let { file -> Properties().apply { file.inputStream().use(::load) } }
    fun releaseValue(env: String, key: String): String? =
        System.getenv(env)?.takeIf { it.isNotBlank() } ?: releaseSigning?.getProperty(key)
    val releaseStore = releaseValue("MOTH_RELEASE_STORE_FILE", "storeFile")
    if (releaseStore != null) {
        signingConfigs {
            create("release") {
                storeFile = if (System.getenv("MOTH_RELEASE_STORE_FILE").isNullOrBlank()) {
                    rootProject.file("signing/$releaseStore")
                } else {
                    file(releaseStore)
                }
                storeType = releaseValue("MOTH_RELEASE_STORE_TYPE", "storeType") ?: "pkcs12"
                storePassword = releaseValue("MOTH_RELEASE_STORE_PASSWORD", "storePassword")
                keyAlias = releaseValue("MOTH_RELEASE_KEY_ALIAS", "keyAlias")
                keyPassword = releaseValue("MOTH_RELEASE_KEY_PASSWORD", "keyPassword")
            }
        }
    }
    flavorDimensions += "environment"
    productFlavors {
        create("local") {
            dimension = "environment"
            buildConfigField("boolean", "SYNTHETIC_LAB", "false")
        }
        create("lab") {
            dimension = "environment"
            applicationIdSuffix = ".lab"
            versionNameSuffix = "-synthetic-lab"
            buildConfigField("boolean", "SYNTHETIC_LAB", "true")
        }
    }
    buildTypes {
        debug { applicationIdSuffix = ".debug" }
        // Local capture build: observation service enabled in capture mode (see app/src/capture). Never a release input.
        create("capture") {
            initWith(getByName("debug"))
            applicationIdSuffix = ".capture"
            matchingFallbacks += "debug"
            signingConfigs.findByName("tester")?.let { signingConfig = it }
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfigs.findByName("release")?.let { signingConfig = it }
        }
    }
    // The reel counter (accessibility service, floating pill, status bar number) ships in the release build and
    // in the local capture build; debug and lab builds keep the service manifest-disabled for instrumentation.
    sourceSets {
        getByName("capture") { kotlin.srcDir("src/counter/kotlin"); res.srcDir("src/counter/res") }
        getByName("release") { kotlin.srcDir("src/counter/kotlin"); res.srcDir("src/counter/res") }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures { compose = true; buildConfig = true }
    lint { abortOnError = true; checkReleaseBuilds = true }
    testOptions { unitTests.isReturnDefaultValues = false }
    packaging { resources.excludes += "/META-INF/{AL2.0,LGPL2.1}" }
}

// The lab flavor exists only for loopback synthetic tests and carries INTERNET plus a cleartext loopback
// config, so it never gets a release variant.
androidComponents {
    beforeVariants(selector().withFlavor("environment" to "lab").withBuildType("release")) { it.enable = false }
    // The sideloaded tester stores native libraries compressed (android:extractNativeLibs="true"). Uncompressed,
    // page-aligned libraries are fine for the system installer, but installers that copy or repackage the APK can
    // break the alignment and fail. Compressing also shrinks the download. Release and debug keep the default.
    onVariants(selector().withBuildType("capture")) { variant ->
        variant.packaging.jniLibs.useLegacyPackaging.set(true)
    }
}

kotlin { compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) } }

dependencies {
    implementation(project(":core"))
    implementation(libs.androidx.core)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime)
    implementation(libs.androidx.lifecycle.compose)
    implementation(libs.androidx.lifecycle.viewmodel)
    implementation(libs.androidx.datastore)
    implementation(libs.coroutines.android)
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.foundation)
    implementation(libs.compose.animation)
    implementation(libs.compose.material3)
    implementation(libs.compose.preview)
    debugImplementation(libs.compose.tooling)
    debugImplementation(libs.compose.test.manifest)
    testImplementation(libs.junit)
    testImplementation(libs.coroutines.test)
    androidTestImplementation(platform(libs.compose.bom))
    androidTestImplementation(libs.compose.test)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.androidx.test.junit)
}

