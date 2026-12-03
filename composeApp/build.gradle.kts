import org.jetbrains.compose.desktop.application.dsl.TargetFormat
import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.targets.js.webpack.KotlinWebpackConfig
import java.util.Properties

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
    alias(libs.plugins.kotlinSerialization)
}

// ---------------------------------------------------------------------------------------------
// Optional build-time API key: put GEMINI_API_KEY=... in local.properties (never committed)
// or in the GEMINI_API_KEY environment variable. CI builds have no key, so public builds
// (GitHub Pages, Releases) never contain one.
// ---------------------------------------------------------------------------------------------
val localProperties = Properties().apply {
    val file = rootProject.file("local.properties")
    if (file.exists()) file.inputStream().use { load(it) }
}
val geminiApiKey: String = (localProperties.getProperty("GEMINI_API_KEY") ?: System.getenv("GEMINI_API_KEY") ?: "")
    .trim()
    .filter { it.isLetterOrDigit() || it in "-_." }

val generateBuildSecrets by tasks.registering {
    val outputDir = layout.buildDirectory.dir("generated/buildSecrets/kotlin")
    val key = geminiApiKey
    inputs.property("geminiApiKey", key)
    outputs.dir(outputDir)
    doLast {
        val file = outputDir.get().file("io/github/luis123ok/linguacast/BuildSecrets.kt").asFile
        file.parentFile.mkdirs()
        file.writeText(
            listOf(
                "package io.github.luis123ok.linguacast",
                "",
                "/** Generated at build time from local.properties. Do not edit. */",
                "internal object BuildSecrets {",
                "    const val GEMINI_API_KEY: String = \"$key\"",
                "}",
                "",
            ).joinToString("\n"),
        )
    }
}

kotlin {
    androidTarget {
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_11)
        }
    }

    jvm("desktop")

    @OptIn(ExperimentalWasmDsl::class)
    wasmJs {
        outputModuleName.set("composeApp")
        browser {
            val rootDirPath = project.rootDir.path
            val projectDirPath = project.projectDir.path
            commonWebpackConfig {
                outputFileName = "composeApp.js"
                devServer = (devServer ?: KotlinWebpackConfig.DevServer()).apply {
                    static = (static ?: mutableListOf()).apply {
                        add(rootDirPath)
                        add(projectDirPath)
                    }
                }
            }
        }
        binaries.executable()
    }

    sourceSets {
        val desktopMain by getting

        commonMain {
            kotlin.srcDir(generateBuildSecrets)
        }
        commonMain.dependencies {
            implementation(compose.runtime)
            implementation(compose.foundation)
            implementation(compose.material3)
            implementation(compose.materialIconsExtended)
            implementation(compose.ui)
            implementation(compose.components.resources)
            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.kotlinx.serialization.json)
            implementation(libs.ktor.client.core)
            implementation(libs.ktor.client.websockets)
            implementation(libs.multiplatform.settings)
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
            implementation(libs.kotlinx.coroutines.test)
        }
        androidMain.dependencies {
            implementation(compose.preview)
            implementation(libs.androidx.activity.compose)
            implementation(libs.kotlinx.coroutines.android)
            implementation(libs.ktor.client.okhttp)
        }
        desktopMain.dependencies {
            implementation(compose.desktop.currentOs)
            implementation(libs.kotlinx.coroutines.swing)
            implementation(libs.ktor.client.cio)
        }
        wasmJsMain.dependencies {
            implementation(libs.ktor.client.js)
            implementation(libs.kotlinx.browser)
        }
    }
}

android {
    namespace = "io.github.luis123ok.linguacast"
    compileSdk = libs.versions.android.compileSdk.get().toInt()

    defaultConfig {
        applicationId = "io.github.luis123ok.linguacast"
        minSdk = libs.versions.android.minSdk.get().toInt()
        targetSdk = libs.versions.android.targetSdk.get().toInt()
        versionCode = 1
        versionName = "1.0.0"
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
            excludes += "/META-INF/INDEX.LIST"
            excludes += "/META-INF/io.netty.versions.properties"
        }
    }
    buildTypes {
        getByName("release") {
            isMinifyEnabled = false
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

dependencies {
    debugImplementation(compose.uiTooling)
}

compose.resources {
    // Noto Sans (bundled) renders Latin and Cyrillic text the same on every platform, including the Web.
    packageOfResClass = "io.github.luis123ok.linguacast.resources"
}

compose.desktop {
    application {
        mainClass = "io.github.luis123ok.linguacast.MainKt"

        nativeDistributions {
            targetFormats(TargetFormat.Msi, TargetFormat.Dmg, TargetFormat.Deb)
            packageName = "LinguaCast"
            packageVersion = "1.0.0"
            // javax.sound (microphone) lives in the java.desktop module; jdk.unsupported is needed by Ktor.
            modules("java.desktop", "java.net.http", "jdk.unsupported")
            windows {
                iconFile.set(project.file("icons/linguacast.ico"))
                menuGroup = "LinguaCast"
                shortcut = true
            }
            linux { iconFile.set(project.file("icons/linguacast.png")) }
        }
    }
}
