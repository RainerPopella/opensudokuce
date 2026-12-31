/*
 * This file is part of Open Sudoku - an open-source Sudoku game.
 * Copyright (C) 2025-2026 by Open Sudoku authors.
 *
 * This program is free software: you can redistribute it and/or modify it under the terms of the GNU General Public License as published by the
 * Free Software Foundation, either version 3 of the License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or
 * FITNESS FOR A PARTICULAR PURPOSE.  See the GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

import org.jetbrains.kotlin.gradle.dsl.JvmTarget

//file:noinspection HardCodedStringLiteral
plugins {
    id("com.android.application")
    alias(libs.plugins.compose.compiler)
}

// The app icon shows the kind of build: "9" for a public release, "B" for a beta and "D" for debug and demo builds.
val versionSource = providers.fileContents(rootProject.layout.projectDirectory.file("shared/src/commonMain/kotlin/io/github/opensudokuce/OpenSudokuVersion.kt"))
val isBeta = Regex("""const val IS_BETA = (true|false)\b""").find(versionSource.asText.get())?.groupValues?.get(1)?.toBooleanStrict()
    ?: error("IS_BETA not found in OpenSudokuVersion.kt")

android {
    namespace = "io.github.opensudokuce"
    compileSdk {
        version = release(37) { minorApiLevel = 2 }
    }

    defaultConfig {
        applicationId = "io.github.opensudokuce"
        minSdk = 26
        targetSdk = 37
        versionCode = 100500100
        versionName = "1.5.1"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables.useSupportLibrary = true

        ndk {
            abiFilters += listOf("arm64-v8a", "armeabi-v7a", "x86_64")
        }
    }

    buildTypes {
        getByName("release") {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            ndk.debugSymbolLevel = "FULL"
        }
        getByName("debug") {
            versionNameSuffix = "-DBG"
            applicationIdSuffix = ".debug"
        }
        create("demo") {
            initWith(getByName("release"))
            versionNameSuffix = "-DMO"
            applicationIdSuffix = ".demo"
            signingConfig = signingConfigs.getByName("debug")
        }
    }

    sourceSets {
        getByName("debug").res.directories.add("src/iconDebug/res")
        getByName("demo").res.directories.add("src/iconDebug/res")
        if (isBeta) {
            getByName("release").res.directories.add("src/iconBeta/res")
        }
    }

    compileOptions {
        encoding = "UTF-8"
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    packaging {
        jniLibs {
            excludes += "META-INF/*"
            // OpenCV for x86_64 contains Intel IPP, whose license does not fit the GPL. The app does not offer the scanner without this library.
            excludes += "lib/x86_64/libopencv_java5.so"
            // The libraries are unpacked at installation, so that MainActivity can see whether OpenCV is there.
            useLegacyPackaging = true
        }
        resources {
            excludes += "META-INF/*"
        }
    }

    androidResources {
        noCompress += listOf("tflite", "traineddata")
    }

    lint {
    }

    buildFeatures {
        buildConfig = true
        compose = true
    }
}

kotlin {
    compilerOptions {
        jvmTarget = JvmTarget.JVM_17
    }
}

tasks.withType<Test> {
    useJUnitPlatform()
}

dependencies {
    implementation(project(":shared"))
    implementation("androidx.activity:activity-compose:1.13.1")
    implementation(libs.material)
    implementation(libs.multiplatform.settings)

    // dependencies needed for Sudoku scanning
    implementation(libs.opencv) // camera view
    implementation(libs.litert)

    testImplementation(libs.kotlin.test.junit5)
    testImplementation(libs.kotest.assertions.core)

    androidTestImplementation(libs.junit.ktx)
    androidTestImplementation(libs.espresso.core)
}
