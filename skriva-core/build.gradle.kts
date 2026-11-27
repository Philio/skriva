import dev.skriva.convention.baseName

plugins {
    alias(libs.plugins.skriva.module.kotlin)
}

kotlin {
    android {
        namespace = "dev.skriva.core"

        withHostTest { }
    }

    baseName("SkrivaCore")
}
