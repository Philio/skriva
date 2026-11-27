import dev.skriva.convention.baseName

plugins {
    alias(libs.plugins.skriva.module.compose)
}

kotlin {
    android {
        namespace = "dev.skriva.viewer"

        withDeviceTestBuilder {
            sourceSetTreeName = "test"
        }.configure {
            instrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        }
    }

    baseName("SkrivaViewer")

    sourceSets {
        commonMain.dependencies {
            api(project(":skriva-editor"))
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
