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

package io.github.opensudokuce.ui.settings

import opensudoku.shared.generated.resources.Res

/**
 * The licence texts shipped with the app, in the order of the "Licenses" screen. The build copies them from the root of the repository and
 * from its folder `licenses` (see `shared/build.gradle.kts`). [title] is null for the notices, whose title is translated.
 */
enum class LicenseDocument(private val fileName: String, val title: String?) {
    GPL("GPL-3.0.txt", "GNU General Public License 3.0"),
    NOTICE("NOTICE.txt", null),
    APACHE("Apache-2.0.txt", "Apache License 2.0"),
    KOTLIN("Kotlin.txt", "Kotlin"),
    SKIA("Skia.txt", "Skia (iOS)"),
    OPENCV("OpenCV.txt", "OpenCV (Android)"),
    LITERT("LiteRT.txt", "LiteRT (Android)");

    suspend fun readParagraphs(): List<String> = licenseParagraphs(Res.readBytes("files/licenses/$fileName").decodeToString())
}

/**
 * The paragraphs of a text wrapped at a fixed width, each in one line, so that it fits a narrow screen. Items of lists and copyright lines keep
 * lines of their own, lines that only draw a rule are left out.
 */
internal fun licenseParagraphs(text: String): List<String> {
    val paragraphs = mutableListOf<String>()
    val paragraph = StringBuilder()
    fun finish() {
        if (paragraph.isNotEmpty()) paragraphs.add(paragraph.toString())
        paragraph.clear()
    }
    for (rawLine in text.lineSequence()) {
        val line = rawLine.trim()
        when {
            line.isEmpty() || isRule(line) -> finish()
            paragraph.isEmpty() -> paragraph.append(line)
            else -> paragraph.append(if (startsNewLine(line)) '\n' else ' ').append(line)
        }
    }
    finish()
    return paragraphs
}

private fun isRule(line: String): Boolean = line.length >= 3 && line.all { it == line[0] } && line[0] in "=-*_#"

private fun startsNewLine(line: String): Boolean =
    line.startsWith("* ") || line.startsWith("- ") || line.startsWith("Copyright ") || line.startsWith("http")
