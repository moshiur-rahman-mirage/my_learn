import org.jetbrains.kotlin.gradle.dsl.JvmTarget

// Sync with the desktop backend and pairing (plan P4). Plain Kotlin, like :core:data, so it is tested on the JVM.
plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kotlin.serialization)
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

kotlin {
    compilerOptions { jvmTarget = JvmTarget.JVM_17 }
}

dependencies {
    api(project(":core:data"))
    api(libs.kotlinx.serialization.json)
    implementation(libs.okhttp)

    testImplementation(libs.androidx.sqlite.bundled)
    testImplementation(platform(libs.junit.bom))
    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.platform.launcher)
}

tasks.test { useJUnitPlatform() }
