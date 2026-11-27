import dev.skriva.convention.baseName

plugins {
    alias(libs.plugins.skriva.module.compose)
}

kotlin {
    android {
        namespace = "dev.skriva.demo"
    }

    baseName("DemoApp")

    sourceSets {
        commonMain.dependencies {
            implementation(project(":skriva-editor"))
            implementation(project(":skriva-image"))
            implementation(project(":skriva-viewer"))
            implementation(project(":skriva-material3"))
            implementation(libs.compose.material3)
            implementation(libs.compose.components.resources)
        }
    }
}

compose.resources {
    packageOfResClass = "dev.skriva.demo.resources"
}
