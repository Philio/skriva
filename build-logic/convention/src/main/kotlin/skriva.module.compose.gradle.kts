import com.android.build.api.dsl.KotlinMultiplatformAndroidLibraryExtension
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension
import org.jetbrains.kotlin.gradle.plugin.mpp.Framework
import org.jetbrains.kotlin.gradle.plugin.mpp.KotlinNativeTarget

val libs = extensions.getByType<VersionCatalogsExtension>().named("libs")

apply(plugin = libs.findPlugin("kotlin-multiplatform").get().get().pluginId)
apply(plugin = libs.findPlugin("android-kotlin-multiplatform-library").get().get().pluginId)
apply(plugin = "com.android.lint")
apply(plugin = libs.findPlugin("compose-multiplatform").get().get().pluginId)
apply(plugin = libs.findPlugin("compose-compiler").get().get().pluginId)

configure<KotlinMultiplatformExtension> {
    jvmToolchain(21)

    val androidLibrary = extensions.getByType<KotlinMultiplatformAndroidLibraryExtension>()
    androidLibrary.compileSdk {
        version = release(libs.findVersion("android-compileSdk").get().requiredVersion.toInt()) {
            minorApiLevel = libs.findVersion("android-compileSdkMinor").get().requiredVersion.toInt()
        }
    }
    androidLibrary.minSdk = libs.findVersion("android-minSdk").get().requiredVersion.toInt()
    androidLibrary.androidResources.enable = true

    listOf(
        iosArm64(),
        iosSimulatorArm64()
    ).forEach { iosTarget ->
        iosTarget.binaries.framework {
            isStatic = true
        }
    }

    sourceSets {
        commonMain.dependencies {
            api(libs.findLibrary("compose-runtime").get())
            api(libs.findLibrary("compose-foundation").get())
            api(libs.findLibrary("compose-ui").get())
        }
        commonTest.dependencies {
            implementation(libs.findLibrary("kotlin-test").get())
        }
    }
}

pluginManager.withPlugin(libs.findPlugin("android-kotlin-multiplatform-library").get().get().pluginId) {
    val kotlin = extensions.getByType<KotlinMultiplatformExtension>()
    val androidLibrary = kotlin.extensions.getByType<KotlinMultiplatformAndroidLibraryExtension>()
    kotlin.targets.withType<KotlinNativeTarget>().configureEach {
        binaries.withType<Framework>().configureEach {
            val bundleIdProvider = providers.provider { androidLibrary.namespace }
            linkTaskProvider.configure {
                toolOptions.freeCompilerArgs.add(bundleIdProvider.map { "-Xbinary=bundleId=$it" })
            }
        }
    }
}
