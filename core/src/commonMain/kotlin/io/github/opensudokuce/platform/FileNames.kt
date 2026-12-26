/*
 * This file is part of Open Sudoku - an open-source Sudoku game.
 * Copyright (C) 2026 by Open Sudoku authors.
 *
 * This program is free software: you can redistribute it and/or modify it under the terms of the GNU General Public License as published by the
 * Free Software Foundation, either version 3 of the License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or
 * FITNESS FOR A PARTICULAR PURPOSE.  See the GNU General Public License for more details.
 */

package io.github.opensudokuce.platform

private const val MAX_FILE_NAME_LENGTH = 60

/** Refused in file names by Android, iOS or Windows. */
private const val FORBIDDEN_CHARACTERS = "\\/:*?\"<>|"

/** Join letters and emojis, so they belong to the text although they are invisible. */
private const val JOINERS = "\u200C\u200D"

/** Windows does not allow files with these names, whatever their extension is. */
private val RESERVED_NAMES = setOf("CON", "PRN", "AUX", "NUL") + (1..9).flatMap { listOf("COM$it", "LPT$it") }

/**
 * This text with every letter and its accent as one character where such a character exists. The same name can be written both ways,
 * and iOS gives the names of files with separate accents.
 */
expect fun String.withComposedAccents(): String

/**
 * [title] as a file name without an extension, which every system accepts. Letters and digits of all scripts stay.
 * Empty if nothing usable is left.
 */
fun cleanFileName(title: String): String {
    val composed = title.withComposedAccents()
    val clean = buildString {
        composed.forEachIndexed { index, char ->
            when {
                char in JOINERS -> append(char)
                char in FORBIDDEN_CHARACTERS || char.isISOControl() || char.isUnpairedSurrogateIn(composed, index) -> append('_')
                char.isWhitespace() -> append(' ')
                // Invisible, such as the marks for the direction of the text.
                char.category == CharCategory.FORMAT -> Unit
                else -> append(char)
            }
        }
    }
    val name = clean.trimForFileName().shortened().trimForFileName()
    return if (name.substringBefore('.').trim().uppercase() in RESERVED_NAMES) "_$name" else name
}

/** A dot at the start hides a file, and Windows removes dots and spaces at the end. */
private fun String.trimForFileName() = trim(' ', '_', '.')

/** At most [MAX_FILE_NAME_LENGTH] characters, without cutting a character from its accents or in the middle. */
private fun String.shortened(): String {
    if (length <= MAX_FILE_NAME_LENGTH) return this
    var end = MAX_FILE_NAME_LENGTH
    while (end > 0 && (this[end].isLowSurrogate() || this[end] in JOINERS || this[end - 1] in JOINERS || this[end].isCombiningMark())) end--
    return take(if (end > 0) end else MAX_FILE_NAME_LENGTH)
}

private fun Char.isCombiningMark() =
    category == CharCategory.NON_SPACING_MARK || category == CharCategory.COMBINING_SPACING_MARK || category == CharCategory.ENCLOSING_MARK

private fun Char.isUnpairedSurrogateIn(text: String, index: Int) = when {
    isHighSurrogate() -> text.getOrNull(index + 1)?.isLowSurrogate() != true
    isLowSurrogate() -> text.getOrNull(index - 1)?.isHighSurrogate() != true
    else -> false
}
