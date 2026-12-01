import dev.skriva.convention.baseName

plugins {
    alias(libs.plugins.skriva.module.compose)
    alias(libs.plugins.skriva.publish)
}

description = "The Skriva editor and toolbar for Compose Multiplatform"

kotlin {
    android {
        namespace = "dev.skriva.editor"

        // "test" tree puts commonTest into the device test compilation, so one UI suite covers
        // Android instrumented and iOS simulator
        withDeviceTestBuilder {
            sourceSetTreeName = "test"
        }.configure {
            instrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        }
    }

    baseName("SkrivaEditor")

    sourceSets {
        commonMain.dependencies {
            api(project(":skriva-core"))
            api(project(":skriva-html"))
            implementation(libs.compose.components.resources)
        }
        commonTest.dependencies {
            implementation(libs.compose.ui.test)
        }
        getByName("androidDeviceTest").dependencies {
            implementation(libs.androidx.test.core)
            implementation(libs.androidx.test.runner)
            implementation(libs.androidx.test.espresso.core)
            implementation(libs.androidx.compose.ui.test.manifest)
        }
    }
}

compose.resources {
    packageOfResClass = "dev.skriva.editor.resources"
}
