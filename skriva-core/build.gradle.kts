import dev.skriva.convention.baseName

plugins {
    alias(libs.plugins.skriva.module.kotlin)
    alias(libs.plugins.skriva.publish)
}

description = "Skriva's document model and editing commands, with no UI"

kotlin {
    android {
        namespace = "dev.skriva.core"

        withHostTest { }
    }

    baseName("SkrivaCore")
}
