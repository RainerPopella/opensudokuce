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

package io.github.opensudokuce.game.io.json

import io.github.opensudokuce.game.SudokuGame
import io.github.opensudokuce.game.definition.PuzzleBoard
import io.github.opensudokuce.game.definition.PuzzleDefinition
import io.github.opensudokuce.game.definition.PuzzleDefinitionCodec
import io.github.opensudokuce.game.io.ParsedPuzzle
import io.github.opensudokuce.platform.cleanFileName
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject

/** Single puzzles of any kind as text: the app's own JSON, and the JSON and links of f-puzzles.com. */
object PuzzleSharing {
    /** Far above any real puzzle, so that no file can fill the memory. */
    const val MAX_LENGTH = 4_000_000

    /** The puzzle of [game] as JSON, without anything the player did. */
    fun toJson(game: SudokuGame): String = PuzzleJson.write(sharedPuzzle(game))

    /** A link that opens the puzzle of [game] on f-puzzles.com and in apps that read such links, null if the format cannot hold it. */
    fun toFPuzzlesLink(game: SudokuGame): String? = FPuzzles.link(sharedPuzzle(game))

    private fun sharedPuzzle(game: SudokuGame): SharedPuzzle {
        val stored = game.definitionData?.let { PuzzleDefinitionCodec.decode(it) }
        // The clues of a puzzle with classic rules can be edited, so they come from the puzzle itself.
        val definition = if (!game.isPlayable && stored != null) stored else {
            (stored ?: PuzzleDefinition(PuzzleBoard.CLASSIC, List(PuzzleBoard.CLASSIC.cellCount) { 0 }))
                .copy(givens = game.originalValues.map { it.digitToIntOrNull() ?: 0 })
        }
        return SharedPuzzle(game.title, definition, game.solution)
    }

    /** The name of a file with the JSON of [game]. */
    fun fileName(game: SudokuGame): String = cleanFileName(game.title.orEmpty()).ifEmpty { "puzzle-${game.id}" } + ".json"

    /** Reads a JSON puzzle. Returns null if [text] is not one. */
    internal fun parseJson(text: String): ParsedPuzzle? = readOrNull {
        val json = Json.parseToJsonElement(text) as? JsonObject
        when {
            json == null -> null
            PuzzleJson.isPuzzle(json) -> PuzzleJson.read(json)
            FPuzzles.isPuzzle(json) -> FPuzzles.read(json)
            else -> null
        }
    }

    /** Reads the puzzle in an f-puzzles link. Returns null if there is none. */
    internal fun parseLink(link: String): ParsedPuzzle? {
        val data = FPuzzles.linkData(link) ?: return null
        return readOrNull {
            val json = Json.parseToJsonElement(LzString.decompressFromBase64(data, MAX_LENGTH)) as? JsonObject
            json?.takeIf(FPuzzles::isPuzzle)?.let(FPuzzles::read)
        }
    }

    private fun readOrNull(read: () -> SharedPuzzle?): ParsedPuzzle? = try {
        read()?.toParsedPuzzle()
    } catch (_: SerializationException) {
        null
    } catch (_: IllegalArgumentException) {
        null
    }

    private fun SharedPuzzle.toParsedPuzzle() = ParsedPuzzle(
        originalValues = definition.givensText,
        title = title,
        definition = if (definition.isPlainClassic) null else PuzzleDefinitionCodec.encode(definition),
        definitionHash = PuzzleDefinitionCodec.identityHash(definition),
        // The app finds the solution of a classic puzzle itself and does not have to trust the one in the file.
        solution = if (definition.hasClassicRules) null else solution
    )
}
