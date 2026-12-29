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

import io.github.opensudokuce.game.definition.CellsRule
import io.github.opensudokuce.game.definition.CloneRule
import io.github.opensudokuce.game.definition.Cosmetic
import io.github.opensudokuce.game.definition.CosmeticType
import io.github.opensudokuce.game.definition.DiagonalDirection
import io.github.opensudokuce.game.definition.FlagRule
import io.github.opensudokuce.game.definition.LinesRule
import io.github.opensudokuce.game.definition.NegativeRule
import io.github.opensudokuce.game.definition.NewerRule
import io.github.opensudokuce.game.definition.OutsideRule
import io.github.opensudokuce.game.definition.PuzzleBoard
import io.github.opensudokuce.game.definition.PuzzleRule
import io.github.opensudokuce.game.definition.QuadrupleRule
import io.github.opensudokuce.game.definition.RuleShape
import io.github.opensudokuce.game.definition.RuleType
import io.github.opensudokuce.game.definition.UnknownRule
import io.github.opensudokuce.game.io.cbor.CborMap
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject

/**
 * Rules as f-puzzles writes them: one property of the puzzle per rule type, with a list of all rules of that type.
 * Cells are "R1C1" texts counted from 1; "R0C1" is the place above the first column.
 *
 * @param isForFPuzzles writes everything in the form that f-puzzles itself can read, which is stricter than what is read here
 */
internal class RuleJson(private val board: PuzzleBoard, private val isForFPuzzles: Boolean = false) {

    // Reading

    /** The rules of [type] in the property's [content]. Rules without cells, left behind by editors, are skipped. */
    fun read(type: RuleType, content: JsonElement): List<PuzzleRule> = when (type.shape) {
        RuleShape.FLAG -> if ((content as? JsonPrimitive)?.booleanOrNull == true) listOf(FlagRule(type)) else emptyList()
        RuleShape.NEGATIVE -> content.asArray()
            .map { name -> RuleType.fromJsonName(name.asText().orEmpty()) ?: fail("Unknown negative rule") }
            .let { if (it.isEmpty()) emptyList() else listOf(NegativeRule(it)) }
        else -> content.asArray().map { it.asObject() }.mapNotNull { readOne(type, it) }
    }

    private fun readOne(type: RuleType, rule: JsonObject): PuzzleRule? {
        val value = rule.text("value")
        return when (type.shape) {
            RuleShape.CELLS -> cells(rule).ifEmpty { null }?.let { CellsRule(type, it, value) }
            RuleShape.CLONE -> cells(rule).ifEmpty { null }?.let { CloneRule(it, readCells(rule.list("cloneCells"))) }
            RuleShape.QUADRUPLE -> cells(rule).ifEmpty { null }?.let { QuadrupleRule(it, rule.list("values").map(::readDigit)) }
            RuleShape.LINES -> {
                val lines = rule.list("lines").map { readCells(it.asArray()) }.filter { it.isNotEmpty() }
                val bulb = if (type == RuleType.ARROW) cells(rule) else emptyList()
                if (lines.isEmpty() && bulb.isEmpty()) null else LinesRule(type, lines, bulb, value)
            }
            RuleShape.OUTSIDE -> {
                val (row, column) = readPosition(rule.text("cell") ?: return null)
                val direction = if (type != RuleType.LITTLE_KILLER_SUM) null else {
                    val name = rule.text("direction")
                    DiagonalDirection.entries.find { it.jsonName == name } ?: fail("Little killer clue without a direction")
                }
                OutsideRule(type, row, column, value.orEmpty(), direction)
            }
            RuleShape.FLAG, RuleShape.NEGATIVE -> error("Not a list of rules")
        }
    }

    fun readCosmetics(type: CosmeticType, content: JsonElement): List<Cosmetic> =
        content.asArray().map { Cosmetic(type, it.asObject().toCbor() as CborMap) }

    private fun cells(rule: JsonObject): List<Int> = readCells(rule.list("cells").ifEmpty { listOfNotNull(rule["cell"]) })

    private fun readCells(names: List<JsonElement>): List<Int> = names.map { readCell(it.asText().orEmpty()) }

    fun readCell(name: String): Int {
        val (row, column) = readPosition(name)
        if (row !in 0..<board.height || column !in 0..<board.width) fail("Cell outside the grid")
        return row * board.width + column
    }

    private fun readPosition(name: String): Pair<Int, Int> {
        val separator = name.indexOf('C')
        if (!name.startsWith('R') || separator < 0) fail("Wrong cell \"$name\"")
        val row = name.substring(1, separator).toIntOrNull()
        val column = name.substring(separator + 1).toIntOrNull()
        if (row == null || column == null) fail("Wrong cell \"$name\"")
        return row - 1 to column - 1
    }

    /** A digit's number, from its symbol or from the number itself, which other apps write also for digits above 9. */
    private fun readDigit(digit: JsonElement): Int {
        val text = digit.asText().orEmpty()
        val position = if (text.length == 1) board.digits.indexOf(text[0]) + 1 else text.toIntOrNull() ?: 0
        if (position !in 1..board.digits.length) fail("Wrong digit")
        return position
    }

    // Writing

    /** The properties for [rules] and [cosmetics], in the order in which their types first appear. */
    fun write(rules: List<PuzzleRule>, cosmetics: List<Cosmetic>): Map<String, JsonElement> {
        val properties = LinkedHashMap<String, JsonElement>()
        fun add(name: String, content: JsonElement) {
            val existing = properties[name]
            properties[name] = if (existing is JsonArray && content is JsonArray) JsonArray(existing + content) else content
        }
        for (rule in rules) {
            when (rule) {
                is FlagRule -> add(rule.type.jsonName, JsonPrimitive(true))
                is NegativeRule -> add(RuleType.NEGATIVE.jsonName, jsonTexts(rule.types.map { it.jsonName }))
                is CellsRule -> {
                    val value = rule.value?.let { JsonPrimitive(it) }
                    if (isForFPuzzles && rule.type in singleCellTypes) {
                        for (cell in rule.cells) add(rule.type.jsonName, one("cell" to JsonPrimitive(cellName(cell)), "value" to value))
                    } else {
                        add(rule.type.jsonName, one("cells" to cellNames(rule.cells), "value" to value))
                    }
                }
                is CloneRule -> add(
                    RuleType.CLONE.jsonName,
                    one("cells" to cellNames(rule.cells), "cloneCells" to cellNames(rule.cloneCells))
                )
                is QuadrupleRule -> add(
                    RuleType.QUADRUPLE.jsonName,
                    one("cells" to cellNames(rule.cells), "values" to digits(rule.digits))
                )
                is LinesRule -> add(
                    rule.type.jsonName,
                    one(
                        "lines" to JsonArray(rule.lines.map(::cellNames)),
                        "cells" to if (rule.bulb.isEmpty() && !(isForFPuzzles && rule.type == RuleType.ARROW)) null else cellNames(rule.bulb),
                        "value" to rule.value?.let { JsonPrimitive(it) }
                    )
                )
                is OutsideRule -> add(
                    rule.type.jsonName,
                    one(
                        "cell" to JsonPrimitive(positionName(rule.row, rule.column)),
                        "value" to JsonPrimitive(rule.value),
                        "direction" to rule.direction?.let { JsonPrimitive(it.jsonName) }
                    )
                )
                is UnknownRule -> add(rule.jsonName, rule.content.toJson())
                // Only a newer version of this app can read these, so they are written as they are stored.
                is NewerRule -> add(NEWER_RULES, jsonTexts(listOf(rule.record.encode().toHexString())))
            }
        }
        for (cosmetic in cosmetics) add(cosmetic.type.jsonName, JsonArray(listOf(cosmetic.content.toJson())))
        return properties
    }

    fun cellName(cell: Int): String = positionName(cell / board.width, cell % board.width)

    private fun digits(digits: List<Int>): JsonArray =
        if (isForFPuzzles) JsonArray(digits.map { JsonPrimitive(it) }) else jsonTexts(digits.map { board.digits[it - 1].toString() })

    private fun cellNames(cells: List<Int>) = jsonTexts(cells.map(::cellName))
    private fun positionName(row: Int, column: Int) = "R${row + 1}C${column + 1}"

    private fun one(vararg properties: Pair<String, JsonElement?>) = JsonArray(
        listOf(buildJsonObject { for ((name, value) in properties) if (value != null) put(name, value) })
    )

    companion object {
        const val NEWER_RULES = "newerRules"

        /** Rules that f-puzzles knows only with one cell each. */
        private val singleCellTypes = setOf(RuleType.ODD, RuleType.EVEN, RuleType.MINIMUM, RuleType.MAXIMUM)
    }
}
