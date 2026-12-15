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

android {
    namespace = "org.moire.opensudoku"
    compileSdk {
        version = release(37) { minorApiLevel = 2 }
    }

    defaultConfig {
        applicationId = "org.moire.opensudoku"
        minSdk = 26
        targetSdk = 37
        versionCode = 20261214
        versionName = "5.0.5"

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

    compileOptions {
        encoding = "UTF-8"
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    packaging {
        jniLibs {
            excludes += "META-INF/*"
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
    implementation("androidx.activity:activity-compose:1.13.0")
    implementation(libs.material)
    implementation(libs.multiplatform.settings)

    // dependencies needed for Sudoku scanning
    implementation(libs.opencv) // camera view
    implementation(libs.tensorflow.lite)

    testImplementation(libs.kotlin.test.junit5)
    testImplementation(libs.kotest.assertions.core)

    androidTestImplementation(libs.junit.ktx)
    androidTestImplementation(libs.espresso.core)
}
