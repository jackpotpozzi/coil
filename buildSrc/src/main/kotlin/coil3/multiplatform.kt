package coil3

import org.gradle.api.Project
import org.gradle.api.Task
import org.gradle.api.provider.Provider
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.invoke
import org.gradle.kotlin.dsl.register
import org.gradle.kotlin.dsl.withType
import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension
import org.jetbrains.kotlin.gradle.plugin.mpp.KotlinNativeTarget

fun Project.addAllMultiplatformTargets(
    skikoVersion: Provider<String>,
    enableWasm: Boolean = true,
    enableNativeLinux: Boolean = true,
    enableNativeWindows: Boolean = true,
) {
    val enableJvmTarget = providers.gradleProperty("coil.enableJvm")
        .orNull?.toBooleanStrictOrNull() ?: true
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
                    binaries.executable()
                    binaries.library()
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
                    binaries.executable()
                    binaries.library()
                }
            }

            if (enableAppleTargets) {
                iosArm64()
                iosSimulatorArm64()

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
        }

        if (enableJsTarget || enableWasmTarget) {
            applyKotlinJsImplicitDependencyWorkaround(
                enableJs = enableJsTarget,
                enableWasm = enableWasmTarget,
            )
            createSkikoWasmJsRuntimeDependency(skikoVersion)
        }
        if (enableLinuxTarget) {
            configureSkikoLinuxTestLinker()
        }
        if (enableWindowsTarget) {
            configureSkikoMingwTestRuntime(skikoVersion)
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

private fun Project.configureSkikoMingwTestRuntime(skikoVersion: Provider<String>) {
    val skikoMingwRuntimeConfig = configurations.create("skikoMingwX64Runtime") {
        isCanBeConsumed = false
        isCanBeResolved = true
    }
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

// https://youtrack.jetbrains.com/issue/KT-56025
fun Project.applyKotlinJsImplicitDependencyWorkaround(
    enableJs: Boolean = true,
    enableWasm: Boolean = true,
) {
    tasks {
        if (enableJs) {
            val configureJs: Task.() -> Unit = {
                dependsOn(named("jsDevelopmentLibraryCompileSync"))
                dependsOn(named("jsDevelopmentExecutableCompileSync"))
                dependsOn(named("jsProductionLibraryCompileSync"))
                dependsOn(named("jsProductionExecutableCompileSync"))
                dependsOn(named("jsTestTestDevelopmentExecutableCompileSync"))

                dependsOn(getByPath(":coil:jsDevelopmentLibraryCompileSync"))
                dependsOn(getByPath(":coil:jsDevelopmentExecutableCompileSync"))
                dependsOn(getByPath(":coil:jsProductionLibraryCompileSync"))
                dependsOn(getByPath(":coil:jsProductionExecutableCompileSync"))
                dependsOn(getByPath(":coil:jsTestTestDevelopmentExecutableCompileSync"))
            }
            named("jsBrowserProductionWebpack").configure(configureJs)
            named("jsBrowserProductionLibraryDistribution").configure(configureJs)
            named("jsNodeProductionLibraryDistribution").configure(configureJs)
        }

        if (enableWasm) {
            val configureWasmJs: Task.() -> Unit = {
                dependsOn(named("wasmJsDevelopmentLibraryCompileSync"))
                dependsOn(named("wasmJsDevelopmentExecutableCompileSync"))
                dependsOn(named("wasmJsProductionLibraryCompileSync"))
                dependsOn(named("wasmJsProductionExecutableCompileSync"))
                dependsOn(named("wasmJsTestTestDevelopmentExecutableCompileSync"))

                dependsOn(getByPath(":coil:wasmJsDevelopmentLibraryCompileSync"))
                dependsOn(getByPath(":coil:wasmJsDevelopmentExecutableCompileSync"))
                dependsOn(getByPath(":coil:wasmJsProductionLibraryCompileSync"))
                dependsOn(getByPath(":coil:wasmJsProductionExecutableCompileSync"))
                dependsOn(getByPath(":coil:wasmJsTestTestDevelopmentExecutableCompileSync"))
            }
            named("wasmJsBrowserProductionWebpack").configure(configureWasmJs)
            named("wasmJsBrowserProductionLibraryDistribution").configure(configureWasmJs)
            named("wasmJsNodeProductionLibraryDistribution").configure(configureWasmJs)
        }
    }
}
