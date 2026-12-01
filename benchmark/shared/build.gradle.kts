import dev.skriva.convention.baseName

plugins {
    alias(libs.plugins.skriva.module.compose)
}

kotlin {
    android {
        namespace = "dev.skriva.benchmark"
    }

    baseName("BenchmarkApp")

    sourceSets {
        commonMain.dependencies {
            implementation(project(":skriva-editor"))
            implementation(project(":skriva-json"))
        }
    }
}
