import javax.inject.Inject
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

// WebView hosts for notes, articles and books (plan P7)
plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.mylearn.tracker.reader"
    compileSdk {
        version = release(libs.versions.compileSdk.get().toInt()) { minorApiLevel = libs.versions.compileSdkMinor.get().toInt() }
    }
    defaultConfig { minSdk = libs.versions.minSdk.get().toInt() }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures { compose = true }
}

kotlin {
    compilerOptions { jvmTarget = JvmTarget.JVM_17 }
}

dependencies {
    implementation(project(":core:domain"))
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.okhttp)
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.material3)
    testImplementation(platform(libs.junit.bom))
    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.platform.launcher)
    testImplementation(libs.okhttp.mockwebserver)
    testImplementation(libs.kotlinx.coroutines.test)
}

tasks.withType<Test>().configureEach { useJUnitPlatform() }

/**
 * The offline renderers are built by the React Native project (`npm run renderer` in mobile/: the desktop's own
 * markdown renderer, highlight.js, KaTeX, Mermaid, foliate). They are packaged from there into assets/renderer, so
 * both apps show notes and books the same way and there is one copy to keep up to date.
 */
abstract class CopyRenderer : DefaultTask() {
    @get:InputDirectory
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val source: DirectoryProperty

    @get:OutputDirectory
    abstract val output: DirectoryProperty

    @get:Inject
    abstract val fs: FileSystemOperations

    @TaskAction
    fun copy() {
        val from = source.get().asFile
        val wanted = listOf("note-viewer.html", "mermaid.html", "book-viewer.html")
        val missing = wanted.filterNot { File(from, it).isFile }
        if (missing.isNotEmpty()) throw GradleException("Renderer bundles missing in $from: $missing. Run `npm run renderer` in mobile/.")
        fs.sync {
            from(from) { include(wanted) }
            into(output.dir("renderer"))
        }
    }
}

val copyRenderer = tasks.register<CopyRenderer>("copyRenderer") {
    source.set(rootProject.layout.projectDirectory.dir("../mobile/assets/renderer"))
    output.set(layout.buildDirectory.dir("generated/rendererAssets"))
}

androidComponents {
    onVariants { variant -> variant.sources.assets?.addGeneratedSourceDirectory(copyRenderer, CopyRenderer::output) }
}
