import org.jetbrains.kotlin.gradle.dsl.JvmTarget

// Business rules ported from mobile/src/domain: plain Kotlin, no Android, tested on the JVM (plan P2)
plugins {
    alias(libs.plugins.kotlin.jvm)
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

kotlin {
    compilerOptions { jvmTarget = JvmTarget.JVM_17 }
}

dependencies {
    api(libs.kotlinx.serialization.json)
    // HttpUrl: a WHATWG-like URL parser for links (canonical keys, safe hrefs)
    implementation(libs.okhttp)
    // reads web pages natively (decision 2026-12-08): jsoup parses, Readability4J finds the article
    api(libs.jsoup)
    implementation(libs.readability4j)
    testImplementation(platform(libs.junit.bom))
    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.platform.launcher)
}

tasks.test { useJUnitPlatform() }
