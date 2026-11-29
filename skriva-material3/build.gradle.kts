import dev.skriva.convention.baseName

plugins {
    alias(libs.plugins.skriva.module.compose)
    alias(libs.plugins.skriva.publish)
}

description = "Material 3 colours and styling for the Skriva editor and toolbar"

kotlin {
    android {
        namespace = "dev.skriva.material3"

        withDeviceTestBuilder {
            sourceSetTreeName = "test"
        }.configure {
            instrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        }
    }

    baseName("SkrivaMaterial3")

    sourceSets {
        commonMain.dependencies {
            api(project(":skriva-editor"))
            api(libs.compose.material3)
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
