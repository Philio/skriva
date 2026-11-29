import dev.skriva.convention.baseName

plugins {
    alias(libs.plugins.skriva.module.kotlin)
    alias(libs.plugins.skriva.publish)
    alias(libs.plugins.kotlin.serialization)
}

description = "Read and write Skriva documents in a compact protobuf format"

kotlin {
    android {
        namespace = "dev.skriva.protobuf"

        withHostTest { }
    }

    baseName("SkrivaProtobuf")

    sourceSets {
        commonMain.dependencies {
            api(project(":skriva-core"))
            api(libs.kotlinx.serialization.protobuf)
        }
    }
}
