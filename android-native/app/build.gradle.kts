import java.util.Properties
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

/**
 * Release signing, ported from mobile/plugins/withReleaseSigning.js (mobile/docs/RELEASE_SIGNING.md):
 * a real key if android-native/keystore.properties (or the file named by env TOMO_KEYSTORE_PROPERTIES)
 * exists, otherwise app/debug.keystore, the key that signed the installed React Native app.
 * Android only updates an app signed with the same key, so this must not change without a backup.
 */
val releaseKeystore: Properties? = run {
    val file = System.getenv("TOMO_KEYSTORE_PROPERTIES")?.let(::File) ?: rootProject.file("keystore.properties")
    if (!file.exists()) {
        logger.warn(
            "WARNING: keystore.properties not found - the release APK is signed with the DEBUG key (fine for sideloading, not for publishing)."
        )
        return@run null
    }
    Properties().apply {
        file.inputStream().use(::load)
        val missing = listOf("storeFile", "storePassword", "keyAlias", "keyPassword").filter { getProperty(it).isNullOrBlank() }
        if (missing.isNotEmpty()) throw GradleException("keystore.properties must define $missing")
    }
}

android {
    // the same id as the React Native app, so this build installs as its update (plan §1)
    namespace = "com.mylearn.tracker"
    compileSdk {
        version = release(libs.versions.compileSdk.get().toInt()) { minorApiLevel = libs.versions.compileSdkMinor.get().toInt() }
    }

    defaultConfig {
        applicationId = "com.mylearn.tracker"
        minSdk = libs.versions.minSdk.get().toInt()
        targetSdk = libs.versions.targetSdk.get().toInt()
        versionCode = 2
        versionName = "2.0.0"
    }

    signingConfigs {
        getByName("debug") {
            // the React Native project's debug key (mobile/android/app/debug.keystore)
            storeFile = file("debug.keystore")
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
        if (releaseKeystore != null) {
            create("release") {
                // relative storeFile paths resolve against android-native/app
                storeFile = file(releaseKeystore.getProperty("storeFile"))
                storePassword = releaseKeystore.getProperty("storePassword")
                keyAlias = releaseKeystore.getProperty("keyAlias")
                keyPassword = releaseKeystore.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        debug {
            // debug builds install beside the working React Native app instead of replacing it;
            // release keeps com.mylearn.tracker so it updates that app (checked in plan P9.3)
            applicationIdSuffix = ".kt"
            resValue("string", "app_name", "Tomo (Kotlin)")
        }
        release {
            resValue("string", "app_name", "Tomo")
            // -Ptomo.sideBySide installs this release build beside the real app (to judge speed without replacing it)
            if (project.hasProperty("tomo.sideBySide")) {
                applicationIdSuffix = ".kt"
                resValue("string", "app_name", "Tomo (Kotlin release)")
            }
            signingConfig = signingConfigs.getByName(if (releaseKeystore != null) "release" else "debug")
            // -Ptomo.fast skips R8 for a quick test install (bigger, slower app); the real release build leaves it on
            val fast = project.hasProperty("tomo.fast")
            isMinifyEnabled = !fast
            isShrinkResources = !fast
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }

    compileOptions {
        isCoreLibraryDesugaringEnabled = true
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    lint {
        // also lint the plain Kotlin modules, so an API newer than minSdk there (String.strip...) is caught
        checkDependencies = true
        // test code is checked by the tests and ktlint; linting it too doubled lint's time
        ignoreTestSources = true
    }

    buildFeatures {
        compose = true
        resValues = true
        buildConfig = true
    }
}

kotlin {
    compilerOptions { jvmTarget = JvmTarget.JVM_17 }
}

dependencies {
    implementation(project(":core:domain"))
    implementation(project(":core:data"))
    implementation(project(":core:sync"))
    implementation(project(":feature:alarm"))
    implementation(project(":feature:reader"))

    implementation(libs.androidx.sqlite.bundled)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.camerax.core)
    implementation(libs.camerax.camera2)
    implementation(libs.camerax.lifecycle)
    implementation(libs.camerax.view)
    implementation(libs.mlkit.barcode)
    coreLibraryDesugaring("com.android.tools:desugar_jdk_libs:2.1.5")
    implementation(libs.media3.exoplayer)
    implementation(libs.media3.session)
    implementation(libs.readium.shared)
    implementation(libs.readium.streamer)
    implementation(libs.readium.navigator)
    implementation(libs.readium.adapter.pdfium)

    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.material3)
    implementation(libs.compose.ui.tooling.preview)
    debugImplementation(libs.compose.ui.tooling)

    testImplementation(platform(libs.junit.bom))
    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.platform.launcher)
}

tasks.withType<Test>().configureEach { useJUnitPlatform() }
