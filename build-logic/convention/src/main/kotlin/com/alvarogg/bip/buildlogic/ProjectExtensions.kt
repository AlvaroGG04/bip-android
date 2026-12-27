package com.alvarogg.bip.buildlogic

import org.gradle.api.JavaVersion
import org.gradle.api.Project
import org.gradle.api.artifacts.MinimalExternalModuleDependency
import org.gradle.api.artifacts.VersionCatalog
import org.gradle.api.artifacts.VersionCatalogsExtension
import org.gradle.api.provider.Provider
import org.gradle.kotlin.dsl.dependencies
import org.gradle.kotlin.dsl.getByType
import org.gradle.kotlin.dsl.withType
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.tasks.KotlinJvmCompile
import java.util.Properties

/** SDK levels and JVM target shared by every module. */
internal object BipBuildConfig {
    const val COMPILE_SDK = 37
    // Compose 1.13+ requires compiling against API 37.1 (minor SDK version).
    const val COMPILE_SDK_MINOR = 1
    const val TARGET_SDK = 37
    const val MIN_SDK = 26
    val javaVersion: JavaVersion = JavaVersion.VERSION_17
    val jvmTarget: JvmTarget = JvmTarget.JVM_17
}

internal val Project.libs: VersionCatalog
    get() = extensions.getByType<VersionCatalogsExtension>().named("libs")

internal fun VersionCatalog.library(alias: String): Provider<MinimalExternalModuleDependency> =
    findLibrary(alias).orElseThrow { IllegalArgumentException("Library '$alias' not found in libs.versions.toml") }

internal fun Project.configureKotlinJvmTarget() {
    tasks.withType<KotlinJvmCompile>().configureEach {
        compilerOptions {
            jvmTarget.set(BipBuildConfig.jvmTarget)
        }
    }
}

internal fun Project.addUnitTestDependencies() {
    dependencies {
        add("testImplementation", libs.library("junit"))
        add("testImplementation", libs.library("kotlinx-coroutines-test"))
        add("testImplementation", libs.library("mockk"))
        add("testImplementation", libs.library("turbine"))
    }
}

/**
 * A secret for the build, e.g. an API key: from local.properties (git-ignored) or, on CI, from the
 * [envKey] environment variable. Empty when missing, so the project still builds without it.
 */
fun Project.localSecret(propertyKey: String, envKey: String): String {
    val localProperties = Properties()
    providers.fileContents(rootProject.layout.projectDirectory.file("local.properties"))
        .asText.orNull
        ?.let { localProperties.load(it.reader()) }
    return localProperties.getProperty(propertyKey)
        ?: providers.environmentVariable(envKey).orNull
        ?: ""
}
