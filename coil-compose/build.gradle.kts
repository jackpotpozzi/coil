import coil3.addAllMultiplatformTargets
import coil3.multiplatformAndroidLibrary

plugins {
    id("kotlin-multiplatform")
    id("org.jetbrains.kotlinx.atomicfu")
    id("org.jetbrains.compose")
    id("org.jetbrains.kotlin.plugin.compose")
}

val enableAndroid = providers.gradleProperty("coil.enableAndroid")
    .orNull?.toBooleanStrictOrNull() ?: true
val enableJvm = providers.gradleProperty("coil.enableJvm")
    .orNull?.toBooleanStrictOrNull() ?: true

if (enableAndroid) {
    apply(plugin = "com.android.kotlin.multiplatform.library")
}

addAllMultiplatformTargets(libs.versions.skiko, enableJvm = enableJvm)
multiplatformAndroidLibrary(name = "coil3.compose.singleton")

kotlin {
    sourceSets {
        commonMain {
            dependencies {
                api(projects.coil)
                api(projects.coilComposeCore)
            }
        }
    }
}
