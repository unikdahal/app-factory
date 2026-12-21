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

rootProject.name = "app-factory"

// -PlogicOnly skips every Android module, so logic tests need no Android SDK.
val logicOnly = providers.gradleProperty("logicOnly").isPresent

include(":core:logic")
if (!logicOnly) include(":core:ui")

// Every folder in apps/ is an app. Folders that start with "_" are templates.
rootDir.resolve("apps").listFiles().orEmpty()
    .filter { it.isDirectory && !it.name.startsWith("_") }
    .sortedBy { it.name }
    .forEach { app ->
        include(":apps:${app.name}:logic")
        if (!logicOnly) include(":apps:${app.name}:app")
    }
