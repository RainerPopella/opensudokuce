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

import io.github.opensudokuce.game.command.AbstractCommand
import io.github.opensudokuce.game.command.ClearAllColorsCommand
import io.github.opensudokuce.game.command.ClearAllMarksCommand
import io.github.opensudokuce.game.command.ClearAllPrimaryMarksCommand
import io.github.opensudokuce.game.command.ClearAllSecondaryMarksCommand
import io.github.opensudokuce.game.command.ClearAllValuesCommand
import io.github.opensudokuce.game.command.CommandStack
import io.github.opensudokuce.game.command.EditCellPrimaryMarksCommand
import io.github.opensudokuce.game.command.EditCellSecondaryMarksCommand
import io.github.opensudokuce.game.command.FillInMarksCommand
import io.github.opensudokuce.game.command.FillInMarksWithAllValuesCommand
import io.github.opensudokuce.game.command.SetCellColorCommand
import io.github.opensudokuce.game.command.SetCellValueAndRemoveMarksCommand
import io.github.opensudokuce.game.command.SetCellValueCommand
import io.github.opensudokuce.game.nextstep.StrategyIds
import kotlin.time.TimeMark
import kotlin.time.TimeSource

class SudokuGame {
    private var _board: SudokuBoard? = null
    private var boardProvider: (() -> Pair<SudokuBoard, Int>)? = null
    private var serializedCommandStack: String? = null

    /** The command stack text as it was read from storage, before it was deserialized. */
    val storedCommandStack: String?
        get() = serializedCommandStack

    /**
     * Loaded without its undo history (puzzle list rows). Such a game must not be saved or exported:
     * load it again by ID first.
     */
    var isCommandStackOmitted = false
    private var _commandStack: CommandStack? = null
    var rawCellsData: String? = null
        internal set
    var rawOriginalValues: String? = null
        internal set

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

    var suid: String? = null

    var solution: String? = null

    // rating of the puzzle
    var ratingVersion: Int = 0
    var ratingLevel: Int = 0
    var ratingValue: Int = 0
    var ratingStrategies:  Map<StrategyIds, Int> = mapOf()

    var isSolverUsed: Boolean = false
    var isRemoveMarksOnEntry = true
    var isCheckIndirectErrors: Boolean = true
    var isCheckDirectErrors: Boolean = true
    var onPuzzleSolvedListener: (() -> Unit)? = null
    var onDigitFinishedManuallyListener: ((Int) -> Unit)? = null
    var onInvalidDigitEnteredListener: (() -> Unit)? = null

    var board: SudokuBoard
        get() {
            var b = _board
            if (b == null) {
                val provider = boardProvider
                val dataVersion: Int
                if (provider != null) {
                    val pair = provider()
                    b = pair.first
                    dataVersion = pair.second
                } else {
                    b = SudokuBoard.createEmpty(false)
                    dataVersion = 0
                }
                b.game = this
                b.ensureOnChangeListener {
                    if (b.isEditMode) {
                        suid = null
                        solution = null
                    }
                }
                _board = b
                if (_commandStack == null) {
                    val cs = CommandStack(b)
                    cs.onEmptyChangeListener = onHasUndoChangedListener
                    if (!serializedCommandStack.isNullOrEmpty()) {
                        try {
                            cs.deserialize(serializedCommandStack!!, dataVersion)
                        } catch (_: Exception) {
                            cs.clean()
                        }
                    }
                    _commandStack = cs
                }
            }
            return b
        }
        set(newCells) {
            _board = newCells
            newCells.game = this
            newCells.validateAllCells()
            val cs = CommandStack(newCells)
            cs.onEmptyChangeListener = onHasUndoChangedListener
            _commandStack = cs
            newCells.ensureOnChangeListener {
                if (newCells.isEditMode) {
                    suid = null
                    solution = null
                }
            }
        }

    var onHasUndoChangedListener: (() -> Unit)? = null
        set(newValue) {
            field = newValue
            _commandStack?.onEmptyChangeListener = newValue
        }

    var commandStack: CommandStack
        get() {
            if (_commandStack == null) {
                // Trigger lazy board creation which initializes _commandStack
                board
            }
            return _commandStack!!
        }
        set(value) {
            _commandStack = value
            value.onEmptyChangeListener = onHasUndoChangedListener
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
        this._board = board
        board.game = this
        val cs = CommandStack(board)
        cs.onEmptyChangeListener = onHasUndoChangedListener
        this._commandStack = cs
        board.ensureOnChangeListener {
            if (board.isEditMode) {
                suid = null
                solution = null
            }
        }
    }

    constructor(
        boardProvider: () -> Pair<SudokuBoard, Int>,
        serializedCommandStack: String? = null,
        rawCellsData: String? = null,
        rawOriginalValues: String? = null
    ) {
        this.boardProvider = boardProvider
        this.serializedCommandStack = serializedCommandStack
        this.rawCellsData = rawCellsData
        this.rawOriginalValues = rawOriginalValues
    }

    /**
     * Writes a board holding only the clues in [clues] (81 digits, `0` or `.` for an empty cell)
     * in the current data format.
     */
    private fun appendCluesOnlyBoard(out: Appendable, clues: String) {
        out.append("version: ${SudokuBoard.CURRENT_DATA_VERSION}\n")
        var count = 0
        for (i in 0 until clues.length) {
            val ch = clues[i]
            val d = if (ch == '.') '0' else if (ch in '0'..'9') ch else continue
            out.append(d).append("|0|0|0|").append(if (d == '0') '1' else '0').append('|')
            count++
            if (count == 81) break
        }
        while (count < 81) {
            out.append("0|0|0|0|1|")
            count++
        }
    }

    /**
     * Returns the 81 clue digits when [cellsData] and [commandStack] (as exported) hold nothing but the clues:
     * no entered values, pencil marks, colors or history. An export can then write these digits instead,
     * about 10 times shorter, which every OpenSudoku version reads back to the same puzzle.
     */
    internal fun cluesIfUntouched(cellsData: String, commandStack: String): String? {
        if (commandStack.isNotEmpty() && commandStack != "0|") return null
        val clues = getOriginalValuesForExport()
        if (clues.length != 81 || clues.any { it !in '0'..'9' }) return null
        val untouched = StringBuilder(16 + 81 * 10)
        appendCluesOnlyBoard(untouched, clues)
        return if (untouched.contentEquals(cellsData)) clues else null
    }

    /**
     * Appends the serialized board string for XML export directly to [out] without
     * materializing or caching a full [SudokuBoard] and [CommandStack] in memory.
     */
    fun appendSerializedBoardForExport(out: Appendable) {
        val loadedBoard = _board
        if (loadedBoard != null) {
            out.append(loadedBoard.serialize())
            return
        }
        val data = rawCellsData?.takeIf { it.isNotEmpty() } ?: rawOriginalValues?.takeIf { it.isNotEmpty() }
        if (data != null) {
            val currentHeader = "version: ${SudokuBoard.CURRENT_DATA_VERSION}\n"
            if (data.startsWith(currentHeader)) {
                out.append(data)
                return
            }
            if (!data.startsWith("version:")) {
                appendCluesOnlyBoard(out, data)
                return
            }
            val converted = try {
                SudokuBoard.deserialize(data, false).first.serialize()
            } catch (_: Exception) {
                null
            }
            if (converted != null) {
                out.append(converted)
                return
            }
        }
        val tempBoard = boardProvider?.invoke()?.first ?: SudokuBoard.createEmpty(false)
        out.append(tempBoard.serialize())
    }

    fun serializeBoardForExport(): String {
        val loadedBoard = _board
        if (loadedBoard != null) {
            return loadedBoard.serialize()
        }
        val data = rawCellsData?.takeIf { it.isNotEmpty() } ?: rawOriginalValues?.takeIf { it.isNotEmpty() }
        if (data != null) {
            val currentHeader = "version: ${SudokuBoard.CURRENT_DATA_VERSION}\n"
            if (data.startsWith(currentHeader)) {
                return data
            }
        }
        return buildString(10 + 81 * 10) {
            appendSerializedBoardForExport(this)
        }
    }

    /**
     * Returns the serialized command stack for XML export without materializing a full
     * [SudokuBoard] and [CommandStack] when the stored data is already in the current format.
     * A stack that cannot be read is exported empty, like when the puzzle is opened.
     */
    fun serializeCommandStackForExport(): String {
        check(!isCommandStackOmitted) { "Puzzle $id was loaded without its undo history" }
        _commandStack?.let { return it.serialize() }
        val raw = serializedCommandStack
        if (raw.isNullOrEmpty()) return ""
        // The stack format follows the board data version, so it may be copied verbatim
        // only when the board data is exported verbatim too.
        if (rawCellsData?.startsWith("version: ${SudokuBoard.CURRENT_DATA_VERSION}\n") == true) {
            return raw
        }
        return try {
            commandStack.serialize()
        } catch (_: Exception) {
            ""
        }
    }

    /**
     * Returns the 81-character original values string without materializing or caching
     * a full [SudokuBoard] in memory when the puzzle has not been opened.
     */
    fun getOriginalValuesForExport(): String {
        val loadedBoard = _board
        if (loadedBoard != null) {
            return loadedBoard.originalValues
        }
        val orig = rawOriginalValues?.takeIf { it.isNotEmpty() }
        if (orig != null) {
            return orig
        }
        val tempBoard = boardProvider?.invoke()?.first ?: SudokuBoard.createEmpty(false)
        return tempBoard.originalValues
    }

    /** Whether [value] entered in [cell] would be highlighted as wrong with the current error checking. */
    private fun isShownAsMistake(cell: Cell, value: Int): Boolean {
        val conflicts = listOfNotNull(cell.row, cell.column, cell.sector).any { group -> group.cells.any { it !== cell && it.value == value } }
        if (isCheckDirectErrors && conflicts) return true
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

        if (isManual && value > 0 && !board.isEditMode && isShownAsMistake(cell, value)) {
            executeCommand(SetCellValueCommand(cell, value, isKeepingMarks = true), isManual)
        } else if (isRemoveMarksOnEntry) {
            executeCommand(SetCellValueAndRemoveMarksCommand(cell, value), isManual)
        } else {
            executeCommand(SetCellValueCommand(cell, value), isManual)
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

        if (isSolved) {
            markGameAsCompletedAndPause()
            onPuzzleSolvedListener?.invoke()
        }
    }

    /**
     * Sets primary marks attached to the given cell.
     */
    fun setCellPrimaryMarks(cell: Cell, marks: CellMarks, isManual: Boolean): Boolean {
        if (cell.isEditable && cell.primaryMarks != marks) {
            executeCommand(EditCellPrimaryMarksCommand(cell, marks), isManual)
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
            executeCommand(EditCellPrimaryMarksCommand(cell, marks), isManual)
            return true
        }
        return false
    }

    /**
     * Sets secondary marks attached to the given cell.
     */
    fun setCellSecondaryMarks(cell: Cell, marks: CellMarks, isManual: Boolean): Boolean {
        if (cell.isEditable && cell.secondaryMarks != marks) {
            executeCommand(EditCellSecondaryMarksCommand(cell, marks), isManual)
            return true
        }
        return false
    }

    fun setCellColor(cell: Cell, color: Int, isManual: Boolean): Boolean {
        if (cell.color != color) {
            executeCommand(SetCellColorCommand(cell, color), isManual)
            return true
        }
        return false
    }

    private fun executeCommand(c: AbstractCommand, isManual: Boolean) {
        commandStack.execute(c, isManual)
    }

    /**
     * Undo last command.
     */
    fun undo(): Cell? {
        val cell = commandStack.undo()
        if (board.isEditMode && cell != null) {
            cell.isEditable = cell.value == 0
        }
        return cell
    }

    fun hasSomethingToUndo(): Boolean = !commandStack.isEmpty

    fun setUndoCheckpoint() {
        commandStack.setCheckpoint()
    }

    fun undoToCheckpoint() {
        commandStack.undoToCheckpoint()
    }

    fun hasUndoCheckpoint(): Boolean = commandStack.hasCheckpoint()

    fun undoToBeforeMistake() {
        commandStack.undoToSolvableState()
    }

    val lastCommandCell: Cell?
        get() = commandStack.lastCommandCell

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
        // reset time we have spent playing so far, so time when activity was not active
        // will not be part of the game play time
        if (!isSolverUsed) {
            activeTimeMark = TimeSource.Monotonic.markNow()
        }
    }

    /**
     * Pauses game-play (for example if activity pauses).
     */
    fun pause() {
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
        commandStack.clean()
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
        isSolverUsed = true
        pause()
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
     * Resets game.
     */
    fun reset() {
        board.cells.forEach { row ->
            row.forEach { cell ->
                if (cell.isEditable) {
                    cell.value = 0
                }
                cell.primaryMarks = CellMarks()
                cell.secondaryMarks = CellMarks()
            }
        }
        commandStack = CommandStack(board)
        board.validateAllCells()
        mistakeCounter = 0
        hintUsage = 0
        playingDuration = 0
        lastPlayed = 0
        state = GAME_STATE_NOT_STARTED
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

    fun clearAllMarksManual() = executeCommand(ClearAllMarksCommand(), true)

    fun clearAllPrimaryMarksManual() = executeCommand(ClearAllPrimaryMarksCommand(), true)

    fun clearAllSecondaryMarksManual() = executeCommand(ClearAllSecondaryMarksCommand(), true)

    fun clearAllColorsManual() = executeCommand(ClearAllColorsCommand(), true)

    fun clearAllValuesManual() = executeCommand(ClearAllValuesCommand(), true)

    /**
     * Fills in possible values which can be entered in each cell.
     */
    fun fillInMarksManual() = executeCommand(FillInMarksCommand(), true)

    /**
     * Fills in all values which can be entered in each cell.
     */
    fun fillInMarksWithAllValuesManual() = executeCommand(FillInMarksWithAllValuesCommand(), true)

    companion object {
        const val GAME_STATE_PLAYING = 0
        const val GAME_STATE_NOT_STARTED = 1
        const val GAME_STATE_COMPLETED = 2
        fun createEmptyGame(isEditMode: Boolean): SudokuGame {
            val game = SudokuGame(SudokuBoard.createEmpty(isEditMode))
            game.created = currentTimeMillis() // set creation time
            return game
        }
    }
}
