/*
 * This file is part of Open Sudoku - an open-source Sudoku game.
 * Copyright (C) 2026 by Open Sudoku authors.
 *
 * This program is free software: you can redistribute it and/or modify it under the terms of the GNU General Public License as published by the
 * Free Software Foundation, either version 3 of the License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or
 * FITNESS FOR A PARTICULAR PURPOSE.  See the GNU General Public License for more details.
 */

package io.github.opensudokuce.ui.game

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import io.github.opensudokuce.game.Cell
import io.github.opensudokuce.game.CellMarks
import io.github.opensudokuce.game.HintHighlight
import io.github.opensudokuce.game.NextStepHint
import io.github.opensudokuce.game.SudokuGame
import io.github.opensudokuce.game.nextstep.DefaultStringResolver
import io.github.opensudokuce.game.nextstep.HintLevels
import io.github.opensudokuce.game.nextstep.NextStep
import io.github.opensudokuce.game.nextstep.StringResolver
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import kotlinx.coroutines.delay
import io.github.opensudokuce.game.nextstep.NextStepStates
import io.github.opensudokuce.game.nextstep.StrategyIds
import io.github.opensudokuce.gui.settings.InputMethodMode
import io.github.opensudokuce.gui.settings.SameValueHighlightMode
import io.github.opensudokuce.gui.settings.TapSafetyZone
import io.github.opensudokuce.gui.settings.TapSafetyZoneMode
import io.github.opensudokuce.gui.settings.WrongValueHighlightMode
import io.github.opensudokuce.ui.board.shouldHighlightAsInvalid
import io.github.opensudokuce.ui.common.HistoryShortcut
import io.github.opensudokuce.ui.common.historyShortcut
import io.github.opensudokuce.ui.control.SudokuEditMode

data class PendingOverwrite(
    val cell: Cell,
    val value: Int
)

enum class SolvabilityAlert {
    NO_SOLUTION,
    MULTIPLE_SOLUTIONS
}

class SudokuGameState(
    val game: SudokuGame,
    val title: String = "Sudoku",
    val folderName: String = "",
    initialInputMethod: InputMethodMode = InputMethodMode.CONTROL_PANEL,
    initialHighlightWrongValues: WrongValueHighlightMode = WrongValueHighlightMode.INDIRECT,
    initialSameValueHighlightMode: SameValueHighlightMode = SameValueHighlightMode.NUMBERS_AND_MARK_VALUES,
    initialHintLevel: HintLevels? = null,
    initialHintSignature: String? = null,
    initialHintBoardSnapshot: String? = null
) {
    var hintStringResolver: StringResolver = DefaultStringResolver

    var selectedRow by mutableStateOf(-1)
    var selectedCol by mutableStateOf(-1)
    var editMode by mutableStateOf(SudokuEditMode.VALUE)
    var inputMethod by mutableStateOf(initialInputMethod)
    var sameValueHighlightMode by mutableStateOf(initialSameValueHighlightMode)
    private var _selectedKeypadDigit by mutableStateOf(0)
    var selectedKeypadDigit: Int
        get() = _selectedKeypadDigit
        set(value) {
            _selectedKeypadDigit = value
            if (value != 0) isEraseArmed = false
        }

    // "Insert on tap": the Erase key is armed only by tapping it; with neither a digit nor Erase armed, a cell tap only selects the cell.
    var isEraseArmed by mutableStateOf(false)
        private set

    /** "Cell Tap Safety Zone" settings, see [resolveTapTarget]. */
    var tapSafetyZone = TapSafetyZone.OFF
    var tapSafetyZoneMode = TapSafetyZoneMode.DEAD_ZONE

    /** "Insert on tap": a digit that clashes with its row, column or box, or would replace another one, is not entered. */
    var isClashingDigitRejected = false
    var onDigitRejected: (() -> Unit)? = null

    /** With secondary pencil marks off, Shift + digit enters the digit as a value. */
    var areSecondaryMarksEnabled = true

    fun onEraseKeyClicked() {
        if (isInputBlocked) return
        val arm = !isEraseArmed
        selectedKeypadDigit = 0
        isEraseArmed = arm
    }
    var highlightedKeypadDigit by mutableStateOf(0)

    // Keypad highlighting: long-press highlighting of a digit and its frame on the keypad.
    private var _isKeypadHighlightingEnabled by mutableStateOf(true)
    var isKeypadHighlightingEnabled: Boolean
        get() = _isKeypadHighlightingEnabled
        set(value) {
            if (!value) highlightedKeypadDigit = 0
            _isKeypadHighlightingEnabled = value
        }
    var showPopupDial by mutableStateOf(false)
    var isPaused by mutableStateOf(false)
    var boardVersion by mutableStateOf(0)
    private var _isCompleted by mutableStateOf(game.board.isSolved)

    /**
     * Completing the puzzle freezes the game clock, so the displayed time is synced to the final
     * duration in the same snapshot that shows the completion dialog. The header timer and the
     * "Well done!" summary then always show the same value.
     */
    var isCompleted: Boolean
        get() = _isCompleted
        set(value) {
            if (value) elapsedSeconds = game.playingDuration / 1000L
            _isCompleted = value
        }
    /** The puzzle is solved and its board is only viewed: opened already solved, or the solved dialog was closed. It can be changed only after a restart. */
    var isViewingSolved by mutableStateOf(_isCompleted)
        private set

    /** Keeps the just-solved board on screen, read-only, after the solved dialog is closed. */
    fun viewSolvedBoard() {
        if (isCompleted) isViewingSolved = true
    }
    private val isInputBlocked: Boolean get() = isPaused || isViewingSolved
    var highlightWrongValues by mutableStateOf(initialHighlightWrongValues)
    var pendingOverwrite by mutableStateOf<PendingOverwrite?>(null)
    var activeHintCandidates by mutableStateOf<Map<Pair<Int, Int>, Set<Int>>>(emptyMap())
    var activeHintChainLinks by mutableStateOf<List<Pair<Int, Int>>>(emptyList())
    var activeHintErrorCells by mutableStateOf<List<Pair<Int, Int>>>(emptyList())
    var isStrategyHighlightActive by mutableStateOf(false)

    var onStateChanged: (() -> Unit)? = null
    var onInputMethodChanged: ((InputMethodMode) -> Unit)? = null
    var onHintStateChanged: ((level: HintLevels, signature: String, boardSnapshot: String) -> Unit)? = null
    var onHintStateCleared: (() -> Unit)? = null

    var lastHintLevel: HintLevels? = null
        private set
    var lastHintSignature: String = ""
        private set
    var lastHintBoardSnapshot: String? = null
        private set
    var hasMoveSinceHint: Boolean = true
        private set

    fun getActiveHintLevel(defaultHintLevel: HintLevels): HintLevels {
        return if (!hasMoveSinceHint && lastHintLevel != null) {
            lastHintLevel!!
        } else {
            defaultHintLevel
        }
    }

    private val boardChangeListener: () -> Unit = {
        onBoardChanged()
    }

    private fun onBoardChanged() {
        val hadHint = lastHintLevel != null || lastHintSignature.isNotEmpty()
        lastHintLevel = null
        lastHintSignature = ""
        lastHintBoardSnapshot = null
        hasMoveSinceHint = true
        if (hadHint) {
            onHintStateCleared?.invoke()
        }
    }

    fun shouldConfirmOverwrite(cell: Cell, value: Int): Boolean {
        if (value == 0 || cell.value == 0 || cell.value == value || game.board.isEditMode || !cell.isEditable) {
            return false
        }
        // A value entered a moment ago can be corrected without a question, which would take longer than the time left for it.
        if (cell in game.board.unsettledCells) return false
        val isInvalid = shouldHighlightAsInvalid(cell, game.board, highlightWrongValues)
        return !isInvalid
    }

    fun confirmOverwrite() {
        val overwrite = pendingOverwrite ?: return
        pendingOverwrite = null
        game.setCellValue(overwrite.cell, overwrite.value, isManual = true)
        syncPopupHighlightToCellValue(overwrite.cell)
        boardVersion++
        isCompleted = game.board.isSolved
        onStateChanged?.invoke()
    }

    fun cancelOverwrite() {
        pendingOverwrite = null
    }

    // In pop-up mode the board highlight follows selectedKeypadDigit, so keep it on the value of the cell just changed.
    private fun syncPopupHighlightToCellValue(cell: Cell) {
        if (inputMethod != InputMethodMode.POPUP_DIAL || sameValueHighlightMode == SameValueHighlightMode.NONE) return
        highlightedKeypadDigit = 0
        selectedKeypadDigit = cell.value
    }

    var solvabilityAlert by mutableStateOf<SolvabilityAlert?>(null)

    init {
        checkSolvable()

        if (game.state == SudokuGame.GAME_STATE_NOT_STARTED) {
            game.start()
        } else if (game.state == SudokuGame.GAME_STATE_PLAYING) {
            game.resume()
        }

        if (initialHintLevel != null && !initialHintSignature.isNullOrEmpty() && !initialHintBoardSnapshot.isNullOrEmpty()) {
            if (game.board.serialize() == initialHintBoardSnapshot) {
                lastHintLevel = initialHintLevel
                lastHintSignature = initialHintSignature
                lastHintBoardSnapshot = initialHintBoardSnapshot
                hasMoveSinceHint = false
            } else {
                lastHintLevel = null
                lastHintSignature = ""
                lastHintBoardSnapshot = null
                hasMoveSinceHint = true
            }
        }
        game.board.ensureOnChangeListener(boardChangeListener)
    }

    val selectedCell: Cell?
        get() = if (selectedRow in 0..8 && selectedCol in 0..8) game.board.getCell(selectedRow, selectedCol) else null

    val highlightedValue: Int
        get() {
            if (isKeypadHighlightingEnabled && highlightedKeypadDigit > 0) return highlightedKeypadDigit
            if (sameValueHighlightMode == SameValueHighlightMode.NONE) {
                // Board highlighting is off: in pop-up mode only the bottom keypad sets selectedKeypadDigit.
                return if (inputMethod == InputMethodMode.POPUP_DIAL && isKeypadHighlightingEnabled) selectedKeypadDigit else 0
            }
            return when (inputMethod) {
                InputMethodMode.INSERT_ON_TAP -> selectedKeypadDigit
                InputMethodMode.POPUP_DIAL -> selectedKeypadDigit
                InputMethodMode.CONTROL_PANEL -> selectedCell?.value ?: 0
            }
        }

    val digitsPlacedCount: Map<Int, Int>
        get() {
            boardVersion
            return (1..9).associateWith { game.board.valuesUseCount[it] }
        }

    val canUndo: Boolean
        get() {
            boardVersion
            return game.hasSomethingToUndo()
        }

    val canRedo: Boolean
        get() {
            boardVersion
            return game.hasSomethingToRedo()
        }

    val hasCheckpoint: Boolean
        get() {
            boardVersion
            return game.hasUndoCheckpoint()
        }

    val hasMistakes: Boolean
        get() {
            boardVersion
            game.board.solutionCount // Ensure cell solutions are loaded
            return game.board.hasMistakes
        }

    val givensCount: Int
        get() = (0..8).sumOf { r -> (0..8).count { c -> !game.board.getCell(r, c).isEditable } }

    val filledCellsCount: Int
        get() = (0..8).sumOf { r -> (0..8).count { c -> game.board.getCell(r, c).value != 0 } }

    val inputtedCellsCount: Int
        get() = (0..8).sumOf { r -> (0..8).count { c -> game.board.getCell(r, c).isEditable && game.board.getCell(r, c).value != 0 } }

    var elapsedSeconds by mutableStateOf(game.playingDuration / 1000L)

    val mistakesCount: Int?
        get() {
            boardVersion
            return game.mistakeCounter
        }

    /** Values entered a moment ago; each one is passed to [settleEntry] after [SudokuGame.mistakeDelay]. */
    val pendingEntries: List<SudokuGame.PendingEntry>
        get() {
            boardVersion
            return game.pendingEntries
        }

    fun settleEntry(entry: SudokuGame.PendingEntry) {
        game.settleEntry(entry)
        boardVersion++
        onStateChanged?.invoke()
    }

    val hintUsageCount: Int?
        get() {
            boardVersion
            return game.hintUsage
        }

    val isSolverUsed: Boolean
        get() {
            boardVersion
            return game.usedSolver()
        }

    fun tick() {
        elapsedSeconds = game.playingDuration / 1000L
    }

    fun pause() {
        // Viewing a solved puzzle must not change when it was last played.
        if (isViewingSolved) return
        pendingOverwrite = null
        val hasPendingEntries = game.pendingEntries.isNotEmpty()
        game.pause()
        if (hasPendingEntries) boardVersion++
        elapsedSeconds = game.playingDuration / 1000L
        onStateChanged?.invoke()
    }

    fun resume() {
        game.resume()
        elapsedSeconds = game.playingDuration / 1000L
    }

    fun selectCell(row: Int, col: Int) {
        pendingOverwrite = null
        selectedRow = row
        selectedCol = col
        if (row in 0..8 && col in 0..8) {
            val cell = game.board.getCell(row, col)
            if (cell.value != 0 && sameValueHighlightMode != SameValueHighlightMode.NONE) {
                highlightedKeypadDigit = 0
                if (inputMethod == InputMethodMode.CONTROL_PANEL) {
                    selectedKeypadDigit = 0
                }
            }
        }
    }

    /**
     * Handles a board tap at a position inside the cell (fractions 0..1), applying the cell tap safety zone.
     * Returns false when the tap was ignored.
     */
    fun onCellTapped(row: Int, col: Int, xInCell: Float, yInCell: Float): Boolean {
        if (isInputBlocked) return false
        val target = resolveTapTarget(
            game.board, row, col, xInCell, yInCell, inputMethod, editMode, selectedKeypadDigit, isEraseArmed,
            tapSafetyZone, tapSafetyZoneMode
        )
        if (target !is TapTarget.Cell || rejectClashingDigit(target.row, target.col)) return false
        onCellClicked(target.row, target.col)
        return true
    }

    /**
     * Refuses the armed digit in this cell if it clashes, leaving the board and the selection as they are. Values that still wait for
     * the mistake delay clash too: a repeated digit does not tell which of the two is right.
     */
    private fun rejectClashingDigit(row: Int, col: Int): Boolean {
        val cell = game.board.getCell(row, col)
        val digit = selectedKeypadDigit
        if (!isClashingDigitRejected || inputMethod != InputMethodMode.INSERT_ON_TAP || editMode != SudokuEditMode.VALUE) return false
        if (digit == 0 || digit == cell.value || !cell.isEditable || game.board.isEditMode) return false
        if (!game.board.hasConflict(cell, digit) && !shouldConfirmOverwrite(cell, digit)) return false
        onDigitRejected?.invoke()
        return true
    }

    fun onCellClicked(row: Int, col: Int) {
        if (isInputBlocked) return
        val cell = game.board.getCell(row, col)

        when (inputMethod) {
            InputMethodMode.CONTROL_PANEL -> {
                selectCell(row, col)
            }
            InputMethodMode.INSERT_ON_TAP -> {
                val isPencilMarksEnabled = editMode == SudokuEditMode.CORNER_NOTE || editMode == SudokuEditMode.CENTER_NOTE
                if (isPencilMarksEnabled && cell.isEditable && cell.value != 0) {
                    return
                }
                if (!cell.isEditable && !game.board.isEditMode) {
                    // Bidirectional selection: tapping a given selects that number for stamping (or deselects if already selected)
                    selectCell(row, col)
                    clearHintHighlights()
                    if (sameValueHighlightMode != SameValueHighlightMode.NONE) {
                        selectedKeypadDigit = if (selectedKeypadDigit == cell.value) 0 else cell.value
                    }
                } else {
                    selectCell(row, col)
                    if (selectedKeypadDigit in 1..9) {
                        clearHintHighlights()
                        when (editMode) {
                            SudokuEditMode.VALUE -> {
                                val newVal = if (cell.value == selectedKeypadDigit) 0 else selectedKeypadDigit
                                if (shouldConfirmOverwrite(cell, newVal)) {
                                    pendingOverwrite = PendingOverwrite(cell, newVal)
                                    return
                                }
                                game.setCellValue(cell, newVal, isManual = true)
                            }
                            SudokuEditMode.CORNER_NOTE -> {
                                val newMarks = cell.primaryMarks.toggleNumber(selectedKeypadDigit)
                                game.setCellPrimaryMarks(cell, newMarks, isManual = true)
                            }
                            SudokuEditMode.CENTER_NOTE -> {
                                val newMarks = cell.secondaryMarks.toggleNumber(selectedKeypadDigit)
                                game.setCellSecondaryMarks(cell, newMarks, isManual = true)
                            }
                            SudokuEditMode.COLOR -> {
                                setCellColor(selectedKeypadDigit)
                                return
                            }
                        }
                        boardVersion++
                        isCompleted = game.board.isSolved
                        onStateChanged?.invoke()
                    } else if (isEraseArmed) {
                        eraseSelectedCell()
                    }
                }
            }
            InputMethodMode.POPUP_DIAL -> {
                selectCell(row, col)
                if (cell.isEditable || game.board.isEditMode) {
                    if (cell.value != 0 && (editMode == SudokuEditMode.CORNER_NOTE || editMode == SudokuEditMode.CENTER_NOTE)) {
                        editMode = SudokuEditMode.VALUE
                    }
                    if (cell.value != 0 && sameValueHighlightMode != SameValueHighlightMode.NONE) {
                        clearHintHighlights()
                        selectedKeypadDigit = cell.value
                    }
                    showPopupDial = true
                } else if (cell.value != 0) {
                    clearHintHighlights()
                    if (sameValueHighlightMode != SameValueHighlightMode.NONE) {
                        selectedKeypadDigit = if (selectedKeypadDigit == cell.value) 0 else cell.value
                    }
                }
            }
        }
    }

    fun onKeypadDigitClicked(digit: Int) {
        if (isInputBlocked) return
        clearHintHighlights()
        when (inputMethod) {
            InputMethodMode.CONTROL_PANEL -> {
                inputDigit(digit)
            }
            InputMethodMode.INSERT_ON_TAP -> {
                // The armed digit replaces a long-press highlight only when it highlights the board itself.
                if (sameValueHighlightMode != SameValueHighlightMode.NONE) highlightedKeypadDigit = 0
                selectedKeypadDigit = if (selectedKeypadDigit == digit) 0 else digit
            }
            InputMethodMode.POPUP_DIAL -> {
                // The bottom keypad is shown only when a highlighting toggle is on; a tap works like a long-press.
                togglePopupDialHighlightedDigit(digit)
            }
        }
    }

    fun onKeypadDigitLongClicked(digit: Int) {
        if (isInputBlocked || !isKeypadHighlightingEnabled) return
        clearHintHighlights()
        if (inputMethod == InputMethodMode.POPUP_DIAL) {
            togglePopupDialHighlightedDigit(digit)
        } else {
            highlightedKeypadDigit = if (highlightedKeypadDigit == digit) 0 else digit
        }
    }

    private fun togglePopupDialHighlightedDigit(digit: Int) {
        highlightedKeypadDigit = 0
        selectedKeypadDigit = if (selectedKeypadDigit == digit) 0 else digit
    }

    fun cycleInputMethod(allowed: List<InputMethodMode> = InputMethodMode.entries): InputMethodMode {
        pendingOverwrite = null
        val list = if (allowed.isNotEmpty()) allowed else InputMethodMode.entries
        val currentIndex = list.indexOf(inputMethod)
        val nextIndex = if (currentIndex >= 0) (currentIndex + 1) % list.size else 0
        inputMethod = list[nextIndex]
        selectedKeypadDigit = 0
        isEraseArmed = false
        highlightedKeypadDigit = 0
        showPopupDial = false
        if (inputMethod == InputMethodMode.POPUP_DIAL) {
            val cell = selectedCell
            val isModifiable = cell != null && (cell.isEditable || game.board.isEditMode)
            if (isModifiable && cell.value != 0 && (editMode == SudokuEditMode.CORNER_NOTE || editMode == SudokuEditMode.CENTER_NOTE)) {
                editMode = SudokuEditMode.VALUE
            }
        }
        onInputMethodChanged?.invoke(inputMethod)
        return inputMethod
    }

    private val isPencilMarksMode: Boolean
        get() = editMode == SudokuEditMode.CORNER_NOTE || editMode == SudokuEditMode.CENTER_NOTE

    // Pencil marks can't be edited in a cell that has a value; the edit mode is kept and the input is ignored.
    private fun isPencilMarksModeOnFilledCell(cell: Cell): Boolean = isPencilMarksMode && cell.value != 0

    fun inputDigit(digit: Int) {
        clearHintHighlights()
        val cell = selectedCell ?: return
        if (!cell.isEditable && !game.board.isEditMode) return
        if (isPencilMarksModeOnFilledCell(cell)) return

        when (editMode) {
            SudokuEditMode.VALUE -> {
                val newVal = if (cell.value == digit) 0 else digit
                if (shouldConfirmOverwrite(cell, newVal)) {
                    pendingOverwrite = PendingOverwrite(cell, newVal)
                    showPopupDial = false
                    return
                }
                game.setCellValue(cell, newVal, isManual = true)
                syncPopupHighlightToCellValue(cell)
            }
            SudokuEditMode.CORNER_NOTE -> {
                val newMarks = cell.primaryMarks.toggleNumber(digit)
                game.setCellPrimaryMarks(cell, newMarks, isManual = true)
            }
            SudokuEditMode.CENTER_NOTE -> {
                val newMarks = cell.secondaryMarks.toggleNumber(digit)
                game.setCellSecondaryMarks(cell, newMarks, isManual = true)
            }
            SudokuEditMode.COLOR -> {
                setCellColor(digit)
                return
            }
        }
        boardVersion++
        isCompleted = game.board.isSolved
        onStateChanged?.invoke()
    }

    fun eraseSelectedCell() {
        pendingOverwrite = null
        clearHintHighlights()
        val cell = selectedCell ?: return
        if (!cell.isEditable && !game.board.isEditMode) return
        if (isPencilMarksModeOnFilledCell(cell)) return

        when (editMode) {
            SudokuEditMode.VALUE -> {
                if (cell.value != 0) {
                    game.setCellValue(cell, 0, isManual = true)
                    syncPopupHighlightToCellValue(cell)
                }
            }
            SudokuEditMode.CORNER_NOTE -> {
                if (!cell.primaryMarks.isEmpty) {
                    game.setCellPrimaryMarks(cell, CellMarks.EMPTY, isManual = true)
                }
            }
            SudokuEditMode.CENTER_NOTE -> {
                if (!cell.secondaryMarks.isEmpty) {
                    game.setCellSecondaryMarks(cell, CellMarks.EMPTY, isManual = true)
                }
            }
            SudokuEditMode.COLOR -> {
                if (cell.color != 0) {
                    game.setCellColor(cell, 0, isManual = true)
                }
            }
        }
        boardVersion++
        isCompleted = game.board.isSolved
        onStateChanged?.invoke()
    }

    fun undo() = stepInHistory { game.undo() }

    fun redo() = stepInHistory { game.redo() }

    private fun stepInHistory(step: () -> Cell?) {
        pendingOverwrite = null
        clearHintHighlights()
        step()?.let { changed ->
            selectedRow = changed.rowIndex
            selectedCol = changed.columnIndex
            syncPopupHighlightToCellValue(changed)
        }
        boardVersion++
        isCompleted = game.board.isSolved
        onStateChanged?.invoke()
    }

    fun findNextStepHint(hintLevel: HintLevels = HintLevels.LEVEL1): NextStep {
        // The hint works with the pencil marks as they are once the entered values have removed theirs.
        game.settlePendingEntries()
        val nextStep = NextStepHint(hintStringResolver, game.board, hintLevel).getNextStepHint()
        if (nextStep.nextStepState == NextStepStates.STEP_FOUND) {
            val signature = nextStep.getNextStepSignature()
            var currentUsage = game.hintUsage ?: 0
            val previousLevel = lastHintLevel
            if (!hasMoveSinceHint && signature == lastHintSignature && previousLevel != null) {
                if (hintLevel.getHintUsageValue() > previousLevel.getHintUsageValue()) {
                    currentUsage += (hintLevel.getHintUsageValue() - previousLevel.getHintUsageValue())
                    lastHintLevel = hintLevel
                }
            } else {
                currentUsage += hintLevel.getHintUsageValue()
                lastHintLevel = hintLevel
                lastHintSignature = signature
                hasMoveSinceHint = false
            }
            val snapshot = game.board.serialize()
            lastHintBoardSnapshot = snapshot
            game.hintUsage = currentUsage
            boardVersion++
            applyHint(nextStep)
            onStateChanged?.invoke()
            lastHintLevel?.let { lvl ->
                onHintStateChanged?.invoke(lvl, signature, snapshot)
            }
        } else {
            lastHintLevel = null
            lastHintSignature = ""
            lastHintBoardSnapshot = null
            hasMoveSinceHint = false
            clearHintHighlights()
            onHintStateCleared?.invoke()
        }
        return nextStep
    }

    fun applyHintHighlights(cellsToHighlight: Map<HintHighlight, List<Pair<Int, Int>>>) {
        clearHintHighlights()
        cellsToHighlight.forEach { (highlight, cellList) ->
            cellList.forEach { (r, c) ->
                game.board.getCell(r, c).hintHighlight = highlight
            }
        }
        cellsToHighlight[HintHighlight.TARGET]?.firstOrNull()?.let { (r, c) ->
            selectedRow = r
            selectedCol = c
        }
        isStrategyHighlightActive = cellsToHighlight.isNotEmpty()
        boardVersion++
    }

    fun applyHint(nextStep: NextStep) {
        clearHintHighlights()
        val cellsToHighlight = nextStep.cellsToHighlight
        cellsToHighlight.forEach { (highlight, cellList) ->
            cellList.forEach { (r, c) ->
                game.board.getCell(r, c).hintHighlight = highlight
            }
        }
        val targetCellPos = cellsToHighlight[HintHighlight.TARGET]?.firstOrNull()
            ?: nextStep.chainLinks.firstOrNull()
        targetCellPos?.let { (r, c) ->
            selectedRow = r
            selectedCol = c
        }
        activeHintCandidates = nextStep.candidatesToHighlight
        activeHintChainLinks = nextStep.chainLinks
        activeHintErrorCells = nextStep.errorHighlightCells
        isStrategyHighlightActive = cellsToHighlight.isNotEmpty() ||
                nextStep.candidatesToHighlight.isNotEmpty() ||
                nextStep.chainLinks.isNotEmpty() ||
                nextStep.errorHighlightCells.isNotEmpty()
        boardVersion++
    }

    fun clearHintHighlights() {
        var changed = false
        for (r in 0..8) {
            for (c in 0..8) {
                val cell = game.board.getCell(r, c)
                if (cell.hintHighlight != HintHighlight.NONE) {
                    cell.hintHighlight = HintHighlight.NONE
                    changed = true
                }
            }
        }
        if (activeHintCandidates.isNotEmpty() || activeHintChainLinks.isNotEmpty() || activeHintErrorCells.isNotEmpty() || isStrategyHighlightActive) {
            activeHintCandidates = emptyMap()
            activeHintChainLinks = emptyList()
            activeHintErrorCells = emptyList()
            isStrategyHighlightActive = false
            changed = true
        }
        if (changed) boardVersion++
    }

    fun setCellColor(colorIndex: Int) {
        clearHintHighlights()
        val cell = selectedCell ?: return
        if (cell.isEditable || game.board.isEditMode) {
            val newColor = if (cell.color == colorIndex) 0 else colorIndex
            game.setCellColor(cell, newColor, isManual = true)
            boardVersion++
            onStateChanged?.invoke()
        }
    }

    fun applyNextStep(nextStep: NextStep) {
        val maxLevelValue = HintLevels.LEVEL4.getHintUsageValue()
        var currentUsage = game.hintUsage ?: 0
        val previousLevel = lastHintLevel
        val signature = nextStep.getNextStepSignature()
        val additionalTokens = if (!hasMoveSinceHint && signature == lastHintSignature && previousLevel != null) {
            maxOf(0, maxLevelValue - previousLevel.getHintUsageValue()) + 1
        } else {
            maxLevelValue + 1
        }
        currentUsage += additionalTokens
        game.hintUsage = currentUsage

        var lastModifiedCell: Cell? = null

        for ((value, cells) in nextStep.nextStepActionSetValues) {
            for (cell in cells) {
                game.setCellValue(cell, value, isManual = true)
                lastModifiedCell = cell
            }
        }
        for ((candidate, cells) in nextStep.nextStepActionRemoveCandidates) {
            for (cell in cells) {
                game.removeNumberFromCellPrimaryMarks(cell, candidate, isManual = true)
                lastModifiedCell = cell
            }
        }
        if (nextStep.nextStepActionSetValues.isEmpty() && nextStep.nextStepActionRemoveCandidates.isEmpty()) {
            solveSelectedCell()
        } else {
            lastModifiedCell?.let { cell ->
                selectedRow = cell.rowIndex
                selectedCol = cell.columnIndex
            }
        }
        lastHintLevel = null
        lastHintSignature = ""
        lastHintBoardSnapshot = null
        hasMoveSinceHint = true
        onHintStateCleared?.invoke()
        clearHintHighlights()
        boardVersion++
        isCompleted = game.board.isSolved
        onStateChanged?.invoke()
    }

    /** Solving needs exactly one solution. Otherwise tells the user what is wrong with the puzzle and returns false. */
    fun checkSolvable(): Boolean {
        solvabilityAlert = when (game.board.solutionCount) {
            0 -> SolvabilityAlert.NO_SOLUTION
            1 -> null
            else -> SolvabilityAlert.MULTIPLE_SOLUTIONS
        }
        return solvabilityAlert == null
    }

    fun solveSelectedCell(): Boolean {
        if (!checkSolvable()) return false
        clearHintHighlights()
        val targetCell = selectedCell?.takeIf { it.isEditable && it.value == 0 } ?: run {
            (0..8).flatMap { r -> (0..8).map { c -> game.board.getCell(r, c) } }
                .firstOrNull { it.isEditable && it.value == 0 }
        }
        if (targetCell != null) {
            game.solveCell(targetCell)
            pause()
            selectedRow = targetCell.rowIndex
            selectedCol = targetCell.columnIndex
            boardVersion++
            isCompleted = game.board.isSolved
            onStateChanged?.invoke()
        }
        return true
    }

    fun clearAllMarks() {
        clearHintHighlights()
        game.clearAllMarksManual()
        boardVersion++
        onStateChanged?.invoke()
    }

    fun clearPrimaryMarks() {
        clearHintHighlights()
        game.clearAllPrimaryMarksManual()
        boardVersion++
        onStateChanged?.invoke()
    }

    fun clearSecondaryMarks() {
        clearHintHighlights()
        game.clearAllSecondaryMarksManual()
        boardVersion++
        onStateChanged?.invoke()
    }

    fun clearAllColors() {
        clearHintHighlights()
        game.clearAllColorsManual()
        boardVersion++
        onStateChanged?.invoke()
    }

    fun clearAllValues() {
        pendingOverwrite = null
        clearHintHighlights()
        game.clearAllValuesManual()
        boardVersion++
        isCompleted = game.board.isSolved
        onStateChanged?.invoke()
    }

    fun fillInValidMarks() {
        clearHintHighlights()
        game.fillInMarksManual()
        boardVersion++
        onStateChanged?.invoke()
    }

    fun fillInAllMarks() {
        clearHintHighlights()
        game.fillInMarksWithAllValuesManual()
        boardVersion++
        onStateChanged?.invoke()
    }

    fun setCheckpoint() {
        game.setUndoCheckpoint()
        boardVersion++
        onStateChanged?.invoke()
    }

    /** After several moves were undone at once: selects the cell of the last move left, and updates the pop-up highlight. */
    private fun followLastMove() {
        val lastCell = game.lastCommandCell
        if (lastCell != null) {
            selectedRow = lastCell.rowIndex
            selectedCol = lastCell.columnIndex
        }
        // With no move left the selection stays, but the value of the selected cell may have been undone.
        (lastCell ?: selectedCell?.takeIf { it.isEditable })?.let(::syncPopupHighlightToCellValue)
    }

    fun undoToCheckpoint() {
        clearHintHighlights()
        game.undoToCheckpoint()
        followLastMove()
        boardVersion++
        isCompleted = game.board.isSolved
        onStateChanged?.invoke()
    }

    fun undoToBeforeMistake() {
        if (!checkSolvable()) return
        clearHintHighlights()
        game.undoToBeforeMistake()
        followLastMove()
        boardVersion++
        isCompleted = game.board.isSolved
        onStateChanged?.invoke()
    }

    fun solvePuzzle() {
        if (!checkSolvable()) return
        clearHintHighlights()
        game.solve()
        pause()
        boardVersion++
        isCompleted = game.board.isSolved
        onStateChanged?.invoke()
    }

    fun reset(isTimeKept: Boolean = false) {
        pendingOverwrite = null
        clearHintHighlights()
        game.reset(isTimeKept)
        game.start()
        // Restarting does not end a pause, so the clock must not run yet.
        if (isPaused) game.pause()
        elapsedSeconds = game.playingDuration / 1000L
        boardVersion++
        isCompleted = false
        isViewingSolved = false
        lastHintLevel = null
        lastHintSignature = ""
        lastHintBoardSnapshot = null
        hasMoveSinceHint = true
        onHintStateCleared?.invoke()
        onStateChanged?.invoke()
    }

    fun restart() {
        reset()
    }

    var blinkingDigit by mutableStateOf(0)
        private set

    suspend fun blinkDigit(digit: Int) {
        repeat(2) {
            blinkingDigit = digit
            delay(200)
            blinkingDigit = 0
            delay(200)
        }
    }

    fun moveCellSelection(dx: Int, dy: Int): Boolean {
        val currentRow = if (selectedRow in 0..8) selectedRow else 0
        val currentCol = if (selectedCol in 0..8) selectedCol else 0
        val newRow = (currentRow + dy).coerceIn(0, 8)
        val newCol = (currentCol + dx).coerceIn(0, 8)
        if (newRow != selectedRow || newCol != selectedCol) {
            selectedRow = newRow
            selectedCol = newCol
            return true
        }
        return false
    }

    /** Selects the next cell, or the first one when none is selected. Returns false at the edge of the board. */
    fun moveSelectionByRemote(dx: Int, dy: Int): Boolean = when {
        isInputBlocked -> false
        selectedCell == null -> moveCellSelection(0, 0)
        else -> moveCellSelection(dx, dy)
    }

    /** The centre key of a remote control. Works like a tap on the selected cell; returns true when the next step is on the keypad. */
    fun pressSelectedCell(): Boolean {
        if (isInputBlocked) return false
        if (selectedCell == null) {
            moveCellSelection(0, 0)
            return false
        }
        if (inputMethod == InputMethodMode.CONTROL_PANEL) return true
        if (!rejectClashingDigit(selectedRow, selectedCol)) onCellClicked(selectedRow, selectedCol)
        return false
    }

    fun handleKeyEvent(keyEvent: KeyEvent): Boolean {
        if (keyEvent.type != KeyEventType.KeyDown || isInputBlocked) return false
        when (keyEvent.historyShortcut) {
            HistoryShortcut.UNDO -> {
                if (canUndo) undo()
                return true
            }
            HistoryShortcut.REDO -> {
                if (canRedo) redo()
                return true
            }
            null -> {}
        }
        when (keyEvent.key) {
            Key.DirectionUp -> return moveCellSelection(0, -1)
            Key.DirectionDown -> return moveCellSelection(0, 1)
            Key.DirectionLeft -> return moveCellSelection(-1, 0)
            Key.DirectionRight -> return moveCellSelection(1, 0)
            Key.Zero,
            Key.NumPad0,
            Key.Spacebar,
            Key.Backspace,
            Key.Delete -> {
                val cell = selectedCell ?: return false
                if (!cell.isEditable && !game.board.isEditMode) return false
                when {
                    keyEvent.isAltPressed -> setPrimaryMarksFromKeyboard(cell, CellMarks.EMPTY)
                    keyEvent.isShiftPressed -> setSecondaryMarksFromKeyboard(cell, CellMarks.EMPTY)
                    else -> eraseSelectedCell()
                }
                return true
            }
            else -> {}
        }
        val digit = when (keyEvent.key) {
            Key.One, Key.NumPad1 -> 1
            Key.Two, Key.NumPad2 -> 2
            Key.Three, Key.NumPad3 -> 3
            Key.Four, Key.NumPad4 -> 4
            Key.Five, Key.NumPad5 -> 5
            Key.Six, Key.NumPad6 -> 6
            Key.Seven, Key.NumPad7 -> 7
            Key.Eight, Key.NumPad8 -> 8
            Key.Nine, Key.NumPad9 -> 9
            else -> null
        }
        if (digit != null) {
            val cell = selectedCell ?: return false
            if (!cell.isEditable && !game.board.isEditMode) return false
            when {
                keyEvent.isAltPressed -> setPrimaryMarksFromKeyboard(cell, cell.primaryMarks.toggleNumber(digit))
                keyEvent.isShiftPressed && areSecondaryMarksEnabled -> setSecondaryMarksFromKeyboard(cell, cell.secondaryMarks.toggleNumber(digit))
                else -> inputDigit(digit)
            }
            return true
        }
        return false
    }

    private fun setPrimaryMarksFromKeyboard(cell: Cell, marks: CellMarks) {
        game.setCellPrimaryMarks(cell, marks, isManual = true)
        boardVersion++
        onStateChanged?.invoke()
    }

    private fun setSecondaryMarksFromKeyboard(cell: Cell, marks: CellMarks) {
        game.setCellSecondaryMarks(cell, marks, isManual = true)
        boardVersion++
        onStateChanged?.invoke()
    }
}
