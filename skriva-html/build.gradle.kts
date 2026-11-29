import dev.skriva.convention.baseName

plugins {
    alias(libs.plugins.skriva.module.kotlin)
    alias(libs.plugins.skriva.publish)
}

description = "Read and write Skriva documents as HTML"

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
