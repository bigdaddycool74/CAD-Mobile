import org.jetbrains.compose.desktop.application.dsl.TargetFormat
import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl
import org.jetbrains.kotlin.gradle.targets.js.webpack.KotlinWebpackConfig
import java.util.Properties

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
    alias(libs.plugins.kotlinSerialization)
}

val versionPropsFile = rootProject.file("version.properties")

fun readVersionProps(): Properties {
    val props = Properties()
    if (versionPropsFile.exists()) {
        versionPropsFile.inputStream().use { props.load(it) }
    } else {
        props["VERSION_MAJOR"] = "0"
        props["VERSION_MINOR"] = "1"
        props["VERSION_PATCH"] = "0"
    }
    return props
}

val generatedVersionDir = layout.buildDirectory.dir("generated/version/kotlin")

val incrementPatchVersion by tasks.registering {
    doLast {
        val props = readVersionProps()
        val major = props.getProperty("VERSION_MAJOR", "0").toInt()
        val minor = props.getProperty("VERSION_MINOR", "0").toInt()
        val patch = props.getProperty("VERSION_PATCH", "2").toInt() + 1
        val buildNum = props.getProperty("BUILD_NUMBER", "2").toInt() + 1
        props["VERSION_MAJOR"] = major.toString()
        props["VERSION_MINOR"] = minor.toString()
        props["VERSION_PATCH"] = patch.toString()
        props["BUILD_NUMBER"] = buildNum.toString()
        versionPropsFile.outputStream().use { props.store(it, "Auto-incremented patch and build number") }
        println("Mobile CAD Build Version incremented to $major.$minor.$patch ($buildNum)")
    }
}

val generateBuildVersion by tasks.registering {
    inputs.file(versionPropsFile)
    outputs.dir(generatedVersionDir)
    doLast {
        val props = readVersionProps()
        val major = props.getProperty("VERSION_MAJOR", "0")
        val minor = props.getProperty("VERSION_MINOR", "0")
        val patch = props.getProperty("VERSION_PATCH", "2")
        val buildNum = props.getProperty("BUILD_NUMBER", "2")
        val versionStr = props.getProperty("VERSION_NAME", "$major.$minor.$patch")
        val outFile = generatedVersionDir.get().file("com/emeres/mobilecad/BuildVersion.kt").asFile
        outFile.parentFile.mkdirs()
        outFile.writeText(
            """
            package com.emeres.mobilecad

            object BuildVersion {
                const val VERSION: String = "$versionStr"
                const val BUILD_NUMBER: String = "$buildNum"
                const val FULL_VERSION: String = "$versionStr.$buildNum"
            }
            """.trimIndent() + "\n"
        )
    }
}

kotlin {
    jvmToolchain(21)
    jvm("desktop")

    @OptIn(ExperimentalWasmDsl::class)
    wasmJs {
        moduleName = "composeApp"
        browser {
            val rootDirPath = project.rootDir.path
            val projectDirPath = project.projectDir.path
            commonWebpackConfig {
                outputFileName = "composeApp.js"
                devServer = (devServer ?: KotlinWebpackConfig.DevServer()).apply {
                    port = 8080
                    static = (static ?: mutableListOf()).apply {
                        add(rootDirPath)
                        add(projectDirPath)
                    }
                }
            }
        }
        binaries.executable()
    }

    val iosArm64Only = findProperty("iosArm64Only")?.toString()?.toBoolean() == true
    val iosTargets = if (iosArm64Only) {
        listOf(iosArm64())
    } else {
        listOf(
            iosX64(),
            iosArm64(),
            iosSimulatorArm64()
        )
    }
    iosTargets.forEach { iosTarget ->
        iosTarget.binaries.framework {
            baseName = "ComposeApp"
            isStatic = true
        }
    }

    sourceSets {
        val desktopMain by getting

        commonMain {
            kotlin.srcDir(generatedVersionDir)
            dependencies {
                implementation(compose.runtime)
                implementation(compose.foundation)
                implementation(compose.material3)
                implementation(compose.materialIconsExtended)
                implementation(compose.ui)
                implementation(compose.components.resources)
                implementation(libs.kotlinx.coroutines.core)
                implementation(libs.kotlinx.serialization.json)
            }
        }

        desktopMain.dependencies {
            implementation(compose.desktop.currentOs)
            implementation(libs.kotlinx.coroutines.swing)
        }
    }
}

tasks.configureEach {
    if (name.startsWith("compileKotlin") || name.startsWith("compileCommonMainKotlin")) {
        dependsOn(generateBuildVersion)
    }
    if (name == "run" || name == "wasmJsBrowserDevelopmentRun") {
        dependsOn(incrementPatchVersion)
        generateBuildVersion.get().mustRunAfter(incrementPatchVersion)
    }
}

compose.desktop {
    application {
        mainClass = "com.emeres.mobilecad.MainKt"
        jvmArgs("-Dskiko.renderApi=SOFTWARE", "-Dsun.java2d.d3d=false")

        nativeDistributions {
            targetFormats(TargetFormat.Dmg, TargetFormat.Msi, TargetFormat.Deb)
            packageName = "MobileCAD"
            packageVersion = "1.0.0"
        }
    }
}
