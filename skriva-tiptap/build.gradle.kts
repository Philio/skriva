import dev.skriva.convention.baseName

plugins {
    alias(libs.plugins.skriva.module.kotlin)
    alias(libs.plugins.skriva.publish)
    alias(libs.plugins.kotlin.serialization)
}

description = "Read and write Tiptap JSON, to share documents with the Tiptap web editor"

kotlin {
    android {
        namespace = "dev.skriva.tiptap"

        withHostTest { }
    }

    baseName("SkrivaTiptap")

    sourceSets {
        commonMain.dependencies {
            api(project(":skriva-core"))
            api(libs.kotlinx.serialization.json)
        }
    }
}
