package coil3

import org.gradle.api.Project
import org.gradle.api.artifacts.VersionCatalogsExtension
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.register
import org.gradle.kotlin.dsl.withType
import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension
import org.jetbrains.kotlin.gradle.plugin.mpp.KotlinNativeTarget
import org.jetbrains.kotlin.gradle.plugin.mpp.TestExecutable
import org.jetbrains.kotlin.gradle.targets.js.dsl.KotlinJsBinaryMode.DEVELOPMENT
import org.jetbrains.kotlin.gradle.targets.js.dsl.KotlinJsTargetDsl
import org.jetbrains.kotlin.gradle.targets.js.npm.npmProject
import org.jetbrains.kotlin.gradle.targets.native.tasks.KotlinNativeTest
import org.jetbrains.kotlin.konan.target.Family

fun Project.addAllMultiplatformTargets(
    enableWasm: Boolean = true,
    enableNativeLinux: Boolean = true,
    enableNativeWindows: Boolean = true,
    enableTvos: Boolean = true,
    enableJvm: Boolean = true,
) {
    val enableJvmTarget = enableJvm
    val enableJsTarget = providers.gradleProperty("coil.enableJs")
        .orNull?.toBooleanStrictOrNull() ?: true
    val enableWasmTarget = enableWasm && (
        providers.gradleProperty("coil.enableWasm")
            .orNull?.toBooleanStrictOrNull() ?: true
        )
    val enableAppleTargets = providers.gradleProperty("coil.enableApple")
        .orNull?.toBooleanStrictOrNull() ?: true
    val enableLinuxTarget = enableNativeLinux && (
        providers.gradleProperty("coil.enableNativeLinux")
            .orNull?.toBooleanStrictOrNull() ?: true
        )
    val enableLinuxArm64Target = providers.gradleProperty("coil.enableLinuxArm64")
        .orNull?.toBooleanStrictOrNull() ?: true
    val enableWindowsTarget = enableNativeWindows && (
        providers.gradleProperty("coil.enableNativeWindows")
            .orNull?.toBooleanStrictOrNull() ?: true
        )

    plugins.withId("org.jetbrains.kotlin.multiplatform") {
        extensions.configure<KotlinMultiplatformExtension> {
            applyCoilHierarchyTemplate()

            if (enableJvmTarget) {
                jvm()
            }

            val sharedKarmaConfigDirectory = rootProject.projectDir.resolve("karma.config.d")

            if (enableJsTarget) {
                js {
                    browser {
                        testTask {
                            useKarma {
                                useChromeHeadless()
                                useConfigDirectory(sharedKarmaConfigDirectory)
                            }
                        }
                    }
                    nodejs {
                        testTask {
                            // Compose Multiplatform is not supported on nodejs.
                            enabled = false
                        }
                    }
                    configureWebBinaries(includeLibrary = true)
                }
            }

            if (enableWasmTarget) {
                @OptIn(ExperimentalWasmDsl::class)
                wasmJs {
                    val skikoDirProvider = rootProject.layout
                        .buildDirectory
                        .dir("wasm/packages/coil-root${path.replace(":", "-")}-test/kotlin")
                        .map { it.asFile }
                    val wasmTestModuleProvider = skikoDirProvider.map {
                        it.resolve("coil-root${path.replace(":", "-")}-test.uninstantiated.mjs")
                    }

                    browser {
                        testTask {
                            useKarma {
                                useChromeHeadless()
                                useConfigDirectory(sharedKarmaConfigDirectory)
                            }
                            doFirst {
                                val wasmTestModule = wasmTestModuleProvider.get()
                                if (wasmTestModule.isFile) {
                                    // Kotlin/Wasm checks `process.release.name` to detect Node.js.
                                    // When webpack injects a browser `process` shim without `release`,
                                    // this throws and leaves Karma browser tests stuck idle.
                                    val original = wasmTestModule.readText()
                                    val patched = original.replace(
                                        "(process.release.name === 'node')",
                                        "(process.release && process.release.name === 'node')",
                                    )
                                    if (patched != original) {
                                        wasmTestModule.writeText(patched)
                                    }
                                }
                            }
                        }
                    }
                    nodejs {
                        testTask {
                            // Compose Multiplatform is not supported on nodejs.
                            enabled = false
                        }
                    }
                    configureWebBinaries(includeLibrary = true)
                }
            }

            if (enableAppleTargets) {
                iosArm64()
                iosSimulatorArm64()

                if (enableTvos) {
                    tvosArm64()
                    tvosSimulatorArm64()
                }

                macosArm64()
            }

            if (enableLinuxTarget) {
                linuxX64()
                if (enableLinuxArm64Target) {
                    linuxArm64()
                }
            }

            if (enableWindowsTarget) {
                mingwX64()
            }

            if (System.getProperty("os.name").startsWith("Windows")) {
                targets.withType<KotlinNativeTarget>().configureEach {
                    if (konanTarget.family == Family.LINUX) {
                        // Skip linking Linux test binaries as well as running them on Windows.
                        binaries.withType<TestExecutable>().configureEach {
                            linkTaskProvider.configure { enabled = false }
                        }
                        val linuxTargetName = name
                        tasks.withType<KotlinNativeTest>().configureEach {
                            if (targetName == linuxTargetName) enabled = false
                        }
                    }
                }
            }
        }

        if (enableJsTarget || enableWasmTarget) {
            createSkikoWasmJsRuntimeDependency()
        }
        if (enableLinuxTarget) {
            configureSkikoLinuxTestLinker()
        }
        if (enableWindowsTarget) {
            configureSkikoMingwTestRuntime()
        }
    }
}

private fun Project.configureSkikoLinuxTestLinker() {
    extensions.configure<KotlinMultiplatformExtension> {
        targets.withType<KotlinNativeTarget>()
            .matching { it.name == "linuxX64" }
            .configureEach {
                binaries.all {
                    linkerOpts(
                        "-L/usr/lib/x86_64-linux-gnu",
                        "-lfontconfig",
                        "-lfreetype",
                        "-lGL",
                        "-lGLX",
                        "-lEGL",
                        "--allow-shlib-undefined",
                    )
                }
            }
    }
}

private fun Project.configureSkikoMingwTestRuntime() {
    val skikoMingwRuntimeConfig = configurations.create("skikoMingwX64Runtime") {
        isCanBeConsumed = false
        isCanBeResolved = true
    }
    val skikoVersion = extensions
        .getByType(VersionCatalogsExtension::class.java)
        .named("libs")
        .findVersion("skiko")
        .get()
        .requiredVersion
    val effectiveSkikoVersion = providers
        .gradleProperty("coil.skikoVersionOverride")
        .orElse(skikoVersion)
    val runtimeDependency = effectiveSkikoVersion.map { version ->
        dependencies.create("org.jetbrains.skiko:skiko-mingwx64-runtime-windows-x64:$version")
    }
    skikoMingwRuntimeConfig.defaultDependencies {
        addLater(runtimeDependency)
    }

    extensions.configure<KotlinMultiplatformExtension> {
        targets.withType<KotlinNativeTarget>()
            .matching { it.name == "mingwX64" }
            .configureEach {
                val testBinary = binaries.getTest("DEBUG")
                val stageTask = tasks.register<StageSkikoMingwTestRuntimeTask>(
                    "stageSkikoMingwX64TestRuntime",
                ) {
                    dependsOn(testBinary.linkTaskProvider)
                    runtimeJars.from(skikoMingwRuntimeConfig)
                    outputDir.set(testBinary.outputDirectory)
                }
                tasks.matching { it.name == "mingwX64Test" }.configureEach {
                    dependsOn(stageTask)
                }
            }
    }
}

// https://youtrack.jetbrains.com/issue/KT-68813
fun KotlinJsTargetDsl.configureWebBinaries(includeLibrary: Boolean = false) {
    val executables = binaries.executable()
    val otherBinaries = if (includeLibrary) {
        executables + binaries.library().filter { it.mode == DEVELOPMENT }
    } else {
        executables.filter { it.mode == DEVELOPMENT }
    }
    for (binary in otherBinaries) {
        // Keep the npm package's kotlin/ entry point for its primary production binary.
        // Other binaries need sibling directories so their sync tasks can't overwrite it.
        val directoryName = "kotlin-${binary.name}"
        val outputDirectory = binary.compilation.npmProject.dir.map { it.dir(directoryName).asFile }
        binary.linkSyncTask.configure {
            destinationDirectory.set(outputDirectory)
        }
    }
}
