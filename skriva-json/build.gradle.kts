import dev.skriva.convention.baseName

plugins {
    alias(libs.plugins.skriva.module.kotlin)
    alias(libs.plugins.skriva.publish)
    alias(libs.plugins.kotlin.serialization)
}

description = "Read and write Skriva documents as JSON"

kotlin {
    android {
        namespace = "dev.skriva.json"

        withHostTest { }
    }

    baseName("SkrivaJson")

    sourceSets {
        commonMain.dependencies {
            api(project(":skriva-core"))
            api(libs.kotlinx.serialization.json)
        }
    }
}
