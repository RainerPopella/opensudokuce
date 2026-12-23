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

package io.github.opensudokuce.game.state

import io.github.opensudokuce.game.io.cbor.CborException
import io.github.opensudokuce.game.io.cbor.CborReader
import io.github.opensudokuce.game.io.cbor.CborWriter

/** @property position how many of [records] are applied to the board; the rest can be redone */
data class HistoryData(val records: List<HistoryRecord>, val position: Int) {
    init {
        require(position in 0..records.size) { "Wrong position in the history" }
    }
}

/**
 * Stored form of a history, in CBOR: `[FORMAT_VERSION, position, record...]`.
 * - An action is `[1, focusCell or null, group...]`. A group is `[field, cell, old, new, cell, old, new...]`, where each
 *   cell is the distance from the previous one.
 * - A checkpoint is `[2]`.
 * - An unsettled action is like an action, but starts with 3.
 */
object HistoryCodec {
    const val FORMAT_VERSION = 1

    private const val RECORD_ACTION = 1
    private const val RECORD_CHECKPOINT = 2
    private const val RECORD_UNSETTLED_ACTION = 3

    /** Returns null for an empty history. */
    fun encode(history: HistoryData): ByteArray? {
        if (history.records.isEmpty()) return null
        val writer = CborWriter(1024)
        writer.writeArrayHeader(2 + history.records.size)
        writer.writeInt(FORMAT_VERSION)
        writer.writeInt(history.position)
        for (record in history.records) {
            when (record) {
                is HistoryAction -> writeAction(writer, record)
                is HistoryCheckpoint -> {
                    writer.writeArrayHeader(1)
                    writer.writeInt(RECORD_CHECKPOINT)
                }
            }
        }
        return writer.toByteArray()
    }

    private fun writeAction(writer: CborWriter, action: HistoryAction) {
        val groups = action.changes.groupBy { it.field }
        writer.writeArrayHeader(2 + groups.size)
        writer.writeInt(if (action.isUnsettled) RECORD_UNSETTLED_ACTION else RECORD_ACTION)
        if (action.focusCell == null) writer.writeNull() else writer.writeInt(action.focusCell)
        for ((field, changes) in groups) {
            writer.writeArrayHeader(1 + 3 * changes.size)
            writer.writeInt(field.id)
            var previousCell = 0
            for (change in changes) {
                writer.writeInt(change.cell - previousCell)
                writer.writeInt(change.old)
                writer.writeInt(change.new)
                previousCell = change.cell
            }
        }
    }

    /** Throws [IllegalArgumentException] if [bytes] are damaged or were written by a newer version of the app. */
    fun decode(bytes: ByteArray?, cellCount: Int, digitCount: Int): HistoryData {
        if (bytes == null) return HistoryData(emptyList(), 0)
        val reader = CborReader(bytes)
        val recordCount = reader.readArrayHeader() - 2
        if (recordCount < 0) throw CborException("Wrong history")
        if (reader.readInt() > FORMAT_VERSION) throw CborException("History from a newer version of the app")
        val position = reader.readInt()
        val records = List(recordCount) { readRecord(reader, cellCount, digitCount) }
        reader.requireEnd()
        return HistoryData(records, position)
    }

    private fun readRecord(reader: CborReader, cellCount: Int, digitCount: Int): HistoryRecord {
        val length = reader.readArrayHeader()
        val type = reader.readInt()
        if (type == RECORD_CHECKPOINT && length == 1) return HistoryCheckpoint
        val isUnsettled = type == RECORD_UNSETTLED_ACTION
        if (type != RECORD_ACTION && !isUnsettled || length < 2) throw CborException("Wrong record in the history")
        val focusCell = if (reader.readNull()) null else reader.readInt()
        if (focusCell != null && focusCell !in 0..<cellCount) throw CborException("Wrong cell in the history")
        val changes = ArrayList<CellChange>()
        repeat(length - 2) { readGroup(reader, cellCount, digitCount, changes) }
        return HistoryAction.of(focusCell, changes, isUnsettled)
    }

    private fun readGroup(reader: CborReader, cellCount: Int, digitCount: Int, changes: MutableList<CellChange>) {
        val length = reader.readArrayHeader()
        if (length < 1 || (length - 1) % 3 != 0) throw CborException("Wrong changes in the history")
        val field = CellField.fromId(reader.readInt()) ?: throw CborException("Unknown field in the history")
        val contents = 0..field.maxContent(digitCount)
        var cell = 0
        repeat((length - 1) / 3) {
            val distance = reader.readInt()
            val old = reader.readInt()
            val new = reader.readInt()
            if (distance !in 0..<cellCount - cell || old !in contents || new !in contents) {
                throw CborException("Wrong change in the history")
            }
            cell += distance
            changes.add(CellChange(field, cell, old, new))
        }
    }
}
