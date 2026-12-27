/*
 * This file is part of Open Sudoku - an open-source Sudoku game.
 * Copyright (C) 2009-2025 by Open Sudoku authors.
 *
 * This program is free software: you can redistribute it and/or modify it under the terms of the GNU General Public License as published by the
 * Free Software Foundation, either version 3 of the License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or
 * FITNESS FOR A PARTICULAR PURPOSE.  See the GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */
package io.github.opensudokuce.game

import io.github.opensudokuce.game.command.AbstractCellCommand
import io.github.opensudokuce.game.command.ClearAllColorsCommand
import io.github.opensudokuce.game.command.ClearAllMarksCommand
import io.github.opensudokuce.game.command.ClearAllPrimaryMarksCommand
import io.github.opensudokuce.game.command.ClearAllSecondaryMarksCommand
import io.github.opensudokuce.game.command.ClearAllValuesCommand
import io.github.opensudokuce.game.command.EditCellPrimaryMarksCommand
import io.github.opensudokuce.game.command.EditCellSecondaryMarksCommand
import io.github.opensudokuce.game.command.FillInMarksCommand
import io.github.opensudokuce.game.command.FillInMarksWithAllValuesCommand
import io.github.opensudokuce.game.command.SetCellColorCommand
import io.github.opensudokuce.game.command.SetCellValueAndRemoveMarksCommand
import io.github.opensudokuce.game.command.SetCellValueCommand
import io.github.opensudokuce.game.nextstep.StrategyIds
import io.github.opensudokuce.game.state.HistoryAction
import io.github.opensudokuce.game.state.HistoryData
import io.github.opensudokuce.game.state.MoveHistory
import io.github.opensudokuce.game.state.SavedProgress
import kotlin.time.Duration
import kotlin.time.TimeMark
import kotlin.time.TimeSource

class SudokuGame {
    private var _board: SudokuBoard? = null

    /** The puzzle's own digits as stored, null for a game created from a board. */
    private val storedOriginalValues: String?
    private val storedProgress: SavedProgress
    private val isEditMode: Boolean
    private var _history: MoveHistory? = null

    /**
     * Loaded without its undo history (puzzle list rows). Such a game must not be saved:
     * load it again by ID first.
     */
    var isHistoryOmitted = false

    /** Encoded [PuzzleDefinition][io.github.opensudokuce.game.definition.PuzzleDefinition], null if the puzzle is fully described by its digits. */
    var definitionData: ByteArray? = null

    /** Set for puzzles with other than classic rules, which cannot be played. */
    var definitionHash: Long? = null

    /** False for puzzles with rules or a board that this app can only store and share. */
    val isPlayable: Boolean get() = definitionHash == null

    var title: String? = null

    var id: Long = -1
    var folderId: Long = -1
    var created: Long = 0
    var state: Int = GAME_STATE_NOT_STARTED
    var mistakeCounter: Int? = 0

    /** hintUsage
     * This variable is used to count the usage of the hint function to get a next step.
     * Depending on the hint level the count will be increased by 1,2,4 or 8.
     * 1 -> only the strategy name ... 8 -> the complete solution including the needed actions
     */
    var hintUsage: Int? = 0

    var userNote: String = ""

    var isFavorite: Boolean = false

    var suid: String? = null

    /** The stored solution, "none" if there is none, null if it is not known or there are several. An empty text counts as not known. */
    var solution: String? = null
        set(value) {
            field = value?.ifEmpty { null }
        }

    // rating of the puzzle
    var ratingVersion: Int = 0
    var ratingLevel: Int = 0
    var ratingValue: Int = 0
    var ratingStrategies:  Map<StrategyIds, Int> = mapOf()

    var isSolverUsed: Boolean = false
    var isRemoveMarksOnEntry = true
    var isCheckIndirectErrors: Boolean = true
    var isCheckDirectErrors: Boolean = true

    /**
     * An entered value is settled only after this time: a mistake is shown and counted, and any other value removes pencil marks.
     * Until then nothing tells whether it is right, and nothing happens if it is gone by then.
     */
    var mistakeDelay: Duration = Duration.ZERO
    var onPuzzleSolvedListener: (() -> Unit)? = null
    var onDigitFinishedManuallyListener: ((Int) -> Unit)? = null
    var onInvalidDigitEnteredListener: (() -> Unit)? = null

    var board: SudokuBoard
        get() = _board ?: SudokuBoard.fromString(storedOriginalValues.orEmpty(), isEditMode).also { loaded ->
            attach(loaded)
            _history = storedProgress.restoreTo(loaded)
        }
        set(newBoard) {
            attach(newBoard)
            newBoard.validateAllCells()
            _history = MoveHistory(newBoard)
        }

    private fun attach(newBoard: SudokuBoard) {
        _board = newBoard
        newBoard.game = this
        newBoard.ensureOnChangeListener {
            if (newBoard.isEditMode) {
                suid = null
                solution = null
            }
        }
    }

    private val history: MoveHistory
        get() {
            board // loads the history too
            return _history!!
        }

    /** The puzzle's own 81 digits, 0 for an empty cell. Reading them does not load the board. */
    val originalValues: String
        get() = _board?.originalValues ?: storedOriginalValues.orEmpty()

    /** The board state to store or show, without loading the board. */
    val savedBoardState: ByteArray?
        get() = if (_board == null) storedProgress.boardState else SavedProgress.of(board, HistoryData(emptyList(), 0)).boardState

    /** What the player did so far. The moves of the puzzle editor are not part of the game. */
    val savedProgress: SavedProgress
        get() {
            check(!isHistoryOmitted) { "Puzzle $id was loaded without its undo history" }
            val loadedBoard = _board ?: return storedProgress
            return if (loadedBoard.isEditMode) SavedProgress.EMPTY else SavedProgress.of(loadedBoard, history.data)
        }

    /** An entered value that is not settled yet. */
    class PendingEntry internal constructor(internal val action: HistoryAction, internal val cell: Cell)

    /** Whoever shows the game calls [settleEntry] for each of them after [mistakeDelay]. */
    var pendingEntries: List<PendingEntry> = emptyList()
        private set

    /** Must run after every change of the history. A value brought back by undo or redo starts to wait again. */
    private fun updatePendingEntries() {
        pendingEntries = history.unsettledActions.map { action ->
            pendingEntries.find { it.action === action } ?: PendingEntry(action, history.focusCellOf(action))
        }
        board.unsettledCells = pendingEntries.map { it.cell }.toSet()
    }

    /** Shows and counts the entered value if it is a mistake, otherwise removes the pencil marks it makes obsolete. */
    fun settleEntry(entry: PendingEntry) = settle(entry, isSilent = false)

    fun settlePendingEntries() = pendingEntries.forEach { settle(it, isSilent = true) }

    private fun settle(entry: PendingEntry, isSilent: Boolean) {
        if (entry !in pendingEntries) return
        val cell = entry.cell
        val value = cell.value
        val isMistake = isShownAsMistake(cell, value)
        history.settle(entry.action, if (isMistake) emptyMap() else marksRemovedBy(cell, value))
        updatePendingEntries()
        if (isMistake) {
            mistakeCounter = (mistakeCounter ?: 0) + 1
            if (!isSilent) onInvalidDigitEnteredListener?.invoke()
        } else if (!isSilent && board.valuesUseCount[value] == 9) {
            onDigitFinishedManuallyListener?.invoke(value)
        }
    }

    /** Pencil marks, as bits of digits, that disappear when [value] is entered in [cell]. */
    private fun marksRemovedBy(cell: Cell, value: Int): Map<Cell, Int> = buildMap {
        if (isRemoveMarksOnEntry) {
            listOfNotNull(cell.row, cell.column, cell.sector).forEach { group -> group.cells.forEach { put(it, 1 shl (value - 1)) } }
        }
        put(cell, ALL_MARKS)
    }

    private var activeTimeMark: TimeMark? = null

    private val isPaused: Boolean
        get() = activeTimeMark == null

    var lastPlayed: Long = 0
        get() = (if (isPaused) field else currentTimeMillis())

    /**
     * Time of game-play in milliseconds.
     */
    var playingDuration: Long = 0
        get() = if (isPaused || isSolverUsed) field else field + (activeTimeMark?.elapsedNow()?.inWholeMilliseconds ?: 0L)
        set(value) {
            field = value
            if (!isPaused && !isSolverUsed) {
                activeTimeMark = TimeSource.Monotonic.markNow()
            }
        }

    constructor(board: SudokuBoard) {
        storedOriginalValues = null
        storedProgress = SavedProgress.EMPTY
        isEditMode = board.isEditMode
        attach(board)
        _history = MoveHistory(board)
    }

    /** A stored puzzle. Its board is created when it is first needed. */
    constructor(originalValues: String, progress: SavedProgress = SavedProgress.EMPTY, isEditMode: Boolean = false) {
        storedOriginalValues = originalValues
        storedProgress = progress
        this.isEditMode = isEditMode
    }

    /** Whether [value] entered in [cell] would be highlighted as wrong with the current error checking. */
    private fun isShownAsMistake(cell: Cell, value: Int): Boolean {
        if (isCheckDirectErrors && board.hasConflict(cell, value)) return true
        if (!isCheckIndirectErrors) return false
        board.solutionCount // fills in the cells' solution
        return cell.solution != 0 && cell.solution != value
    }

    /**
     * Sets value for the given cell. 0 means empty cell.
     * A value shown as a mistake changes no pencil marks, neither its own cell's nor its neighbours'.
     */
    fun setCellValue(cell: Cell, value: Int, isManual: Boolean) {
        if (cell.value == value || (!cell.isEditable && !board.isEditMode)) return
        require(!(value < 0 || value > 9)) { @Suppress("HardCodedStringLiteral") "Value must be between 0-9." }

        val isDelayed = mistakeDelay > Duration.ZERO && (isCheckDirectErrors || isCheckIndirectErrors) && !isSolverUsed
        if (isDelayed && isManual && value > 0 && !board.isEditMode) {
            execute(SetCellValueCommand(cell, value, isKeepingMarks = true), isUnsettled = true)
            board.validateAllCells()
            completeIfSolved()
            return
        }

        if (isManual && value > 0 && !board.isEditMode && isShownAsMistake(cell, value)) {
            execute(SetCellValueCommand(cell, value, isKeepingMarks = true))
        } else if (isRemoveMarksOnEntry) {
            execute(SetCellValueAndRemoveMarksCommand(cell, value))
        } else {
            execute(SetCellValueCommand(cell, value))
        }

        if (board.isEditMode) {
            cell.isEditable = value == 0
        }

        board.validateAllCells()

        if (isManual && value > 0) {
            val isErrorVisibleForCell = (isCheckIndirectErrors && !cell.isCorrect) || (isCheckDirectErrors && !cell.isValid)
            if (isErrorVisibleForCell) {
                onInvalidDigitEnteredListener?.invoke()
                mistakeCounter = (mistakeCounter ?: 0) + 1
            } else if (board.valuesUseCount[value] == 9) {
                onDigitFinishedManuallyListener?.invoke(value)
            }
        }

        completeIfSolved()
    }

    private fun completeIfSolved() {
        if (!isSolved) return
        markGameAsCompletedAndPause()
        onPuzzleSolvedListener?.invoke()
    }

    /**
     * Sets primary marks attached to the given cell.
     */
    fun setCellPrimaryMarks(cell: Cell, marks: CellMarks, isManual: Boolean): Boolean {
        if (cell.isEditable && cell.primaryMarks != marks) {
            execute(EditCellPrimaryMarksCommand(cell, marks))
            return true
        }
        return false
    }

    /**
     * Remove number from primary marks attached to the given cell.
     */
    fun removeNumberFromCellPrimaryMarks(cell: Cell, number: Int, isManual: Boolean): Boolean {
        val marks = cell.primaryMarks.removeNumber(number)
        if (cell.isEditable && cell.primaryMarks != marks) {
            execute(EditCellPrimaryMarksCommand(cell, marks))
            return true
        }
        return false
    }

    /**
     * Sets secondary marks attached to the given cell.
     */
    fun setCellSecondaryMarks(cell: Cell, marks: CellMarks, isManual: Boolean): Boolean {
        if (cell.isEditable && cell.secondaryMarks != marks) {
            execute(EditCellSecondaryMarksCommand(cell, marks))
            return true
        }
        return false
    }

    /** Changes the background color of [cell], clues included. Returns false if it already has this color. */
    fun setCellColor(cell: Cell, color: Int, isManual: Boolean): Boolean {
        val isChanged = color != cell.color
        if (isChanged) execute(SetCellColorCommand(cell, color))
        return isChanged
    }

    private fun execute(command: AbstractCellCommand, isUnsettled: Boolean = false) {
        command.cells = board
        history.record(command.focusCell, isUnsettled) { command.execute() }
        updatePendingEntries()
    }

    /**
     * Undo last command.
     */
    fun undo(): Cell? = history.undo().also { updatePendingEntries() }

    fun hasSomethingToUndo(): Boolean = history.canUndo

    /** Makes the last undone move again. Like an entered value, it can solve the puzzle, but a mistake counted before is not counted again. */
    fun redo(): Cell? {
        if (!history.canRedo) return null
        val cell = history.redo()
        updatePendingEntries()
        completeIfSolved()
        return cell
    }

    fun hasSomethingToRedo(): Boolean = history.canRedo

    fun setUndoCheckpoint() = history.setCheckpoint()

    fun undoToCheckpoint() {
        history.undoToCheckpoint()
        updatePendingEntries()
    }

    fun hasUndoCheckpoint(): Boolean = history.hasCheckpoint

    fun undoToBeforeMistake() {
        history.undoToSolvableState()
        updatePendingEntries()
    }

    val lastCommandCell: Cell?
        get() = history.lastFocusCell

    /**
     * Start game-play.
     */
    fun start() {
        mistakeCounter = 0
        hintUsage = 0
        state = GAME_STATE_PLAYING
        resume()
    }

    fun resume() {
        updatePendingEntries()
        // reset time we have spent playing so far, so time when activity was not active
        // will not be part of the game play time
        if (!isSolverUsed) {
            activeTimeMark = TimeSource.Monotonic.markNow()
        }
    }

    /**
     * Pauses game-play (for example if activity pauses). Settles the entered values at once, so a pause gives no extra time to take them back.
     */
    fun pause() {
        settlePendingEntries()
        // save time, we have spent playing so far - it will be reset after resuming
        val lastPlayingDuration = playingDuration // getter calculated value
        activeTimeMark = null
        playingDuration = lastPlayingDuration
        lastPlayed = currentTimeMillis()
    }

    val solutionCount: Int
        get() = board.solutionCount

    /**
     * Solves puzzle from original state
     */
    fun solve(): Int {
        isSolverUsed = true
        pause()
        playingDuration = 0L
        if (board.solutionCount != 1) {
            return board.solutionCount
        }
        board.cells.forEach { row ->
            row.forEach { cell ->
                setCellValue(cell, cell.solution, false)
            }
        }
        history.clear()
        return 1
    }

    fun usedSolver(): Boolean = isSolverUsed || (state == GAME_STATE_COMPLETED && playingDuration == 0L)

    val givensCount: Int
        get() = (0..8).sumOf { r -> (0..8).count { c -> !board.getCell(r, c).isEditable } }

    val inputtedCellsCount: Int
        get() = (0..8).sumOf { r -> (0..8).count { c -> board.getCell(r, c).isEditable && board.getCell(r, c).value != 0 } }

    /**
     * Solves puzzle and fills in correct value for selected cell
     */
    fun solveCell(cell: Cell) {
        require(board.solutionCount == 1) {
            @Suppress("HardCodedStringLiteral")
            "This puzzle has " + board.solutionCount + " solutions"
        }
        pause() // before the solver is marked as used, because from then on the time since the last resume is not added
        isSolverUsed = true
        setCellValue(cell, cell.solution, true)
    }

    /**
     * Pauses game-play and sets state to "completed". Called when puzzle is solved.
     */
    private fun markGameAsCompletedAndPause() {
        pause()
        state = GAME_STATE_COMPLETED
    }

    /**
     * Clears everything the player entered. With [isTimeKept] the time played so far stays, and the puzzle still counts
     * as started and played just now: an older copy of it in an import must not bring the cleared progress back.
     */
    fun reset(isTimeKept: Boolean = false) {
        val keptDuration = if (isTimeKept) playingDuration else 0L
        board.cells.forEach { row ->
            row.forEach { cell ->
                if (cell.isEditable) {
                    cell.value = 0
                }
                cell.primaryMarks = CellMarks()
                cell.secondaryMarks = CellMarks()
            }
        }
        history.clear()
        board.validateAllCells()
        mistakeCounter = 0
        updatePendingEntries()
        hintUsage = 0
        playingDuration = keptDuration
        lastPlayed = if (keptDuration > 0L) currentTimeMillis() else 0L
        state = if (keptDuration > 0L) GAME_STATE_PLAYING else GAME_STATE_NOT_STARTED
        isSolverUsed = false
        //ratingVersion = 0  ... do not reset
        //ratingLevel = 0  ... do not reset
        //ratingValue = 0  ... do not reset
        //ratingStrategies = mapOf()  ... do not reset
    }

    /**
     * Returns true, if puzzle is solved. In order to know the current state, you have to call validate first.
     */
    private val isSolved: Boolean
        get() = board.isSolved

    fun clearAllMarksManual() = execute(ClearAllMarksCommand())

    fun clearAllPrimaryMarksManual() = execute(ClearAllPrimaryMarksCommand())

    fun clearAllSecondaryMarksManual() = execute(ClearAllSecondaryMarksCommand())

    fun clearAllColorsManual() = execute(ClearAllColorsCommand())

    fun clearAllValuesManual() = execute(ClearAllValuesCommand())

    /**
     * Fills in possible values which can be entered in each cell.
     */
    fun fillInMarksManual() = execute(FillInMarksCommand())

    /**
     * Fills in all values which can be entered in each cell.
     */
    fun fillInMarksWithAllValuesManual() = execute(FillInMarksWithAllValuesCommand())

    companion object {
        const val GAME_STATE_PLAYING = 0
        const val GAME_STATE_NOT_STARTED = 1
        const val GAME_STATE_COMPLETED = 2
        private const val ALL_MARKS = 0b111_111_111

        fun createEmptyGame(isEditMode: Boolean): SudokuGame {
            val game = SudokuGame(SudokuBoard.createEmpty(isEditMode))
            game.created = currentTimeMillis() // set creation time
            return game
        }
    }
}
