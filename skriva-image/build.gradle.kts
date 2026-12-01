import dev.skriva.convention.baseName

plugins {
    alias(libs.plugins.skriva.module.compose)
    alias(libs.plugins.skriva.publish)
}

description = "Image blocks for the Skriva editor"

kotlin {
    android {
        namespace = "dev.skriva.image"

        withDeviceTestBuilder {
            sourceSetTreeName = "test"
        }.configure {
            instrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        }
    }

    baseName("SkrivaImage")

    sourceSets {
        commonMain.dependencies {
            api(project(":skriva-editor"))
            implementation(libs.coil.compose)
            implementation(libs.coil.network.ktor3)
            implementation(libs.compose.components.resources)
        }
        androidMain.dependencies {
            implementation(libs.ktor.client.okhttp)
            implementation(libs.androidx.activity.compose)
        }
        iosMain.dependencies {
            implementation(libs.ktor.client.darwin)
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
    packageOfResClass = "dev.skriva.image.resources"
}
