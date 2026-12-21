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

import io.github.opensudokuce.game.definition.Cosmetic
import io.github.opensudokuce.game.definition.CosmeticType
import io.github.opensudokuce.game.definition.PuzzleAuthor
import io.github.opensudokuce.game.definition.PuzzleBoard
import io.github.opensudokuce.game.definition.PuzzleDefinition
import io.github.opensudokuce.game.definition.PuzzleDefinitionCodec
import io.github.opensudokuce.game.definition.PuzzleMetadata
import io.github.opensudokuce.game.definition.PuzzleRatingInfo
import io.github.opensudokuce.game.definition.PuzzleRule
import io.github.opensudokuce.game.definition.PuzzleSource
import io.github.opensudokuce.game.definition.RuleType
import io.github.opensudokuce.game.definition.UnknownRule
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject

/**
 * A puzzle without anything the player did.
 *
 * @property solution one symbol per cell in row order, null if unknown
 */
class SharedPuzzle(val title: String?, val definition: PuzzleDefinition, val solution: String? = null)

/**
 * The app's own JSON for sharing one puzzle of any kind. Rules are named and written as f-puzzles does it.
 *
 * Properties with an unknown name are rules of other apps or newer versions: they are kept and written again unchanged.
 */
internal object PuzzleJson {
    const val FORMAT = "opensudoku-puzzle"
    const val VERSION = 1

    private const val EMPTY_CELL = '.'
    private const val REGION_SYMBOLS = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz"

    private val ownProperties = setOf(
        "format", "version", "title", "authors", "source", "license", "rules", "ratings", "size", "digits", "givens",
        "givenPencilMarks", "regions", "solution", "extras", RuleJson.NEWER_RULES
    )

    fun isPuzzle(json: JsonObject): Boolean = (json["format"] as? JsonPrimitive)?.content == FORMAT

    fun write(puzzle: SharedPuzzle): String {
        val definition = puzzle.definition
        val board = definition.board
        val metadata = definition.metadata
        val ruleJson = RuleJson(board)
        val properties = LinkedHashMap<String, JsonElement>()
        fun add(name: String, text: String?) {
            if (text != null) properties[name] = JsonPrimitive(text)
        }

        add("format", FORMAT)
        properties["version"] = JsonPrimitive(VERSION)
        add("title", puzzle.title)
        if (metadata.authors.isNotEmpty()) {
            properties["authors"] = JsonArray(metadata.authors.map { author ->
                buildJsonObject {
                    put("name", JsonPrimitive(author.name))
                    if (author.urls.isNotEmpty()) put("urls", jsonTexts(author.urls))
                }
            })
        }
        metadata.source?.let { source ->
            properties["source"] = buildJsonObject {
                put("type", JsonPrimitive(source.type))
                source.title?.let { put("title", JsonPrimitive(it)) }
                source.url?.let { put("url", JsonPrimitive(it)) }
                source.date?.let { put("date", JsonPrimitive(it)) }
            }
        }
        add("license", metadata.license)
        if (metadata.ratings.isNotEmpty()) {
            properties["ratings"] = JsonArray(metadata.ratings.map { rating ->
                buildJsonObject {
                    put("system", JsonPrimitive(rating.system))
                    put("value", JsonPrimitive(rating.value))
                }
            })
        }
        add("rules", metadata.rulesText)
        properties["size"] = JsonArray(listOf(JsonPrimitive(board.width), JsonPrimitive(board.height)))
        add("digits", board.digits)
        properties["givens"] = rows(board, definition.givens.map { if (it == 0) EMPTY_CELL else board.digits[it - 1] })
        if (definition.givenMarks.any { it != 0 }) {
            properties["givenPencilMarks"] = buildJsonObject {
                definition.givenMarks.forEachIndexed { cell, marks ->
                    val digits = board.digits.filterIndexed { digit, _ -> marks shr digit and 1 == 1 }
                    if (digits.isNotEmpty()) put(ruleJson.cellName(cell), JsonPrimitive(digits))
                }
            }
        }
        if (!board.hasStandardRegions) properties["regions"] = writeRegions(board)
        properties += ruleJson.write(definition.rules, definition.cosmetics).filterKeys { it !in ownProperties || it == RuleJson.NEWER_RULES }
        puzzle.solution?.let { completeSolution(definition, it) }?.let { properties["solution"] = rows(board, it.toList()) }
        if (metadata.extras.isNotEmpty()) properties["extras"] = JsonObject(metadata.extras.mapValues { it.value.toJson() })

        // One property per line: readable, and not as long as a line for every cell.
        return properties.entries.joinToString(",\n", "{\n", "\n}") { (name, value) -> "  ${JsonPrimitive(name)}: $value" }
    }

    /** Throws [IllegalArgumentException] if [json] is damaged or was written by an incompatible newer version. */
    fun read(json: JsonObject): SharedPuzzle {
        if ((json["version"] ?: fail("No version")).asInt() > VERSION) fail("Written by a newer version of the app")
        val (width, height) = json.list("size").map { it.asInt() }.also { if (it.size != 2) fail("Wrong size") }
        // The size is checked before anything of that size is created.
        val plainBoard = PuzzleBoard.create(width, height, json.text("digits"))
        val board = json["regions"]?.let { PuzzleBoard.create(width, height, plainBoard.digits, readRegions(it, plainBoard)) } ?: plainBoard
        val ruleJson = RuleJson(board)

        val rules = mutableListOf<PuzzleRule>()
        val cosmetics = mutableListOf<Cosmetic>()
        for ((name, content) in json) {
            if (name in ownProperties || content is JsonNull) continue
            val ruleType = RuleType.fromJsonName(name)
            val cosmeticType = CosmeticType.entries.find { it.jsonName == name }
            when {
                ruleType != null -> rules += ruleJson.read(ruleType, content)
                cosmeticType != null -> cosmetics += ruleJson.readCosmetics(cosmeticType, content)
                else -> rules += UnknownRule(name, content.toCbor())
            }
        }
        rules += json.list(RuleJson.NEWER_RULES).map { PuzzleDefinitionCodec.decodeRule(it.asText().orEmpty().hexToByteArray()) }

        val definition = PuzzleDefinition(
            board = board,
            givens = readDigits(json["givens"] ?: fail("No givens"), board),
            givenMarks = readMarks(json["givenPencilMarks"], board, ruleJson),
            rules = rules,
            cosmetics = cosmetics,
            metadata = PuzzleMetadata(
                authors = json.list("authors").map { author ->
                    PuzzleAuthor(author.asObject().text("name").orEmpty(), author.asObject().list("urls").mapNotNull { it.asText() })
                },
                source = json["source"]?.asObject()?.let {
                    PuzzleSource(it.text("type") ?: "website", it.text("title"), it.text("url"), it.text("date"))
                },
                license = json.text("license"),
                rulesText = json.text("rules"),
                ratings = json.list("ratings").map { it.asObject() }.map { PuzzleRatingInfo(it.text("system").orEmpty(), it.text("value").orEmpty()) },
                extras = json["extras"]?.asObject().orEmpty().mapValues { it.value.toCbor() }
            )
        )
        val solution = json["solution"]?.let { readDigits(it, board) }?.let { solutionText(definition, it) }
        return SharedPuzzle(json.text("title"), definition, solution)
    }

    /**
     * The [stored] solution with the givens filled in, or null if it is still incomplete or does not fit them.
     *
     * The solution stored with a played puzzle has 0 in the cells of the givens, or is "none" if there is no solution.
     */
    private fun completeSolution(definition: PuzzleDefinition, stored: String): String? {
        if (stored.length != definition.board.cellCount) return null
        return solutionText(definition, stored.mapIndexed { cell, symbol ->
            if (symbol == '0') definition.givens[cell] else definition.board.digits.indexOf(symbol) + 1
        })
    }

    /** The solution as text, or null if it is incomplete or does not fit the givens. */
    fun solutionText(definition: PuzzleDefinition, values: List<Int>): String? {
        val isComplete = values.size == definition.givens.size && values.all { it in 1..definition.board.digits.length }
        if (!isComplete || definition.givens.indices.any { definition.givens[it] != 0 && definition.givens[it] != values[it] }) return null
        return values.joinToString("") { definition.board.digits[it - 1].toString() }
    }

    private fun rows(board: PuzzleBoard, cells: List<Char>) = jsonTexts(cells.chunked(board.width) { it.joinToString("") })

    private fun readDigits(rows: JsonElement, board: PuzzleBoard): List<Int> = readRows(rows, board).map { symbol ->
        val digit = board.digits.indexOf(symbol) + 1
        if (digit == 0 && symbol != EMPTY_CELL && symbol != '0') fail("Wrong digit \"$symbol\"")
        digit
    }

    private fun readRows(rows: JsonElement, board: PuzzleBoard): List<Char> {
        val texts = rows.asArray().map { (it as? JsonPrimitive ?: fail("Expected text")).content }
        if (texts.size != board.height || texts.any { it.length != board.width }) fail("Rows do not fit the size")
        return texts.flatMap { it.toList() }
    }

    private fun readMarks(marks: JsonElement?, board: PuzzleBoard, ruleJson: RuleJson): List<Int> {
        if (marks == null || marks is JsonNull) return emptyList()
        val values = MutableList(board.cellCount) { 0 }
        for ((cell, digits) in marks.asObject()) {
            values[ruleJson.readCell(cell)] = digits.asText().orEmpty().fold(0) { bits, symbol ->
                val digit = board.digits.indexOf(symbol)
                if (digit < 0) fail("Wrong pencil mark \"$symbol\"")
                bits or (1 shl digit)
            }
        }
        return values
    }

    /** Rows of letters, or rows of numbers if there are more regions than letters. */
    private fun writeRegions(board: PuzzleBoard): JsonElement {
        if (board.regions.max() >= REGION_SYMBOLS.length) {
            return JsonArray(board.regions.chunked(board.width) { row -> JsonArray(row.map { JsonPrimitive(it) }) })
        }
        return rows(board, board.regions.map { if (it == PuzzleBoard.NO_REGION) EMPTY_CELL else REGION_SYMBOLS[it] })
    }

    private fun readRegions(rows: JsonElement, board: PuzzleBoard): List<Int> {
        if (rows.asArray().firstOrNull() is JsonArray) {
            val numbers = rows.asArray().map { row -> row.asArray().map { it.asInt() } }
            if (numbers.size != board.height || numbers.any { it.size != board.width }) fail("Regions do not fit the size")
            return numbers.flatten()
        }
        return readRows(rows, board).map { if (it == EMPTY_CELL) PuzzleBoard.NO_REGION else it.code }
    }
}
