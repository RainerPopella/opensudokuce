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

import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.github.opensudokuce.game.SudokuBoard
import io.github.opensudokuce.game.SudokuGame
import io.github.opensudokuce.game.nextstep.HintLevels
import io.github.opensudokuce.game.nextstep.NextStepStates
import io.github.opensudokuce.gui.settings.InputMethodMode
import io.github.opensudokuce.gui.settings.SameValueHighlightMode
import io.github.opensudokuce.gui.settings.WrongValueHighlightMode
import io.github.opensudokuce.ui.board.shouldHighlightAsInvalid
import kotlin.time.Duration.Companion.seconds
import io.github.opensudokuce.ui.control.SudokuEditMode
import kotlin.test.BeforeTest
import kotlin.test.Test

class SudokuGameStateTest {

    private lateinit var game: SudokuGame
    private lateinit var gameState: SudokuGameState

    // Puzzle with solution
    private val puzzleString = "052006000160900004049803620400000800083201590001000002097305240200009056000100970"

    @BeforeTest
    fun setUp() {
        val (board, _) = SudokuBoard.deserialize(puzzleString, false)
        game = SudokuGame(board)
        gameState = SudokuGameState(game, "Test Puzzle")
    }

    @Test
    fun testInitialState() {
        gameState.title shouldBe "Test Puzzle"
        gameState.selectedRow shouldBe -1
        gameState.selectedCol shouldBe -1
        gameState.selectedCell shouldBe null
        gameState.highlightedValue shouldBe 0
        gameState.editMode shouldBe SudokuEditMode.VALUE
        gameState.isPaused shouldBe false
        gameState.isCompleted shouldBe false
    }

    @Test
    fun testSelectCellUpdatesHighlightedValue() {
        // (0, 1) has value 5 (given)
        gameState.selectCell(0, 1)
        gameState.selectedRow shouldBe 0
        gameState.selectedCol shouldBe 1
        gameState.selectedCell.shouldNotBeNull()
        gameState.highlightedValue shouldBe 5

        // (0, 0) is empty (0)
        gameState.selectCell(0, 0)
        gameState.highlightedValue shouldBe 0
    }

    @Test
    fun testSelectCellDoesNotUpdateHighlightedValueWhenHighlightingIsDisabled() {
        gameState.sameValueHighlightMode = io.github.opensudokuce.gui.settings.SameValueHighlightMode.NONE

        // In CONTROL_PANEL mode:
        gameState.inputMethod = InputMethodMode.CONTROL_PANEL
        gameState.selectCell(0, 1) // Given cell with value 5
        gameState.highlightedValue shouldBe 0

        // Long press digit 7 manually
        gameState.onKeypadDigitLongClicked(7)
        gameState.highlightedKeypadDigit shouldBe 7
        gameState.highlightedValue shouldBe 7

        // Selecting a cell with value 5 does NOT change the highlighted digit 7
        gameState.selectCell(0, 1)
        gameState.highlightedKeypadDigit shouldBe 7
        gameState.highlightedValue shouldBe 7

        // Selecting an empty cell does NOT change the highlighted digit 7
        gameState.selectCell(0, 0)
        gameState.highlightedKeypadDigit shouldBe 7
        gameState.highlightedValue shouldBe 7

        // In INSERT_ON_TAP mode:
        gameState.inputMethod = InputMethodMode.INSERT_ON_TAP
        gameState.onKeypadDigitLongClicked(7) // Toggle off manual highlight
        gameState.highlightedValue shouldBe 0
        gameState.onCellClicked(0, 1) // Given cell with value 5
        gameState.highlightedValue shouldBe 0

        // In POPUP_DIAL mode:
        gameState.inputMethod = InputMethodMode.POPUP_DIAL
        gameState.onCellClicked(0, 1) // Given cell with value 5
        gameState.highlightedValue shouldBe 0
    }

    @Test
    fun testKeypadHighlightingDisabled() {
        gameState.onKeypadDigitLongClicked(7)
        gameState.highlightedValue shouldBe 7

        // Turning keypad highlighting off drops the long-press highlight and ignores further long-presses.
        gameState.isKeypadHighlightingEnabled = false
        gameState.highlightedKeypadDigit shouldBe 0
        gameState.onKeypadDigitLongClicked(3)
        gameState.highlightedKeypadDigit shouldBe 0
        gameState.highlightedValue shouldBe 0

        // Selecting a cell still highlights its value.
        gameState.selectCell(0, 1) // Given cell with value 5
        gameState.highlightedValue shouldBe 5

        // The armed "Insert on tap" digit still highlights the board (governed by Highlight Same Values).
        gameState.inputMethod = InputMethodMode.INSERT_ON_TAP
        gameState.onKeypadDigitClicked(4)
        gameState.selectedKeypadDigit shouldBe 4
        gameState.highlightedValue shouldBe 4
    }

    @Test
    fun testKeypadHighlightingWithBoardHighlightingDisabled() {
        gameState.sameValueHighlightMode = io.github.opensudokuce.gui.settings.SameValueHighlightMode.NONE

        // Long-press still highlights the board.
        gameState.onKeypadDigitLongClicked(7)
        gameState.highlightedValue shouldBe 7
        gameState.onKeypadDigitLongClicked(7)
        gameState.highlightedValue shouldBe 0

        // A short tap in Insert on tap only arms the digit; nothing is highlighted.
        gameState.inputMethod = InputMethodMode.INSERT_ON_TAP
        gameState.onKeypadDigitClicked(4)
        gameState.selectedKeypadDigit shouldBe 4
        gameState.highlightedValue shouldBe 0

        // Arming a digit keeps a long-press highlight made before.
        gameState.onKeypadDigitLongClicked(7)
        gameState.onKeypadDigitClicked(5)
        gameState.selectedKeypadDigit shouldBe 5
        gameState.highlightedValue shouldBe 7

        // In pop-up mode a short tap on the bottom keypad works like a long-press.
        gameState.cycleInputMethod(listOf(InputMethodMode.INSERT_ON_TAP, InputMethodMode.POPUP_DIAL))
        gameState.onKeypadDigitClicked(6)
        gameState.highlightedValue shouldBe 6
        gameState.onKeypadDigitLongClicked(6)
        gameState.highlightedValue shouldBe 0
    }

    @Test
    fun testInputDigitInValueMode() {
        // (0, 0) is editable
        gameState.selectCell(0, 0)
        gameState.editMode = SudokuEditMode.VALUE

        gameState.inputDigit(3)
        gameState.selectedCell?.value shouldBe 3
        gameState.canUndo shouldBe true
        gameState.highlightedValue shouldBe 3

        // Tapping the same digit again clears it (toggle behavior)
        gameState.inputDigit(3)
        gameState.selectedCell?.value shouldBe 0
    }

    @Test
    fun testCannotModifyGivenCell() {
        // (0, 1) is given (value 5)
        gameState.selectCell(0, 1)
        gameState.inputDigit(9)
        gameState.selectedCell?.value shouldBe 5
    }

    @Test
    fun testInputCornerNotes() {
        gameState.selectCell(0, 0)
        gameState.editMode = SudokuEditMode.CORNER_NOTE

        gameState.inputDigit(3)
        gameState.selectedCell?.primaryMarks?.hasNumber(3) shouldBe true

        // Toggle removes the mark
        gameState.inputDigit(3)
        gameState.selectedCell?.primaryMarks?.hasNumber(3) shouldBe false
    }

    @Test
    fun testInputCenterNotes() {
        gameState.selectCell(0, 0)
        gameState.editMode = SudokuEditMode.CENTER_NOTE

        gameState.inputDigit(7)
        gameState.selectedCell?.secondaryMarks?.hasNumber(7) shouldBe true

        // Toggle removes the mark
        gameState.inputDigit(7)
        gameState.selectedCell?.secondaryMarks?.hasNumber(7) shouldBe false
    }

    @Test
    fun testEraseAction() {
        gameState.selectCell(0, 0)
        gameState.inputDigit(4)
        gameState.selectedCell?.value shouldBe 4

        gameState.eraseSelectedCell()
        gameState.selectedCell?.value shouldBe 0
    }

    @Test
    fun testEraseOnlyAffectsCurrentlySelectedMode() {
        gameState.selectCell(0, 0)
        val cell = gameState.selectedCell!!

        // Set primary marks
        gameState.editMode = SudokuEditMode.CORNER_NOTE
        gameState.inputDigit(1)
        gameState.inputDigit(2)

        // Set secondary marks
        gameState.editMode = SudokuEditMode.CENTER_NOTE
        gameState.inputDigit(3)
        gameState.inputDigit(4)

        cell.primaryMarks.hasNumber(1) shouldBe true
        cell.primaryMarks.hasNumber(2) shouldBe true
        cell.secondaryMarks.hasNumber(3) shouldBe true
        cell.secondaryMarks.hasNumber(4) shouldBe true

        // Erasing in VALUE mode should NOT erase marks
        gameState.editMode = SudokuEditMode.VALUE
        gameState.eraseSelectedCell()
        cell.primaryMarks.hasNumber(1) shouldBe true
        cell.primaryMarks.hasNumber(2) shouldBe true
        cell.secondaryMarks.hasNumber(3) shouldBe true
        cell.secondaryMarks.hasNumber(4) shouldBe true

        // Erasing in CORNER_NOTE (primary marks) mode only erases primary marks
        gameState.editMode = SudokuEditMode.CORNER_NOTE
        gameState.eraseSelectedCell()
        cell.primaryMarks.isEmpty shouldBe true
        cell.secondaryMarks.hasNumber(3) shouldBe true
        cell.secondaryMarks.hasNumber(4) shouldBe true

        // Erasing in CENTER_NOTE (secondary marks) mode only erases secondary marks
        gameState.editMode = SudokuEditMode.CENTER_NOTE
        gameState.eraseSelectedCell()
        cell.primaryMarks.isEmpty shouldBe true
        cell.secondaryMarks.isEmpty shouldBe true
    }

    @Test
    fun testUndoAction() {
        gameState.selectCell(0, 0)
        gameState.inputDigit(8)
        gameState.selectedCell?.value shouldBe 8

        gameState.undo()
        gameState.selectedCell?.value shouldBe 0
    }

    private fun enter(row: Int, col: Int, digit: Int) {
        gameState.selectCell(row, col)
        gameState.inputDigit(digit)
    }

    @Test
    fun `redo makes the undone move again and selects its cell`() {
        gameState.canRedo shouldBe false
        enter(0, 0, 8)
        gameState.canRedo shouldBe false
        gameState.undo()
        gameState.canRedo shouldBe true
        gameState.selectCell(5, 5)
        var changes = 0
        gameState.onStateChanged = { changes++ }

        gameState.redo()

        game.board.getCell(0, 0).value shouldBe 8
        listOf(gameState.selectedRow, gameState.selectedCol) shouldBe listOf(0, 0)
        gameState.canRedo shouldBe false
        gameState.canUndo shouldBe true
        changes shouldBe 1
    }

    @Test
    fun `a new move drops the undone ones`() {
        enter(0, 0, 8)
        gameState.undo()
        enter(0, 3, 4)
        gameState.canRedo shouldBe false
        gameState.redo()
        game.board.getCell(0, 0).value shouldBe 0
    }

    @Test
    fun `moves undone to the checkpoint can be redone`() {
        enter(0, 0, 3)
        gameState.setCheckpoint()
        enter(0, 3, 1)
        enter(0, 4, 2)
        gameState.undoToCheckpoint()

        gameState.redo()
        game.board.getCell(0, 3).value shouldBe 1
        gameState.redo()
        game.board.getCell(0, 4).value shouldBe 2
        gameState.canRedo shouldBe false
        gameState.hasCheckpoint shouldBe true
    }

    @Test
    fun `a mistake undone by undo to before mistake can be redone without counting again`() {
        game.board.solutionCount
        enter(0, 0, if (game.board.getCell(0, 0).solution == 1) 2 else 1)
        gameState.mistakesCount shouldBe 1
        gameState.undoToBeforeMistake()
        gameState.hasMistakes shouldBe false

        gameState.redo()

        gameState.hasMistakes shouldBe true
        gameState.mistakesCount shouldBe 1
    }

    @Test
    fun `redoing the last move solves the puzzle`() {
        game.board.solutionCount
        val emptyCells = game.board.cells.flatMap { it.toList() }.filter { it.value == 0 }
        for (cell in emptyCells.dropLast(1)) game.setCellValue(cell, cell.solution, isManual = true)
        val last = emptyCells.last()
        game.setCellValue(last, last.solution, isManual = true)
        game.undo()
        game.state = SudokuGame.GAME_STATE_PLAYING
        gameState = SudokuGameState(game)
        gameState.isCompleted shouldBe false
        var solvedCount = 0
        game.onPuzzleSolvedListener = { solvedCount++ }

        gameState.redo()

        gameState.isCompleted shouldBe true
        game.state shouldBe SudokuGame.GAME_STATE_COMPLETED
        solvedCount shouldBe 1
    }

    @Test
    fun testHintSolvesCell() {
        // Find an empty cell
        val emptyCell = game.board.getCell(0, 0)
        emptyCell.value shouldBe 0

        gameState.solveSelectedCell()
        gameState.selectedRow shouldBe 0
        gameState.selectedCol shouldBe 0
        emptyCell.value shouldBe emptyCell.solution
        (emptyCell.value > 0) shouldBe true
    }

    @Test
    fun testDigitsPlacedCount() {
        val expectedInitial5s = puzzleString.count { it == '5' }
        val countBefore = gameState.digitsPlacedCount[5] ?: 0
        countBefore shouldBe expectedInitial5s

        // Place another 5 at (0, 0)
        gameState.selectCell(0, 0)
        gameState.inputDigit(5)

        gameState.digitsPlacedCount[5] shouldBe (countBefore + 1)
    }

    @Test
    fun testCheckpointSystem() {
        gameState.hasCheckpoint shouldBe false

        // Place a move and set checkpoint
        gameState.selectCell(0, 0)
        gameState.inputDigit(3)
        gameState.setCheckpoint()
        gameState.hasCheckpoint shouldBe true

        // Place two more moves
        gameState.selectCell(0, 3)
        gameState.inputDigit(1)
        gameState.selectCell(0, 4)
        gameState.inputDigit(2)

        // Undo to checkpoint should rewind the two moves made after checkpoint
        gameState.undoToCheckpoint()
        game.board.getCell(0, 4).value shouldBe 0
        game.board.getCell(0, 3).value shouldBe 0
        game.board.getCell(0, 0).value shouldBe 3
    }

    @Test
    fun testAutoFillMarksAndClear() {
        val emptyCell = game.board.getCell(0, 0)
        emptyCell.primaryMarks.isEmpty shouldBe true

        gameState.fillInValidMarks()
        emptyCell.primaryMarks.isEmpty shouldBe false

        gameState.clearAllMarks()
        emptyCell.primaryMarks.isEmpty shouldBe true

        gameState.fillInAllMarks()
        (1..9).forEach { digit ->
            emptyCell.primaryMarks.hasNumber(digit) shouldBe true
        }

        gameState.clearPrimaryMarks()
        emptyCell.primaryMarks.isEmpty shouldBe true
    }

    @Test
    fun testGivensAndFilledCellsCounts() {
        val expectedGivens = puzzleString.count { it != '0' }
        gameState.givensCount shouldBe expectedGivens
        gameState.filledCellsCount shouldBe expectedGivens
        gameState.inputtedCellsCount shouldBe 0

        gameState.selectCell(0, 0)
        gameState.inputDigit(3)
        gameState.filledCellsCount shouldBe (expectedGivens + 1)
        gameState.inputtedCellsCount shouldBe 1
        gameState.givensCount shouldBe expectedGivens
    }

    @Test
    fun testProgressPercentAndSuidGeneration() {
        val givens = gameState.givensCount
        val totalToFill = 81 - givens
        val initialInputted = gameState.inputtedCellsCount
        val initialPercent = if (totalToFill > 0) ((initialInputted * 100) / totalToFill).coerceIn(0, 100) else 0
        initialPercent shouldBe 0

        gameState.selectCell(0, 0)
        gameState.inputDigit(3)
        val afterInputted = gameState.inputtedCellsCount
        val afterPercent = if (totalToFill > 0) ((afterInputted * 100) / totalToFill).coerceIn(0, 100) else 0
        afterPercent shouldBe ((1 * 100) / totalToFill)

        // SUID generation test
        val suid = io.github.opensudokuce.game.suid.SuidGenerator3F().encode(gameState.game.board)
        suid.isNotEmpty() shouldBe true
        (suid.length in 20..40) shouldBe true
    }

    @Test
    fun testSolveEntirePuzzle() {
        gameState.isCompleted shouldBe false
        gameState.solvePuzzle()
        gameState.isCompleted shouldBe true
        game.board.isSolved shouldBe true
    }

    @Test
    fun testCycleInputMethod() {
        var notifiedMethod: io.github.opensudokuce.gui.settings.InputMethodMode? = null
        gameState.onInputMethodChanged = { notifiedMethod = it }
        gameState.inputMethod shouldBe io.github.opensudokuce.gui.settings.InputMethodMode.CONTROL_PANEL
        gameState.cycleInputMethod() shouldBe io.github.opensudokuce.gui.settings.InputMethodMode.INSERT_ON_TAP
        notifiedMethod shouldBe io.github.opensudokuce.gui.settings.InputMethodMode.INSERT_ON_TAP
        gameState.cycleInputMethod() shouldBe io.github.opensudokuce.gui.settings.InputMethodMode.POPUP_DIAL
        notifiedMethod shouldBe io.github.opensudokuce.gui.settings.InputMethodMode.POPUP_DIAL
        gameState.cycleInputMethod() shouldBe io.github.opensudokuce.gui.settings.InputMethodMode.CONTROL_PANEL
        notifiedMethod shouldBe io.github.opensudokuce.gui.settings.InputMethodMode.CONTROL_PANEL
    }

    @Test
    fun testInsertOnTapStampingAndBidirectionalSelection() {
        gameState.inputMethod = io.github.opensudokuce.gui.settings.InputMethodMode.INSERT_ON_TAP
        gameState.selectedKeypadDigit shouldBe 0

        // Select digit 7 on keypad
        gameState.onKeypadDigitClicked(7)
        gameState.selectedKeypadDigit shouldBe 7
        gameState.highlightedValue shouldBe 7

        // Tapping editable cell stamps the selected digit
        gameState.onCellClicked(0, 0)
        game.board.getCell(0, 0).value shouldBe 7

        // Tapping the same cell again toggles/clears it
        gameState.onCellClicked(0, 0)
        game.board.getCell(0, 0).value shouldBe 0

        // Bidirectional selection: tapping a given cell (0, 1 has value 5) selects 5
        gameState.onCellClicked(0, 1)
        gameState.selectedKeypadDigit shouldBe 5
        gameState.highlightedValue shouldBe 5

        // Toggle keypad digit selection off
        gameState.onKeypadDigitClicked(5)
        gameState.selectedKeypadDigit shouldBe 0
        gameState.highlightedValue shouldBe 0

        // Tapping given cell (0, 1) again toggles selection off
        gameState.onCellClicked(0, 1)
        gameState.selectedKeypadDigit shouldBe 5
        gameState.highlightedValue shouldBe 5
        gameState.onCellClicked(0, 1)
        gameState.selectedKeypadDigit shouldBe 0
        gameState.highlightedValue shouldBe 0
    }

    @Test
    fun testInsertOnTapCornerNotes() {
        gameState.inputMethod = io.github.opensudokuce.gui.settings.InputMethodMode.INSERT_ON_TAP
        gameState.editMode = SudokuEditMode.CORNER_NOTE
        gameState.onKeypadDigitClicked(4)

        // Stamp corner note
        gameState.onCellClicked(0, 0)
        game.board.getCell(0, 0).primaryMarks.hasNumber(4) shouldBe true

        // Toggle corner note off
        gameState.onCellClicked(0, 0)
        game.board.getCell(0, 0).primaryMarks.hasNumber(4) shouldBe false
    }

    @Test
    fun testPopupDialTrigger() {
        gameState.inputMethod = io.github.opensudokuce.gui.settings.InputMethodMode.POPUP_DIAL
        gameState.showPopupDial shouldBe false

        // Given cell does not trigger popup, but highlights its digit
        gameState.onCellClicked(0, 1)
        gameState.showPopupDial shouldBe false
        gameState.highlightedValue shouldBe 5
        gameState.selectedKeypadDigit shouldBe 5

        // Tapping same given cell again toggles highlight off
        gameState.onCellClicked(0, 1)
        gameState.selectedKeypadDigit shouldBe 0
        gameState.highlightedValue shouldBe 0

        // Editable cell triggers popup
        gameState.onCellClicked(0, 0)
        gameState.showPopupDial shouldBe true
    }

    private fun usePopupDialOnEmptyCell() {
        gameState.inputMethod = InputMethodMode.POPUP_DIAL
        gameState.onCellClicked(0, 0)
        gameState.highlightedValue shouldBe 0
    }

    @Test
    fun `in pop-up mode the highlight follows the value changed in the dial`() {
        usePopupDialOnEmptyCell()
        gameState.inputDigit(3)
        gameState.highlightedValue shouldBe 3

        // Asks before a value is replaced; until then nothing changes.
        gameState.inputDigit(7)
        gameState.highlightedValue shouldBe 3
        gameState.confirmOverwrite()
        game.board.getCell(0, 0).value shouldBe 7
        gameState.highlightedValue shouldBe 7

        gameState.eraseSelectedCell()
        gameState.highlightedValue shouldBe 0
    }

    @Test
    fun `in pop-up mode tapping a filled cell highlights its value and never turns it off`() {
        usePopupDialOnEmptyCell()
        gameState.inputDigit(3)
        gameState.onKeypadDigitClicked(8)
        gameState.highlightedValue shouldBe 8
        repeat(2) {
            gameState.onCellClicked(0, 0)
            gameState.highlightedValue shouldBe 3
        }
    }

    @Test
    fun `in pop-up mode the highlight follows the cell changed by undo and redo`() {
        usePopupDialOnEmptyCell()
        gameState.inputDigit(3)
        gameState.eraseSelectedCell()
        gameState.onKeypadDigitClicked(8)

        gameState.undo()
        gameState.highlightedValue shouldBe 3
        gameState.undo()
        gameState.highlightedValue shouldBe 0
        gameState.redo()
        gameState.highlightedValue shouldBe 3
        gameState.redo()
        gameState.highlightedValue shouldBe 0
    }

    @Test
    fun `in pop-up mode the highlight follows undo to checkpoint`() {
        usePopupDialOnEmptyCell()
        gameState.inputDigit(3)
        gameState.setCheckpoint()
        gameState.onCellClicked(0, 3)
        gameState.inputDigit(1)
        gameState.highlightedValue shouldBe 1

        gameState.undoToCheckpoint()
        gameState.selectedCell shouldBe game.board.getCell(0, 0)
        gameState.highlightedValue shouldBe 3
    }

    @Test
    fun `in pop-up mode the highlight ends when undo to before mistake leaves no move`() {
        game.board.solutionCount
        usePopupDialOnEmptyCell()
        val wrong = if (game.board.getCell(0, 0).solution == 1) 2 else 1
        gameState.inputDigit(wrong)
        gameState.highlightedValue shouldBe wrong

        gameState.undoToBeforeMistake()
        game.board.getCell(0, 0).value shouldBe 0
        gameState.highlightedValue shouldBe 0
    }

    @Test
    fun `in pop-up mode undo and redo keep the highlighted digit when board highlighting is off`() {
        usePopupDialOnEmptyCell()
        gameState.inputDigit(3)
        gameState.sameValueHighlightMode = SameValueHighlightMode.NONE
        gameState.onKeypadDigitClicked(8)
        gameState.undo()
        gameState.highlightedValue shouldBe 8
        gameState.redo()
        gameState.highlightedValue shouldBe 8
    }

    @Test
    fun `undo and redo keep the armed digit in insert on tap mode`() {
        gameState.inputMethod = InputMethodMode.INSERT_ON_TAP
        gameState.onKeypadDigitClicked(3)
        gameState.onCellClicked(0, 0)
        gameState.onKeypadDigitClicked(8)
        gameState.undo()
        gameState.selectedKeypadDigit shouldBe 8
        gameState.redo()
        gameState.selectedKeypadDigit shouldBe 8
    }

    @Test
    fun testTogglingKeypadDigitOffDisablesHighlightedValueEvenWhenCellHasValue() {
        // Set cell (0, 0) value to 1 and select it
        game.board.getCell(0, 0).value = 1
        gameState.selectCell(0, 0)

        // In INSERT_ON_TAP:
        gameState.inputMethod = io.github.opensudokuce.gui.settings.InputMethodMode.INSERT_ON_TAP
        gameState.selectedKeypadDigit shouldBe 0
        gameState.highlightedValue shouldBe 0 // Should NOT fall back to 1

        gameState.onKeypadDigitClicked(5)
        gameState.selectedKeypadDigit shouldBe 5
        gameState.highlightedValue shouldBe 5

        gameState.onKeypadDigitClicked(5)
        gameState.selectedKeypadDigit shouldBe 0
        gameState.highlightedValue shouldBe 0 // Unselecting 5 should disable highlighting, NOT highlight 1!

        // In POPUP_DIAL:
        gameState.inputMethod = io.github.opensudokuce.gui.settings.InputMethodMode.POPUP_DIAL
        gameState.selectedKeypadDigit shouldBe 0
        gameState.highlightedValue shouldBe 0 // Should NOT fall back to 1

        gameState.onKeypadDigitClicked(4)
        gameState.selectedKeypadDigit shouldBe 4
        gameState.highlightedValue shouldBe 4

        gameState.onKeypadDigitClicked(4)
        gameState.selectedKeypadDigit shouldBe 0
        gameState.highlightedValue shouldBe 0 // Unselecting 4 should disable highlighting, NOT highlight 1!
    }

    @Test
    fun testPopupModeKeypadHighlightsDigitWithoutInserting() {
        gameState.inputMethod = io.github.opensudokuce.gui.settings.InputMethodMode.POPUP_DIAL
        // Select an editable cell (0, 0)
        gameState.selectCell(0, 0)
        game.board.getCell(0, 0).value shouldBe 0

        // Tap digit 6 on visual keyboard
        gameState.onKeypadDigitClicked(6)

        // Digit 6 should NOT be inserted into cell (0, 0)
        game.board.getCell(0, 0).value shouldBe 0

        // But digit 6 should be highlighted
        gameState.selectedKeypadDigit shouldBe 6
        gameState.highlightedValue shouldBe 6

        // Tapping digit 6 again on visual keyboard toggles highlight off
        gameState.onKeypadDigitClicked(6)
        gameState.selectedKeypadDigit shouldBe 0
        gameState.highlightedValue shouldBe 0
        game.board.getCell(0, 0).value shouldBe 0

        // Tapping digit 8 highlights 8
        gameState.onKeypadDigitClicked(8)
        gameState.selectedKeypadDigit shouldBe 8
        gameState.highlightedValue shouldBe 8
        game.board.getCell(0, 0).value shouldBe 0

        // Now verify Select on Tap mode (CONTROL_PANEL / Cell-First):
        gameState.inputMethod = io.github.opensudokuce.gui.settings.InputMethodMode.CONTROL_PANEL
        gameState.selectCell(0, 0)
        // In Cell-First mode, tapping digit 3 on visual keyboard DOES insert the digit
        gameState.onKeypadDigitClicked(3)
        game.board.getCell(0, 0).value shouldBe 3
    }

    @Test
    fun testProgressiveHintLevelsAndUsage() {
        // Initially hint usage is 0
        (game.hintUsage ?: 0) shouldBe 0
        gameState.hintUsageCount shouldBe 0

        // Level 1: Nudge
        val hint1 = gameState.findNextStepHint(io.github.opensudokuce.game.nextstep.HintLevels.LEVEL1)
        if (hint1.nextStepState == io.github.opensudokuce.game.nextstep.NextStepStates.STEP_FOUND) {
            game.hintUsage shouldBe 1
            gameState.hintUsageCount shouldBe 1
            // Stepping to Level 2 for the same deduction increases by delta (2 - 1 = 1) -> 2
            val hint2 = gameState.findNextStepHint(io.github.opensudokuce.game.nextstep.HintLevels.LEVEL2)
            game.hintUsage shouldBe 2
            gameState.hintUsageCount shouldBe 2

            // Stepping to Level 4 (delta 8 - 2 = 6) -> 8
            val hint4 = gameState.findNextStepHint(io.github.opensudokuce.game.nextstep.HintLevels.LEVEL4)
            game.hintUsage shouldBe 8
            gameState.hintUsageCount shouldBe 8

            // Applying next step clears highlights and adds 1 token (since all detail levels revealed: 8 + 1 = 9)
            gameState.applyNextStep(hint4)
            game.hintUsage shouldBe 9
            gameState.hintUsageCount shouldBe 9
            var hasHighlight = false
            for (r in 0..8) {
                for (c in 0..8) {
                    if (game.board.getCell(r, c).hintHighlight != io.github.opensudokuce.game.HintHighlight.NONE) {
                        hasHighlight = true
                    }
                }
            }
            hasHighlight shouldBe false
        }
    }

    @Test
    fun testApplyNextStepFromLevel1ChargesAllLevelsPlusOneToken() {
        val hint1 = gameState.findNextStepHint(HintLevels.LEVEL1)
        if (hint1.nextStepState == NextStepStates.STEP_FOUND) {
            game.hintUsage shouldBe 1
            gameState.hintUsageCount shouldBe 1

            // Applying step without revealing further levels should charge remaining levels (8 - 1 = 7) plus 1 = 8 -> total 9
            gameState.applyNextStep(hint1)
            game.hintUsage shouldBe 9
            gameState.hintUsageCount shouldBe 9
        }
    }

    @Test
    fun testApplyNextStepFromLevel2ChargesAllLevelsPlusOneToken() {
        val hint2 = gameState.findNextStepHint(HintLevels.LEVEL2)
        if (hint2.nextStepState == NextStepStates.STEP_FOUND) {
            game.hintUsage shouldBe 2
            gameState.hintUsageCount shouldBe 2

            // Applying step should charge remaining levels (8 - 2 = 6) plus 1 = 7 -> total 9
            gameState.applyNextStep(hint2)
            game.hintUsage shouldBe 9
            gameState.hintUsageCount shouldBe 9
        }
    }

    @Test
    fun testApplyNextStepFromLevel3ChargesAllLevelsPlusOneToken() {
        val hint3 = gameState.findNextStepHint(HintLevels.LEVEL3)
        if (hint3.nextStepState == NextStepStates.STEP_FOUND) {
            game.hintUsage shouldBe 4
            gameState.hintUsageCount shouldBe 4

            // Applying step should charge remaining levels (8 - 4 = 4) plus 1 = 5 -> total 9
            gameState.applyNextStep(hint3)
            game.hintUsage shouldBe 9
            gameState.hintUsageCount shouldBe 9
        }
    }

    @Test
    fun testApplyNextStepFromLevel4ChargesOnlyOneAdditionalToken() {
        gameState.findNextStepHint(HintLevels.LEVEL1)
        gameState.findNextStepHint(HintLevels.LEVEL2)
        gameState.findNextStepHint(HintLevels.LEVEL3)
        val hint4 = gameState.findNextStepHint(HintLevels.LEVEL4)
        if (hint4.nextStepState == NextStepStates.STEP_FOUND) {
            game.hintUsage shouldBe 8
            gameState.hintUsageCount shouldBe 8

            // Since all levels were already revealed, applying adds only 1 more token -> total 9
            gameState.applyNextStep(hint4)
            game.hintUsage shouldBe 9
            gameState.hintUsageCount shouldBe 9
        }
    }

    @Test
    fun testApplyNextStepWithoutPriorHintChargesAllLevelsPlusOneToken() {
        val (board, _) = SudokuBoard.deserialize(puzzleString, false)
        val freshGame = SudokuGame(board)
        val freshGameState = SudokuGameState(freshGame, "Fresh Puzzle")

        val hint = freshGameState.findNextStepHint(HintLevels.LEVEL1)
        if (hint.nextStepState == NextStepStates.STEP_FOUND) {
            // Suppose a new game state applies this hint directly without prior hint session
            val testGame = SudokuGame(board)
            val testGameState = SudokuGameState(testGame, "Test Direct Apply")
            (testGame.hintUsage ?: 0) shouldBe 0

            testGameState.applyNextStep(hint)
            testGame.hintUsage shouldBe 9
            testGameState.hintUsageCount shouldBe 9
        }
    }

    @Test
    fun testApplyNextStepSelectsLastModifiedCell() {
        val (board, _) = SudokuBoard.deserialize(puzzleString, false)
        val testGame = SudokuGame(board)
        val testGameState = SudokuGameState(testGame, "Test Selection")
        testGameState.selectedRow = 0
        testGameState.selectedCol = 0

        val cell1 = board.getCell(2, 3)
        val cell2 = board.getCell(5, 7)
        cell1.primaryMarks = io.github.opensudokuce.game.CellMarks.fromIntArray(arrayOf(1, 2, 3))
        cell2.primaryMarks = io.github.opensudokuce.game.CellMarks.fromIntArray(arrayOf(2, 4))

        // Multiple cells modified by candidate removal: last cell (5, 7) selected
        val step1 = object : io.github.opensudokuce.game.nextstep.NextStep(io.github.opensudokuce.game.nextstep.DefaultStringResolver) {
            override fun search(): Boolean = true
        }
        step1.nextStepActionRemoveCandidates[2] = mutableListOf(cell1, cell2)
        testGameState.applyNextStep(step1)
        testGameState.selectedRow shouldBe 5
        testGameState.selectedCol shouldBe 7

        // Single cell modified by set-value: cell (2, 3) selected
        val step2 = object : io.github.opensudokuce.game.nextstep.NextStep(io.github.opensudokuce.game.nextstep.DefaultStringResolver) {
            override fun search(): Boolean = true
        }
        step2.nextStepActionSetValues[1] = mutableListOf(cell1)
        testGameState.applyNextStep(step2)
        testGameState.selectedRow shouldBe 2
        testGameState.selectedCol shouldBe 3
    }

    @Test
    fun testReopeningHintWithoutMovePreservesLevelAndUsage() {
        val defaultLevel = HintLevels.LEVEL1
        gameState.getActiveHintLevel(defaultLevel) shouldBe defaultLevel

        // First hint at Level 1
        val hint1 = gameState.findNextStepHint(HintLevels.LEVEL1)
        if (hint1.nextStepState == NextStepStates.STEP_FOUND) {
            game.hintUsage shouldBe 1
            gameState.getActiveHintLevel(defaultLevel) shouldBe HintLevels.LEVEL1

            // Reveal to Level 2: usage increases by (2 - 1) = 1 -> 2
            val hint2 = gameState.findNextStepHint(HintLevels.LEVEL2)
            game.hintUsage shouldBe 2
            gameState.getActiveHintLevel(defaultLevel) shouldBe HintLevels.LEVEL2

            // Reveal to Level 3: usage increases by (4 - 2) = 2 -> 4
            val hint3 = gameState.findNextStepHint(HintLevels.LEVEL3)
            game.hintUsage shouldBe 4
            gameState.getActiveHintLevel(defaultLevel) shouldBe HintLevels.LEVEL3

            // Now simulate user closing the hint dialog and opening it again WITHOUT making any move
            val activeLevel = gameState.getActiveHintLevel(defaultLevel)
            activeLevel shouldBe HintLevels.LEVEL3
            val reopenedHint = gameState.findNextStepHint(activeLevel)
            // Usage should stay exactly the same (4)
            game.hintUsage shouldBe 4
            gameState.getActiveHintLevel(defaultLevel) shouldBe HintLevels.LEVEL3
            reopenedHint.getNextStepSignature() shouldBe hint3.getNextStepSignature()

            // If user reveals from Level 3 to Level 4: usage increases by (8 - 4) = 4 -> 8
            val hint4 = gameState.findNextStepHint(HintLevels.LEVEL4)
            game.hintUsage shouldBe 8
            gameState.getActiveHintLevel(defaultLevel) shouldBe HintLevels.LEVEL4

            // Reopening again without move still charges 0 and stays at Level 4
            val reopenedLevel4 = gameState.findNextStepHint(gameState.getActiveHintLevel(defaultLevel))
            game.hintUsage shouldBe 8
            gameState.getActiveHintLevel(defaultLevel) shouldBe HintLevels.LEVEL4
        }
    }

    @Test
    fun testReopeningHintAfterAppReopenWithoutMovePreservesLevelAndUsage() {
        val defaultLevel = HintLevels.LEVEL1
        val hint1 = gameState.findNextStepHint(HintLevels.LEVEL1)
        if (hint1.nextStepState == NextStepStates.STEP_FOUND) {
            val hint2 = gameState.findNextStepHint(HintLevels.LEVEL2)
            game.hintUsage shouldBe 2
            val snapshot = gameState.lastHintBoardSnapshot
            val signature = gameState.lastHintSignature

            // Simulate app close and reopen: construct new SudokuGameState with persisted state
            val restoredGameState = SudokuGameState(
                game = game,
                title = "Restored Puzzle",
                folderName = "Default",
                initialInputMethod = InputMethodMode.CONTROL_PANEL,
                initialHintLevel = HintLevels.LEVEL2,
                initialHintSignature = signature,
                initialHintBoardSnapshot = snapshot
            )

            // Since board is identical (no move was made), active hint level should be LEVEL2
            restoredGameState.getActiveHintLevel(defaultLevel) shouldBe HintLevels.LEVEL2
            val hintRestored = restoredGameState.findNextStepHint(HintLevels.LEVEL2)
            // Usage should remain unchanged at 2
            game.hintUsage shouldBe 2
            restoredGameState.getActiveHintLevel(defaultLevel) shouldBe HintLevels.LEVEL2

            // Revealing more details in the reopened session only charges delta (4 - 2 = 2) -> 4
            val hintLevel3 = restoredGameState.findNextStepHint(HintLevels.LEVEL3)
            game.hintUsage shouldBe 4
            restoredGameState.getActiveHintLevel(defaultLevel) shouldBe HintLevels.LEVEL3
        }
    }

    @Test
    fun testMoveInvalidatesHintSessionAndResetsToDefaultLevel() {
        val defaultLevel = HintLevels.LEVEL1
        val hint1 = gameState.findNextStepHint(HintLevels.LEVEL1)
        if (hint1.nextStepState == NextStepStates.STEP_FOUND) {
            gameState.findNextStepHint(HintLevels.LEVEL3)
            game.hintUsage shouldBe 4
            gameState.getActiveHintLevel(defaultLevel) shouldBe HintLevels.LEVEL3

            // Make a move on the board (e.g. toggle a pencil mark)
            gameState.selectCell(0, 0)
            gameState.editMode = SudokuEditMode.CORNER_NOTE
            gameState.inputDigit(1)

            // Move was made, so active hint level must reset to defaultLevel
            gameState.getActiveHintLevel(defaultLevel) shouldBe defaultLevel

            // Next hint calculation is charged as a fresh hint request (+1 token)
            gameState.findNextStepHint(defaultLevel)
            game.hintUsage shouldBe 5
            gameState.getActiveHintLevel(defaultLevel) shouldBe defaultLevel
        }
    }

    @Test
    fun testBoardMismatchDoesNotRestorePersistedHint() {
        val defaultLevel = HintLevels.LEVEL1
        val hint = gameState.findNextStepHint(HintLevels.LEVEL2)
        if (hint.nextStepState == NextStepStates.STEP_FOUND) {
            // Suppose persisted snapshot belongs to a different board state
            val mismatchedGameState = SudokuGameState(
                game = game,
                title = "Mismatched Puzzle",
                folderName = "Default",
                initialHintLevel = HintLevels.LEVEL2,
                initialHintSignature = gameState.lastHintSignature,
                initialHintBoardSnapshot = "mismatched_snapshot_different_board"
            )

            // Should not restore hint session because board snapshot doesn't match
            mismatchedGameState.getActiveHintLevel(defaultLevel) shouldBe defaultLevel
        }
    }

    @Test
    fun testCellColoring() {
        gameState.selectCell(0, 0)
        gameState.setCellColor(3)
        gameState.selectedCell?.color shouldBe 3

        // Tapping same color toggles it back to 0
        gameState.setCellColor(3)
        gameState.selectedCell?.color shouldBe 0

        // Cannot color given cell
        gameState.selectCell(0, 1) // given cell (value 5)
        gameState.setCellColor(2)
        gameState.selectedCell?.color shouldBe 0

        // Color input mode via inputDigit
        gameState.selectCell(0, 0)
        gameState.editMode = SudokuEditMode.COLOR
        gameState.inputDigit(5)
        gameState.selectedCell?.color shouldBe 5

        // Erase in COLOR mode clears color
        gameState.eraseSelectedCell()
        gameState.selectedCell?.color shouldBe 0

        // Undo restores previous color
        gameState.undo()
        gameState.selectedCell?.color shouldBe 5
    }

    @Test
    fun testHintHighlightsPersistUntilAction() {
        val hint = gameState.findNextStepHint(io.github.opensudokuce.game.nextstep.HintLevels.LEVEL2)
        if (hint.nextStepState == io.github.opensudokuce.game.nextstep.NextStepStates.STEP_FOUND) {
            var hasHighlight = (0..8).any { r -> (0..8).any { c -> game.board.getCell(r, c).hintHighlight != io.github.opensudokuce.game.HintHighlight.NONE } }
            hasHighlight shouldBe true

            // Highlights should persist when no action is taken
            hasHighlight = (0..8).any { r -> (0..8).any { c -> game.board.getCell(r, c).hintHighlight != io.github.opensudokuce.game.HintHighlight.NONE } }
            hasHighlight shouldBe true

            // Performing an action (e.g. inputting a digit) clears the hint highlights
            gameState.selectCell(0, 0)
            gameState.inputDigit(3)

            hasHighlight = (0..8).any { r -> (0..8).any { c -> game.board.getCell(r, c).hintHighlight != io.github.opensudokuce.game.HintHighlight.NONE } }
            hasHighlight shouldBe false
        }
    }

    @Test
    fun testSelectCellWithValueKeepsPencilMarksModeInControlPanel() {
        // (0, 0) is empty cell
        gameState.selectCell(0, 0)
        gameState.editMode = SudokuEditMode.CORNER_NOTE
        gameState.editMode shouldBe SudokuEditMode.CORNER_NOTE

        // (0, 1) has value 5 (given)
        gameState.selectCell(0, 1)
        // Given cells should NOT revert edit mode to VALUE
        gameState.editMode shouldBe SudokuEditMode.CORNER_NOTE

        // Select empty cell again, set to CENTER_NOTE
        gameState.selectCell(0, 0)
        gameState.editMode = SudokuEditMode.CENTER_NOTE
        gameState.editMode shouldBe SudokuEditMode.CENTER_NOTE

        // Enter a value in (0, 0)
        gameState.editMode = SudokuEditMode.VALUE
        gameState.inputDigit(3)
        gameState.selectedCell?.value shouldBe 3

        // Re-select (0, 0) while in pencil marks mode
        gameState.selectCell(0, 3) // another empty cell
        gameState.editMode = SudokuEditMode.CORNER_NOTE
        gameState.selectCell(0, 0) // cell with user-entered value 3
        // User-entered value cell keeps the pencil marks mode too
        gameState.editMode shouldBe SudokuEditMode.CORNER_NOTE
    }

    @Test
    fun testInsertOnTapWithPencilMarksDoesNotSelectOrModifyValueCell() {
        // Test on a user-entered cell with a value:
        gameState.inputMethod = io.github.opensudokuce.gui.settings.InputMethodMode.CONTROL_PANEL
        gameState.selectCell(0, 0)
        gameState.editMode = SudokuEditMode.VALUE
        gameState.inputDigit(4)
        val userCell = game.board.getCell(0, 0)
        userCell.value shouldBe 4
        userCell.primaryMarks.hasNumber(7) shouldBe false

        // Switch back to INSERT_ON_TAP with secondary marks enabled
        gameState.inputMethod = io.github.opensudokuce.gui.settings.InputMethodMode.INSERT_ON_TAP
        gameState.editMode = SudokuEditMode.CENTER_NOTE
        gameState.selectedKeypadDigit = 7

        // Deselect
        gameState.selectCell(-1, -1)

        // Click user cell (0, 0) which has value 4
        gameState.onCellClicked(0, 0)
        // Selection must not be changed to (0, 0)
        gameState.selectedRow shouldBe -1
        gameState.selectedCol shouldBe -1
        // Secondary marks must not be modified
        userCell.secondaryMarks.hasNumber(7) shouldBe false

        // Empty cell (0, 3) SHOULD be selected and marked
        val emptyCell = game.board.getCell(0, 3)
        emptyCell.value shouldBe 0
        gameState.onCellClicked(0, 3)
        gameState.selectedRow shouldBe 0
        gameState.selectedCol shouldBe 3
        emptyCell.secondaryMarks.hasNumber(7) shouldBe true
    }

    @Test
    fun testPopupDialOnCellWithValueRevertsPencilMarksMode() {
        gameState.inputMethod = InputMethodMode.POPUP_DIAL
        gameState.editMode = SudokuEditMode.CORNER_NOTE

        // (0, 0) is empty, enter a value first
        val cell = game.board.getCell(0, 0)
        cell.value = 8

        // Click cell (0, 0) which has value 8
        gameState.onCellClicked(0, 0)
        gameState.showPopupDial shouldBe true
        // Edit mode should revert to VALUE
        gameState.editMode shouldBe SudokuEditMode.VALUE
    }

    @Test
    fun testOverwriteConfirmationInControlPanelWhenValueIsCorrect() {
        game.board.solutionCount // Ensure solutions computed
        val solution = game.board.getCell(0, 0).solution
        val otherDigit = if (solution == 1) 2 else 1

        gameState.selectCell(0, 0)
        gameState.inputDigit(solution)
        gameState.pendingOverwrite.shouldBeNull()
        game.board.getCell(0, 0).value shouldBe solution

        // Overwrite with different digit when cell value is correct
        gameState.inputDigit(otherDigit)
        gameState.pendingOverwrite.shouldNotBeNull()
        gameState.pendingOverwrite?.cell shouldBe game.board.getCell(0, 0)
        gameState.pendingOverwrite?.value shouldBe otherDigit
        game.board.getCell(0, 0).value shouldBe solution // Value unchanged before confirmation

        // Confirm overwrite
        gameState.confirmOverwrite()
        game.board.getCell(0, 0).value shouldBe otherDigit
        gameState.pendingOverwrite.shouldBeNull()
    }

    @Test
    fun testOverwriteCancellationInControlPanel() {
        game.board.solutionCount
        val solution = game.board.getCell(0, 0).solution
        val otherDigit = if (solution == 1) 2 else 1

        gameState.selectCell(0, 0)
        gameState.inputDigit(solution)
        gameState.inputDigit(otherDigit)
        gameState.pendingOverwrite.shouldNotBeNull()

        // Cancel overwrite
        gameState.cancelOverwrite()
        game.board.getCell(0, 0).value shouldBe solution
        gameState.pendingOverwrite.shouldBeNull()
    }

    @Test
    fun testOverwriteWithoutConfirmationWhenValueIsInvalidInIndirectMode() {
        gameState.highlightWrongValues = WrongValueHighlightMode.INDIRECT
        game.board.solutionCount
        val solution = game.board.getCell(0, 0).solution
        val wrongDigit = if (solution == 1) 2 else 1
        val thirdDigit = if (solution == 3) 4 else 3

        gameState.selectCell(0, 0)
        gameState.inputDigit(wrongDigit)
        game.board.getCell(0, 0).value shouldBe wrongDigit
        gameState.pendingOverwrite.shouldBeNull()

        // Overwrite an erroneous value -> should NOT require confirmation
        gameState.inputDigit(thirdDigit)
        gameState.pendingOverwrite.shouldBeNull()
        game.board.getCell(0, 0).value shouldBe thirdDigit
    }

    @Test
    fun testOverwriteWithConfirmationWhenHighlightingIsOff() {
        gameState.highlightWrongValues = WrongValueHighlightMode.OFF
        game.board.solutionCount
        val solution = game.board.getCell(0, 0).solution
        val wrongDigit = if (solution == 1) 2 else 1
        val thirdDigit = if (solution == 3) 4 else 3

        gameState.selectCell(0, 0)
        gameState.inputDigit(wrongDigit)
        game.board.getCell(0, 0).value shouldBe wrongDigit
        gameState.pendingOverwrite.shouldBeNull()

        // When highlight mode is OFF, wrong values are not highlighted, so confirmation IS required
        gameState.inputDigit(thirdDigit)
        gameState.pendingOverwrite.shouldNotBeNull()
        game.board.getCell(0, 0).value shouldBe wrongDigit

        gameState.confirmOverwrite()
        game.board.getCell(0, 0).value shouldBe thirdDigit
    }

    @Test
    fun testOverwriteInDirectMode() {
        gameState.highlightWrongValues = WrongValueHighlightMode.DIRECT
        // (0, 0) is empty. In puzzleString, row 0 has: 0, 5, 2, 0, 0, 6, 0, 0, 0
        // Value 3 has no conflicts in row 0, col 0, or sector 0.
        gameState.selectCell(0, 0)
        gameState.inputDigit(3)
        game.board.getCell(0, 0).value shouldBe 3
        gameState.pendingOverwrite.shouldBeNull()

        // Overwrite 3 with 7 (neither conflicts directly): confirmation required because 3 is not highlighted as invalid
        gameState.inputDigit(7)
        gameState.pendingOverwrite.shouldNotBeNull()
        gameState.confirmOverwrite()
        game.board.getCell(0, 0).value shouldBe 7

        // Now place 7 at (2, 0) which causes a direct conflict in col 0 (both (0, 0) and (2, 0) have 7)
        gameState.selectCell(2, 0)
        gameState.inputDigit(7)
        game.board.getCell(2, 0).value shouldBe 7
        gameState.pendingOverwrite.shouldBeNull()

        // Cell (2, 0) is directly conflicting and highlighted as invalid. Overwriting it should NOT require confirmation!
        gameState.inputDigit(8)
        gameState.pendingOverwrite.shouldBeNull()
        game.board.getCell(2, 0).value shouldBe 8
    }

    @Test
    fun testOverwriteInInsertOnTapMode() {
        gameState.inputMethod = InputMethodMode.INSERT_ON_TAP
        game.board.solutionCount
        val solution = game.board.getCell(0, 0).solution
        val otherDigit = if (solution == 1) 2 else 1

        // Stamp solution into (0, 0)
        gameState.onKeypadDigitClicked(solution)
        gameState.onCellClicked(0, 0)
        game.board.getCell(0, 0).value shouldBe solution
        gameState.pendingOverwrite.shouldBeNull()

        // Arm other digit and tap (0, 0)
        gameState.onKeypadDigitClicked(otherDigit)
        gameState.onCellClicked(0, 0)
        gameState.pendingOverwrite.shouldNotBeNull()
        game.board.getCell(0, 0).value shouldBe solution

        gameState.confirmOverwrite()
        game.board.getCell(0, 0).value shouldBe otherDigit
        gameState.pendingOverwrite.shouldBeNull()
    }

    @Test
    fun testTogglingSameValueOrErasingDoesNotTriggerOverwriteConfirmation() {
        game.board.solutionCount
        val solution = game.board.getCell(0, 0).solution

        gameState.selectCell(0, 0)
        gameState.inputDigit(solution)
        game.board.getCell(0, 0).value shouldBe solution

        // Tapping the same digit clears the cell (toggle to 0), no overwrite confirmation
        gameState.inputDigit(solution)
        gameState.pendingOverwrite.shouldBeNull()
        game.board.getCell(0, 0).value shouldBe 0

        // Place again and erase
        gameState.inputDigit(solution)
        game.board.getCell(0, 0).value shouldBe solution
        gameState.eraseSelectedCell()
        gameState.pendingOverwrite.shouldBeNull()
        game.board.getCell(0, 0).value shouldBe 0
    }

    @Test
    fun testCycleInputMethodWithEnabledList() {
        val enabledList = listOf(
            io.github.opensudokuce.gui.settings.InputMethodMode.CONTROL_PANEL,
            io.github.opensudokuce.gui.settings.InputMethodMode.POPUP_DIAL
        )
        gameState.inputMethod shouldBe io.github.opensudokuce.gui.settings.InputMethodMode.CONTROL_PANEL
        gameState.cycleInputMethod(enabledList) shouldBe io.github.opensudokuce.gui.settings.InputMethodMode.POPUP_DIAL
        gameState.cycleInputMethod(enabledList) shouldBe io.github.opensudokuce.gui.settings.InputMethodMode.CONTROL_PANEL
    }

    @Test
    fun testClearAllColors() {
        gameState.selectCell(0, 0)
        gameState.setCellColor(1)
        gameState.selectCell(0, 3)
        gameState.setCellColor(2)
        game.board.getCell(0, 0).color shouldBe 1
        game.board.getCell(0, 3).color shouldBe 2

        gameState.clearAllColors()
        game.board.getCell(0, 0).color shouldBe 0
        game.board.getCell(0, 3).color shouldBe 0
    }

    @Test
    fun testMoveCellSelection() {
        gameState.selectCell(4, 4)
        gameState.moveCellSelection(0, -1) shouldBe true
        gameState.selectedRow shouldBe 3
        gameState.selectedCol shouldBe 4

        gameState.moveCellSelection(1, 0) shouldBe true
        gameState.selectedRow shouldBe 3
        gameState.selectedCol shouldBe 5

        // Clamp to top-left
        gameState.selectCell(0, 0)
        gameState.moveCellSelection(-1, 0) shouldBe false
        gameState.selectedCol shouldBe 0
        gameState.moveCellSelection(0, -1) shouldBe false
        gameState.selectedRow shouldBe 0
    }

    @Test
    fun testHasMistakesAndUndoFocus() {
        game.board.solutionCount
        val solution = game.board.getCell(0, 0).solution
        val wrongDigit = if (solution == 1) 2 else 1

        gameState.hasMistakes shouldBe false
        gameState.selectCell(0, 0)
        gameState.inputDigit(wrongDigit)

        gameState.hasMistakes shouldBe true

        gameState.undoToBeforeMistake()
        gameState.hasMistakes shouldBe false
        game.board.getCell(0, 0).value shouldBe 0
        gameState.selectedRow shouldBe 0
        gameState.selectedCol shouldBe 0
    }

    @Test
    fun testMistakesCounterIncrementsEvenIfInitiallyNull() {
        game.board.solutionCount
        val solution = game.board.getCell(0, 0).solution
        val wrongDigit = if (solution == 1) 2 else 1

        game.mistakeCounter = null
        gameState.mistakesCount shouldBe null

        gameState.selectCell(0, 0)
        gameState.inputDigit(wrongDigit)

        gameState.mistakesCount shouldBe 1
        game.mistakeCounter shouldBe 1
    }

    @Test
    fun testSolvabilityAlert() {
        // Solvable puzzle has no alert
        gameState.solvabilityAlert.shouldBeNull()

        // Multiple solutions board (e.g. empty board)
        val multipleSolBoard = SudokuBoard.createEmpty(false)
        val multipleSolGame = SudokuGame(multipleSolBoard)
        val multipleSolState = SudokuGameState(multipleSolGame)
        multipleSolState.solvabilityAlert shouldBe SolvabilityAlert.MULTIPLE_SOLUTIONS

        // Unsolvable board has 0 solutions (contradicting clues)
        val unsolvableBoard = SudokuBoard.createEmpty(false)
        unsolvableBoard.getCell(0, 0).apply {
            value = 1
            isEditable = false
        }
        unsolvableBoard.getCell(0, 1).apply {
            value = 1
            isEditable = false
        }
        val unsolvableGame = SudokuGame(unsolvableBoard)
        val unsolvableState = SudokuGameState(unsolvableGame)
        unsolvableState.solvabilityAlert shouldBe SolvabilityAlert.NO_SOLUTION
    }

    @Test
    fun testClearAllValuesAndUndo() {
        val board = SudokuBoard.createEmpty(false)
        // Set a clue cell (non-editable)
        board.getCell(0, 0).apply {
            value = 5
            isEditable = false
        }
        // Set an editable cell
        board.getCell(0, 1).apply {
            value = 0
            isEditable = true
        }
        val game = SudokuGame(board)
        val state = SudokuGameState(game)

        state.selectCell(0, 1)
        state.inputDigit(9)
        board.getCell(0, 1).value shouldBe 9

        // Clear all values
        state.clearAllValues()
        // Non-editable clue remains intact
        board.getCell(0, 0).value shouldBe 5
        // Editable cell is cleared
        board.getCell(0, 1).value shouldBe 0

        // Undo restores the value
        state.undo()
        board.getCell(0, 1).value shouldBe 9
    }

    @Test
    fun testTickUpdatesElapsedSecondsWithoutIncrementingBoardVersion() {
        val initialBoardVersion = gameState.boardVersion
        gameState.elapsedSeconds shouldBe 0L

        // Advance playing duration by 1000ms
        game.playingDuration = 1000L
        gameState.tick()

        gameState.elapsedSeconds shouldBe 1L
        gameState.boardVersion shouldBe initialBoardVersion // Crucial: must NOT increment boardVersion!

        // Advance by another 2000ms
        game.playingDuration = 3000L
        gameState.tick()

        gameState.elapsedSeconds shouldBe 3L
        gameState.boardVersion shouldBe initialBoardVersion
    }

    @Test
    fun testResetRestoresElapsedSecondsToZero() {
        game.playingDuration = 5000L
        gameState.tick()
        gameState.elapsedSeconds shouldBe 5L

        gameState.reset()
        gameState.elapsedSeconds shouldBe 0L
    }

    @Test
    fun `a restart can keep the time and a paused game stays paused`() {
        game.playingDuration = 5000L
        gameState.reset(isTimeKept = true)
        gameState.elapsedSeconds shouldBe 5L
        game.state shouldBe SudokuGame.GAME_STATE_PLAYING

        gameState.isPaused = true
        gameState.pause()
        val duration = game.playingDuration
        gameState.reset(isTimeKept = true)
        val end = kotlin.time.TimeSource.Monotonic.markNow() + kotlin.time.Duration.parse("20ms")
        while (end.hasNotPassedNow()) { /* the clock would move on */ }
        (game.playingDuration - duration < 20L) shouldBe true
    }

    @Test
    fun `a delayed mistake is highlighted counted and saved together`() {
        game.mistakeDelay = 3.seconds
        val cell = game.board.run { solutionCount; getCell(0, 0) }
        val wrongDigit = if (cell.solution == 1) 2 else 1
        val saved = mutableListOf<Int?>()
        gameState.onStateChanged = { saved += game.mistakeCounter }
        gameState.selectCell(0, 0)
        gameState.inputDigit(wrongDigit)
        gameState.mistakesCount shouldBe 0
        shouldHighlightAsInvalid(cell, game.board, WrongValueHighlightMode.INDIRECT) shouldBe false

        gameState.settleEntry(gameState.pendingEntries.single())
        gameState.mistakesCount shouldBe 1
        shouldHighlightAsInvalid(cell, game.board, WrongValueHighlightMode.INDIRECT) shouldBe true
        saved shouldBe listOf(0, 1)
    }

    @Test
    fun `a value can be replaced without a question until it is settled`() {
        game.mistakeDelay = 3.seconds
        val cell = game.board.run { solutionCount; getCell(0, 0) }
        val wrongDigit = if (cell.solution == 1) 2 else 1
        gameState.selectCell(0, 0)
        for (digit in listOf(wrongDigit, cell.solution)) {
            gameState.inputDigit(digit)
            gameState.pendingOverwrite shouldBe null
            cell.value shouldBe digit
        }
        gameState.settleEntry(gameState.pendingEntries.single())
        gameState.mistakesCount shouldBe 0
        gameState.inputDigit(wrongDigit)
        (gameState.pendingOverwrite != null) shouldBe true
    }

    private fun insertOnTap(digit: Int): MutableList<Int> {
        val rejected = mutableListOf<Int>()
        gameState.onDigitRejected = { rejected += gameState.selectedKeypadDigit }
        gameState.isClashingDigitRejected = true
        gameState.inputMethod = InputMethodMode.INSERT_ON_TAP
        gameState.selectedKeypadDigit = digit
        return rejected
    }

    private fun tap(row: Int, col: Int) = gameState.onCellTapped(row, col, 0.5f, 0.5f)

    @Test
    fun `a digit clashing with another one is rejected and changes nothing`() {
        val rejected = insertOnTap(5) // (0, 1) has the clue 5
        gameState.selectCell(8, 8)
        tap(0, 0) shouldBe false
        rejected shouldBe listOf(5)
        game.board.getCell(0, 0).value shouldBe 0
        gameState.mistakesCount shouldBe 0
        gameState.canUndo shouldBe false
        gameState.selectedRow shouldBe 8

        gameState.isClashingDigitRejected = false
        tap(0, 0) shouldBe true
        game.board.getCell(0, 0).value shouldBe 5
    }

    @Test
    fun `a digit is not replaced but can be taken back`() {
        val cell = game.board.run { solutionCount; getCell(0, 0) }
        val rejected = insertOnTap(cell.solution)
        tap(0, 0) shouldBe true
        val other = (1..9).first { it != cell.solution && !game.board.hasConflict(cell, it) }
        gameState.selectedKeypadDigit = other
        tap(0, 0) shouldBe false
        gameState.pendingOverwrite shouldBe null
        cell.value shouldBe cell.solution
        rejected shouldBe listOf(other)

        gameState.selectedKeypadDigit = cell.solution
        tap(0, 0) shouldBe true
        cell.value shouldBe 0
    }

    @Test
    fun `clashes are rejected during the mistake delay and a slip can still be corrected`() {
        game.mistakeDelay = 3.seconds
        val cell = game.board.run { solutionCount; getCell(0, 0) }
        val slip = (1..9).first { it != cell.solution && !game.board.hasConflict(cell, it) }
        val neighbour = game.board.cells[0].first { it !== cell && it.value == 0 && !game.board.hasConflict(it, slip) }
        val rejected = insertOnTap(slip)
        tap(0, 0) shouldBe true
        tap(0, neighbour.columnIndex) shouldBe false
        rejected shouldBe listOf(slip)

        gameState.selectedKeypadDigit = cell.solution
        tap(0, 0) shouldBe true
        cell.value shouldBe cell.solution
    }

    @Test
    fun `clashes are rejected only for values in Insert on tap`() {
        val rejected = insertOnTap(5)
        gameState.editMode = SudokuEditMode.CORNER_NOTE
        tap(0, 0) shouldBe true
        game.board.getCell(0, 0).primaryMarks.hasNumber(5) shouldBe true

        gameState.editMode = SudokuEditMode.VALUE
        gameState.inputMethod = InputMethodMode.CONTROL_PANEL
        tap(0, 0) shouldBe true
        gameState.inputDigit(5)
        game.board.getCell(0, 0).value shouldBe 5
        rejected shouldBe emptyList()
    }

    @Test
    fun `the centre key of a remote control rejects clashes too`() {
        val rejected = insertOnTap(5)
        gameState.selectCell(0, 0)
        gameState.pressSelectedCell() shouldBe false
        game.board.getCell(0, 0).value shouldBe 0
        rejected shouldBe listOf(5)
    }

    @Test
    fun `a hint settles the entered values first`() {
        game.mistakeDelay = 3.seconds
        val cell = game.board.run { solutionCount; getCell(0, 0) }
        gameState.selectCell(0, 0)
        gameState.inputDigit(cell.solution)
        gameState.findNextStepHint()
        gameState.pendingEntries.size shouldBe 0
    }

    @Test
    fun testSolveSelectedCellMarksSolverUsedAndFreezesTimer() {
        // (0, 0) is editable in puzzleString
        gameState.selectCell(0, 0)
        gameState.selectedCell?.isEditable shouldBe true
        gameState.isSolverUsed shouldBe false

        val durationBefore = game.playingDuration
        gameState.solveSelectedCell()

        gameState.isSolverUsed shouldBe true
        gameState.game.usedSolver() shouldBe true
        gameState.game.isSolverUsed shouldBe true
        gameState.selectedCell?.value shouldBe 3 // expected correct digit for (0, 0)

        val frozenDuration = game.playingDuration
        (frozenDuration >= durationBefore) shouldBe true

        // Resuming or ticking should not advance playingDuration because solver was used
        gameState.resume()
        gameState.game.playingDuration shouldBe frozenDuration
    }

    @Test
    fun testSolvePuzzleMarksSolverUsedAndResetsDuration() {
        gameState.isSolverUsed shouldBe false
        gameState.isCompleted shouldBe false

        gameState.solvePuzzle()

        gameState.isSolverUsed shouldBe true
        gameState.game.usedSolver() shouldBe true
        gameState.game.isSolverUsed shouldBe true
        gameState.isCompleted shouldBe true
        gameState.game.playingDuration shouldBe 0L

        // Resuming or ticking should not advance playingDuration
        gameState.resume()
        gameState.game.playingDuration shouldBe 0L
    }

    @Test
    fun testUsedSolverBackwardCompatibility() {
        val board = SudokuBoard.createEmpty(false)
        val game1 = SudokuGame(board).apply {
            state = SudokuGame.GAME_STATE_COMPLETED
            playingDuration = 0L
            isSolverUsed = false
        }
        game1.usedSolver() shouldBe true

        val game2 = SudokuGame(board).apply {
            state = SudokuGame.GAME_STATE_COMPLETED
            playingDuration = 12000L
            isSolverUsed = false
        }
        game2.usedSolver() shouldBe false

        val game3 = SudokuGame(board).apply {
            state = SudokuGame.GAME_STATE_PLAYING
            playingDuration = 12000L
            isSolverUsed = true
        }
        game3.usedSolver() shouldBe true
    }

    @Test
    fun testTappingGivenCellDoesNotSwitchFromPencilMarkModeToValueModeInControlPanel() {
        gameState.inputMethod = InputMethodMode.CONTROL_PANEL
        gameState.editMode = SudokuEditMode.CORNER_NOTE

        // (0, 1) has value 5 and is a given cell (!isEditable)
        gameState.onCellClicked(0, 1)
        gameState.selectedRow shouldBe 0
        gameState.selectedCol shouldBe 1
        gameState.editMode shouldBe SudokuEditMode.CORNER_NOTE

        // (0, 0) is editable; enter a value into it first
        gameState.selectCell(0, 0)
        gameState.editMode = SudokuEditMode.VALUE
        gameState.inputDigit(3)

        // Switch back to CORNER_NOTE and tap the solved editable cell (0, 0)
        gameState.editMode = SudokuEditMode.CORNER_NOTE
        gameState.onCellClicked(0, 0)

        // Tapping a solved editable cell keeps the pencil marks mode
        gameState.editMode shouldBe SudokuEditMode.CORNER_NOTE
    }

    @Test
    fun testPencilMarksInputIgnoredOnFilledCellInControlPanel() {
        gameState.inputMethod = InputMethodMode.CONTROL_PANEL
        gameState.selectCell(0, 0)
        gameState.editMode = SudokuEditMode.VALUE
        gameState.inputDigit(3)
        val cell = game.board.getCell(0, 0)
        cell.value shouldBe 3

        gameState.editMode = SudokuEditMode.CORNER_NOTE
        gameState.inputDigit(7)
        cell.primaryMarks.hasNumber(7) shouldBe false
        gameState.eraseSelectedCell()
        cell.value shouldBe 3

        gameState.editMode = SudokuEditMode.CENTER_NOTE
        gameState.inputDigit(7)
        cell.secondaryMarks.hasNumber(7) shouldBe false
        gameState.eraseSelectedCell()
        cell.value shouldBe 3
        gameState.editMode shouldBe SudokuEditMode.CENTER_NOTE
    }

    @Test
    fun testTappingGivenCellDoesNotSwitchFromPencilMarkModeToValueModeInPopupDial() {
        gameState.inputMethod = InputMethodMode.POPUP_DIAL
        gameState.editMode = SudokuEditMode.CENTER_NOTE

        // (0, 1) has value 5 and is a given cell
        gameState.onCellClicked(0, 1)
        gameState.selectedRow shouldBe 0
        gameState.selectedCol shouldBe 1
        gameState.editMode shouldBe SudokuEditMode.CENTER_NOTE
        gameState.showPopupDial shouldBe false
        gameState.selectedKeypadDigit shouldBe 5
    }

    @Test
    fun testTappingGivenCellInInsertOnTapModePreservesPencilMarkMode() {
        gameState.inputMethod = InputMethodMode.INSERT_ON_TAP
        gameState.editMode = SudokuEditMode.CORNER_NOTE

        // (0, 1) has value 5 and is a given cell
        gameState.onCellClicked(0, 1)
        gameState.selectedRow shouldBe 0
        gameState.selectedCol shouldBe 1
        gameState.selectedKeypadDigit shouldBe 5
        gameState.editMode shouldBe SudokuEditMode.CORNER_NOTE
    }

    @Test
    fun testLongPressKeypadDigitUpdatesHighlightedValueInControlPanel() {
        gameState.inputMethod = InputMethodMode.CONTROL_PANEL
        gameState.selectCell(0, 0) // Empty cell
        gameState.highlightedValue shouldBe 0

        // Long press digit 7
        gameState.onKeypadDigitLongClicked(7)
        gameState.highlightedKeypadDigit shouldBe 7
        gameState.highlightedValue shouldBe 7
        gameState.selectedKeypadDigit shouldBe 0 // Does not armed selectedKeypadDigit in Control Panel

        // Long press digit 7 again toggles off
        gameState.onKeypadDigitLongClicked(7)
        gameState.highlightedKeypadDigit shouldBe 0
        gameState.highlightedValue shouldBe 0

        // Long press digit 4
        gameState.onKeypadDigitLongClicked(4)
        gameState.highlightedKeypadDigit shouldBe 4
        gameState.highlightedValue shouldBe 4

        // Selecting a cell with a value (0, 1) (given value 5) resets highlightedKeypadDigit and highlights 5
        gameState.onCellClicked(0, 1)
        gameState.highlightedKeypadDigit shouldBe 0
        gameState.highlightedValue shouldBe 5
    }

    @Test
    fun testLongPressKeypadDigitUpdatesHighlightedValueInInsertOnTap() {
        gameState.inputMethod = InputMethodMode.INSERT_ON_TAP

        // Short-click digit 3 arms 3 for insertion
        gameState.onKeypadDigitClicked(3)
        gameState.selectedKeypadDigit shouldBe 3
        gameState.highlightedValue shouldBe 3

        // Long-press digit 7 highlights 7 for board values without altering selectedKeypadDigit
        gameState.onKeypadDigitLongClicked(7)
        gameState.selectedKeypadDigit shouldBe 3 // Armed digit for insertion remains 3
        gameState.highlightedKeypadDigit shouldBe 7
        gameState.highlightedValue shouldBe 7 // Board highlight changes to 7

        // Long-press digit 7 again toggles board highlight off back to 3
        gameState.onKeypadDigitLongClicked(7)
        gameState.selectedKeypadDigit shouldBe 3
        gameState.highlightedKeypadDigit shouldBe 0
        gameState.highlightedValue shouldBe 3

        // A short tap arms its digit for insertion and makes that digit the board highlight.
        gameState.onKeypadDigitLongClicked(7)
        gameState.selectedKeypadDigit shouldBe 3
        gameState.highlightedValue shouldBe 7
        gameState.onKeypadDigitClicked(5)
        gameState.selectedKeypadDigit shouldBe 5
        gameState.highlightedKeypadDigit shouldBe 0
        gameState.highlightedValue shouldBe 5
    }

    @Test
    fun testPopupDialShortAndLongPressBothUpdateHighlightedValue() {
        gameState.inputMethod = InputMethodMode.POPUP_DIAL

        gameState.onKeypadDigitLongClicked(7)
        gameState.selectedKeypadDigit shouldBe 7
        gameState.highlightedKeypadDigit shouldBe 0
        gameState.highlightedValue shouldBe 7

        gameState.onKeypadDigitClicked(3)
        gameState.selectedKeypadDigit shouldBe 3
        gameState.highlightedKeypadDigit shouldBe 0
        gameState.highlightedValue shouldBe 3

        gameState.onKeypadDigitLongClicked(3)
        gameState.selectedKeypadDigit shouldBe 0
        gameState.highlightedValue shouldBe 0

        gameState.onKeypadDigitClicked(5)
        gameState.selectedKeypadDigit shouldBe 5
        gameState.highlightedValue shouldBe 5
    }

    private fun stateOf(values: String) = SudokuGameState(SudokuGame(SudokuBoard.fromString(values, false)).apply { playingDuration = 60_000L })

    @Test
    fun `solving a puzzle without exactly one solution tells why and changes nothing`() {
        val twoFives = "55" + "0".repeat(79)
        val almostEmpty = "5" + "0".repeat(80)
        for ((values, alert) in listOf(twoFives to SolvabilityAlert.NO_SOLUTION, almostEmpty to SolvabilityAlert.MULTIPLE_SOLUTIONS)) {
            val state = stateOf(values)
            state.selectCell(4, 4)
            for (solve in listOf({ state.solveSelectedCell(); Unit }, { state.solvePuzzle() }, { state.undoToBeforeMistake() })) {
                state.solvabilityAlert = null
                solve()
                state.solvabilityAlert shouldBe alert
                state.selectedCell!!.value shouldBe 0
                state.isSolverUsed shouldBe false
                (state.game.playingDuration >= 60_000L) shouldBe true
            }
        }
    }

    @Test
    fun `an already solved puzzle opens for viewing only until it is restarted`() {
        val board = SudokuBoard.deserialize(puzzleString, false).first
        val solvedGame = SudokuGame(board)
        SudokuGameState(solvedGame).apply {
            isViewingSolved shouldBe false
            solutionDigits().forEach { (cell, digit) -> solvedGame.setCellValue(cell, digit, isManual = true) }
        }
        solvedGame.state shouldBe SudokuGame.GAME_STATE_COMPLETED
        solvedGame.lastPlayed = 1234L

        val viewed = SudokuGameState(solvedGame)
        viewed.isViewingSolved shouldBe true
        viewed.onCellClicked(0, 0)
        viewed.onKeypadDigitClicked(1)
        viewed.pause()
        viewed.selectedCell shouldBe null
        solvedGame.lastPlayed shouldBe 1234L
        solvedGame.board.isSolved shouldBe true

        viewed.restart()
        viewed.isViewingSolved shouldBe false
        viewed.onCellClicked(0, 0)
        viewed.selectedCell.shouldNotBeNull()
    }

    @Test
    fun `solving a puzzle by hand does not turn on the viewing mode`() {
        val state = SudokuGameState(game)
        state.solutionDigits().forEach { (cell, digit) ->
            state.selectCell(cell.rowIndex, cell.columnIndex)
            state.inputDigit(digit)
        }
        state.isCompleted shouldBe true
        state.isViewingSolved shouldBe false
    }

    private fun SudokuGameState.solutionDigits() = game.board.run {
        solutionCount shouldBe 1
        cells.flatMap { row -> row.filter { it.value == 0 }.map { it to it.solution } }
    }
}
