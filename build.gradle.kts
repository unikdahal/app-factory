buildscript {
    repositories {
        google { content { includeGroupByRegex("(com\\.android|com\\.google|androidx).*") } }
        mavenCentral()
        gradlePluginPortal()
    }
    dependencies {
        classpath(libs.gradle.kotlin)
        classpath(libs.gradle.serialization)
        if (!providers.gradleProperty("logicOnly").isPresent) {
            classpath(libs.gradle.android)
            classpath(libs.gradle.compose)
        }
    }
}
