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

import io.github.opensudokuce.ui.common.EmojiSizedIcon
import io.github.opensudokuce.ui.common.IconLabel
import io.github.opensudokuce.ui.common.LocalWindowSizing
import io.github.opensudokuce.ui.common.puzzleTitle
import io.github.opensudokuce.ui.common.verticalScrollWithIndicator
import io.github.opensudokuce.ui.dialog.EditPuzzleTitleDialog
import opensudoku.shared.generated.resources.more_options
import opensudoku.shared.generated.resources.title_updated
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import io.github.opensudokuce.ui.common.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import io.github.opensudokuce.ui.common.DropdownMenu
import io.github.opensudokuce.ui.common.FavoriteMenuItem
import io.github.opensudokuce.ui.common.favoriteChangedMessage
import io.github.opensudokuce.ui.common.MenuItemLabel
import io.github.opensudokuce.ui.common.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import io.github.opensudokuce.game.SudokuGame
import io.github.opensudokuce.ui.dialog.PuzzleDetailsDialog
import io.github.opensudokuce.game.suid.SuidGenerator3F
import io.github.opensudokuce.gui.settings.DigitCountMode
import io.github.opensudokuce.gui.settings.DoubleMarksMode
import io.github.opensudokuce.gui.settings.InputMethodMode
import io.github.opensudokuce.gui.settings.SameValueHighlightMode
import io.github.opensudokuce.gui.settings.TouchHighlight
import io.github.opensudokuce.gui.settings.WrongValueHighlightMode
import io.github.opensudokuce.game.nextstep.HintLevels
import io.github.opensudokuce.game.nextstep.NextStep
import io.github.opensudokuce.game.nextstep.NextStepStates
import io.github.opensudokuce.game.nextstep.StrategyIds
import io.github.opensudokuce.game.nextstep.StrategyLevelIds
import io.github.opensudokuce.platform.BackHandler
import io.github.opensudokuce.platform.HapticFeedbackType
import io.github.opensudokuce.platform.getPlatformFeedback
import io.github.opensudokuce.ui.board.SudokuBoardCanvas
import io.github.opensudokuce.ui.control.SudokuControls
import io.github.opensudokuce.ui.control.SudokuVerticalHintButton
import io.github.opensudokuce.ui.control.SudokuEditMode
import io.github.opensudokuce.ui.control.SudokuHeader
import io.github.opensudokuce.ui.control.SudokuKeypad
import io.github.opensudokuce.ui.dialog.CopyToClipboardDialog
import io.github.opensudokuce.ui.dialog.EditUserNoteDialog
import io.github.opensudokuce.ui.dialog.PuzzleRatingDialog
import io.github.opensudokuce.ui.dialog.RestartPuzzleDialog
import io.github.opensudokuce.ui.dialog.SudokuPopupDial
import io.github.opensudokuce.ui.common.DialogButton
import io.github.opensudokuce.ui.common.DialogButtons
import io.github.opensudokuce.ui.common.LocalizedUiMessage
import io.github.opensudokuce.ui.common.verticalScrollWithIndicator
import io.github.opensudokuce.ui.common.localizedUiMessageText
import io.github.opensudokuce.ui.common.rememberLocalizedSolverStringResolver
import io.github.opensudokuce.ui.common.replaceDigitsInBraces
import io.github.opensudokuce.ui.control.SudokuIcons
import org.jetbrains.compose.resources.stringResource
import opensudoku.shared.generated.resources.Res
import opensudoku.shared.generated.resources.well_done
import opensudoku.shared.generated.resources.congrats
import opensudoku.shared.generated.resources.congrats_duration
import opensudoku.shared.generated.resources.congrats_mistakes
import opensudoku.shared.generated.resources.congrats_hints
import opensudoku.shared.generated.resources.solver_used
import opensudoku.shared.generated.resources.used_solver
import io.github.opensudokuce.ui.theme.LocalSudokuColors
import io.github.opensudokuce.ui.theme.getContrastingContentColor
import io.github.opensudokuce.ui.tv.BoardRemote
import io.github.opensudokuce.ui.tv.LocalIsTv
import io.github.opensudokuce.ui.tv.ReturnRemoteFocusWhenGone
import io.github.opensudokuce.ui.tv.isRemoteNavigation
import io.github.opensudokuce.ui.tv.notFocusableByRemote
import io.github.opensudokuce.ui.tv.rememberBoardRemote
import io.github.opensudokuce.ui.tv.remoteInitialFocus
import io.github.opensudokuce.ui.tv.returnsToBoardAfterKeypad
import opensudoku.shared.generated.resources.apply_step
import opensudoku.shared.generated.resources.are_you_sure_you_want_to_automatically_solve_the_entire_puzzle_this_will_complete_the_game
import opensudoku.shared.generated.resources.are_you_sure_you_want_to_undo_all_moves_made_after_the_first_mistake
import opensudoku.shared.generated.resources.board_hidden_while_clock_is_stopped
import opensudoku.shared.generated.resources.cancel
import opensudoku.shared.generated.resources.clear
import opensudoku.shared.generated.resources.clear_all_marks_confirm
import opensudoku.shared.generated.resources.clear_all_pencil_marks
import opensudoku.shared.generated.resources.clear_inputted_values_title
import opensudoku.shared.generated.resources.clear_inputted_values_confirm
import opensudoku.shared.generated.resources.clear_primary_pencil_marks_title
import opensudoku.shared.generated.resources.clear_primary_pencil_marks_confirm
import opensudoku.shared.generated.resources.clear_secondary_pencil_marks_title
import opensudoku.shared.generated.resources.clear_secondary_pencil_marks_confirm
import opensudoku.shared.generated.resources.clear_cell_colors_title
import opensudoku.shared.generated.resources.clear_cell_colors_confirm
import opensudoku.shared.generated.resources.clear_pencil_marks
import opensudoku.shared.generated.resources.close
import opensudoku.shared.generated.resources.`continue`
import opensudoku.shared.generated.resources.copy_to_clipboard
import opensudoku.shared.generated.resources.difficulty_rating_details
import opensudoku.shared.generated.resources.export_to_file
import opensudoku.shared.generated.resources.fill_all_pencil_marks_19
import opensudoku.shared.generated.resources.fill_valid_pencil_marks
import opensudoku.shared.generated.resources.game_paused
import opensudoku.shared.generated.resources.hint_next_step
import opensudoku.shared.generated.resources.i_puzzle_details
import opensudoku.shared.generated.resources.ok
import opensudoku.shared.generated.resources.overwrite_confirmation
import opensudoku.shared.generated.resources.play_again
import opensudoku.shared.generated.resources.puzzle_notice
import opensudoku.shared.generated.resources.restart
import opensudoku.shared.generated.resources.resume
import opensudoku.shared.generated.resources.reveal_more_detail
import opensudoku.shared.generated.resources.set_checkpoint_2
import opensudoku.shared.generated.resources.settings
import opensudoku.shared.generated.resources.share_as_json
import opensudoku.shared.generated.resources.solve_cell_2
import opensudoku.shared.generated.resources.solve_entire_board
import opensudoku.shared.generated.resources.solve_entire_puzzle
import opensudoku.shared.generated.resources.solve_puzzle_2
import opensudoku.shared.generated.resources.solve_selected_cell
import opensudoku.shared.generated.resources.tip_need_more_help_tap_reveal_more_detail_to_show_the_next_clue_step
import opensudoku.shared.generated.resources.undo
import opensudoku.shared.generated.resources.undo_to_before_mistake_2
import opensudoku.shared.generated.resources.undo_to_checkpoint_2
import opensudoku.shared.generated.resources.undo_to_checkpoint_confirm
import opensudoku.shared.generated.resources.check_your_work
import opensudoku.shared.generated.resources.help
import opensudoku.shared.generated.resources.help_text
import opensudoku.shared.generated.resources.hint_guidance
import opensudoku.shared.generated.resources.no_logical_next_step
import opensudoku.shared.generated.resources.hint_detail_level_strategy_nudge
import opensudoku.shared.generated.resources.hint_detail_level_target_values
import opensudoku.shared.generated.resources.hint_detail_level_cell_coordinates
import opensudoku.shared.generated.resources.hint_detail_level_full_deduction
import opensudoku.shared.generated.resources.no_solution_alert
import opensudoku.shared.generated.resources.multiple_solutions_alert
import opensudoku.shared.generated.resources.checkpoint_saved
import opensudoku.shared.generated.resources.copied_to_clipboard
import opensudoku.shared.generated.resources.filled_all_pencil_marks
import opensudoku.shared.generated.resources.filled_valid_pencil_marks
import opensudoku.shared.generated.resources.hint_strategy_banner
import opensudoku.shared.generated.resources.input_mode
import opensudoku.shared.generated.resources.input_mode_control_panel_short
import opensudoku.shared.generated.resources.input_mode_insert_on_tap_short
import opensudoku.shared.generated.resources.input_mode_popup_dial_short
import opensudoku.shared.generated.resources.logical_deduction_available
import opensudoku.shared.generated.resources.next_step
import opensudoku.shared.generated.resources.no_mistakes_found
import opensudoku.shared.generated.resources.note_updated
import opensudoku.shared.generated.resources.restored_to_checkpoint
import opensudoku.shared.generated.resources.solved_selected_cell
import opensudoku.shared.generated.resources.sound_off
import opensudoku.shared.generated.resources.sound_on
import opensudoku.shared.generated.resources.undone_before_mistake

enum class ClearBoardDialogType {
    VALUES,
    PRIMARY_MARKS,
    SECONDARY_MARKS,
    COLORS
}

@Composable
fun OpenSudokuPlayScreen(
    gameState: SudokuGameState,
    modifier: Modifier = Modifier,
    showTime: Boolean = true,
    showMistakes: Boolean = true,
    digitCountMode: DigitCountMode = DigitCountMode.OFF,
    bellEnabled: Boolean = false,
    isHapticFeedbackEnabled: Boolean = true,
    screenBorderSize: Int = 0,
    defaultHintLevel: HintLevels = HintLevels.LEVEL1,
    isCellColoringEnabled: Boolean = true,
    highlightCompletedValues: Boolean = true,
    selectedFont: String = "123456789",
    doubleMarksMode: DoubleMarksMode = DoubleMarksMode.SINGLE,
    sameValueHighlightMode: SameValueHighlightMode = SameValueHighlightMode.NUMBERS_AND_MARK_VALUES,
    sameValueHighlightStyle: SameValueHighlightMode = SameValueHighlightMode.NUMBERS_AND_MARK_VALUES,
    highlightInvalidPencilMarks: Boolean = false,
    highlightWrongValues: WrongValueHighlightMode = WrongValueHighlightMode.INDIRECT,
    showHints: Boolean = true,
    enabledInputMethods: List<InputMethodMode> = InputMethodMode.entries,
    touchHighlight: TouchHighlight = TouchHighlight.ROW_COLUMN,
    isTouchHighlightKept: Boolean = false,
    /** Stops the clock without the pause screen, while a window that this screen does not open itself covers the game. */
    isClockStopped: Boolean = false,
    /** Shown for a moment when the puzzle opens. */
    openingMessage: LocalizedUiMessage? = null,
    onOpeningMessageShown: () -> Unit = {},
    keypadHighlightingEnabled: Boolean = true,
    onNavigateBack: () -> Unit = {},
    onSettingsClicked: (() -> Unit)? = null,
    onExportPuzzle: ((SudokuGame) -> Unit)? = null,
    onSharePuzzleJson: ((SudokuGame) -> Unit)? = null,
    onFavoriteChanged: ((SudokuGame) -> Unit)? = null,
    onToggleBell: ((Boolean) -> Unit)? = null,
    onInputMethodChanged: ((InputMethodMode) -> Unit)? = null,
    hasSeenLongTapTutorial: Boolean = true,
    onLongTapTutorialSeen: (() -> Unit)? = null,
    showTutorial: Boolean = false,
    isTutorialStepSeen: (String) -> Boolean = { true },
    onTutorialStepSeen: (String) -> Unit = {},
    onTutorialSkipped: () -> Unit = {}
) {
    gameState.sameValueHighlightMode = sameValueHighlightMode
    gameState.isKeypadHighlightingEnabled = keypadHighlightingEnabled
    gameState.areSecondaryMarksEnabled = doubleMarksMode != DoubleMarksMode.SINGLE
    val isViewingSolved = gameState.isViewingSolved
    val colors = LocalSudokuColors.current
    val localizedPuzzleTitle = puzzleTitle(gameState.game)
    val localizedSolverStringResolver = rememberLocalizedSolverStringResolver()
    SideEffect {
        gameState.hintStringResolver = localizedSolverStringResolver
    }
    val inputModeShortNames = mapOf(
        InputMethodMode.CONTROL_PANEL to stringResource(Res.string.input_mode_control_panel_short),
        InputMethodMode.INSERT_ON_TAP to stringResource(Res.string.input_mode_insert_on_tap_short),
        InputMethodMode.POPUP_DIAL to stringResource(Res.string.input_mode_popup_dial_short)
    )
    val clipboardManager = LocalClipboardManager.current
    val platformFeedback = remember { getPlatformFeedback() }
    val coroutineScope = rememberCoroutineScope()
    val focusRequester = remember { FocusRequester() }
    val isTv = LocalIsTv.current
    val boardRemote = rememberBoardRemote()
    var clearBoardDialogType by remember { mutableStateOf<ClearBoardDialogType?>(null) }
    var isFavorite by remember(gameState) { mutableStateOf(gameState.game.isFavorite) }
    var currentBellEnabled by remember(bellEnabled) { mutableStateOf(bellEnabled) }
    var longTapTutorialSeen by remember(hasSeenLongTapTutorial) { mutableStateOf(hasSeenLongTapTutorial) }
    var isTutorialShown by remember(showTutorial) { mutableStateOf(showTutorial) }
    val tutorialQueue = remember { mutableStateListOf<TutorialStep>() }
    val currentTutorialStep = tutorialQueue.firstOrNull()
    var isColorButtonExplained by remember { mutableStateOf(isTutorialStepSeen(TutorialStep.ColorButton.key)) }
    val tutorialTargetBounds = remember { mutableStateMapOf<TutorialTarget, Rect>() }

    fun enqueueTutorialStep(step: TutorialStep) {
        if (tutorialQueue.none { it.key == step.key }) tutorialQueue.add(step)
    }

    LaunchedEffect(gameState.inputMethod, longTapTutorialSeen, keypadHighlightingEnabled, isTutorialShown, enabledInputMethods, showHints, isCellColoringEnabled, isViewingSolved) {
        // The tutorial explains the keypad, which a solved puzzle does not show.
        if (isViewingSolved) return@LaunchedEffect
        val method = gameState.inputMethod
        val longTapApplies = !longTapTutorialSeen && keypadHighlightingEnabled &&
            (method == InputMethodMode.CONTROL_PANEL || method == InputMethodMode.INSERT_ON_TAP)
        var longTapExplained = tutorialQueue.any { it is TutorialStep.InputMethod && it.withLongTap }
        if (isTutorialShown) {
            if (!isTutorialStepSeen(TutorialStep.Welcome.key)) enqueueTutorialStep(TutorialStep.Welcome)
            if (!isTutorialStepSeen(method.name)) {
                val withLongTap = longTapApplies && !longTapExplained
                enqueueTutorialStep(TutorialStep.InputMethod(method, withLongTap))
                longTapExplained = longTapExplained || withLongTap
                if (method != InputMethodMode.POPUP_DIAL && !isTutorialStepSeen(TutorialStep.PencilMarks.key)) {
                    enqueueTutorialStep(TutorialStep.PencilMarks)
                }
                if (enabledInputMethods.size > 1 && !isTutorialStepSeen(TutorialStep.SwitchInputMethod.key)) {
                    enqueueTutorialStep(TutorialStep.SwitchInputMethod)
                }
            }
        }
        // Cell coloring is off by default, so its key is explained when it first appears, even with the tutorial off.
        if (isCellColoringEnabled && method != InputMethodMode.POPUP_DIAL && !isColorButtonExplained) {
            enqueueTutorialStep(TutorialStep.ColorButton)
        }
        if (longTapApplies && !longTapExplained) enqueueTutorialStep(TutorialStep.LongTap)
        if (isTutorialShown && !isTutorialStepSeen(TutorialStep.ThatIsAll.key)) {
            val allMethodsCovered = enabledInputMethods.all { enabled ->
                isTutorialStepSeen(enabled.name) || tutorialQueue.any { it is TutorialStep.InputMethod && it.method == enabled }
            }
            if (allMethodsCovered) {
                if (showHints && !isTutorialStepSeen(TutorialStep.HintButton.key)) enqueueTutorialStep(TutorialStep.HintButton)
                enqueueTutorialStep(TutorialStep.ThatIsAll)
            }
        }
    }

    val dismissTutorialStep: () -> Unit = {
        when (val step = tutorialQueue.removeFirstOrNull()) {
            null -> {}
            TutorialStep.LongTap -> {
                longTapTutorialSeen = true
                onLongTapTutorialSeen?.invoke()
            }
            else -> {
                onTutorialStepSeen(step.key)
                if (step == TutorialStep.ColorButton) isColorButtonExplained = true
                if (step is TutorialStep.InputMethod && step.withLongTap) {
                    longTapTutorialSeen = true
                    onLongTapTutorialSeen?.invoke()
                }
            }
        }
    }

    val skipTutorial: () -> Unit = {
        isTutorialShown = false
        onTutorialSkipped()
        // These two cards do not depend on the tutorial setting, so they would appear right after skipping.
        longTapTutorialSeen = true
        onLongTapTutorialSeen?.invoke()
        if (isCellColoringEnabled) {
            isColorButtonExplained = true
            onTutorialStepSeen(TutorialStep.ColorButton.key)
        }
        tutorialQueue.clear()
    }

    BackHandler(enabled = true) {
        onNavigateBack()
    }
    BackHandler(enabled = boardRemote.isBackToBoard) {
        boardRemote.focusBoard()
    }

    // Audio & blink listeners for completed digits and invalid entries
    DisposableEffect(gameState.game, currentBellEnabled, isHapticFeedbackEnabled, highlightCompletedValues) {
        gameState.game.onDigitFinishedManuallyListener = { digit ->
            if (highlightCompletedValues) {
                coroutineScope.launch {
                    gameState.blinkDigit(digit)
                }
            }
            if (currentBellEnabled) {
                platformFeedback.playDigitFinishedSound()
            }
        }
        gameState.game.onInvalidDigitEnteredListener = {
            if (isHapticFeedbackEnabled) {
                platformFeedback.playHaptic(HapticFeedbackType.ERROR)
            }
            if (currentBellEnabled) {
                platformFeedback.playErrorSound()
            }
        }
        // The tap on the board gives the vibration.
        gameState.onDigitRejected = {
            if (currentBellEnabled) {
                platformFeedback.playErrorSound()
            }
        }
        onDispose {
            gameState.onDigitRejected = null
            gameState.game.onDigitFinishedManuallyListener = null
            gameState.game.onInvalidDigitEnteredListener = null
        }
    }

    for (entry in gameState.pendingEntries) {
        key(entry) {
            LaunchedEffect(entry) {
                delay(gameState.game.mistakeDelay)
                gameState.settleEntry(entry)
            }
        }
    }

    // Completion celebrations (chime and haptic)
    LaunchedEffect(gameState.isCompleted, currentBellEnabled) {
        if (gameState.isCompleted && !isViewingSolved && !gameState.game.usedSolver()) {
            if (isHapticFeedbackEnabled) {
                platformFeedback.playHaptic(HapticFeedbackType.SUCCESS)
            }
            if (currentBellEnabled) {
                platformFeedback.playCompletionSound()
            }
        }
    }

    // Dialog states
    var showOptionsMenu by remember { mutableStateOf(false) }
    var showInfoDialog by remember { mutableStateOf(false) }
    var showRatingDialog by remember { mutableStateOf(false) }
    var showEditNoteDialog by remember { mutableStateOf(false) }
    var showEditTitleDialog by remember { mutableStateOf(false) }
    var showCopyDialog by remember { mutableStateOf(false) }
    var showResetDialog by remember { mutableStateOf(false) }
    var showClearPencilMarksDialog by remember { mutableStateOf(false) }
    var showSolvePuzzleDialog by remember { mutableStateOf(false) }
    var showHelpDialog by remember { mutableStateOf(false) }
    var showUndoToCheckpointDialog by remember { mutableStateOf(false) }
    var showUndoToBeforeMistakeDialog by remember { mutableStateOf(false) }
    var activeHint by remember { mutableStateOf<NextStep?>(null) }
    var currentHintLevel by remember(defaultHintLevel) { mutableStateOf(gameState.getActiveHintLevel(defaultHintLevel)) }
    var bannerMessage by remember { mutableStateOf<LocalizedUiMessage?>(null) }

    // The clock only runs while the app is in the foreground and active: on Android the activity is
    // resumed, on iOS the app is active (leaving it, e.g. to answer a message, stops the clock).
    val lifecycleState by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    val isAppActive = lifecycleState.isAtLeast(Lifecycle.State.RESUMED)

    // Everything that covers the game stops the clock. The pop-up keypad and the question before overwriting a value do not:
    // they belong to entering a digit, and SudokuGameState.pause() would take the question back.
    val isGameCovered = isClockStopped || showOptionsMenu || showInfoDialog || showRatingDialog || showEditNoteDialog || showEditTitleDialog ||
        showCopyDialog || showResetDialog || showClearPencilMarksDialog || showSolvePuzzleDialog || showHelpDialog ||
        showUndoToCheckpointDialog || showUndoToBeforeMistakeDialog || clearBoardDialogType != null || activeHint != null ||
        currentTutorialStep != null || gameState.solvabilityAlert != null

    // Active timer loop
    LaunchedEffect(gameState.isPaused, gameState.isCompleted, gameState.isSolverUsed, isAppActive, isGameCovered) {
        if (isAppActive && !isGameCovered && !gameState.isPaused && !gameState.isCompleted && !gameState.isSolverUsed) {
            gameState.resume()
            while (true) {
                // Wake up right after the next whole second of playing time, so the header never lags
                // behind the real duration (which the completion dialog shows) by up to a second.
                delay(1000L - gameState.game.playingDuration % 1000L)
                gameState.tick()
            }
        } else {
            gameState.pause()
        }
    }

    LaunchedEffect(bannerMessage) {
        if (bannerMessage != null) {
            delay(bannerMessage?.durationMillis ?: 0L)
            bannerMessage = null
        }
    }
    LaunchedEffect(openingMessage) {
        if (openingMessage != null) {
            bannerMessage = openingMessage
            onOpeningMessageShown()
        }
    }

    LaunchedEffect(highlightWrongValues) {
        gameState.highlightWrongValues = highlightWrongValues
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = colors.background,
        // Includes the side insets: in landscape the navigation bar and display cutout are on the left or right.
        contentWindowInsets = WindowInsets.safeDrawing
    ) { paddingValues ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = (8 + screenBorderSize).dp)
                .then(
                    if (isTv) {
                        // The board itself has the focus, so that the arrows can also move it to the keypad and the top bar.
                        Modifier.onKeyEvent { !it.isRemoteNavigation && gameState.handleKeyEvent(it) }
                    } else {
                        Modifier.focusRequester(focusRequester).focusable().onKeyEvent { gameState.handleKeyEvent(it) }
                    }
                )
        ) {
            // Requested here, because the Scaffold composes its content only during layout, after the effects of the screen itself.
            LaunchedEffect(Unit) {
                if (!isTv) focusRequester.requestFocus()
            }
            val screenMaxWidth = maxWidth
            val screenMaxHeight = maxHeight
            val isLandscape = screenMaxWidth > screenMaxHeight
            val isCompactLandscapeHeight = screenMaxHeight < 360.dp

            LaunchedEffect(isLandscape) {
                showOptionsMenu = false
            }

            val headerContent = @Composable { heightForFullBoard: Dp ->
                SudokuHeader(
                    heightForFullBoard = heightForFullBoard,
                    title = localizedPuzzleTitle,
                    elapsedSeconds = gameState.elapsedSeconds,
                    mistakesCount = gameState.mistakesCount,
                    hintsCount = gameState.hintUsageCount,
                    isPaused = gameState.isPaused,
                    isSolverUsed = gameState.isSolverUsed,
                    showTime = showTime,
                    showMistakes = showMistakes,
                    canUndo = gameState.canUndo && !gameState.isPaused && !isViewingSolved,
                    onUndoClicked = {
                        if (!gameState.isPaused) {
                            if (isHapticFeedbackEnabled) {
                                platformFeedback.playHaptic(HapticFeedbackType.LIGHT)
                            }
                            gameState.undo()
                        }
                    },
                    canRedo = gameState.canRedo && !gameState.isPaused && !isViewingSolved,
                    onRedoClicked = {
                        if (!gameState.isPaused) {
                            if (isHapticFeedbackEnabled) {
                                platformFeedback.playHaptic(HapticFeedbackType.LIGHT)
                            }
                            gameState.redo()
                        }
                    },
                    onNavigateBack = onNavigateBack,
                    onSettingsClicked = null,
                    onPauseToggleClicked = {
                        if (!isViewingSolved) gameState.isPaused = !gameState.isPaused
                    },
                    actions = {
                        Box {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { showOptionsMenu = true }
                                    .padding(horizontal = 6.dp, vertical = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                EmojiSizedIcon(SudokuIcons.More, stringResource(Res.string.more_options), colors.keypadButtonContent, 18.sp)
                            }

                            DropdownMenu(
                                expanded = showOptionsMenu,
                                onDismissRequest = { showOptionsMenu = false },
                                maxHeight = (screenMaxHeight - 24.dp).coerceAtLeast(200.dp)
                            ) {
                                DropdownMenuItem(
                                    text = { MenuItemLabel(SudokuIcons.Info, stringResource(Res.string.i_puzzle_details)) },
                                    onClick = {
                                        showOptionsMenu = false
                                        showInfoDialog = true
                                    }
                                )
                                if (onFavoriteChanged != null) {
                                    FavoriteMenuItem(isFavorite) {
                                        showOptionsMenu = false
                                        isFavorite = !isFavorite
                                        gameState.game.isFavorite = isFavorite
                                        onFavoriteChanged(gameState.game)
                                        bannerMessage = favoriteChangedMessage(isFavorite)
                                    }
                                }
                                DropdownMenuItem(
                                    text = { MenuItemLabel(SudokuIcons.Difficulty, stringResource(Res.string.difficulty_rating_details)) },
                                    onClick = {
                                        showOptionsMenu = false
                                        showRatingDialog = true
                                    }
                                )
                                DropdownMenuItem(
                                    text = { MenuItemLabel(SudokuIcons.Hint, stringResource(Res.string.hint_next_step)) },
                                    enabled = !isViewingSolved,
                                    onClick = {
                                        showOptionsMenu = false
                                        if (!gameState.isPaused) {
                                            if (isHapticFeedbackEnabled) {
                                                platformFeedback.playHaptic(HapticFeedbackType.LIGHT)
                                            }
                                            currentHintLevel = gameState.getActiveHintLevel(defaultHintLevel)
                                            activeHint = gameState.findNextStepHint(currentHintLevel)
                                        }
                                    }
                                )

                                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                                DropdownMenuItem(
                                    text = { MenuItemLabel(SudokuIcons.Pencil, stringResource(Res.string.fill_valid_pencil_marks)) },
                                    enabled = !isViewingSolved,
                                    onClick = {
                                        showOptionsMenu = false
                                        gameState.fillInValidMarks()
                                        bannerMessage = LocalizedUiMessage(Res.string.filled_valid_pencil_marks)
                                    }
                                )
                                DropdownMenuItem(
                                    text = { MenuItemLabel(SudokuIcons.AllMarks, stringResource(Res.string.fill_all_pencil_marks_19)) },
                                    enabled = !isViewingSolved,
                                    onClick = {
                                        showOptionsMenu = false
                                        gameState.fillInAllMarks()
                                        bannerMessage = LocalizedUiMessage(Res.string.filled_all_pencil_marks)
                                    }
                                )
                                DropdownMenuItem(
                                    text = { MenuItemLabel(SudokuIcons.Eraser, stringResource(Res.string.clear_all_pencil_marks)) },
                                    enabled = !isViewingSolved,
                                    onClick = {
                                        showOptionsMenu = false
                                        showClearPencilMarksDialog = true
                                    }
                                )

                                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                                DropdownMenuItem(
                                    text = { MenuItemLabel(SudokuIcons.Bookmark, stringResource(Res.string.set_checkpoint_2)) },
                                    enabled = !isViewingSolved,
                                    onClick = {
                                        showOptionsMenu = false
                                        gameState.setCheckpoint()
                                        bannerMessage = LocalizedUiMessage(Res.string.checkpoint_saved)
                                    }
                                )
                                DropdownMenuItem(
                                    text = { MenuItemLabel(SudokuIcons.BackToCheckpoint, stringResource(Res.string.undo_to_checkpoint_2)) },
                                    enabled = gameState.hasCheckpoint && !isViewingSolved,
                                    onClick = {
                                        showOptionsMenu = false
                                        showUndoToCheckpointDialog = true
                                    }
                                )
                                val isIndirectHighlight = highlightWrongValues == WrongValueHighlightMode.INDIRECT
                                val canUndoToMistake = if (isIndirectHighlight) {
                                    gameState.canUndo && gameState.hasMistakes
                                } else {
                                    gameState.canUndo
                                }
                                DropdownMenuItem(
                                    text = { MenuItemLabel(SudokuIcons.Rewind, stringResource(Res.string.undo_to_before_mistake_2)) },
                                    enabled = canUndoToMistake && !isViewingSolved,
                                    onClick = {
                                        showOptionsMenu = false
                                        if (!gameState.hasMistakes) {
                                            bannerMessage = LocalizedUiMessage(Res.string.no_mistakes_found)
                                        } else {
                                            showUndoToBeforeMistakeDialog = true
                                        }
                                    }
                                )

                                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                                val canSolveCell = gameState.selectedCell?.let { it.isEditable && it.value == 0 } == true
                                DropdownMenuItem(
                                    text = { MenuItemLabel(SudokuIcons.Target, stringResource(Res.string.solve_selected_cell)) },
                                    enabled = canSolveCell && !isViewingSolved,
                                    onClick = {
                                        showOptionsMenu = false
                                        if (gameState.solveSelectedCell()) bannerMessage = LocalizedUiMessage(Res.string.solved_selected_cell)
                                    }
                                )
                                DropdownMenuItem(
                                    text = {
                                        MenuItemLabel(
                                            icon = SudokuIcons.Bolt,
                                            text = stringResource(Res.string.solve_entire_puzzle),
                                            color = if (isViewingSolved) Color.Unspecified else Color(0xFFD32F2F)
                                        )
                                    },
                                    enabled = !isViewingSolved,
                                    onClick = {
                                        showOptionsMenu = false
                                        if (gameState.checkSolvable()) showSolvePuzzleDialog = true
                                    }
                                )

                                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                                DropdownMenuItem(
                                    text = { MenuItemLabel(SudokuIcons.Restart, stringResource(Res.string.restart)) },
                                    onClick = {
                                        showOptionsMenu = false
                                        showResetDialog = true
                                    }
                                )

                                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                                DropdownMenuItem(
                                    text = {
                                        MenuItemLabel(
                                            icon = if (currentBellEnabled) SudokuIcons.SoundOn else SudokuIcons.SoundOff,
                                            text = stringResource(if (currentBellEnabled) Res.string.sound_on else Res.string.sound_off)
                                        )
                                    },
                                    onClick = {
                                        showOptionsMenu = false
                                        val newState = !currentBellEnabled
                                        currentBellEnabled = newState
                                        onToggleBell?.invoke(newState)
                                        bannerMessage = LocalizedUiMessage(
                                            if (newState) Res.string.sound_on else Res.string.sound_off
                                        )
                                    }
                                )
                                DropdownMenuItem(
                                    text = { MenuItemLabel(SudokuIcons.Copy, stringResource(Res.string.copy_to_clipboard)) },
                                    onClick = {
                                        showOptionsMenu = false
                                        showCopyDialog = true
                                    }
                                )
                                if (onExportPuzzle != null) {
                                    DropdownMenuItem(
                                        text = { MenuItemLabel(SudokuIcons.Export, stringResource(Res.string.export_to_file)) },
                                        onClick = {
                                            showOptionsMenu = false
                                            onExportPuzzle(gameState.game)
                                        }
                                    )
                                }
                                if (onSharePuzzleJson != null) {
                                    DropdownMenuItem(
                                        text = { MenuItemLabel(SudokuIcons.Json, stringResource(Res.string.share_as_json)) },
                                        onClick = {
                                            showOptionsMenu = false
                                            onSharePuzzleJson(gameState.game)
                                        }
                                    )
                                }

                                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                                DropdownMenuItem(
                                    text = { MenuItemLabel(SudokuIcons.Help, stringResource(Res.string.help)) },
                                    onClick = {
                                        showOptionsMenu = false
                                        showHelpDialog = true
                                    }
                                )

                                if (onSettingsClicked != null) {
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

            val onHintClicked: () -> Unit = {
                if (!gameState.isPaused) {
                    if (isHapticFeedbackEnabled) {
                        platformFeedback.playHaptic(HapticFeedbackType.LIGHT)
                    }
                    currentHintLevel = gameState.getActiveHintLevel(defaultHintLevel)
                    activeHint = gameState.findNextStepHint(currentHintLevel)
                }
            }

            fun focusBoardAfterKeypad() {
                if (isTv && returnsToBoardAfterKeypad(gameState.inputMethod, gameState.editMode)) boardRemote.focusBoard()
            }

            val keypadSection = @Composable { buttonHeight: Dp, showHintAbove: Boolean, isNarrow: Boolean ->
                Column(
                    modifier = Modifier.fillMaxWidth().then(boardRemote.keypadAreaModifier()),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (showHints && showHintAbove) {
                        SudokuControls(
                            modifier = Modifier.onGloballyPositioned { tutorialTargetBounds[TutorialTarget.HINT] = it.boundsInRoot() },
                            buttonHeight = hintButtonHeight(buttonHeight),
                            onHintClicked = onHintClicked
                        )

                        Spacer(modifier = Modifier.height(hintKeypadGap(buttonHeight)))
                    }

                    SudokuKeypad(
                        modifier = boardRemote.keypadModifier(),
                        digitsPlacedCount = gameState.digitsPlacedCount,
                        digitCountMode = digitCountMode,
                        highlightCompletedValues = highlightCompletedValues,
                        highlightedDigit = gameState.highlightedValue,
                        selectedCell = gameState.selectedCell,
                        selectedKeypadDigit = gameState.selectedKeypadDigit,
                        boardVersion = gameState.boardVersion,
                        // In pop-up mode the edit mode belongs to the dial; this keypad only highlights.
                        editMode = if (gameState.inputMethod == InputMethodMode.POPUP_DIAL) SudokuEditMode.VALUE else gameState.editMode,
                        selectedCellColor = gameState.selectedCell?.color ?: 0,
                        isPopupMode = gameState.inputMethod == InputMethodMode.POPUP_DIAL,
                        isHighlightingEnabled = keypadHighlightingEnabled,
                        // In pop-up mode the frame is the only keypad sign of a short-tap highlight.
                        showHighlightFrame = keypadHighlightingEnabled ||
                            (gameState.inputMethod == InputMethodMode.POPUP_DIAL && sameValueHighlightMode != SameValueHighlightMode.NONE),
                        showOnlyInputModeButton = gameState.inputMethod == InputMethodMode.POPUP_DIAL &&
                            !keypadHighlightingEnabled && sameValueHighlightMode == SameValueHighlightMode.NONE,
                        isColoringEnabled = isCellColoringEnabled,
                        isDoubleMarksEnabled = doubleMarksMode != DoubleMarksMode.SINGLE,
                        isEraseActive = gameState.inputMethod == InputMethodMode.INSERT_ON_TAP && gameState.isEraseArmed,
                        onDigitGridBoundsChanged = { tutorialTargetBounds[TutorialTarget.DIGITS] = it },
                        onTutorialTargetBoundsChanged = { target, bounds -> tutorialTargetBounds[target] = bounds },
                        inputMethod = gameState.inputMethod,
                        selectedFont = selectedFont,
                        canCycleInputMode = enabledInputMethods.size > 1,
                        buttonHeight = buttonHeight,
                        isNarrow = isNarrow,
                        onDigitClicked = { digit ->
                            if (!gameState.isPaused) {
                                if (isHapticFeedbackEnabled) {
                                    platformFeedback.playHaptic(HapticFeedbackType.LIGHT)
                                }
                                gameState.onKeypadDigitClicked(digit)
                                focusBoardAfterKeypad()
                            }
                        },
                        onDigitLongClicked = { digit ->
                            if (!gameState.isPaused) {
                                if (isHapticFeedbackEnabled) {
                                    platformFeedback.playHaptic(HapticFeedbackType.LIGHT)
                                }
                                gameState.onKeypadDigitLongClicked(digit)
                            }
                        },
                        onEditModeChanged = { newMode ->
                            if (!gameState.isPaused) {
                                if (isHapticFeedbackEnabled) {
                                    platformFeedback.playHaptic(HapticFeedbackType.LIGHT)
                                }
                                gameState.editMode = newMode
                            }
                        },
                        onEraseClicked = {
                            if (!gameState.isPaused) {
                                if (isHapticFeedbackEnabled) {
                                    platformFeedback.playHaptic(HapticFeedbackType.LIGHT)
                                }
                                if (gameState.inputMethod == InputMethodMode.INSERT_ON_TAP) {
                                    gameState.onEraseKeyClicked()
                                } else {
                                    gameState.eraseSelectedCell()
                                }
                                focusBoardAfterKeypad()
                            }
                        },
                        onEraseLongClicked = {
                            if (!gameState.isPaused) {
                                when (gameState.editMode) {
                                    SudokuEditMode.VALUE -> clearBoardDialogType = ClearBoardDialogType.VALUES
                                    SudokuEditMode.CORNER_NOTE -> clearBoardDialogType = ClearBoardDialogType.PRIMARY_MARKS
                                    SudokuEditMode.CENTER_NOTE -> clearBoardDialogType = ClearBoardDialogType.SECONDARY_MARKS
                                    SudokuEditMode.COLOR -> clearBoardDialogType = ClearBoardDialogType.COLORS
                                }
                            }
                        },
                        onCycleInputMethod = {
                            if (!gameState.isPaused) {
                                if (isHapticFeedbackEnabled) {
                                    platformFeedback.playHaptic(HapticFeedbackType.LIGHT)
                                }
                                val newMode = gameState.cycleInputMethod(enabledInputMethods)
                                onInputMethodChanged?.invoke(newMode)
                                bannerMessage = LocalizedUiMessage(
                                    Res.string.input_mode,
                                    listOf(inputModeShortNames.getValue(newMode))
                                )
                            }
                        }
                    )
                }
            }

            val isLargeWindow = LocalWindowSizing.current.isLarge
            val availableLandscapeHeight = screenMaxHeight - 50.dp
            val largeLandscapeLayout = if (isLandscape && isLargeWindow) {
                resolveLargeLandscapeLayout(screenMaxWidth, availableLandscapeHeight - 8.dp, if (showHints) 52.dp else 0.dp)
            } else {
                null
            }
            val portraitHintGap = 5.dp
            val portraitLayout = resolvePortraitKeypadLayout(
                screenMaxWidth, screenMaxHeight, screenMaxWidth - (8 + screenBorderSize).dp * 2, showHints, portraitHintGap, isLargeWindow
            )
            val squareLayout = if (LocalWindowSizing.current.isNearlySquare) {
                resolveSquareScreenLayout(
                    width = screenMaxWidth,
                    height = availableLandscapeHeight - 8.dp,
                    showHints = showHints,
                    isLargeWindow = isLargeWindow,
                    ordinaryBoardSize = when {
                        largeLandscapeLayout != null -> largeLandscapeLayout.boardSize
                        isLandscape -> minOf(availableLandscapeHeight - 8.dp, screenMaxWidth / 2f - 6.dp)
                        else -> portraitLayout.boardSize(screenMaxWidth, screenMaxHeight)
                    }
                )
            } else {
                null
            }

            if (isLandscape || squareLayout != null) {
                val landscapeHintReserve = if (showHints) 44.dp else 0.dp
                val maxLandscapeButtonHeight = ((availableLandscapeHeight - landscapeHintReserve - 14.dp) / 3f).coerceAtLeast(36.dp)
                val availableLandscapeRightPaneWidth = (screenMaxWidth / 2f) - 16.dp
                val maxLandscapeButtonWidth = ((availableLandscapeRightPaneWidth - 32.dp) / 5f).coerceAtLeast(36.dp)
                val theoreticalPortraitButtonSize = ((screenMaxHeight - (8 + screenBorderSize).dp * 2 - 32.dp) / 5f).coerceIn(40.dp, 72.dp)
                val fixedLayout = squareLayout ?: largeLandscapeLayout
                val landscapeButtonSize = fixedLayout?.buttonSize
                    ?: minOf(theoreticalPortraitButtonSize, maxLandscapeButtonHeight, maxLandscapeButtonWidth, 68.dp).coerceAtLeast(36.dp)
                val landscapeKeypadWidth = if (squareLayout != null) narrowKeypadWidth(landscapeButtonSize) else keypadWidth(landscapeButtonSize)

                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Top,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    headerContent(screenMaxHeight - 8.dp - (fixedLayout?.boardSize ?: (screenMaxWidth / 2f - 6.dp)))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        PlayBoardView(
                            gameState = gameState,
                            boardRemote = boardRemote,
                            isCellColoringEnabled = isCellColoringEnabled,
                            isHapticFeedbackEnabled = isHapticFeedbackEnabled,
                            platformFeedback = platformFeedback,
                            selectedFont = selectedFont,
                            doubleMarksMode = doubleMarksMode,
                            sameValueHighlightMode = sameValueHighlightStyle,
                            highlightInvalidPencilMarks = highlightInvalidPencilMarks,
                            highlightWrongValues = highlightWrongValues,
                            touchHighlight = touchHighlight,
                            isTouchHighlightKept = isTouchHighlightKept,
                            modifier = (if (fixedLayout != null) Modifier.width(fixedLayout.boardSize) else Modifier.weight(1f).padding(end = 6.dp))
                                .fillMaxHeight()
                        )

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .padding(start = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(landscapeKeypadWidth),
                                contentAlignment = Alignment.Center
                            ) {
                                if (!isViewingSolved) keypadSection(landscapeButtonSize, true, squareLayout != null)
                            }
                        }
                    }
                }
            } else {
                val portraitButtonSize = portraitLayout.buttonSize
                val portraitKeypadWidth = portraitButtonSize * 5 + 32.dp
                // Matches the keypad grid: three rows with 5.dp gaps inside 2.dp vertical padding.
                val portraitHintHeight = portraitButtonSize * 3 + 10.dp

                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    headerContent(portraitLayout.heightForHeader(screenMaxWidth, screenMaxHeight))

                    PlayBoardView(
                        gameState = gameState,
                        boardRemote = boardRemote,
                        isCellColoringEnabled = isCellColoringEnabled,
                        isHapticFeedbackEnabled = isHapticFeedbackEnabled,
                        platformFeedback = platformFeedback,
                        selectedFont = selectedFont,
                        doubleMarksMode = doubleMarksMode,
                        sameValueHighlightMode = sameValueHighlightStyle,
                        highlightInvalidPencilMarks = highlightInvalidPencilMarks,
                        highlightWrongValues = highlightWrongValues,
                        touchHighlight = touchHighlight,
                        isTouchHighlightKept = isTouchHighlightKept,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .padding(vertical = 2.dp)
                    )

                    Box(
                        // The space of the keypad is kept, so the board does not move when a solved puzzle is restarted.
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = portraitHintHeight)
                            .padding(bottom = 2.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        if (!isViewingSolved) Row(verticalAlignment = Alignment.CenterVertically) {
                            if (showHints && !portraitLayout.isHintAbove) {
                                SudokuVerticalHintButton(
                                    modifier = Modifier.onGloballyPositioned { tutorialTargetBounds[TutorialTarget.HINT] = it.boundsInRoot() },
                                    width = portraitButtonSize,
                                    height = portraitHintHeight,
                                    onHintClicked = onHintClicked
                                )
                                Spacer(modifier = Modifier.width(portraitHintGap))
                            }
                            Box(
                                modifier = Modifier.width(portraitKeypadWidth),
                                contentAlignment = Alignment.Center
                            ) {
                                keypadSection(portraitButtonSize, portraitLayout.isHintAbove, false)
                            }
                        }
                    }
                }
            }

            // Drawn over the layout, so showing a notification never moves the board.
            AnimatedVisibility(
                visible = bannerMessage != null,
                enter = fadeIn() + slideInVertically { -it },
                exit = fadeOut() + slideOutVertically { -it },
                modifier = Modifier.align(Alignment.TopCenter)
            ) {
                // Keeps the text on screen while the banner animates out.
                var shownMessage by remember { mutableStateOf(bannerMessage) }
                bannerMessage?.let { shownMessage = it }
                shownMessage?.let { msg ->
                    Box(
                        modifier = Modifier
                            .padding(top = 8.dp)
                            .shadow(4.dp, RoundedCornerShape(16.dp))
                            .background(colors.activeModeBackground, RoundedCornerShape(16.dp))
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = localizedUiMessageText(msg),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = getContrastingContentColor(colors.activeModeBackground)
                        )
                    }
                }
            }
        }

        // --- DIALOGS ---

        currentTutorialStep?.let { step ->
            val shownTargets = if (doubleMarksMode == DoubleMarksMode.SINGLE) {
                tutorialTargetBounds - TutorialTarget.SECONDARY_MARKS
            } else {
                tutorialTargetBounds
            }
            TutorialStepOverlay(step = step, targetBounds = shownTargets, onDismiss = dismissTutorialStep, onSkipTutorial = skipTutorial)
        }

        // Puzzle Solvability Alert Dialog
        gameState.solvabilityAlert?.let { alertType ->
            val alertMessage = when (alertType) {
                SolvabilityAlert.NO_SOLUTION -> stringResource(Res.string.no_solution_alert)
                SolvabilityAlert.MULTIPLE_SOLUTIONS -> stringResource(Res.string.multiple_solutions_alert)
            }
            AlertDialog(
                onDismissRequest = { gameState.solvabilityAlert = null },
                title = { IconLabel(SudokuIcons.Warning, stringResource(Res.string.puzzle_notice)) },
                text = { Text(alertMessage) },
                confirmButton = {
                    TextButton(onClick = { gameState.solvabilityAlert = null }) {
                        Text(stringResource(Res.string.ok))
                    }
                }
            )
        }

        // Solver-Guided Hint Dialog
        activeHint?.let { hint ->
            val isStepFound = hint.nextStepState == NextStepStates.STEP_FOUND
            val isProblemFound = hint.nextStepState == NextStepStates.PROBLEM_FOUND

            val titleText = when {
                isProblemFound -> stringResource(Res.string.check_your_work)
                isStepFound -> stringResource(
                    Res.string.hint_strategy_banner,
                    hint.nextStepStrategyName.ifBlank { stringResource(Res.string.next_step) }
                )
                else -> stringResource(Res.string.hint_guidance)
            }

            val explanation = when {
                hint.nextStepText.isNotBlank() -> replaceDigitsInBraces(hint.nextStepText, selectedFont)
                isStepFound -> stringResource(
                    Res.string.logical_deduction_available,
                    hint.nextStepStrategyName
                )
                else -> stringResource(Res.string.no_logical_next_step)
            }

            AlertDialog(
                onDismissRequest = {
                    activeHint = null
                },
                containerColor = colors.background.copy(alpha = 0.9f),
                title = {
                    Column {
                        IconLabel(if (isProblemFound) SudokuIcons.Warning else SudokuIcons.Hint, titleText, fontWeight = FontWeight.Bold)
                        if (isStepFound) {
                            val levelLabel = when (currentHintLevel) {
                                HintLevels.LEVEL1 -> stringResource(Res.string.hint_detail_level_strategy_nudge)
                                HintLevels.LEVEL2 -> stringResource(Res.string.hint_detail_level_target_values)
                                HintLevels.LEVEL3 -> stringResource(Res.string.hint_detail_level_cell_coordinates)
                                HintLevels.LEVEL4 -> stringResource(Res.string.hint_detail_level_full_deduction)
                            }
                            Text(
                                text = levelLabel,
                                fontSize = 12.sp,
                                color = colors.activeModeBackground,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(top = 2.dp)
                            )
                        }
                    }
                },
                text = {
                    Column(
                        modifier = Modifier.verticalScrollWithIndicator(remember(currentHintLevel) { ScrollState(0) }),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(explanation, fontSize = 14.sp)
                        if (isStepFound && currentHintLevel != HintLevels.LEVEL4) {
                            Text(
                                text = stringResource(Res.string.tip_need_more_help_tap_reveal_more_detail_to_show_the_next_clue_step),
                                fontSize = 12.sp,
                                color = Color.Gray
                            )
                        }
                    }
                },
                confirmButton = {
                    val revealMore = DialogButton(stringResource(Res.string.reveal_more_detail), icon = SudokuIcons.Search, isPrimary = true) {
                        val nextLevel = when (currentHintLevel) {
                            HintLevels.LEVEL1 -> HintLevels.LEVEL2
                            HintLevels.LEVEL2 -> HintLevels.LEVEL3
                            HintLevels.LEVEL3, HintLevels.LEVEL4 -> HintLevels.LEVEL4
                        }
                        currentHintLevel = nextLevel
                        activeHint = gameState.findNextStepHint(nextLevel)
                    }
                    val close = DialogButton(stringResource(Res.string.close)) { activeHint = null }
                    val canRevealMore = isStepFound && currentHintLevel != HintLevels.LEVEL4
                    val action = when {
                        isStepFound -> DialogButton(stringResource(Res.string.apply_step), isPrimary = !canRevealMore) {
                            gameState.applyNextStep(hint)
                            activeHint = null
                        }
                        isProblemFound -> DialogButton(stringResource(Res.string.ok), isPrimary = true) { activeHint = null }
                        else -> DialogButton(stringResource(Res.string.solve_cell_2), isPrimary = true) {
                            gameState.solveSelectedCell()
                            activeHint = null
                        }
                    }
                    DialogButtons(if (canRevealMore) listOf(revealMore) else emptyList(), listOf(close, action))
                }
            )
        }

        // Restart Puzzle Dialog
        if (showResetDialog) {
            RestartPuzzleDialog(
                puzzleTitle = puzzleTitle(gameState.game),
                onRestart = { isTimeKept ->
                    gameState.reset(isTimeKept)
                    showResetDialog = false
                },
                onDismiss = { showResetDialog = false }
            )
        }

        // Clear All Pencil Marks Dialog
        if (showClearPencilMarksDialog) {
            AlertDialog(
                onDismissRequest = { showClearPencilMarksDialog = false },
                title = { Text(stringResource(Res.string.clear_all_pencil_marks)) },
                text = {
                    Text(stringResource(Res.string.clear_all_marks_confirm))
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            gameState.clearAllMarks()
                            showClearPencilMarksDialog = false
                        }
                    ) {
                        Text(stringResource(Res.string.clear_pencil_marks))
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showClearPencilMarksDialog = false }) {
                        Text(stringResource(Res.string.cancel))
                    }
                }
            )
        }

        // Clear Board Confirmation Dialog (from Erase button long-press)
        clearBoardDialogType?.let { type ->
            val (title, message, onConfirm) = when (type) {
                ClearBoardDialogType.VALUES -> Triple(
                    stringResource(Res.string.clear_inputted_values_title),
                    stringResource(Res.string.clear_inputted_values_confirm),
                    { gameState.clearAllValues() }
                )
                ClearBoardDialogType.PRIMARY_MARKS -> Triple(
                    stringResource(Res.string.clear_primary_pencil_marks_title),
                    stringResource(Res.string.clear_primary_pencil_marks_confirm),
                    { gameState.clearPrimaryMarks() }
                )
                ClearBoardDialogType.SECONDARY_MARKS -> Triple(
                    stringResource(Res.string.clear_secondary_pencil_marks_title),
                    stringResource(Res.string.clear_secondary_pencil_marks_confirm),
                    { gameState.clearSecondaryMarks() }
                )
                ClearBoardDialogType.COLORS -> Triple(
                    stringResource(Res.string.clear_cell_colors_title),
                    stringResource(Res.string.clear_cell_colors_confirm),
                    { gameState.clearAllColors() }
                )
            }
            AlertDialog(
                onDismissRequest = { clearBoardDialogType = null },
                title = { Text(title) },
                text = { Text(message) },
                confirmButton = {
                    TextButton(
                        onClick = {
                            onConfirm()
                            clearBoardDialogType = null
                        }
                    ) {
                        Text(stringResource(Res.string.clear), color = Color(0xFFD32F2F))
                    }
                },
                dismissButton = {
                    TextButton(onClick = { clearBoardDialogType = null }) {
                        Text(stringResource(Res.string.cancel))
                    }
                }
            )
        }

        // Solve Puzzle (Give Up) Dialog
        if (showSolvePuzzleDialog) {
            AlertDialog(
                onDismissRequest = { showSolvePuzzleDialog = false },
                title = { Text(stringResource(Res.string.solve_puzzle_2)) },
                text = {
                    Text(stringResource(Res.string.are_you_sure_you_want_to_automatically_solve_the_entire_puzzle_this_will_complete_the_game))
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            gameState.solvePuzzle()
                            showSolvePuzzleDialog = false
                        }
                    ) {
                        Text(stringResource(Res.string.solve_entire_board), color = Color(0xFFD32F2F))
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showSolvePuzzleDialog = false }) {
                        Text(stringResource(Res.string.cancel))
                    }
                }
            )
        }

        if (showHelpDialog) {
            AlertDialog(
                onDismissRequest = { showHelpDialog = false },
                title = { Text(stringResource(Res.string.help)) },
                text = {
                    val helpScroll = rememberScrollState()
                    Column(
                        modifier = Modifier
                            .verticalScrollWithIndicator(helpScroll, isTextOnly = true),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        stringResource(Res.string.help_text).lines().filter { it.isNotBlank() }.forEach { paragraph ->
                            // A paragraph starting with a bold part has it as its heading, shown on a line of its own.
                            val heading = Regex("^\\s*<b>(.*?)</b>").find(paragraph)
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                if (heading != null) {
                                    Text(heading.groupValues[1].trim(), fontSize = 15.sp, fontWeight = FontWeight.Bold)
                                }
                                Text(styledTutorialText(paragraph.substring(heading?.range?.last?.plus(1) ?: 0)), fontSize = 14.sp)
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { showHelpDialog = false }) {
                        Text(stringResource(Res.string.ok))
                    }
                }
            )
        }

        // Undo to Checkpoint Confirmation Dialog
        if (showUndoToCheckpointDialog) {
            AlertDialog(
                onDismissRequest = { showUndoToCheckpointDialog = false },
                title = { Text(stringResource(Res.string.undo_to_checkpoint_2)) },
                text = {
                    Text(stringResource(Res.string.undo_to_checkpoint_confirm))
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            gameState.undoToCheckpoint()
                            showUndoToCheckpointDialog = false
                            bannerMessage = LocalizedUiMessage(Res.string.restored_to_checkpoint)
                        }
                    ) {
                        Text(stringResource(Res.string.undo), color = Color(0xFFD32F2F))
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showUndoToCheckpointDialog = false }) {
                        Text(stringResource(Res.string.cancel))
                    }
                }
            )
        }

        // Undo to Before Mistake Confirmation Dialog
        if (showUndoToBeforeMistakeDialog) {
            AlertDialog(
                onDismissRequest = { showUndoToBeforeMistakeDialog = false },
                title = { Text(stringResource(Res.string.undo_to_before_mistake_2)) },
                text = {
                    Text(stringResource(Res.string.are_you_sure_you_want_to_undo_all_moves_made_after_the_first_mistake))
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            gameState.undoToBeforeMistake()
                            showUndoToBeforeMistakeDialog = false
                            bannerMessage = LocalizedUiMessage(Res.string.undone_before_mistake)
                        }
                    ) {
                        Text(stringResource(Res.string.undo), color = Color(0xFFD32F2F))
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showUndoToBeforeMistakeDialog = false }) {
                        Text(stringResource(Res.string.cancel))
                    }
                }
            )
        }

        // Copy to Clipboard Dialog
        if (showCopyDialog) {
            CopyToClipboardDialog(
                game = gameState.game,
                onDismiss = { showCopyDialog = false },
                onCopied = { msg ->
                    showCopyDialog = false
                    bannerMessage = LocalizedUiMessage(Res.string.copied_to_clipboard, prefix = "✓ ")
                },
                onUpdatePuzzleSuid = { _, suid ->
                    gameState.game.suid = suid
                }
            )
        }

        // Completion Dialogs
        if (gameState.isCompleted && !isViewingSolved) {
            val usedSolver = gameState.game.usedSolver()
            if (usedSolver) {
                LaunchedEffect(Unit) {
                    gameState.game.playingDuration = 0L
                }
                AlertDialog(
                    // Tapping outside shows the solved board, as when a solved puzzle is opened.
                    onDismissRequest = { gameState.viewSolvedBoard() },
                    title = { IconLabel(SudokuIcons.Bolt, stringResource(Res.string.solver_used)) },
                    text = {
                        Text(stringResource(Res.string.used_solver))
                    },
                    confirmButton = {
                        Button(onClick = onNavigateBack) {
                            Text(stringResource(Res.string.`continue`))
                        }
                    },
                    dismissButton = {
                        Button(onClick = { gameState.restart() }) {
                            Text(stringResource(Res.string.play_again))
                        }
                    }
                )
            } else {
                val totalSeconds = gameState.elapsedSeconds
                val minutes = totalSeconds / 60
                val seconds = totalSeconds % 60
                val formattedTime = if (minutes >= 60) {
                    val hours = minutes / 60
                    val remMinutes = minutes % 60
                    "${hours}:${remMinutes.toString().padStart(2, '0')}:${seconds.toString().padStart(2, '0')}"
                } else {
                    "${minutes.toString().padStart(2, '0')}:${seconds.toString().padStart(2, '0')}"
                }

                val summaryMessage = buildString {
                    append(stringResource(Res.string.congrats))
                    if (showTime) {
                        val durationText = stringResource(Res.string.congrats_duration, formattedTime)
                            .replace("%1\$s", formattedTime)
                            .replace("%s", formattedTime)
                        append(durationText)
                    }
                    if (showMistakes) {
                        val mistakes = gameState.mistakesCount ?: 0
                        val mistakesText = stringResource(Res.string.congrats_mistakes, mistakes)
                            .replace("%1\$d", mistakes.toString())
                            .replace("%d", mistakes.toString())
                        append(mistakesText)
                        val hints = gameState.hintUsageCount ?: 0
                        val hintsText = stringResource(Res.string.congrats_hints, hints)
                            .replace("%1\$d", hints.toString())
                            .replace("%d", hints.toString())
                        append(hintsText)
                    }
                }

                AlertDialog(
                    // Tapping outside shows the solved board, as when a solved puzzle is opened.
                    onDismissRequest = { gameState.viewSolvedBoard() },
                    title = { Text(stringResource(Res.string.well_done)) },
                    text = {
                        Text(summaryMessage)
                    },
                    confirmButton = {
                        Button(onClick = onNavigateBack) {
                            Text(stringResource(Res.string.`continue`))
                        }
                    },
                    dismissButton = {
                        Button(onClick = { gameState.restart() }) {
                            Text(stringResource(Res.string.play_again))
                        }
                    }
                )
            }
        }

        // Puzzle Details Dialog
        // Hidden while a dialog opened from it is shown, and then shown again with the change.
        if (showInfoDialog && !showEditTitleDialog && !showEditNoteDialog && !showRatingDialog) {
            PuzzleDetailsDialog(
                game = gameState.game,
                folderName = gameState.folderName,
                elapsedSeconds = gameState.elapsedSeconds,
                isActivelyPlaying = true,
                isPaused = gameState.isPaused,
                hasCheckpoint = gameState.hasCheckpoint,
                onDismiss = { showInfoDialog = false },
                onEditTitle = { showEditTitleDialog = true },
                onEditNote = { showEditNoteDialog = true },
                onRate = { showRatingDialog = true }
            )
        }

        // Puzzle Difficulty Rating Dialog
        if (showRatingDialog) {
            PuzzleRatingDialog(
                game = gameState.game,
                onDismiss = { showRatingDialog = false },
                onApplyRating = { level, value, strategies ->
                    gameState.game.ratingLevel = level
                    gameState.game.ratingValue = value
                    gameState.game.ratingStrategies = strategies
                    gameState.game.ratingVersion = StrategyIds.RATING_VERSION
                    gameState.onStateChanged?.invoke()
                    showRatingDialog = false
                }
            )
        }

        // Edit Title Dialog
        if (showEditTitleDialog) {
            EditPuzzleTitleDialog(
                initialTitle = gameState.game.title,
                onDismiss = { showEditTitleDialog = false },
                onSave = { newTitle ->
                    gameState.game.title = newTitle
                    gameState.onStateChanged?.invoke()
                    showEditTitleDialog = false
                    bannerMessage = LocalizedUiMessage(Res.string.title_updated, prefix = "✓ ")
                }
            )
        }

        // Edit User Note Dialog
        if (showEditNoteDialog) {
            EditUserNoteDialog(
                initialNote = gameState.game.userNote,
                puzzleTitle = localizedPuzzleTitle,
                onDismiss = { showEditNoteDialog = false },
                onSave = { newNote ->
                    gameState.game.userNote = newNote
                    gameState.onStateChanged?.invoke()
                    showEditNoteDialog = false
                    bannerMessage = LocalizedUiMessage(Res.string.note_updated, prefix = "✓ ")
                }
            )
        }

        // Cell Popup Dial Dialog
        if (gameState.showPopupDial && gameState.selectedCell != null) {
            val cell = gameState.selectedCell!!
            SudokuPopupDial(
                cell = cell,
                editMode = gameState.editMode,
                boardVersion = gameState.boardVersion,
                digitsPlacedCount = gameState.digitsPlacedCount,
                digitCountMode = digitCountMode,
                highlightCompletedValues = highlightCompletedValues,
                isColoringEnabled = isCellColoringEnabled,
                isDoubleMarksEnabled = doubleMarksMode != DoubleMarksMode.SINGLE,
                selectedFont = selectedFont,
                onDismiss = { gameState.showPopupDial = false },
                onDigitSelected = { digit ->
                    gameState.inputDigit(digit)
                    if (gameState.editMode == SudokuEditMode.VALUE && cell.value != 0 && gameState.pendingOverwrite == null) {
                        gameState.showPopupDial = false
                    }
                },
                onEditModeChanged = { newMode ->
                    if (cell.value == 0 || (newMode != SudokuEditMode.CORNER_NOTE && newMode != SudokuEditMode.CENTER_NOTE)) {
                        gameState.editMode = newMode
                    }
                },
                onEraseClicked = {
                    gameState.eraseSelectedCell()
                }
            )
            // The dial is a separate window, so its coloring tab cannot be spotlighted like the keypad button.
            if (isCellColoringEnabled && !isColorButtonExplained) {
                ColorButtonExplanationDialog(
                    onDismiss = {
                        isColorButtonExplained = true
                        onTutorialStepSeen(TutorialStep.ColorButton.key)
                    }
                )
            }
        }

        // Overwrite Confirmation Dialog
        if (gameState.pendingOverwrite != null) {
            AlertDialog(
                onDismissRequest = {
                    gameState.cancelOverwrite()
                },
                text = {
                    Text(stringResource(Res.string.overwrite_confirmation))
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            if (isHapticFeedbackEnabled) {
                                platformFeedback.playHaptic(HapticFeedbackType.LIGHT)
                            }
                            gameState.confirmOverwrite()
                        }
                    ) {
                        Text(stringResource(Res.string.ok))
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = {
                            gameState.cancelOverwrite()
                        }
                    ) {
                        Text(stringResource(Res.string.cancel))
                    }
                }
            )
        }
    }
}

@Composable
private fun PlayBoardView(
    gameState: SudokuGameState,
    boardRemote: BoardRemote,
    isCellColoringEnabled: Boolean,
    isHapticFeedbackEnabled: Boolean,
    platformFeedback: io.github.opensudokuce.platform.PlatformFeedback,
    selectedFont: String = "123456789",
    doubleMarksMode: DoubleMarksMode = DoubleMarksMode.SINGLE,
    sameValueHighlightMode: SameValueHighlightMode = SameValueHighlightMode.NUMBERS_AND_MARK_VALUES,
    highlightInvalidPencilMarks: Boolean = false,
    highlightWrongValues: WrongValueHighlightMode = WrongValueHighlightMode.INDIRECT,
    touchHighlight: TouchHighlight = TouchHighlight.ROW_COLUMN,
    isTouchHighlightKept: Boolean = false,
    modifier: Modifier = Modifier
) {
    val colors = LocalSudokuColors.current

    BoxWithConstraints(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        val boardSize = if (maxHeight == Dp.Infinity || maxHeight.value <= 0f) {
            maxWidth
        } else if (maxWidth == Dp.Infinity || maxWidth.value <= 0f) {
            maxHeight
        } else {
            minOf(maxWidth, maxHeight)
        }

        Box(
            modifier = Modifier.size(boardSize),
            contentAlignment = Alignment.Center
        ) {
            SudokuBoardCanvas(
                board = gameState.game.board,
                boardVersion = gameState.boardVersion,
                selectedRow = gameState.selectedRow,
                selectedCol = gameState.selectedCol,
                highlightedValue = gameState.highlightedValue,
                isBackgroundColorEnabled = isCellColoringEnabled,
                doubleMarksMode = doubleMarksMode,
                sameValueHighlightMode = sameValueHighlightMode,
                selectedFont = selectedFont,
                highlightInvalidPencilMarks = highlightInvalidPencilMarks,
                highlightWrongValues = highlightWrongValues,
                touchHighlight = touchHighlight,
                isTouchHighlightKept = isTouchHighlightKept,
                blinkingDigit = gameState.blinkingDigit,
                isStrategyHighlightActive = gameState.isStrategyHighlightActive,
                activeHintCandidates = gameState.activeHintCandidates,
                activeHintChainLinks = gameState.activeHintChainLinks,
                activeHintErrorCells = gameState.activeHintErrorCells,
                modifier = Modifier.size(boardSize).then(
                    boardRemote.boardModifier(
                        isEnabled = !gameState.isPaused,
                        moveSelection = gameState::moveSelectionByRemote,
                        onCenterPressed = { if (gameState.pressSelectedCell()) boardRemote.focusKeypad() }
                    )
                ),
                onCellTapped = { row, col, xInCell, yInCell ->
                    if (!gameState.isPaused) {
                        val isHandled = gameState.onCellTapped(row, col, xInCell, yInCell)
                        if (isHapticFeedbackEnabled) {
                            platformFeedback.playHaptic(if (isHandled) HapticFeedbackType.LIGHT else HapticFeedbackType.WARNING)
                        }
                    }
                }
            )

            // Frosted Pause Overlay when game is paused
            if (gameState.isPaused) {
                ReturnRemoteFocusWhenGone()
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.background.copy(alpha = 0.94f))
                        .notFocusableByRemote()
                        .clickable { gameState.isPaused = false },
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(16.dp)
                    ) {
                        EmojiSizedIcon(SudokuIcons.Pause, null, colors.uiText, if (boardSize < 260.dp) 32.sp else 44.sp)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = stringResource(Res.string.game_paused),
                            fontSize = if (boardSize < 260.dp) 18.sp else 22.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.uiText
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = stringResource(Res.string.board_hidden_while_clock_is_stopped),
                            fontSize = 12.sp,
                            color = colors.uiTextSecondary,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = { gameState.isPaused = false },
                            modifier = Modifier.remoteInitialFocus(),
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.activeModeBackground,
                                contentColor = getContrastingContentColor(colors.activeModeBackground)
                            )
                        ) {
                            Text(
                                text = stringResource(Res.string.resume),
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                        }
                    }
                }
            }
        }
    }
}
