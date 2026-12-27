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

import io.github.opensudokuce.game.currentTimeMillis
import io.github.opensudokuce.game.SudokuGame
import io.github.opensudokuce.game.io.ParsedPuzzle
import io.github.opensudokuce.game.io.TextChunkReader
import io.github.opensudokuce.game.io.UnreadableImportFileException
import io.github.opensudokuce.game.nextstep.StrategyIds
import io.github.opensudokuce.game.rating.ratingStrategiesSerialize
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.longOrNull
import kotlin.time.Instant

/**
 * The JSON of the `.opensudoku` files that the original Open Sudoku exports: folders with puzzles and the games played
 * on them. The app only reads it. Files can hold hundreds of thousands of puzzles, so they are read in two passes:
 * [readOutline] and then [puzzles], which holds one puzzle at a time.
 *
 * Format: `docs/opensudoku-format.md` in the repository of the original app.
 */
internal object OpenSudokuJson {
    private const val FORMAT = "opensudoku"

    /** The newest version that can be read. Older ones are not JSON. */
    private const val VERSION = 4

    /** Far above any real puzzle with a long history, so that no file can fill the memory. */
    private const val MAX_PUZZLE_LENGTH = 16_000_000
    private const val MAX_FIELD_LENGTH = 100_000

    private val strategiesByName = StrategyIds.entries.associateBy { strategy ->
        val words = strategy.name.lowercase().split('_')
        words.first() + words.drop(1).joinToString("") { word -> word.replaceFirstChar { it.uppercase() } }
    }

    /**
     * What has to be known before the puzzles are read, because the properties of an object can be in any order.
     *
     * @property folders in the order of the file
     */
    class Outline(val folders: List<Folder>, val puzzleCount: Int) {
        val hasFolderNames: Boolean get() = folders.any { it.name != null }
    }

    class Folder(val name: String?, val created: Long?)

    /**
     * Reads through the whole text. Returns null if it is something else than a file of this format.
     * Throws [UnreadableImportFileException] if it is damaged or its version is newer than [VERSION].
     */
    fun readOutline(reader: TextChunkReader): Outline? {
        val json = JsonStream(reader)
        if (json.peek() != '{') return null
        var isOwnFormat = false
        var version: Int? = null
        val folders = mutableListOf<Folder>()
        var puzzleCount = 0
        try {
            json.forEachProperty { name ->
                when (name) {
                    "format" -> {
                        if (json.readPrimitive()?.content != FORMAT) return null
                        isOwnFormat = true
                    }
                    "version" -> version = json.readPrimitive()?.content?.toIntOrNull()
                    "folders" -> if (json.peek() != '[') json.skipValue() else json.forEachItem {
                        folders += readFolder(json) { puzzleCount++ }
                    }
                    else -> json.skipValue()
                }
                // A newer version can differ in everything that follows.
                if (isOwnFormat) version?.let { if (it > VERSION) throw UnreadableImportFileException(isNewer = true) }
            }
        } catch (e: IllegalArgumentException) {
            if (!isOwnFormat) return null
            throw UnreadableImportFileException(isNewer = (version ?: 0) > VERSION, cause = e)
        }
        if (!isOwnFormat) return null
        if (version != VERSION) throw UnreadableImportFileException()
        return Outline(folders, puzzleCount)
    }

    private inline fun readFolder(json: JsonStream, onPuzzle: () -> Unit): Folder {
        var folderName: String? = null
        var created: Long? = null
        json.forEachProperty { name ->
            when (name) {
                "name" -> folderName = json.readPrimitive()?.content?.ifBlank { null }
                "created" -> created = json.readPrimitive()?.content?.let(::parseTime)
                "puzzles" -> json.forEachItem {
                    json.skipValue()
                    onPuzzle()
                }
                else -> json.skipValue()
            }
        }
        return Folder(folderName, created)
    }

    private fun JsonStream.readPrimitive(): JsonPrimitive? =
        (Json.parseToJsonElement(readText(MAX_FIELD_LENGTH)) as? JsonPrimitive)?.takeIf { it !is JsonNull }

    /** The puzzles of a text whose [outline] was read before. Those without readable givens are left out. */
    fun puzzles(reader: TextChunkReader, outline: Outline): Sequence<ParsedPuzzle> = sequence {
        val json = JsonStream(reader)
        var folderIndex = 0
        json.forEachProperty { name ->
            if (name != "folders" || json.peek() != '[') json.skipValue() else json.forEachItem {
                val folder = outline.folders[folderIndex++]
                json.forEachProperty { folderProperty ->
                    if (folderProperty != "puzzles") json.skipValue() else json.forEachItem {
                        readPuzzle(json.readText(MAX_PUZZLE_LENGTH), folder)?.let { yield(it) }
                    }
                }
            }
        }
    }

    private fun readPuzzle(text: String, folder: Folder): ParsedPuzzle? {
        val puzzle = readOrNull { Json.parseToJsonElement(text) as? JsonObject } ?: return null
        val givens = puzzle.string("givens")?.takeIf(OpenSudokuJsonGame::isBoard) ?: return null
        val rating = puzzle.obj("rating")
        val ratingLevel = rating?.int("level") ?: 0
        val game = puzzle.obj("game")
        return ParsedPuzzle(
            folderName = folder.name,
            folderCreated = folder.created.takeIf { folder.name != null },
            originalValues = givens,
            created = puzzle.string("created")?.let(::parseTime) ?: currentTimeMillis(),
            state = when (game?.string("state")) {
                "playing" -> SudokuGame.GAME_STATE_PLAYING
                "completed" -> SudokuGame.GAME_STATE_COMPLETED
                else -> SudokuGame.GAME_STATE_NOT_STARTED
            },
            time = game?.long("timeMs")?.coerceAtLeast(0) ?: 0L,
            mistakeCounter = game?.int("mistakes"),
            hintUsage = game?.int("hints"),
            lastPlayed = game?.string("lastPlayed")?.let(::parseTime) ?: 0L,
            readProgress = game?.let { { OpenSudokuJsonGame.readProgress(givens, it) } },
            userNote = puzzle.string("note").orEmpty(),
            // The app finds the solution itself and does not have to trust the one in the file.
            solution = null,
            suid = puzzle.string("suid"),
            ratingLevel = ratingLevel,
            ratingValue = rating?.int("value").takeIf { ratingLevel > 0 } ?: 0,
            ratingVersion = rating?.int("version").takeIf { ratingLevel > 0 } ?: 0,
            ratingStrategies = rating?.obj("strategies")?.takeIf { ratingLevel > 0 }?.let(::readStrategies)
        )
    }

    private fun readStrategies(strategies: JsonObject): String = ratingStrategiesSerialize(
        strategies.keys.mapNotNull { name ->
            val count = strategies.int(name) ?: 0
            strategiesByName[name]?.takeIf { count > 0 }?.let { it to count }
        }.toMap()
    )

    private fun parseTime(text: String): Long? = readOrNull { Instant.parse(text).toEpochMilliseconds() }
}

internal inline fun <T> readOrNull(read: () -> T?): T? = try {
    read()
} catch (_: IllegalArgumentException) {
    null
}

private fun JsonObject.primitive(key: String): JsonPrimitive? = get(key) as? JsonPrimitive

/** The value of [key], or null if there is none of this type. */
internal fun JsonObject.string(key: String): String? = primitive(key)?.takeIf { it.isString }?.content
internal fun JsonObject.long(key: String): Long? = primitive(key)?.takeIf { !it.isString }?.longOrNull
internal fun JsonObject.int(key: String): Int? = long(key)?.takeIf { it in Int.MIN_VALUE..Int.MAX_VALUE }?.toInt()
internal fun JsonObject.obj(key: String): JsonObject? = get(key) as? JsonObject
