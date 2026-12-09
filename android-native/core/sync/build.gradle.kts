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

tasks.test {
    useJUnitPlatform()
    // SyncE2eTest runs only with LT_E2E=1 (it starts the backend jar; build it first with mvn package)
    val e2e = providers.environmentVariable("LT_E2E").orElse("0")
    inputs.property("ltE2e", e2e)
    systemProperty("lt.e2e", e2e.get())
    systemProperty("lt.java", providers.environmentVariable("LT_JAVA").orElse("").get())
    systemProperty("lt.backendJar", rootDir.resolve("../backend/target/learning-tracker.jar").absolutePath)
    if (e2e.get() == "1") outputs.upToDateWhen { false }
}
