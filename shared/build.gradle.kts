/*
 * This file is part of Open Sudoku - an open-source Sudoku game.
 * Copyright (C) 2026 by Open Sudoku authors.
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

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.kotlin.multiplatform.library)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.compose.compiler)
}

kotlin {
    androidLibrary {
        namespace = "io.github.opensudokuce.shared"
        compileSdk {
            version = release(37) { minorApiLevel = 2 }
        }
        minSdk = 26
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_17)
        }
        androidResources {
            enable = true
        }
        withHostTest {
            isIncludeAndroidResources = true
        }
    }

    listOf(
        iosArm64(),
        iosSimulatorArm64()
    ).forEach { iosTarget ->
        iosTarget.binaries.framework {
            baseName = "ComposeApp"
            isStatic = true
            binaryOption("bundleId", "io.github.opensudokuce.ComposeApp")
        }
        // The database driver in :data needs the system SQLite, in the app framework and in the test binary.
        iosTarget.binaries.all {
            linkerOpts("-lsqlite3")
        }
    }

    sourceSets {
        commonMain.dependencies {
            api(project(":data"))

            implementation(compose.runtime)
            implementation(compose.foundation)
            implementation(compose.material3)
            implementation(compose.ui)
            implementation(compose.components.resources)

            implementation(libs.multiplatform.settings)
        }
        androidMain.dependencies {
            implementation(libs.preference)
            implementation("androidx.activity:activity-compose:1.13.1")
            implementation("androidx.core:core:1.20.0")
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
            implementation(libs.kotest.assertions.core)
            implementation(libs.multiplatform.settings.test)
        }
        iosTest.dependencies {
            implementation(libs.sqldelight.native.driver)
            @OptIn(org.jetbrains.compose.ExperimentalComposeLibrary::class)
            implementation(compose.uiTest)
        }
        getByName("androidHostTest") {
            dependencies {
                implementation(libs.sqldelight.sqlite.driver)
                implementation(libs.robolectric)
                @OptIn(org.jetbrains.compose.ExperimentalComposeLibrary::class)
                implementation(compose.uiTest)
            }
        }
    }
}

/**
 * The translations and pictures of the app, with two additions.
 *
 * The licence texts come from the root of the repository, so that Android and iOS contain the same files and there is no second copy.
 *
 * Indonesian and Hebrew have an old language code, which Weblate and Android use for the folder names, and a new one, which iOS and newer
 * Android versions report. Compose compares the reported code with the folder name literally, so it gets each translation under both codes.
 */
val completeComposeResources = tasks.register<Sync>("completeComposeResources") {
    val newLanguageCodes = mapOf("in" to "id", "iw" to "he")
    val translations = layout.projectDirectory.dir("src/commonMain/composeResources")
    from(translations)
    for ((oldCode, newCode) in newLanguageCodes) {
        from(translations.dir("values-$oldCode")) { into("values-$newCode") }
    }
    into("files/licenses") {
        from(rootProject.file("LICENSE")) { rename { "GPL-3.0.txt" } }
        from(rootProject.file("NOTICE")) { rename { "NOTICE.txt" } }
        from(rootProject.file("licenses"))
    }
    into(layout.buildDirectory.dir("completeComposeResources"))
}

compose.resources {
    packageOfResClass = "opensudoku.shared.generated.resources"
    customDirectory(
        sourceSetName = "commonMain",
        directoryProvider = layout.dir(completeComposeResources.map { it.destinationDir })
    )
}
