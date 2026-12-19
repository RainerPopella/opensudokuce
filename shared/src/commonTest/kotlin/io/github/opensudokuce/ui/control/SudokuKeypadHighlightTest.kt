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

package io.github.opensudokuce.ui.control

import io.kotest.matchers.shouldBe
import io.github.opensudokuce.game.CellMarks
import io.github.opensudokuce.game.SudokuBoard
import io.github.opensudokuce.gui.settings.InputMethodMode
import kotlin.test.Test

class SudokuKeypadHighlightTest {

    private fun createTestBoard(): SudokuBoard {
        val emptyPuzzle = "0".repeat(81)
        return SudokuBoard.fromString(emptyPuzzle, false)
    }

    @Test
    fun testPrimaryPencilMarksHighlightedInCornerNoteMode() {
        val board = createTestBoard()
        val cell = board.getCell(0, 0)
        cell.primaryMarks = CellMarks.fromIntArray(arrayOf(1, 4, 7))

        for (digit in 1..9) {
            val isHighlighted = isKeypadDigitHighlighted(
                digit = digit,
                inputMethod = InputMethodMode.CONTROL_PANEL,
                selectedCell = cell,
                editMode = SudokuEditMode.CORNER_NOTE
            )
            isHighlighted shouldBe (digit in listOf(1, 4, 7))
        }
    }

    @Test
    fun testSecondaryPencilMarksHighlightedInCenterNoteMode() {
        val board = createTestBoard()
        val cell = board.getCell(0, 0)
        cell.secondaryMarks = CellMarks.fromIntArray(arrayOf(2, 5, 8, 9))

        for (digit in 1..9) {
            val isHighlighted = isKeypadDigitHighlighted(
                digit = digit,
                inputMethod = InputMethodMode.CONTROL_PANEL,
                selectedCell = cell,
                editMode = SudokuEditMode.CENTER_NOTE
            )
            isHighlighted shouldBe (digit in listOf(2, 5, 8, 9))
        }
    }

    @Test
    fun testCellValueHighlightedInValueMode() {
        val board = createTestBoard()
        val cell = board.getCell(0, 0)
        cell.value = 5

        for (digit in 1..9) {
            val isHighlighted = isKeypadDigitHighlighted(
                digit = digit,
                inputMethod = InputMethodMode.CONTROL_PANEL,
                selectedCell = cell,
                editMode = SudokuEditMode.VALUE
            )
            isHighlighted shouldBe (digit == 5)
        }
    }

    @Test
    fun testEmptyCellHasNoHighlightInValueMode() {
        val board = createTestBoard()
        val cell = board.getCell(0, 0)
        cell.value = 0

        for (digit in 1..9) {
            val isHighlighted = isKeypadDigitHighlighted(
                digit = digit,
                inputMethod = InputMethodMode.CONTROL_PANEL,
                selectedCell = cell,
                editMode = SudokuEditMode.VALUE
            )
            isHighlighted shouldBe false
        }
    }

    @Test
    fun testControlPanelDoesNotHighlightMarksWhenInValueMode() {
        val board = createTestBoard()
        val cell = board.getCell(0, 0)
        cell.primaryMarks = CellMarks.fromIntArray(arrayOf(1, 4, 7))
        cell.value = 0

        for (digit in 1..9) {
            val isHighlighted = isKeypadDigitHighlighted(
                digit = digit,
                inputMethod = InputMethodMode.CONTROL_PANEL,
                selectedCell = cell,
                editMode = SudokuEditMode.VALUE
            )
            isHighlighted shouldBe false
        }
    }

    @Test
    fun testSelectedKeypadDigitOverridesInInsertOnTap() {
        val board = createTestBoard()
        val cell = board.getCell(0, 0)
        cell.primaryMarks = CellMarks.fromIntArray(arrayOf(1, 2))

        // When a keypad digit is armed (e.g. 6), only digit 6 is highlighted
        for (digit in 1..9) {
            val isHighlighted = isKeypadDigitHighlighted(
                digit = digit,
                inputMethod = InputMethodMode.INSERT_ON_TAP,
                selectedKeypadDigit = 6,
                selectedCell = cell,
                editMode = SudokuEditMode.CORNER_NOTE
            )
            isHighlighted shouldBe (digit == 6)
        }
    }

    @Test
    fun testInsertOnTapDoesNotHighlightCellMarksWhenNoDigitSelected() {
        val board = createTestBoard()
        val cell = board.getCell(0, 0)
        cell.primaryMarks = CellMarks.fromIntArray(arrayOf(1, 4, 7))
        cell.secondaryMarks = CellMarks.fromIntArray(arrayOf(2, 5, 8))

        // When switching to INSERT_ON_TAP, selectedKeypadDigit is 0.
        // It should NOT highlight any marks or values.
        for (digit in 1..9) {
            val isHighlightedCorner = isKeypadDigitHighlighted(
                digit = digit,
                inputMethod = InputMethodMode.INSERT_ON_TAP,
                selectedKeypadDigit = 0,
                selectedCell = cell,
                editMode = SudokuEditMode.CORNER_NOTE
            )
            isHighlightedCorner shouldBe false

            val isHighlightedCenter = isKeypadDigitHighlighted(
                digit = digit,
                inputMethod = InputMethodMode.INSERT_ON_TAP,
                selectedKeypadDigit = 0,
                selectedCell = cell,
                editMode = SudokuEditMode.CENTER_NOTE
            )
            isHighlightedCenter shouldBe false
        }
    }

    @Test
    fun testPopupDialOnlyHighlightsHighlightedValueNotMarks() {
        val board = createTestBoard()
        val cell = board.getCell(0, 0)
        cell.primaryMarks = CellMarks.fromIntArray(arrayOf(1, 4, 7))

        // In POPUP_DIAL mode, visual keypad below board only highlights the highlighted value, never marks
        for (digit in 1..9) {
            val isHighlightedWithTarget = isKeypadDigitHighlighted(
                digit = digit,
                inputMethod = InputMethodMode.POPUP_DIAL,
                selectedCell = cell,
                editMode = SudokuEditMode.CORNER_NOTE,
                highlightedDigit = 4
            )
            isHighlightedWithTarget shouldBe (digit == 4)

            val isHighlightedNoTarget = isKeypadDigitHighlighted(
                digit = digit,
                inputMethod = InputMethodMode.POPUP_DIAL,
                selectedCell = cell,
                editMode = SudokuEditMode.CORNER_NOTE,
                highlightedDigit = 0
            )
            isHighlightedNoTarget shouldBe false
        }
    }

    @Test
    fun testFallbackHighlightedDigitWhenNoCellSelected() {
        for (digit in 1..9) {
            val isHighlighted = isKeypadDigitHighlighted(
                digit = digit,
                inputMethod = InputMethodMode.CONTROL_PANEL,
                selectedCell = null,
                highlightedDigit = 3
            )
            isHighlighted shouldBe (digit == 3)
        }
    }

    @Test
    fun testControlPanelSelectedKeypadDigitHighlightsDigitWhenCellIsSelected() {
        val board = createTestBoard()
        val cell = board.getCell(0, 0)
        cell.primaryMarks = CellMarks.fromIntArray(arrayOf(1, 4, 8))

        // Long press on keypad digit 7 sets selectedKeypadDigit = 7.
        // Green background fill (isKeypadDigitSelected) should ONLY show pencil marks (1, 4, 8) of current cell.
        for (digit in 1..9) {
            val isSelected = isKeypadDigitSelected(
                digit = digit,
                inputMethod = InputMethodMode.CONTROL_PANEL,
                selectedCell = cell,
                editMode = SudokuEditMode.CORNER_NOTE,
                selectedKeypadDigit = 7
            )
            isSelected shouldBe (digit in listOf(1, 4, 8))
        }

        // Yellow border frame (isKeypadDigitBorderHighlighted) should show digit 7 (the long-pressed digit for board highlighting).
        for (digit in 1..9) {
            val isBorderHighlighted = isKeypadDigitBorderHighlighted(
                digit = digit,
                inputMethod = InputMethodMode.CONTROL_PANEL,
                selectedKeypadDigit = 7,
                highlightedDigit = 7
            )
            isBorderHighlighted shouldBe (digit == 7)
        }
    }

    @Test
    fun testInsertOnTapLongPressUpdatesBorderFrameToHighlightedDigit() {
        // Digit 3 is armed for insertion (selectedKeypadDigit = 3).
        // Digit 7 is long-pressed for board highlighting (highlightedDigit = 7).
        for (digit in 1..9) {
            val isSelected = isKeypadDigitSelected(
                digit = digit,
                inputMethod = InputMethodMode.INSERT_ON_TAP,
                selectedKeypadDigit = 3
            )
            // Green background fill shows digit 3 (armed digit for insertion)
            isSelected shouldBe (digit == 3)

            val isBorderHighlighted = isKeypadDigitBorderHighlighted(
                digit = digit,
                inputMethod = InputMethodMode.INSERT_ON_TAP,
                selectedKeypadDigit = 3,
                highlightedDigit = 7
            )
            // Yellow border frame shows digit 7 (the long-pressed highlighted digit)
            isBorderHighlighted shouldBe (digit == 7)
        }
    }
}
