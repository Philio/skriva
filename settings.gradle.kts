@file:Suppress("UnstableApiUsage")

rootProject.name = "Skriva"
enableFeaturePreview("TYPESAFE_PROJECT_ACCESSORS")

pluginManagement {
    repositories {
        google {
            mavenContent {
                includeGroupAndSubgroups("androidx")
                includeGroupAndSubgroups("com.android")
                includeGroupAndSubgroups("com.google")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositories {
        google {
            mavenContent {
                includeGroupAndSubgroups("androidx")
                includeGroupAndSubgroups("com.android")
                includeGroupAndSubgroups("com.google")
            }
        }
        mavenCentral()
    }
}

includeBuild("build-logic")
include(":skriva-bom")
include(":skriva-core")
include(":skriva-editor")
include(":skriva-html")
include(":skriva-image")
include(":skriva-json")
include(":skriva-tiptap")
include(":skriva-protobuf")
include(":skriva-material3")
include(":skriva-viewer")
include(":demo:androidApp")
include(":demo:shared")
include(":benchmark:shared")
include(":benchmark:androidApp")
