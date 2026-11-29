plugins {
    `java-platform`
    alias(libs.plugins.skriva.publish)
}

description = "A rich text editor for Compose and Compose Multiplatform"

dependencies {
    constraints {
        api(project(":skriva-core"))
        api(project(":skriva-editor"))
        api(project(":skriva-html"))
        api(project(":skriva-image"))
        api(project(":skriva-json"))
        api(project(":skriva-material3"))
        api(project(":skriva-protobuf"))
        api(project(":skriva-tiptap"))
        api(project(":skriva-viewer"))
    }
}
