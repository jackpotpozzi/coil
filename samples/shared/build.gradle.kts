import coil3.addAllMultiplatformTargets
import coil3.multiplatformAndroidLibrary

plugins {
    id("com.android.kotlin.multiplatform.library")
    id("kotlin-multiplatform")
}

addAllMultiplatformTargets()
multiplatformAndroidLibrary(name = "sample.common") {
    androidResources {
        enable = true
    }
}

kotlin {
    sourceSets {
        commonMain {
            dependencies {
                api(projects.coil)
                api(projects.coilSvg)
                api(libs.kotlinx.serialization.json)
            }
        }
        androidMain {
            dependencies {
                api(projects.coilNetworkOkhttp)
                api(projects.coilNetworkHttpengine)
                api(projects.coilGif)
                api(projects.coilVideo)
                api(libs.androidx.core)
                api(libs.androidx.lifecycle.viewmodel)
                api(libs.google.material)
            }
        }
        matching { it.name == "appleMain" }.configureEach {
            dependencies {
                api(projects.coilNetworkKtor3)
                api(libs.ktor3.engine.darwin)
            }
        }
        matching { it.name == "jsMain" }.configureEach {
            dependencies {
                api(projects.coilNetworkKtor3)
            }
        }
        jvmMain {
            dependencies {
                api(projects.coilNetworkOkhttp)
            }
        }
        matching { it.name == "wasmJsMain" }.configureEach {
            dependencies {
                api(projects.coilNetworkKtor3)
            }
        }
    }
}
