import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.tasks.KotlinJvmCompile

plugins {
    `kotlin-dsl-base`
    `java-gradle-plugin`
}

repositories {
    maven {
        val envPath = System.getenv("COMPOSE_NATIVE_LOCAL_REPO")?.takeIf { it.isNotBlank() }
        val localRepoDir = envPath
            ?.let(::File)
            ?.takeIf { it.isAbsolute && (it.exists() || !envPath.contains('\\') || File.separatorChar == '\\') }
            ?: rootDir.resolve("../../.m2")
        url = localRepoDir.toURI()
    }
    google()
    mavenCentral()
}

dependencies {
    implementation(libs.gradlePlugin.android)
    implementation(libs.gradlePlugin.dokka)
    implementation(libs.gradlePlugin.jetbrainsCompose)
    implementation(libs.gradlePlugin.composeCompiler)
    implementation(libs.gradlePlugin.kotlin)
    implementation(libs.gradlePlugin.mavenPublish)
}

gradlePlugin {
    plugins {
        register("verifySkikoVersions") {
            id = "coil3.verify-skiko-versions"
            implementationClass = "coil3.VerifySkikoVersionsPlugin"
        }
    }
}

// Target JVM 17.
tasks.withType<JavaCompile>().configureEach {
    sourceCompatibility = JavaVersion.VERSION_17.toString()
    targetCompatibility = JavaVersion.VERSION_17.toString()
}
tasks.withType<KotlinJvmCompile>().configureEach {
    compilerOptions.jvmTarget = JvmTarget.JVM_17
}
