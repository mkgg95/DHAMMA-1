plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
}

android {
    namespace = "com.dhammaaudio.kmpzqx"
    compileSdk = 36

    val baseVersionCode = 4
    val ciRunNumber = System.getenv("GITHUB_RUN_NUMBER")?.toIntOrNull() ?: 0
    val requestedVersionCode = (project.findProperty("versionCode") as? String)?.toIntOrNull()
        ?: System.getenv("VERSION_CODE")?.toIntOrNull()
    val resolvedVersionCode = (requestedVersionCode ?: (baseVersionCode + ciRunNumber)).coerceAtLeast(baseVersionCode)
    val resolvedVersionName = (project.findProperty("versionName") as? String)?.takeIf { it.isNotBlank() }
        ?: System.getenv("VERSION_NAME")?.takeIf { it.isNotBlank() }
        ?: "1.0.0"

    defaultConfig {
        applicationId = "com.aistudio.dhammaaudio.kmpzqx"
        minSdk = 26
        targetSdk = 36
        versionCode = resolvedVersionCode
        versionName = resolvedVersionName

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables {
            useSupportLibrary = true
        }
    }

    val stableKeystorePath = System.getenv("KEYSTORE_PATH")
    val stableKeystoreFile = stableKeystorePath?.takeIf { it.isNotBlank() }?.let { file(it) }
    val hasStableSigning = stableKeystoreFile?.exists() == true &&
        !System.getenv("KEYSTORE_PASSWORD").isNullOrBlank() &&
        !System.getenv("KEY_ALIAS").isNullOrBlank() &&
        !System.getenv("KEY_PASSWORD").isNullOrBlank()

    val repoDebugKeystoreFile = rootProject.file("debug.keystore")
    val hasRepoDebugKeystore = repoDebugKeystoreFile.exists()

    signingConfigs {
        create("stableConfig") {
            if (hasStableSigning) {
                storeFile = stableKeystoreFile
                storePassword = System.getenv("KEYSTORE_PASSWORD")
                keyAlias = System.getenv("KEY_ALIAS")
                keyPassword = System.getenv("KEY_PASSWORD")
            }
        }
        create("repoDebugConfig") {
            if (hasRepoDebugKeystore) {
                storeFile = repoDebugKeystoreFile
                storePassword = "android"
                keyAlias = "androiddebugkey"
                keyPassword = "android"
            }
        }
    }

    buildTypes {
        release {
            when {
                hasStableSigning -> signingConfig = signingConfigs.getByName("stableConfig")
                hasRepoDebugKeystore -> signingConfig = signingConfigs.getByName("repoDebugConfig")
            }
            isDebuggable = false
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
        debug {
            when {
                hasStableSigning -> signingConfig = signingConfigs.getByName("stableConfig")
                hasRepoDebugKeystore -> signingConfig = signingConfigs.getByName("repoDebugConfig")
            }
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

    testOptions {
        unitTests {
            isIncludeAndroidResources = true
            all {
                val cachedJar = file("/home/appuser/.m2/repository/org/robolectric/android-all-instrumented/16-robolectric-13921718-i7/android-all-instrumented-16-robolectric-13921718-i7.jar")
                if (cachedJar.exists()) {
                    it.systemProperty("robolectric.offline", "true")
                    it.systemProperty("robolectric.dependency.dir", cachedJar.parentFile.absolutePath)
                }
            }
        }
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)

    // Media3 ExoPlayer & Foreground MediaSession
    implementation(libs.androidx.media3.exoplayer)
    implementation(libs.androidx.media3.session)
    implementation(libs.androidx.media3.ui)
    implementation(libs.guava)

    // Room Local Database (Indexed catalog + local-only favorites/playlists/downloads/progress)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    // WorkManager for persistent resumable offline audio downloads
    implementation(libs.androidx.work.runtime.ktx)

    // Image loading & caching
    implementation(libs.coil.compose)

    // HTML parser for live dhammadownload.com directory & Sayadaw audio pages
    implementation(libs.jsoup)

    implementation(libs.kotlinx.coroutines.android)
    // implementation(libs.kotlinx.coroutines.play.services)

    // Firebase Auth & Cloud Firestore + Jetpack Credential Manager (disabled: local-only mode)
    // implementation(platform(libs.firebase.bom))
    // implementation(libs.firebase.auth)
    // implementation(libs.firebase.firestore)
    // implementation(libs.androidx.credentials)
    // implementation(libs.androidx.credentials.play.services.auth)
    // implementation(libs.googleid)

    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.androidx.work.testing)
}

// Firebase configuration disabled for local-only build.
// if (file("google-services.json").exists()) {
//     apply(plugin = "com.google.gms.google-services")
// }
