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

import io.github.opensudokuce.game.io.bitsFor
import io.github.opensudokuce.game.io.cbor.CborArray
import io.github.opensudokuce.game.io.cbor.CborBytes
import io.github.opensudokuce.game.io.cbor.CborException
import io.github.opensudokuce.game.io.cbor.CborInt
import io.github.opensudokuce.game.io.cbor.CborMap
import io.github.opensudokuce.game.io.cbor.CborNull
import io.github.opensudokuce.game.io.cbor.CborText
import io.github.opensudokuce.game.io.cbor.CborValue
import io.github.opensudokuce.game.io.cbor.compareBytes
import io.github.opensudokuce.game.io.packBits
import io.github.opensudokuce.game.io.unpackBits

/**
 * Stored form of a [PuzzleDefinition]: CBOR `[FORMAT_VERSION, {key: value}]`, empty parts left out.
 *
 * Never change the meaning of an existing key. New keys need a higher version, because older apps would drop them.
 */
object PuzzleDefinitionCodec {
    const val FORMAT_VERSION = 1

    private const val KEY_BOARD = 1
    private const val KEY_GIVENS = 2
    private const val KEY_GIVEN_MARKS = 3
    private const val KEY_RULES = 4
    private const val KEY_COSMETICS = 5
    private const val KEY_METADATA = 6

    private const val METADATA_AUTHORS = 1
    private const val METADATA_SOURCE = 2
    private const val METADATA_LICENSE = 3
    private const val METADATA_RULES_TEXT = 4
    private const val METADATA_RATINGS = 5
    private const val METADATA_EXTRAS = 6

    private const val UNKNOWN_RULE_ID = 0

    fun encode(definition: PuzzleDefinition): ByteArray {
        val parts = identityParts(definition, definition.rules.map(::encodeRule))
        if (definition.cosmetics.isNotEmpty()) {
            parts[KEY_COSMETICS] = CborArray(definition.cosmetics.map { CborArray(CborInt(it.type.id), it.content) })
        }
        if (definition.metadata != PuzzleMetadata()) parts[KEY_METADATA] = encodeMetadata(definition.metadata)
        return wrap(parts)
    }

    /** Throws [IllegalArgumentException] if [bytes] are damaged or were written by a newer version of the app. */
    fun decode(bytes: ByteArray): PuzzleDefinition {
        val (version, content) = CborValue.decode(bytes).items(2)
        if (version.int() > FORMAT_VERSION) fail("Definition from a newer version of the app")
        val parts = content.map()
        val board = decodeBoard(parts[KEY_BOARD] ?: fail("Definition without a board"))
        val digitCount = board.digits.length
        return PuzzleDefinition(
            board = board,
            givens = parts[KEY_GIVENS]?.let { unpackBits(it.bytes(), board.cellCount, bitsFor(digitCount)) }
                ?: List(board.cellCount) { 0 },
            givenMarks = parts[KEY_GIVEN_MARKS]?.let { unpackBits(it.bytes(), board.cellCount, digitCount) }.orEmpty(),
            rules = parts[KEY_RULES]?.items().orEmpty().map(::decodeRule),
            cosmetics = parts[KEY_COSMETICS]?.items().orEmpty().map { cosmetic ->
                val (type, properties) = cosmetic.items(2)
                Cosmetic(CosmeticType.entries.find { it.id == type.int() } ?: fail("Unknown shape"), properties.map())
            },
            metadata = parts[KEY_METADATA]?.let { decodeMetadata(it.map()) } ?: PuzzleMetadata()
        )
    }

    /**
     * The same bytes for two definitions exactly when they are the same puzzle: board, givens, given pencil marks and rules,
     * whatever the order of the rules. Name, shapes and metadata do not count.
     */
    fun identityBytes(definition: PuzzleDefinition): ByteArray {
        val rules = definition.rules
            .map { encodeRule(it.withSortedCells()) }
            .map { it to it.encode() }
            .sortedWith { a, b -> compareBytes(a.second, b.second) }
            .map { it.first }
        return wrap(identityParts(definition, rules))
    }

    /** Hash for finding the same puzzle quickly; null for puzzles with classic rules, which are found by their givens. */
    fun identityHash(definition: PuzzleDefinition): Long? =
        if (definition.hasClassicRules) null else fnv1a64(identityBytes(definition))

    private fun identityParts(definition: PuzzleDefinition, rules: List<CborValue>): MutableMap<Int, CborValue> {
        val parts = LinkedHashMap<Int, CborValue>()
        val digitCount = definition.board.digits.length
        parts[KEY_BOARD] = encodeBoard(definition.board)
        if (definition.givens.any { it != 0 }) {
            parts[KEY_GIVENS] = CborBytes(packBits(definition.givens, bitsFor(digitCount)))
        }
        if (definition.givenMarks.any { it != 0 }) {
            parts[KEY_GIVEN_MARKS] = CborBytes(packBits(definition.givenMarks, digitCount))
        }
        if (rules.isNotEmpty()) parts[KEY_RULES] = CborArray(rules)
        return parts
    }

    private fun wrap(parts: Map<Int, CborValue>): ByteArray = CborArray(CborInt(FORMAT_VERSION), intMap(parts)).encode()

    /** `[width, height]`, then the digits (null for the usual ones) and the regions plus one, each only if needed. */
    private fun encodeBoard(board: PuzzleBoard): CborValue {
        val items = mutableListOf<CborValue>(CborInt(board.width), CborInt(board.height))
        val hasUsualDigits = board.digits == PuzzleBoard.create(board.width, board.height).digits
        if (!hasUsualDigits || !board.hasStandardRegions) {
            items += if (hasUsualDigits) CborNull else CborText(board.digits)
        }
        if (!board.hasStandardRegions) items += CborBytes(ByteArray(board.cellCount) { (board.regions[it] + 1).toByte() })
        return CborArray(items)
    }

    private fun decodeBoard(value: CborValue): PuzzleBoard {
        val items = value.items()
        if (items.size !in 2..4) fail("Wrong board")
        return PuzzleBoard.create(
            width = items[0].int(),
            height = items[1].int(),
            digits = items.getOrNull(2)?.textOrNull(),
            regions = items.getOrNull(3)?.bytes()?.map { (it.toInt() and 0xFF) - 1 }
        )
    }

    private fun PuzzleRule.withSortedCells(): PuzzleRule = when (this) {
        is CellsRule if !type.isOrdered -> copy(cells = cells.sorted())
        is QuadrupleRule -> copy(cells = cells.sorted(), digits = digits.sorted())
        is NegativeRule -> copy(types = types.sortedBy { it.id })
        else -> this
    }

    private fun encodeRule(rule: PuzzleRule): CborArray = when (rule) {
        is FlagRule -> record(rule.type)
        is NegativeRule -> record(RuleType.NEGATIVE, intList(rule.types.map { it.id }))
        is CellsRule -> record(rule.type, intList(rule.cells), textOrNull(rule.value))
        is CloneRule -> record(RuleType.CLONE, intList(rule.cells), intList(rule.cloneCells))
        is QuadrupleRule -> record(RuleType.QUADRUPLE, intList(rule.cells), intList(rule.digits))
        is LinesRule -> record(rule.type, CborArray(rule.lines.map(::intList)), intList(rule.bulb), textOrNull(rule.value))
        is OutsideRule -> record(
            rule.type, CborInt(rule.row), CborInt(rule.column), CborText(rule.value),
            rule.direction?.let { CborInt(it.id) } ?: CborNull
        )
        is UnknownRule -> CborArray(CborInt(UNKNOWN_RULE_ID), CborText(rule.jsonName), rule.content)
        is NewerRule -> rule.record
    }

    /** Reads one rule as it is stored in a definition. */
    internal fun decodeRule(bytes: ByteArray): PuzzleRule = decodeRule(CborValue.decode(bytes))

    private fun decodeRule(value: CborValue): PuzzleRule {
        val record = value as? CborArray ?: fail("Wrong rule")
        val items = record.items
        fun item(index: Int) = items.getOrNull(index) ?: fail("Incomplete rule")
        val id = item(0).int()
        if (id == UNKNOWN_RULE_ID) return UnknownRule(item(1).text(), item(2))
        val type = RuleType.fromId(id) ?: return NewerRule(record)
        return when (type.shape) {
            RuleShape.FLAG -> FlagRule(type)
            RuleShape.NEGATIVE -> NegativeRule(item(1).ints().map { RuleType.fromId(it) ?: return NewerRule(record) })
            RuleShape.CELLS -> CellsRule(type, item(1).ints(), item(2).textOrNull())
            RuleShape.CLONE -> CloneRule(item(1).ints(), item(2).ints())
            RuleShape.QUADRUPLE -> QuadrupleRule(item(1).ints(), item(2).ints())
            RuleShape.LINES -> LinesRule(type, item(1).items().map { it.ints() }, item(2).ints(), item(3).textOrNull())
            RuleShape.OUTSIDE -> OutsideRule(
                type, item(1).int(), item(2).int(), item(3).text(),
                item(4).takeIf { it != CborNull }?.int()?.let { direction ->
                    DiagonalDirection.entries.find { it.id == direction } ?: fail("Unknown direction")
                }
            )
        }
    }

    private fun encodeMetadata(metadata: PuzzleMetadata): CborValue {
        val parts = LinkedHashMap<Int, CborValue>()
        if (metadata.authors.isNotEmpty()) {
            parts[METADATA_AUTHORS] = CborArray(metadata.authors.map { CborArray(CborText(it.name), textList(it.urls)) })
        }
        metadata.source?.let {
            parts[METADATA_SOURCE] = CborArray(CborText(it.type), textOrNull(it.title), textOrNull(it.url), textOrNull(it.date))
        }
        metadata.license?.let { parts[METADATA_LICENSE] = CborText(it) }
        metadata.rulesText?.let { parts[METADATA_RULES_TEXT] = CborText(it) }
        if (metadata.ratings.isNotEmpty()) {
            parts[METADATA_RATINGS] = CborArray(metadata.ratings.map { CborArray(CborText(it.system), CborText(it.value)) })
        }
        if (metadata.extras.isNotEmpty()) {
            parts[METADATA_EXTRAS] = CborMap(metadata.extras.mapKeys { CborText(it.key) })
        }
        return intMap(parts)
    }

    private fun decodeMetadata(parts: CborMap) = PuzzleMetadata(
        authors = parts[METADATA_AUTHORS]?.items().orEmpty().map { author ->
            val (name, urls) = author.items(2)
            PuzzleAuthor(name.text(), urls.items().map { it.text() })
        },
        source = parts[METADATA_SOURCE]?.let { source ->
            val (type, title, url, date) = source.items(4)
            PuzzleSource(type.text(), title.textOrNull(), url.textOrNull(), date.textOrNull())
        },
        license = parts[METADATA_LICENSE]?.text(),
        rulesText = parts[METADATA_RULES_TEXT]?.text(),
        ratings = parts[METADATA_RATINGS]?.items().orEmpty().map { rating ->
            val (system, value) = rating.items(2)
            PuzzleRatingInfo(system.text(), value.text())
        },
        extras = parts[METADATA_EXTRAS]?.map()?.entries.orEmpty().mapKeys { it.key.text() }
    )

    private fun fnv1a64(bytes: ByteArray): Long {
        var hash = 0xcbf29ce484222325UL
        for (byte in bytes) hash = (hash xor byte.toUByte().toULong()) * 0x100000001b3UL
        return hash.toLong()
    }

    private fun record(type: RuleType, vararg content: CborValue) = CborArray(listOf(CborInt(type.id)) + content)
    private fun intMap(parts: Map<Int, CborValue>) = CborMap(parts.mapKeys { CborInt(it.key) })
    private fun intList(values: List<Int>) = CborArray(values.map { CborInt(it) })
    private fun textList(values: List<String>) = CborArray(values.map { CborText(it) })
    private fun textOrNull(value: String?) = value?.let { CborText(it) } ?: CborNull

    private fun CborValue.items(): List<CborValue> = (this as? CborArray)?.items ?: fail("Expected an array")
    private fun CborValue.items(size: Int): List<CborValue> = items().also { if (it.size != size) fail("Expected $size items") }
    private fun CborValue.map(): CborMap = this as? CborMap ?: fail("Expected a map")
    private fun CborValue.bytes(): ByteArray = (this as? CborBytes)?.value ?: fail("Expected bytes")
    private fun CborValue.text(): String = (this as? CborText)?.value ?: fail("Expected text")
    private fun CborValue.textOrNull(): String? = if (this == CborNull) null else text()
    private fun CborValue.ints(): List<Int> = items().map { it.int() }
    private fun CborValue.int(): Int {
        val value = (this as? CborInt)?.value ?: fail("Expected a number")
        if (value < Int.MIN_VALUE || value > Int.MAX_VALUE) fail("Number out of range")
        return value.toInt()
    }

    private fun fail(message: String): Nothing = throw CborException(message)
}
