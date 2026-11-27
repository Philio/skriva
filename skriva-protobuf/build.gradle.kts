import dev.skriva.convention.baseName

plugins {
    alias(libs.plugins.skriva.module.kotlin)
    alias(libs.plugins.kotlin.serialization)
}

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
