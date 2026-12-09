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

