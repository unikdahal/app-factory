pluginManagement {
    repositories {
        google { content { includeGroupByRegex("(com\\.android|com\\.google|androidx|org\\.chromium).*") } }
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google { content { includeGroupByRegex("(com\\.android|com\\.google|androidx|org\\.chromium).*") } }
        mavenCentral()
    }
}

rootProject.name = "shift-calendar"

include(":domain")
// -PlogicOnly tests the rules without the Android SDK.
if (!providers.gradleProperty("logicOnly").isPresent) include(":app")
