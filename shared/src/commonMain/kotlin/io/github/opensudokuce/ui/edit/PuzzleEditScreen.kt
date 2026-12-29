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

package io.github.opensudokuce.ui.edit

import io.github.opensudokuce.ui.common.EmojiSizedIcon
import io.github.opensudokuce.ui.common.IconLabel
import io.github.opensudokuce.ui.game.keypadHeight
import io.github.opensudokuce.ui.game.keypadWidth
import io.github.opensudokuce.ui.game.narrowKeypadWidth
import io.github.opensudokuce.ui.game.resolveLargePortraitLayout
import io.github.opensudokuce.ui.game.resolveSquareScreenLayout
import io.github.opensudokuce.ui.game.resolveLargeLandscapeLayout
import io.github.opensudokuce.ui.common.LocalWindowSizing
import io.github.opensudokuce.ui.dialog.PuzzleTitleField
import io.github.opensudokuce.game.io.SudokuImportExport
import io.github.opensudokuce.game.io.UnreadableImportFileException
import opensudoku.shared.generated.resources.more_options
import opensudoku.shared.generated.resources.puzzle_not_playable_yet
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import io.github.opensudokuce.ui.common.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import io.github.opensudokuce.ui.common.DropdownMenu
import io.github.opensudokuce.ui.common.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import io.github.opensudokuce.game.FolderInfo
import io.github.opensudokuce.game.Cell
import io.github.opensudokuce.game.SudokuBoard
import io.github.opensudokuce.game.SudokuGame
import io.github.opensudokuce.game.SudokuSolver
import io.github.opensudokuce.game.currentTimeMillis
import io.github.opensudokuce.game.suid.SuidGenerator3F
import io.github.opensudokuce.platform.BackHandler
import io.github.opensudokuce.gui.settings.DigitCountMode
import io.github.opensudokuce.gui.settings.SameValueHighlightMode
import io.github.opensudokuce.gui.settings.TouchHighlight
import io.github.opensudokuce.gui.settings.WrongValueHighlightMode
import io.github.opensudokuce.ui.board.SudokuBoardCanvas
import io.github.opensudokuce.ui.common.HistoryShortcut
import io.github.opensudokuce.ui.common.MenuItemLabel
import io.github.opensudokuce.ui.common.OpenSudokuTopBar
import io.github.opensudokuce.ui.common.historyShortcut
import io.github.opensudokuce.settings.LocalGameSettingsRepository
import io.github.opensudokuce.ui.control.SudokuIcons
import io.github.opensudokuce.ui.control.SudokuKeypad
import io.github.opensudokuce.ui.dialog.CopyToClipboardDialog
import io.github.opensudokuce.ui.theme.LocalSudokuColors
import io.github.opensudokuce.ui.theme.getContrastingContentColor
import io.github.opensudokuce.ui.tv.LocalIsTv
import io.github.opensudokuce.ui.tv.isRemoteNavigation
import io.github.opensudokuce.ui.tv.rememberBoardRemote
import io.github.opensudokuce.ui.tv.remoteTextField
import opensudoku.shared.generated.resources.Res
import org.jetbrains.compose.resources.stringResource
import opensudoku.shared.generated.resources.are_you_sure_you_want_to_clear_all_clues_from_this_board
import opensudoku.shared.generated.resources.cancel
import opensudoku.shared.generated.resources.check
import opensudoku.shared.generated.resources.clear
import opensudoku.shared.generated.resources.clear_board
import opensudoku.shared.generated.resources.clear_board_2
import opensudoku.shared.generated.resources.copy_to_clipboard
import opensudoku.shared.generated.resources.discard
import opensudoku.shared.generated.resources.discard_changes
import opensudoku.shared.generated.resources.hint_apply_nextstep
import opensudoku.shared.generated.resources.move_right_on_insert
import opensudoku.shared.generated.resources.move_right_on_insert_off
import opensudoku.shared.generated.resources.move_right_on_insert_on
import opensudoku.shared.generated.resources.ok
import opensudoku.shared.generated.resources.paste_puzzle
import opensudoku.shared.generated.resources.paste_puzzle_string
import opensudoku.shared.generated.resources.paste_puzzle_string_81_digits_dots_or_suid
import opensudoku.shared.generated.resources.save
import opensudoku.shared.generated.resources.settings
import opensudoku.shared.generated.resources.do_you_want_to_save_anyway
import opensudoku.shared.generated.resources.puzzle_already_exists
import opensudoku.shared.generated.resources.save_anyway
import opensudoku.shared.generated.resources.save_incomplete_puzzle
import opensudoku.shared.generated.resources.save_to_folder
import opensudoku.shared.generated.resources.redo
import opensudoku.shared.generated.resources.undo
import opensudoku.shared.generated.resources.you_have_unsaved_changes_to_this_puzzle_are_you_sure_you_want_to_discard_them
import opensudoku.shared.generated.resources.folder_number
import opensudoku.shared.generated.resources.invalid_empty_puzzle
import opensudoku.shared.generated.resources.pasted_puzzle_from_clipboard
import opensudoku.shared.generated.resources.invalid_puzzle_format_paste
import opensudoku.shared.generated.resources.solvability_solvable_title
import opensudoku.shared.generated.resources.solvability_no_solution_title
import opensudoku.shared.generated.resources.solvability_multiple_solutions_title
import opensudoku.shared.generated.resources.solvability_solvable_message
import opensudoku.shared.generated.resources.solvability_no_solution_message
import opensudoku.shared.generated.resources.solvability_multiple_solutions_message
import opensudoku.shared.generated.resources.save_puzzle_without_solution_confirm
import opensudoku.shared.generated.resources.save_puzzle_with_multiple_solutions_confirm

sealed interface SolvabilityStatus {
    data object Solvable : SolvabilityStatus
    data object NoSolution : SolvabilityStatus
    data object MultipleSolutions : SolvabilityStatus
}

@Composable
fun PuzzleEditScreen(
    puzzleId: Long? = null,
    initialFolderId: Long? = null,
    availableFolders: List<FolderInfo> = emptyList(),
    initialGame: SudokuGame? = null,
    onSavePuzzle: (SudokuGame, Long) -> Unit,
    onNavigateBack: () -> Unit,
    onSettingsClicked: (() -> Unit)? = null,
    findFolderWithPuzzle: (clues: String) -> String? = { null },
    editSession: PuzzleEditSession? = null,
    modifier: Modifier = Modifier
) {
    val colors = LocalSudokuColors.current
    val clipboardManager = LocalClipboardManager.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    // The session outlives the screen while it stays on the back stack (e.g. while Settings is open).
    val session = editSession ?: remember(puzzleId) { PuzzleEditSession() }

    // Unsaved edits (81 digits) and folder choice also survive Android rebuilding the screen or closing
    // the app in the background.
    var unsavedValues by rememberSaveable(puzzleId) { mutableStateOf<String?>(null) }
    var savedPickedFolderId by rememberSaveable(puzzleId) { mutableStateOf<Long?>(null) }
    var savedIsModified by rememberSaveable(puzzleId) { mutableStateOf(false) }
    var unsavedTitle by rememberSaveable(puzzleId) { mutableStateOf<String?>(null) }
    var savedPastedClues by rememberSaveable(puzzleId) { mutableStateOf<String?>(null) }
    var savedPastedDefinition by rememberSaveable(puzzleId) { mutableStateOf<ByteArray?>(null) }

    // Read before the session's unsaved edits are put on the board.
    val savedPuzzle = remember(puzzleId, initialGame) {
        initialGame?.takeIf { puzzleId != null && session.game == null }?.let { StoredPuzzle(it.clues, it.title, it.definitionData) } ?: session.savedPuzzle
    }
    SideEffect { session.savedPuzzle = savedPuzzle }

    val game = remember(session, initialGame) {
        session.game ?: (initialGame ?: SudokuGame.createEmptyGame(isEditMode = true).apply {
            if (initialFolderId != null) folderId = initialFolderId
        }).apply {
            unsavedValues?.let { board.setCells(SudokuBoard.fromString(it, isEditMode = true).cells) }
            if (savedIsModified) title = unsavedTitle
            session.pasted = savedPastedClues?.let { StoredPuzzle(it, unsavedTitle, savedPastedDefinition) }
            session.isModified = savedIsModified
            session.pickedFolderId = savedPickedFolderId
            session.game = this
        }
    }
    var isModified by session::isModified
    var pickedFolderId by session::pickedFolderId

    var selectedFolderId by remember(availableFolders, initialFolderId) {
        val defaultId = pickedFolderId ?: initialFolderId ?: initialGame?.folderId ?: availableFolders.firstOrNull()?.id ?: 1L
        mutableStateOf(defaultId)
    }

    var selectedRow by session::selectedRow
    var selectedCol by session::selectedCol
    var boardVersion by remember { mutableStateOf(0) }

    LaunchedEffect(boardVersion, isModified, pickedFolderId) {
        savedIsModified = isModified
        savedPickedFolderId = pickedFolderId
        if (isModified) {
            unsavedValues = game.clues
            unsavedTitle = game.title
            savedPastedClues = session.pasted?.clues
            savedPastedDefinition = session.pasted?.definition?.takeIf { it.size <= MAX_SAVED_DEFINITION_SIZE }
        }
    }

    // Dialog & menu states
    var showOptionsMenu by remember { mutableStateOf(false) }
    var showFolderMenu by remember { mutableStateOf(false) }
    var showFolderDialog by remember { mutableStateOf(false) }
    val settingsRepository = LocalGameSettingsRepository.current
    var isMoveRightOnInsert by remember { mutableStateOf(settingsRepository?.isEditorMoveRightOnInsert ?: false) }
    val isBoardHighlighting = settingsRepository?.isHighlightSimilar ?: true
    val isKeypadHighlighting = settingsRepository?.isKeypadHighlightingEnabled ?: true
    val highlightStyle = settingsRepository?.sameValueHighlightStyle ?: SameValueHighlightMode.NUMBERS_AND_MARK_VALUES
    val selectedFont = settingsRepository?.selectedFont ?: "123456789"
    var highlightedValue by session::highlightedValue
    val focusRequester = remember { FocusRequester() }
    val isTv = LocalIsTv.current
    val boardRemote = rememberBoardRemote()
    var showDiscardDialog by remember { mutableStateOf(false) }
    var showClearConfirmDialog by remember { mutableStateOf(false) }
    var showSolvabilityDialog by remember { mutableStateOf<SolvabilityStatus?>(null) }
    var folderWithSamePuzzle by remember { mutableStateOf<String?>(null) }
    var showSaveWarningDialog by remember { mutableStateOf<SolvabilityStatus?>(null) }
    var showCopyDialog by remember { mutableStateOf(false) }
    var showPasteDialog by remember { mutableStateOf(false) }
    var pasteInputText by remember { mutableStateOf("") }

    val isCreatingNew = puzzleId == null || puzzleId <= 0L
    val moveRightOnMessage = stringResource(Res.string.move_right_on_insert_on)
    val moveRightOffMessage = stringResource(Res.string.move_right_on_insert_off)
    val emptyPuzzleMessage = stringResource(Res.string.invalid_empty_puzzle)
    val pastedPuzzleMessage = stringResource(Res.string.pasted_puzzle_from_clipboard)
    val invalidPuzzleFormatMessage = stringResource(Res.string.invalid_puzzle_format_paste)
    val notPlayableMessage = stringResource(Res.string.puzzle_not_playable_yet)

    val selectedFolder = availableFolders.firstOrNull { it.id == selectedFolderId }
    val folderDisplayName = selectedFolder?.name ?: stringResource(Res.string.folder_number, selectedFolderId)

    boardVersion // Read to trigger recomposition on board changes

    val digitsCount = remember(boardVersion) {
        (1..9).associateWith { game.board.valuesUseCount[it] }
    }

    fun handleBack() {
        if (isModified) {
            showDiscardDialog = true
        } else {
            onNavigateBack()
        }
    }

    BackHandler(enabled = true) {
        handleBack()
    }
    BackHandler(enabled = boardRemote.isBackToBoard) {
        boardRemote.focusBoard()
    }

    fun checkSolvability(): SolvabilityStatus {
        val solutions = SudokuSolver.countSolutions(game.board, 2)
        return when (solutions) {
            1 -> SolvabilityStatus.Solvable
            0 -> SolvabilityStatus.NoSolution
            else -> SolvabilityStatus.MultipleSolutions
        }
    }

    /** Gives the puzzle the definition, with its author, that belongs to its present digits; other digits make a puzzle without one. */
    fun updateDefinition() {
        val clues = game.clues
        game.definitionData = listOfNotNull(session.pasted, savedPuzzle).firstOrNull { it.clues == clues }?.definition
    }

    fun saveToFolder() {
        updateDefinition()
        game.folderId = selectedFolderId
        game.board.cells.forEach { row ->
            row.forEach { cell ->
                cell.isEditable = cell.value == 0
            }
        }
        game.reset()
        game.created = currentTimeMillis()
        game.ratingLevel = 0
        game.ratingValue = 0
        onSavePuzzle(game, selectedFolderId)
        onNavigateBack()
    }

    // A puzzle saved for the first time asks for its folder; an existing one stays in its folder.
    fun savePuzzle() {
        if (isCreatingNew && availableFolders.isNotEmpty()) {
            showFolderDialog = true
        } else {
            saveToFolder()
        }
    }

    /** Asks first if another puzzle has the same clues, unless the clues of an existing puzzle did not change. */
    fun executeSave() {
        val clues = game.clues
        val folderName = if (clues == savedPuzzle?.clues) null else findFolderWithPuzzle(clues)
        if (folderName == null) savePuzzle() else folderWithSamePuzzle = folderName
    }

    fun clearSelectedCell() {
        if (selectedRow in 0..8 && selectedCol in 0..8) {
            game.setCellValue(game.board.getCell(selectedRow, selectedCol), 0, isManual = true)
            boardVersion++
            isModified = true
        }
    }

    // Selects the next cell to the right, continuing on the next row and wrapping to the first cell.
    fun moveSelectionRight() {
        val next = (selectedRow * 9 + selectedCol + 1) % 81
        selectedRow = next / 9
        selectedCol = next % 9
    }

    fun selectCell(row: Int, col: Int) {
        selectedRow = row
        selectedCol = col
        if (isBoardHighlighting) highlightedValue = game.board.getCell(row, col).value
    }

    fun enterDigit(digit: Int) {
        if (selectedRow !in 0..8 || selectedCol !in 0..8) return
        val cell = game.board.getCell(selectedRow, selectedCol)
        val newDigit = if (cell.value == digit) 0 else digit
        game.setCellValue(cell, newDigit, isManual = true)
        if (newDigit != 0 && isMoveRightOnInsert) moveSelectionRight()
        // The highlight follows the selected cell, which auto-advance may have moved.
        if (isBoardHighlighting) highlightedValue = game.board.getCell(selectedRow, selectedCol).value
        boardVersion++
        isModified = true
    }

    /** Selects the cell changed by an undone or redone move. */
    fun onHistoryStep(changed: Cell?) {
        if (changed != null) selectCell(changed.rowIndex, changed.columnIndex)
        boardVersion++
        isModified = true
    }

    fun undo() {
        if (game.hasSomethingToUndo()) onHistoryStep(game.undo())
    }

    fun redo() {
        if (game.hasSomethingToRedo()) onHistoryStep(game.redo())
    }

    /** Selects the next cell, or the first one when none is selected. Returns false at the edge of the board. */
    fun moveSelectionByRemote(dx: Int, dy: Int): Boolean {
        val isNothingSelected = selectedRow !in 0..8 || selectedCol !in 0..8
        val row = if (isNothingSelected) 0 else selectedRow + dy
        val col = if (isNothingSelected) 0 else selectedCol + dx
        if (row !in 0..8 || col !in 0..8) return false
        selectCell(row, col)
        return true
    }

    fun handleKeyEvent(event: KeyEvent): Boolean {
        if (event.type != KeyEventType.KeyDown) return false
        when (event.historyShortcut) {
            HistoryShortcut.UNDO -> {
                undo()
                return true
            }
            HistoryShortcut.REDO -> {
                redo()
                return true
            }
            null -> {}
        }
        if (selectedRow !in 0..8 || selectedCol !in 0..8) {
            if (event.key in arrowKeys) {
                selectCell(0, 0)
                return true
            }
            return false
        }
        when (event.key) {
            Key.DirectionUp -> selectCell((selectedRow + 8) % 9, selectedCol)
            Key.DirectionDown -> selectCell((selectedRow + 1) % 9, selectedCol)
            Key.DirectionLeft -> selectCell(selectedRow, (selectedCol + 8) % 9)
            Key.DirectionRight -> selectCell(selectedRow, (selectedCol + 1) % 9)
            Key.Zero, Key.NumPad0, Key.Spacebar, Key.Backspace, Key.Delete -> clearSelectedCell()
            else -> {
                val digit = digitKeys[event.key] ?: return false
                enterDigit(digit)
            }
        }
        return true
    }

    fun onSaveClicked() {
        if (game.board.isEmpty) {
            scope.launch {
                snackbarHostState.showSnackbar(emptyPuzzleMessage)
            }
            return
        }

        val status = checkSolvability()
        if (status == SolvabilityStatus.Solvable) {
            executeSave()
        } else {
            showSaveWarningDialog = status
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            OpenSudokuTopBar(
                title = "",
                onNavigateBack = ::handleBack,
                actions = {
                    val canUndo = game.hasSomethingToUndo()
                    IconButton(
                        modifier = Modifier.size(40.dp),
                        onClick = ::undo,
                        enabled = canUndo
                    ) {
                        Icon(
                            imageVector = SudokuIcons.Undo,
                            contentDescription = stringResource(Res.string.undo),
                            tint = colors.keypadButtonContent.copy(alpha = if (canUndo) 1f else 0.3f)
                        )
                    }

                    val canRedo = game.hasSomethingToRedo()
                    IconButton(
                        modifier = Modifier.size(40.dp),
                        onClick = ::redo,
                        enabled = canRedo
                    ) {
                        Icon(
                            imageVector = SudokuIcons.Redo,
                            contentDescription = stringResource(Res.string.redo),
                            tint = colors.keypadButtonContent.copy(alpha = if (canRedo) 1f else 0.3f)
                        )
                    }

                    IconButton(onClick = { showSolvabilityDialog = checkSolvability() }, modifier = Modifier.size(40.dp)) {
                        Icon(
                            imageVector = SudokuIcons.Check,
                            contentDescription = stringResource(Res.string.check),
                            tint = colors.keypadButtonContent
                        )
                    }

                    IconButton(
                        onClick = ::onSaveClicked,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            imageVector = SudokuIcons.Save,
                            contentDescription = stringResource(Res.string.save),
                            tint = colors.keypadButtonContent
                        )
                    }

                    // Overflow Menu
                    Box {
                        IconButton(onClick = { showOptionsMenu = true }, modifier = Modifier.size(40.dp)) {
                            EmojiSizedIcon(SudokuIcons.More, stringResource(Res.string.more_options), colors.keypadButtonContent, 22.sp)
                        }

                        DropdownMenu(
                            expanded = showOptionsMenu,
                            onDismissRequest = { showOptionsMenu = false },
                            maxHeight = 280.dp
                        ) {
                            DropdownMenuItem(
                                text = { MenuItemLabel(SudokuIcons.Eraser, stringResource(Res.string.clear_board), color = Color(0xFFD32F2F)) },
                                onClick = {
                                    showOptionsMenu = false
                                    showClearConfirmDialog = true
                                }
                            )
                            DropdownMenuItem(
                                text = { MenuItemLabel(SudokuIcons.Copy, stringResource(Res.string.copy_to_clipboard)) },
                                onClick = {
                                    showOptionsMenu = false
                                    updateDefinition()
                                    showCopyDialog = true
                                }
                            )
                            DropdownMenuItem(
                                text = { MenuItemLabel(SudokuIcons.Paste, stringResource(Res.string.paste_puzzle)) },
                                onClick = {
                                    showOptionsMenu = false
                                    pasteInputText = clipboardManager.getText()?.text ?: ""
                                    showPasteDialog = true
                                }
                            )
                            DropdownMenuItem(
                                text = { MenuItemLabel(SudokuIcons.MoveRight, stringResource(Res.string.move_right_on_insert)) },
                                trailingIcon = { Checkbox(checked = isMoveRightOnInsert, onCheckedChange = null) },
                                onClick = {
                                    showOptionsMenu = false
                                    val enabled = !isMoveRightOnInsert
                                    isMoveRightOnInsert = enabled
                                    settingsRepository?.isEditorMoveRightOnInsert = enabled
                                    snackbarHostState.currentSnackbarData?.dismiss()
                                    scope.launch { snackbarHostState.showSnackbar(if (enabled) moveRightOnMessage else moveRightOffMessage) }
                                }
                            )
                            if (onSettingsClicked != null) {
                                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                                DropdownMenuItem(
                                    text = { MenuItemLabel(SudokuIcons.Settings, stringResource(Res.string.settings)) },
                                    onClick = {
                                        showOptionsMenu = false
                                        onSettingsClicked()
                                    }
                                )
                            }
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(colors.background)
                .padding(horizontal = 8.dp)
                .then(
                    if (isTv) {
                        // The board itself has the focus, so that the arrows can also move it to the keypad and the top bar.
                        Modifier.onKeyEvent { !it.isRemoteNavigation && handleKeyEvent(it) }
                    } else {
                        Modifier.focusRequester(focusRequester).focusable().onKeyEvent(::handleKeyEvent)
                    }
                )
        ) {
            // Requested here, because the Scaffold composes its content only during layout, after the effects of the screen itself.
            LaunchedEffect(Unit) { if (!isTv) focusRequester.requestFocus() }
            val screenMaxWidth = maxWidth
            val screenMaxHeight = maxHeight
            val isLandscape = screenMaxWidth > screenMaxHeight
            val isLargeWindow = LocalWindowSizing.current.isLarge
            val currentSelectedCell = if (selectedRow in 0..8 && selectedCol in 0..8) game.board.getCell(selectedRow, selectedCol) else null

            val boardContent = @Composable { boardModifier: Modifier ->
                BoxWithConstraints(modifier = boardModifier, contentAlignment = Alignment.Center) {
                    val boardSize = minOf(maxWidth, maxHeight)
                    SudokuBoardCanvas(
                        board = game.board,
                        boardVersion = boardVersion,
                        selectedRow = selectedRow,
                        selectedCol = selectedCol,
                        highlightWrongValues = WrongValueHighlightMode.DIRECT,
                        highlightedValue = highlightedValue,
                        sameValueHighlightMode = highlightStyle,
                        touchHighlight = settingsRepository?.touchHighlight ?: TouchHighlight.ROW_COLUMN,
                        isTouchHighlightKept = settingsRepository?.isTouchHighlightKept ?: false,
                        selectedFont = selectedFont,
                        modifier = Modifier.size(boardSize).then(
                            boardRemote.boardModifier(
                                isEnabled = true,
                                moveSelection = ::moveSelectionByRemote,
                                onCenterPressed = { if (currentSelectedCell == null) selectCell(0, 0) else boardRemote.focusKeypad() }
                            )
                        ),
                        onCellClicked = ::selectCell
                    )
                }
            }

            val keypadSection = @Composable { buttonSize: Dp, isNarrow: Boolean ->
                    SudokuKeypad(
                        modifier = boardRemote.keypadAreaModifier().then(boardRemote.keypadModifier()),
                        digitsPlacedCount = digitsCount,
                        digitCountMode = DigitCountMode.OFF,
                        selectedCell = currentSelectedCell,
                        boardVersion = boardVersion,
                        isEditMode = true,
                        buttonHeight = buttonSize,
                        isNarrow = isNarrow,
                        highlightedDigit = highlightedValue,
                        selectedFont = selectedFont,
                        isHighlightingEnabled = isKeypadHighlighting,
                        onDigitClicked = { digit ->
                            enterDigit(digit)
                            if (isTv) boardRemote.focusBoard()
                        },
                        onDigitLongClicked = { digit -> highlightedValue = if (highlightedValue == digit) 0 else digit },
                        onEraseClicked = {
                            clearSelectedCell()
                            if (isTv) boardRemote.focusBoard()
                        }
                    )
            }

            // Sized like the play screen: square keypad buttons, the board takes the rest.
            val largeLayout = when {
                !isLargeWindow -> null
                isLandscape -> resolveLargeLandscapeLayout(screenMaxWidth, screenMaxHeight - 8.dp, 0.dp)
                else -> resolveLargePortraitLayout(screenMaxWidth, screenMaxHeight - 12.dp, hintGap = null)
            }
            val portraitButtonSize = largeLayout?.buttonSize ?: minOf(
                ((screenMaxWidth - 32.dp) / 5f).coerceAtLeast(36.dp),
                ((screenMaxHeight - screenMaxWidth - 24.dp) / 3f).coerceAtLeast(36.dp),
                72.dp
            )
            val squareLayout = if (LocalWindowSizing.current.isNearlySquare) {
                resolveSquareScreenLayout(
                    width = screenMaxWidth,
                    height = screenMaxHeight - 8.dp,
                    showHints = false,
                    isLargeWindow = isLargeWindow,
                    ordinaryBoardSize = when {
                        largeLayout != null -> largeLayout.boardSize
                        isLandscape -> minOf(screenMaxHeight - 8.dp, screenMaxWidth / 2f - 6.dp)
                        else -> minOf(screenMaxWidth, screenMaxHeight - keypadHeight(portraitButtonSize) - 12.dp)
                    }
                )
            } else {
                null
            }
            if (isLandscape || squareLayout != null) {
                val maxButtonHeight = ((screenMaxHeight - 24.dp) / 3f).coerceAtLeast(36.dp)
                val maxButtonWidth = ((screenMaxWidth / 2f - 16.dp - 32.dp) / 5f).coerceAtLeast(36.dp)
                val fixedLayout = squareLayout ?: largeLayout
                val buttonSize = fixedLayout?.buttonSize ?: minOf(maxButtonHeight, maxButtonWidth, 68.dp)
                Row(
                    modifier = Modifier.fillMaxSize().padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    boardContent((if (fixedLayout != null) Modifier.width(fixedLayout.boardSize) else Modifier.weight(1f).padding(end = 6.dp)).fillMaxHeight())
                    Box(
                        modifier = Modifier.weight(1f).fillMaxHeight().padding(start = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        val sectionWidth = if (squareLayout != null) narrowKeypadWidth(buttonSize) else keypadWidth(buttonSize)
                        Box(modifier = Modifier.width(sectionWidth)) { keypadSection(buttonSize, squareLayout != null) }
                    }
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    boardContent(Modifier.fillMaxWidth().weight(1f, fill = false).padding(vertical = 4.dp))
                    Box(
                        modifier = Modifier.width(keypadWidth(portraitButtonSize)).padding(bottom = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        keypadSection(portraitButtonSize, false)
                    }
                }
            }
        }
    }

    // --- DIALOGS ---

    // Folder choice when a new puzzle is saved for the first time
    if (showFolderDialog) {
        var title by remember { mutableStateOf(game.title.orEmpty()) }
        AlertDialog(
            onDismissRequest = { showFolderDialog = false },
            title = { Text(stringResource(Res.string.save_to_folder), fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(colors.keypadButtonBackground)
                                .clickable { showFolderMenu = true }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = folderDisplayName,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.keypadButtonContent,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            Text("▾", fontSize = 16.sp, color = colors.keypadButtonContent)
                        }

                        DropdownMenu(
                            expanded = showFolderMenu,
                            onDismissRequest = { showFolderMenu = false },
                            maxHeight = 280.dp
                        ) {
                            for (folder in availableFolders) {
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = folder.name,
                                            fontWeight = if (folder.id == selectedFolderId) FontWeight.Bold else FontWeight.Normal
                                        )
                                    },
                                    onClick = {
                                        selectedFolderId = folder.id
                                        pickedFolderId = folder.id
                                        showFolderMenu = false
                                    }
                                )
                            }
                        }
                    }
                    PuzzleTitleField(title = title, onTitleChanged = { title = it })
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showFolderDialog = false
                        game.title = title.trim().ifEmpty { null }
                        saveToFolder()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.activeModeBackground,
                        contentColor = getContrastingContentColor(colors.activeModeBackground)
                    )
                ) {
                    Text(stringResource(Res.string.save))
                }
            },
            dismissButton = {
                TextButton(onClick = { showFolderDialog = false }) {
                    Text(stringResource(Res.string.cancel))
                }
            }
        )
    }

    // Solvability Result Dialog
    showSolvabilityDialog?.let { status ->
        val (icon, title) = when (status) {
            SolvabilityStatus.Solvable -> SudokuIcons.CheckCircle to stringResource(Res.string.solvability_solvable_title)
            SolvabilityStatus.NoSolution -> SudokuIcons.CrossCircle to stringResource(Res.string.solvability_no_solution_title)
            SolvabilityStatus.MultipleSolutions -> SudokuIcons.Warning to stringResource(Res.string.solvability_multiple_solutions_title)
        }
        val message = when (status) {
            SolvabilityStatus.Solvable -> stringResource(Res.string.solvability_solvable_message)
            SolvabilityStatus.NoSolution -> stringResource(Res.string.solvability_no_solution_message)
            SolvabilityStatus.MultipleSolutions -> stringResource(Res.string.solvability_multiple_solutions_message)
        }

        AlertDialog(
            onDismissRequest = { showSolvabilityDialog = null },
            title = { IconLabel(icon, title, fontWeight = FontWeight.Bold) },
            text = { Text(message, fontSize = 14.sp) },
            confirmButton = {
                TextButton(onClick = { showSolvabilityDialog = null }) {
                    Text(stringResource(Res.string.ok), fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    // Save Warning Dialog (if 0 or multiple solutions)
    showSaveWarningDialog?.let { status ->
        val warningText = if (status == SolvabilityStatus.NoSolution) {
            stringResource(Res.string.save_puzzle_without_solution_confirm)
        } else {
            stringResource(Res.string.save_puzzle_with_multiple_solutions_confirm)
        }

        AlertDialog(
            onDismissRequest = { showSaveWarningDialog = null },
            title = { Text(stringResource(Res.string.save_incomplete_puzzle), fontWeight = FontWeight.Bold) },
            text = { Text(warningText, fontSize = 14.sp) },
            confirmButton = {
                Button(
                    onClick = {
                        showSaveWarningDialog = null
                        executeSave()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.activeModeBackground,
                        contentColor = getContrastingContentColor(colors.activeModeBackground)
                    )
                ) {
                    Text(stringResource(Res.string.save_anyway))
                }
            },
            dismissButton = {
                TextButton(onClick = { showSaveWarningDialog = null }) {
                    Text(stringResource(Res.string.cancel))
                }
            }
        )
    }

    // Same Puzzle Exists Dialog
    folderWithSamePuzzle?.let { folderName ->
        AlertDialog(
            onDismissRequest = { folderWithSamePuzzle = null },
            title = { Text(stringResource(Res.string.puzzle_already_exists, folderName), fontSize = 18.sp) },
            text = { Text(stringResource(Res.string.do_you_want_to_save_anyway), fontSize = 14.sp) },
            confirmButton = {
                Button(
                    onClick = {
                        folderWithSamePuzzle = null
                        savePuzzle()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.activeModeBackground,
                        contentColor = getContrastingContentColor(colors.activeModeBackground)
                    )
                ) {
                    Text(stringResource(Res.string.save_anyway))
                }
            },
            dismissButton = {
                TextButton(onClick = { folderWithSamePuzzle = null }) {
                    Text(stringResource(Res.string.cancel))
                }
            }
        )
    }

    // Discard Confirmation Dialog
    if (showDiscardDialog) {
        AlertDialog(
            onDismissRequest = { showDiscardDialog = false },
            title = { Text(stringResource(Res.string.discard_changes)) },
            text = { Text(stringResource(Res.string.you_have_unsaved_changes_to_this_puzzle_are_you_sure_you_want_to_discard_them)) },
            confirmButton = {
                Button(
                    onClick = {
                        showDiscardDialog = false
                        onNavigateBack()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD32F2F))
                ) {
                    Text(stringResource(Res.string.discard), color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDiscardDialog = false }) {
                    Text(stringResource(Res.string.cancel))
                }
            }
        )
    }

    // Clear Board Confirmation Dialog
    if (showClearConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showClearConfirmDialog = false },
            title = { Text(stringResource(Res.string.clear_board_2)) },
            text = { Text(stringResource(Res.string.are_you_sure_you_want_to_clear_all_clues_from_this_board)) },
            confirmButton = {
                Button(
                    onClick = {
                        for (r in 0..8) {
                            for (c in 0..8) {
                                val cell = game.board.getCell(r, c)
                                if (cell.value != 0) {
                                    game.setCellValue(cell, 0, isManual = true)
                                }
                            }
                        }
                        boardVersion++
                        isModified = true
                        showClearConfirmDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD32F2F))
                ) {
                    Text(stringResource(Res.string.clear), color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirmDialog = false }) {
                    Text(stringResource(Res.string.cancel))
                }
            }
        )
    }

    // Copy to Clipboard Dialog
    if (showCopyDialog) {
        CopyToClipboardDialog(
            game = game,
            onDismiss = { showCopyDialog = false },
            onCopied = { msg ->
                showCopyDialog = false
                scope.launch {
                    snackbarHostState.showSnackbar(msg)
                }
            }
        )
    }

    // Paste Puzzle Dialog
    if (showPasteDialog) {
        AlertDialog(
            onDismissRequest = { showPasteDialog = false },
            title = { Text(stringResource(Res.string.paste_puzzle_string)) },
            text = {
                Column {
                    Text(stringResource(Res.string.paste_puzzle_string_81_digits_dots_or_suid), fontSize = 13.sp)
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = pasteInputText,
                        onValueChange = { pasteInputText = it },
                        modifier = Modifier.fillMaxWidth().remoteTextField(),
                        maxLines = 4
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val trimmed = pasteInputText.trim()
                        val isSharedPuzzle = trimmed.startsWith("{") || trimmed.startsWith("http", ignoreCase = true)
                        val sharedPuzzle = if (!isSharedPuzzle) null else try {
                            SudokuImportExport.parse(trimmed).firstOrNull()
                        } catch (_: UnreadableImportFileException) {
                            null
                        }
                        val parsedBoard: SudokuBoard? = if (isSharedPuzzle) {
                            sharedPuzzle?.takeIf { it.definitionHash == null }?.let { SudokuBoard.fromString(it.originalValues, isEditMode = true) }
                        } else if (trimmed.startsWith("SUID:", ignoreCase = true)) {
                            try {
                                val plainData = SuidGenerator3F().decode(trimmed.substring(5).trim())
                                val (b, _) = SudokuBoard.deserialize(plainData, isEditMode = true)
                                b
                            } catch (_: Exception) {
                                null
                            }
                        } else if (trimmed.length in 20..40 && !trimmed.contains('\n') && trimmed.all { it.isLetterOrDigit() }) {
                            try {
                                val plainData = SuidGenerator3F().decode(trimmed)
                                val (b, _) = SudokuBoard.deserialize(plainData, isEditMode = true)
                                b
                            } catch (_: Exception) {
                                val clean = trimmed.filter { it.isDigit() || it == '.' }
                                if (clean.length >= 81) {
                                    try {
                                        SudokuBoard.fromString(clean.substring(0, 81), isEditMode = true)
                                    } catch (_: Exception) {
                                        null
                                    }
                                } else null
                            }
                        } else {
                            val clean = trimmed.filter { it.isDigit() || it == '.' }
                            if (clean.length >= 81) {
                                try {
                                    SudokuBoard.fromString(clean.substring(0, 81), isEditMode = true)
                                } catch (_: Exception) {
                                    null
                                }
                            } else {
                                val clipVersion = SudokuBoard.getDataVersion(trimmed)
                                if (clipVersion >= SudokuBoard.DATA_VERSION_PLAIN) {
                                    try {
                                        val (b, _) = SudokuBoard.deserialize(trimmed, isEditMode = true)
                                        b
                                    } catch (_: Exception) {
                                        null
                                    }
                                } else null
                            }
                        }

                        if (parsedBoard != null) {
                            game.board.setCells(parsedBoard.cells)
                            session.pasted = StoredPuzzle(game.clues, sharedPuzzle?.title, sharedPuzzle?.definition)
                            // The title of an existing puzzle is the player's own and stays.
                            game.title = savedPuzzle?.title ?: sharedPuzzle?.title
                            boardVersion++
                            isModified = true
                            showPasteDialog = false
                            scope.launch {
                                snackbarHostState.showSnackbar(pastedPuzzleMessage)
                            }
                        } else {
                            scope.launch {
                                snackbarHostState.showSnackbar(if (sharedPuzzle == null) invalidPuzzleFormatMessage else notPlayableMessage)
                            }
                        }
                    }
                ) {
                    Text(stringResource(Res.string.hint_apply_nextstep))
                }
            },
            dismissButton = {
                TextButton(onClick = { showPasteDialog = false }) {
                    Text(stringResource(Res.string.cancel))
                }
            }
        )
    }
}

/** Editor state kept by the app while the editor is on the back stack, so leaving for Settings loses nothing. */
class PuzzleEditSession {
    var game: SudokuGame? = null

    /** An existing puzzle as it is stored, without the unsaved edits. */
    internal var savedPuzzle: StoredPuzzle? = null

    /** The puzzle pasted last. */
    internal var pasted: StoredPuzzle? = null
    var isModified by mutableStateOf(false)
    var pickedFolderId by mutableStateOf<Long?>(null)
    var selectedRow by mutableStateOf(-1)
    var selectedCol by mutableStateOf(-1)
    var highlightedValue by mutableStateOf(0)
}

/** What the editor needs to know about a stored or pasted puzzle. [definition] holds its author and belongs only to these [clues]. */
internal class StoredPuzzle(val clues: String, val title: String?, val definition: ByteArray?)

/** Android closes the app when much more than this is saved with the state of a screen. */
private const val MAX_SAVED_DEFINITION_SIZE = 100_000

private val SudokuGame.clues: String
    get() = board.cells.joinToString("") { row -> row.joinToString("") { it.value.toString() } }

private val arrowKeys = setOf(Key.DirectionUp, Key.DirectionDown, Key.DirectionLeft, Key.DirectionRight)

private val digitKeys = mapOf(
    Key.One to 1, Key.NumPad1 to 1, Key.Two to 2, Key.NumPad2 to 2, Key.Three to 3, Key.NumPad3 to 3,
    Key.Four to 4, Key.NumPad4 to 4, Key.Five to 5, Key.NumPad5 to 5, Key.Six to 6, Key.NumPad6 to 6,
    Key.Seven to 7, Key.NumPad7 to 7, Key.Eight to 8, Key.NumPad8 to 8, Key.Nine to 9, Key.NumPad9 to 9
)
