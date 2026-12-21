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

package io.github.opensudokuce.game.definition

/** The credits of a puzzle as shown to the player; each part is null when the puzzle does not have it. */
data class PuzzleAttribution(val authors: String?, val source: String?, val license: String?) {
    val isEmpty: Boolean get() = authors == null && source == null && license == null

    companion object {
        val NONE = PuzzleAttribution(null, null, null)

        fun of(metadata: PuzzleMetadata): PuzzleAttribution {
            val authors = metadata.authors.map { it.name.trim() }.filter { it.isNotEmpty() }.joinToString(", ").ifEmpty { null }
            val source = metadata.source?.let { source ->
                listOfNotNull(source.title.nonBlank() ?: source.url.nonBlank(), source.date.nonBlank()).joinToString(", ").ifEmpty { null }
            }
            return PuzzleAttribution(authors, source, metadata.license.nonBlank())
        }

        /** Reads the credits from a stored definition; a puzzle without one, or with one that cannot be read, has none. */
        fun of(definitionData: ByteArray?): PuzzleAttribution {
            if (definitionData == null) return NONE
            return try {
                of(PuzzleDefinitionCodec.decode(definitionData).metadata)
            } catch (_: IllegalArgumentException) {
                NONE
            }
        }

        private fun String?.nonBlank() = this?.trim()?.takeIf { it.isNotEmpty() }
    }
}
