import org.jetbrains.kotlin.gradle.dsl.JvmTarget

// The database and repositories (plan P1, P3). Plain Kotlin on androidx.sqlite, so the same code runs in
// the app (bundled SQLite on Android) and in JVM unit tests (bundled SQLite on the desktop), as the
// React Native app ran its data code on expo-sqlite and, in tests, on Node's SQLite.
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
    api(project(":core:domain"))
    api(libs.androidx.sqlite)
    api(libs.kotlinx.coroutines.core)

    testImplementation(libs.androidx.sqlite.bundled)
    testImplementation(platform(libs.junit.bom))
    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.platform.launcher)
}

tasks.test { useJUnitPlatform() }

// Plan P1.3, replacing mobile/scripts/gen-migrations.mjs: the backend's Flyway migrations are copied in
// as resources, so the phone's schema is byte-for-byte the desktop's (docs/SYNC_PROTOCOL.md §1).
// db/migration/index.txt lists them in order (a class loader can't list a folder inside a jar).
val generateMigrations by tasks.registering {
    val source = rootProject.layout.projectDirectory.dir("../backend/src/main/resources/db/migration")
    val output = layout.buildDirectory.dir("generated/migrations")
    inputs.dir(source)
    outputs.dir(output)
    doLast {
        val pattern = Regex("""^V(\d+)__(.+)\.sql$""")
        val files = source.asFile.listFiles().orEmpty()
            .mapNotNull { f -> pattern.find(f.name)?.let { it.groupValues[1].toInt() to f } }
            .sortedBy { it.first }
        files.forEachIndexed { i, (version, f) ->
            if (version != i + 1) throw GradleException("Migrations must be numbered 1..n without gaps; found ${f.name}")
        }
        val dir = output.get().dir("db/migration").asFile
        dir.deleteRecursively()
        dir.mkdirs()
        for ((_, f) in files) dir.resolve(f.name).writeText(f.readText().replace("\r\n", "\n"))
        dir.resolve("index.txt").writeText(files.joinToString("\n", postfix = "\n") { it.second.name })
    }
}

sourceSets.main {
    resources.srcDir(generateMigrations)
}
