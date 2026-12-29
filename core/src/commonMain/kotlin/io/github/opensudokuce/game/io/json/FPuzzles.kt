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
import io.github.opensudokuce.game.definition.NewerRule
import io.github.opensudokuce.game.definition.PuzzleAuthor
import io.github.opensudokuce.game.definition.PuzzleBoard
import io.github.opensudokuce.game.definition.PuzzleDefinition
import io.github.opensudokuce.game.definition.PuzzleMetadata
import io.github.opensudokuce.game.definition.PuzzleRule
import io.github.opensudokuce.game.definition.RuleType
import io.github.opensudokuce.game.definition.UnknownRule
import io.github.opensudokuce.game.io.cbor.CborValue
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject

/** Puzzles in the format of f-puzzles.com. What the author's browser had filled in is not part of the puzzle. */
internal object FPuzzles {
    private const val LINK = "https://www.f-puzzles.com/?load="
    private const val MIN_SIZE = 3

    private val ownProperties = setOf("size", "title", "author", "ruleset", "grid", "solution")

    fun isPuzzle(json: JsonObject): Boolean = json["size"] is JsonPrimitive && json["grid"] is JsonArray

    /** The compressed puzzle in a link like `https://www.f-puzzles.com/?load=…`, null for other links. */
    fun linkData(link: String): String? {
        if (!link.substringBefore('?').contains("f-puzzles.com", ignoreCase = true)) return null
        return link.substringAfter('?', "").substringBefore('#').split('&').find { it.startsWith("load=") }?.substring(5)
            ?.replace("%2B", "+", ignoreCase = true)?.replace("%2F", "/", ignoreCase = true)?.replace("%3D", "=", ignoreCase = true)
    }

    /** A link that opens [puzzle], null if the format cannot hold it. The site takes the data as it is, so it must not be percent-encoded. */
    fun link(puzzle: SharedPuzzle): String? = write(puzzle)?.let { LINK + LzString.compressToBase64(it.toString()) }

    /**
     * Null if the format cannot hold [puzzle]: it has only square boards with the digits 1, 2, 3… and no place for rules of a newer app.
     *
     * Rules that the site itself does not know are written too, because other apps read them from its links.
     */
    fun write(puzzle: SharedPuzzle): JsonObject? {
        val definition = puzzle.definition
        val board = definition.board
        val size = board.width
        if (board.height != size || size < MIN_SIZE || board.digits != PuzzleBoard.create(size, size).digits) return null
        if (definition.rules.any { it is NewerRule }) return null

        val metadata = definition.metadata
        val cells = List(board.cellCount) { cell ->
            buildJsonObject {
                if (!board.hasStandardRegions) {
                    put("region", board.regions[cell].let { if (it == PuzzleBoard.NO_REGION) JsonNull else JsonPrimitive(it) })
                }
                if (definition.givens[cell] != 0) {
                    put("value", JsonPrimitive(definition.givens[cell]))
                    put("given", JsonPrimitive(true))
                }
                val marks = definition.givenMarks.getOrElse(cell) { 0 }
                if (marks != 0) put("givenPencilMarks", JsonArray((1..size).filter { marks shr (it - 1) and 1 == 1 }.map { JsonPrimitive(it) }))
            }
        }
        return buildJsonObject {
            put("size", JsonPrimitive(size))
            puzzle.title?.let { put("title", JsonPrimitive(it)) }
            if (metadata.authors.isNotEmpty()) put("author", JsonPrimitive(metadata.authors.joinToString(", ") { it.name }))
            metadata.rulesText?.let { put("ruleset", JsonPrimitive(it)) }
            put("grid", JsonArray(cells.chunked(size) { JsonArray(it.toList()) }))
            val rules = RuleJson(board, isForFPuzzles = true).write(definition.rules, definition.cosmetics)
            val extras = metadata.extras.mapValues { it.value.toJson() }
            for ((name, content) in extras + rules) if (name !in ownProperties) put(name, content)
            puzzle.solution?.let { PuzzleJson.completeSolution(definition, it) }?.let { solution ->
                put("solution", JsonArray(solution.map { JsonPrimitive(board.digits.indexOf(it) + 1) }))
            }
        }
    }

    /** Throws [IllegalArgumentException] if [json] is not a complete puzzle. */
    fun read(json: JsonObject): SharedPuzzle {
        val size = json.getValue("size").asInt()
        val usualBoard = PuzzleBoard.create(size, size)
        val grid = json.list("grid").map { row -> row.asArray().map { it.asObject() } }
        if (grid.size != size || grid.any { it.size != size }) fail("The grid does not fit the size")
        val cells = grid.flatten()

        // A cell without the property is in its usual box, one with null is in no region.
        val regions = cells.mapIndexed { cell, properties ->
            when (val region = properties["region"]) {
                null -> usualBoard.regions[cell]
                is JsonNull -> PuzzleBoard.NO_REGION
                else -> region.asInt()
            }
        }
        val board = PuzzleBoard.create(size, size, regions = regions)
        val ruleJson = RuleJson(board)

        val rules = mutableListOf<PuzzleRule>()
        val cosmetics = mutableListOf<Cosmetic>()
        val extras = LinkedHashMap<String, CborValue>()
        for ((name, content) in json) {
            if (name in ownProperties || content is JsonNull) continue
            val ruleType = RuleType.fromJsonName(name)
            val cosmeticType = CosmeticType.entries.find { it.jsonName == name }
            when {
                ruleType != null -> rules += ruleJson.read(ruleType, content)
                cosmeticType != null -> cosmetics += ruleJson.readCosmetics(cosmeticType, content)
                isUnknownRule(content) -> rules += UnknownRule(name, content.toCbor())
                !isEmpty(content) -> extras[name] = content.toCbor()
            }
        }

        val definition = PuzzleDefinition(
            board = board,
            givens = cells.map { if (isTrue(it["given"])) digit(it["value"], size) else 0 },
            givenMarks = cells.map { cell -> cell.list("givenPencilMarks").fold(0) { bits, mark -> bits or (1 shl (digit(mark, size) - 1)) } }
                .let { marks -> if (marks.all { it == 0 }) emptyList() else marks },
            rules = rules,
            cosmetics = cosmetics,
            metadata = PuzzleMetadata(
                authors = listOfNotNull(json.text("author")?.let { PuzzleAuthor(it) }),
                rulesText = json.text("ruleset"),
                extras = extras
            )
        )
        // Some apps add the solution to this format. A puzzle is as good without it, so an unexpected form is left out.
        val solution = (json["solution"] as? JsonArray)?.map { (it as? JsonPrimitive)?.content?.toIntOrNull() ?: 0 }
            ?.let { PuzzleJson.solutionText(definition, it) }
        return SharedPuzzle(json.text("title"), definition, solution)
    }

    private fun digit(value: JsonElement?, size: Int): Int =
        (value ?: fail("Given cell without a digit")).asInt().also { if (it !in 1..size) fail("Wrong digit $it") }

    private fun isTrue(value: JsonElement?) = (value as? JsonPrimitive)?.booleanOrNull == true

    /** Rules are switched on or are lists of objects with cells; anything else is a setting or a text. */
    private fun isUnknownRule(content: JsonElement) =
        isTrue(content) || content is JsonArray && content.any { it is JsonObject && ("cells" in it || "cell" in it || "lines" in it) }

    private fun isEmpty(content: JsonElement) =
        content is JsonArray && content.isEmpty() || content is JsonPrimitive && (content.content.isEmpty() || content.booleanOrNull == false)
}
