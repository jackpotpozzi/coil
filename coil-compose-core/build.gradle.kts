import androidx.baselineprofile.gradle.consumer.BaselineProfileConsumerExtension
import coil3.addAllMultiplatformTargets
import coil3.multiplatformAndroidLibrary

plugins {
    id("kotlin-multiplatform")
    id("org.jetbrains.kotlinx.atomicfu")
    id("org.jetbrains.compose")
    id("org.jetbrains.kotlin.plugin.compose")
    id("dev.drewhamilton.poko")
}

val enableAndroid = providers.gradleProperty("coil.enableAndroid")
    .orNull?.toBooleanStrictOrNull() ?: true
val enableJvm = providers.gradleProperty("coil.enableJvm")
    .orNull?.toBooleanStrictOrNull() ?: true

if (enableAndroid) {
    apply(plugin = "com.android.kotlin.multiplatform.library")
    apply(plugin = "androidx.baselineprofile.consumer")
}

addAllMultiplatformTargets(enableTvos = false, enableJvm = enableJvm)
multiplatformAndroidLibrary(name = "coil3.compose.core") {
    androidResources {
        enable = true
    }
}

kotlin {
    sourceSets {
        commonMain {
            dependencies {
                api(projects.coilCore)
                api(libs.compose.foundation)
            }
        }
        commonTest {
            dependencies {
                implementation(projects.internal.testUtils)
                implementation(libs.kotlin.test)
            }
        }
        if (enableAndroid) {
            androidMain {
                dependencies {
                    implementation(libs.google.drawablepainter)
                }
            }
            getByName("androidHostTest") {
                dependencies {
                    implementation(projects.internal.testUtils)
                    implementation(libs.bundles.test.jvm)
                }
            }
            getByName("androidDeviceTest") {
                dependencies {
                    implementation(projects.internal.testUtils)
                    implementation(libs.bundles.test.android)
                    implementation(libs.androidx.test.espresso)
                    implementation(libs.compose.ui.test.junit4)
                }
            }
        }
    }
}

if (enableAndroid) {
    dependencies {
        add("baselineProfile", projects.internal.benchmark)
    }

    extensions.configure<BaselineProfileConsumerExtension> {
        mergeIntoMain = true
        saveInSrc = true
        filter {
            include("coil3.compose.**")
        }
    }
}
