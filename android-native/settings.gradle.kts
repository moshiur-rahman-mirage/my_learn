pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
        // only for the PDFium build the Readium PDF adapter uses
        maven("https://jitpack.io") { content { includeGroup("com.github.marain87") } }
    }
}

rootProject.name = "tomo"

include(
    ":app",
    ":core:domain",
    ":core:data",
    ":core:sync",
    ":feature:alarm",
    ":feature:reader",
)

