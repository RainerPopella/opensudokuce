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

package io.github.opensudokuce.ui.tv

import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.focusable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import io.github.opensudokuce.gui.settings.InputMethodMode
import io.github.opensudokuce.ui.control.SudokuEditMode

/**
 * Keys of a remote control on the board. The arrows select a cell; at the edge of the board they are left to the focus, which goes to the
 * keypad or the top bar. An arrow that is held stops at the edge, so moving fast across the board never leaves it by accident.
 */
internal class BoardKeys {
    private var heldKey: Key? = null

    /** [moveSelection] returns false when there is no cell in that direction. */
    fun handle(event: KeyEvent, moveSelection: (dx: Int, dy: Int) -> Boolean, onCenterPressed: () -> Unit): Boolean =
        handle(event.key, event.type, event.isCenterKey, moveSelection, onCenterPressed)

    internal fun handle(
        key: Key,
        type: KeyEventType,
        isCenter: Boolean,
        moveSelection: (dx: Int, dy: Int) -> Boolean,
        onCenterPressed: () -> Unit
    ): Boolean {
        val step = when (key) {
            Key.DirectionUp -> 0 to -1
            Key.DirectionDown -> 0 to 1
            Key.DirectionLeft -> -1 to 0
            Key.DirectionRight -> 1 to 0
            else -> null
        }
        if (step == null && !isCenter) return false
        val isHeld = heldKey == key
        if (type == KeyEventType.KeyUp) {
            heldKey = null
            // Acts on release, so the keypad button that gets the focus does not take the rest of this press as its own.
            if (isCenter && isHeld) onCenterPressed()
            return true
        }
        heldKey = key
        if (step == null || moveSelection(step.first, step.second) || isHeld) return true
        heldKey = null
        return false
    }

    fun reset() {
        heldKey = null
    }
}

/** The focus of a screen with a board and a keypad. */
@Stable
internal class BoardRemote {
    val keys = BoardKeys()
    private val board = FocusRequester()
    private val keypad = FocusRequester()

    private var isKeypadFocused by mutableStateOf(false)
    private var isBoardEnabled by mutableStateOf(false)

    /** Whether Back goes to the board first. A board that cannot be used, e.g. during a pause, cannot take the focus. */
    val isBackToBoard: Boolean get() = isKeypadFocused && isBoardEnabled

    fun focusBoard() {
        board.requestFocus(FocusDirection.Enter)
    }

    fun focusKeypad() {
        keypad.requestFocus(FocusDirection.Enter)
    }

    @Composable
    fun boardModifier(isEnabled: Boolean, moveSelection: (dx: Int, dy: Int) -> Boolean, onCenterPressed: () -> Unit): Modifier {
        if (!LocalIsTv.current) return Modifier
        RemoteInitialFocus(board)
        SideEffect { isBoardEnabled = isEnabled }
        return Modifier
            .focusRequester(board)
            .onFocusChanged { if (!it.isFocused) keys.reset() }
            .onKeyEvent { keys.handle(it, moveSelection, onCenterPressed) }
            .focusable(isEnabled)
    }

    /** For everything beside the board from which Back returns to the board. */
    @Composable
    fun keypadAreaModifier(): Modifier =
        if (LocalIsTv.current) Modifier.onFocusChanged { isKeypadFocused = it.hasFocus } else Modifier

    /** For the keypad itself. It remembers the last used button, except when it is entered from above, where the nearest one is expected. */
    @Composable
    fun keypadModifier(): Modifier {
        if (!LocalIsTv.current) return Modifier
        val awayFromBoard = if (LocalLayoutDirection.current == LayoutDirection.Rtl) FocusDirection.Left else FocusDirection.Right
        return Modifier
            .focusRequester(keypad)
            .focusProperties {
                onEnter = { if (requestedFocusDirection != FocusDirection.Down) keypad.restoreFocusedChild() }
                onExit = {
                    // At the outer edge only the top bar is left in that direction, and it is far away.
                    if (requestedFocusDirection == awayFromBoard) cancelFocusChange() else keypad.saveFocusedChild()
                }
            }
            .focusGroup()
    }
}

@Composable
internal fun rememberBoardRemote(): BoardRemote = remember { BoardRemote() }

/**
 * Whether the next thing to do after pressing a digit or Erase is to choose a cell. Pencil marks are usually entered several at a time,
 * and the keypad of the pop-up method only highlights digits.
 */
internal fun returnsToBoardAfterKeypad(inputMethod: InputMethodMode, editMode: SudokuEditMode): Boolean = when (inputMethod) {
    InputMethodMode.CONTROL_PANEL -> editMode == SudokuEditMode.VALUE || editMode == SudokuEditMode.COLOR
    InputMethodMode.INSERT_ON_TAP -> true
    InputMethodMode.POPUP_DIAL -> false
}
