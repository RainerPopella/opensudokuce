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

package io.github.opensudokuce.ui.game

import io.kotest.matchers.shouldBe
import io.github.opensudokuce.game.CellMarks
import io.github.opensudokuce.game.SudokuBoard
import io.github.opensudokuce.game.SudokuGame
import io.github.opensudokuce.gui.settings.InputMethodMode
import io.github.opensudokuce.gui.settings.TapSafetyZone
import io.github.opensudokuce.gui.settings.TapSafetyZoneMode
import io.github.opensudokuce.ui.control.SudokuEditMode
import kotlin.test.BeforeTest
import kotlin.test.Test

class TapSafetyZoneResolverTest {

    // Row 0: (0,0) empty, (0,1)=5 and (0,2)=2 clues, (0,3) and (0,4) empty; row 1: (1,3)=9 clue, (1,4) empty
    private val puzzleString = "052006000160900004049803620400000800083201590001000002097305240200009056000100970"
    private lateinit var board: SudokuBoard

    @BeforeTest
    fun setUp() {
        board = SudokuBoard.deserialize(puzzleString, false).first
    }

    private fun resolve(
        row: Int,
        col: Int,
        x: Float,
        y: Float,
        mode: TapSafetyZoneMode = TapSafetyZoneMode.DEAD_ZONE,
        inputMethod: InputMethodMode = InputMethodMode.INSERT_ON_TAP,
        editMode: SudokuEditMode = SudokuEditMode.VALUE,
        armedDigit: Int = 3,
        isEraseArmed: Boolean = false,
        zone: TapSafetyZone = TapSafetyZone.LARGE,
    ) = resolveTapTarget(board, row, col, x, y, inputMethod, editMode, armedDigit, isEraseArmed, zone, mode)

    private fun mark(row: Int, col: Int, vararg digits: Int) {
        board.getCell(row, col).primaryMarks = CellMarks.fromIntArray(digits.toTypedArray())
    }

    @Test
    fun centreTapGoesToTappedCell() {
        resolve(0, 3, 0.5f, 0.5f) shouldBe TapTarget.Cell(0, 3)
    }

    @Test
    fun deadZoneIgnoresTapsAlongEveryInnerBorder() {
        resolve(0, 3, 0.9f, 0.5f) shouldBe TapTarget.Ignore // empty (0,4) on the right
        resolve(0, 3, 0.1f, 0.5f) shouldBe TapTarget.Ignore // clue (0,2) on the left
        resolve(0, 3, 0.5f, 0.9f) shouldBe TapTarget.Ignore // clue (1,3) below
    }

    @Test
    fun deadZoneIgnoresTapsOnClueMargins() {
        resolve(0, 1, 0.1f, 0.5f) shouldBe TapTarget.Ignore
        resolve(0, 1, 0.1f, 0.5f, armedDigit = 0) shouldBe TapTarget.Ignore
        resolve(0, 1, 0.5f, 0.5f) shouldBe TapTarget.Cell(0, 1)
    }

    @Test
    fun outerBoardEdgeIsNoMargin() {
        resolve(0, 3, 0.5f, 0.05f) shouldBe TapTarget.Cell(0, 3)
        resolve(0, 0, 0.05f, 0.05f) shouldBe TapTarget.Cell(0, 0)
    }

    @Test
    fun smallZoneIsNarrower() {
        resolve(0, 3, 0.85f, 0.5f, zone = TapSafetyZone.SMALL) shouldBe TapTarget.Cell(0, 3)
        resolve(0, 3, 0.95f, 0.5f, zone = TapSafetyZone.SMALL) shouldBe TapTarget.Ignore
    }

    @Test
    fun selectionOnlyTapsAndOtherInputMethodsAreNeverIgnored() {
        resolve(0, 3, 0.9f, 0.5f, armedDigit = 0) shouldBe TapTarget.Cell(0, 3)
        resolve(0, 3, 0.9f, 0.5f, inputMethod = InputMethodMode.CONTROL_PANEL) shouldBe TapTarget.Cell(0, 3)
        resolve(0, 3, 0.9f, 0.5f, inputMethod = InputMethodMode.POPUP_DIAL) shouldBe TapTarget.Cell(0, 3)
        resolve(0, 3, 0.99f, 0.5f, zone = TapSafetyZone.OFF) shouldBe TapTarget.Cell(0, 3)
    }

    @Test
    fun eraseArmedTapIsGuarded() {
        resolve(0, 3, 0.9f, 0.5f, armedDigit = 0, isEraseArmed = true) shouldBe TapTarget.Ignore
        resolve(0, 3, 0.9f, 0.5f, mode = TapSafetyZoneMode.SMART_ZONE, armedDigit = 0, isEraseArmed = true) shouldBe TapTarget.Ignore
    }

    @Test
    fun smartZoneEntersIntoTappedCellWithMark() {
        mark(0, 3, 3)
        mark(0, 4, 3)
        resolve(0, 3, 0.9f, 0.5f, mode = TapSafetyZoneMode.SMART_ZONE) shouldBe TapTarget.Cell(0, 3)
        resolve(0, 3, 0.9f, 0.9f, mode = TapSafetyZoneMode.SMART_ZONE) shouldBe TapTarget.Cell(0, 3) // corner
        resolve(0, 3, 0.9f, 0.5f) shouldBe TapTarget.Ignore // dead zone has no exceptions
    }

    @Test
    fun smartZoneEntersIntoNeighbourAcrossNearestBorderWithMark() {
        mark(0, 4, 3)
        resolve(0, 3, 0.9f, 0.5f, mode = TapSafetyZoneMode.SMART_ZONE) shouldBe TapTarget.Cell(0, 4)
        mark(0, 0, 3)
        resolve(0, 1, 0.1f, 0.5f, mode = TapSafetyZoneMode.SMART_ZONE) shouldBe TapTarget.Cell(0, 0) // from a clue
    }

    @Test
    fun smartZoneIgnoresWhenNoCellHasTheMark() {
        mark(0, 4, 4)
        resolve(0, 3, 0.9f, 0.5f, mode = TapSafetyZoneMode.SMART_ZONE) shouldBe TapTarget.Ignore
        resolve(0, 3, 0.1f, 0.5f, mode = TapSafetyZoneMode.SMART_ZONE) shouldBe TapTarget.Ignore // clue on the left
    }

    @Test
    fun smartZoneNeverRedirectsFromCorner() {
        mark(0, 4, 3)
        mark(1, 4, 3)
        resolve(0, 4, 0.5f, 0.5f, mode = TapSafetyZoneMode.SMART_ZONE) shouldBe TapTarget.Cell(0, 4)
        board.getCell(0, 4).primaryMarks = CellMarks(0)
        resolve(0, 3, 0.9f, 0.9f, mode = TapSafetyZoneMode.SMART_ZONE) shouldBe TapTarget.Ignore
    }

    @Test
    fun smartZoneOutsideValueEntryBehavesLikeDeadZone() {
        mark(0, 3, 3)
        resolve(0, 3, 0.9f, 0.5f, mode = TapSafetyZoneMode.SMART_ZONE, editMode = SudokuEditMode.CORNER_NOTE) shouldBe TapTarget.Ignore
        resolve(0, 3, 0.9f, 0.5f, mode = TapSafetyZoneMode.SMART_ZONE, editMode = SudokuEditMode.COLOR) shouldBe TapTarget.Ignore
    }

    @Test
    fun gameStateAppliesSafetyZone() {
        val gameState = SudokuGameState(SudokuGame(board), "Test")
        gameState.inputMethod = InputMethodMode.INSERT_ON_TAP
        gameState.tapSafetyZone = TapSafetyZone.LARGE
        gameState.tapSafetyZoneMode = TapSafetyZoneMode.SMART_ZONE
        gameState.onKeypadDigitClicked(3)

        gameState.onCellTapped(0, 3, 0.95f, 0.5f) shouldBe false
        board.getCell(0, 3).value shouldBe 0

        mark(0, 4, 3)
        gameState.onCellTapped(0, 3, 0.95f, 0.5f) shouldBe true
        board.getCell(0, 4).value shouldBe 3
        board.getCell(0, 3).value shouldBe 0
    }
}
