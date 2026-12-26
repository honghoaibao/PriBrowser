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
        maven("https://maven.mozilla.org/maven2") {
            // Mozilla's repository is only trusted for Mozilla's engine.
            content { includeGroup("org.mozilla.geckoview") }
        }
    }
}

rootProject.name = "PriBrowser"
include(":app")
