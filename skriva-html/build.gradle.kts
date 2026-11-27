import dev.skriva.convention.baseName

plugins {
    alias(libs.plugins.skriva.module.kotlin)
}

kotlin {
    android {
        namespace = "dev.skriva.html"

        withHostTest { }
    }

    baseName("SkrivaHtml")

    sourceSets {
        commonMain.dependencies {
            api(project(":skriva-core"))
            implementation(libs.ksoup)
        }
    }
}
