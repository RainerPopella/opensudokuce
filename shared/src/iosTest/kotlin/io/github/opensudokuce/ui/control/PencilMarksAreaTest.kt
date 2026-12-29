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

import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import io.kotest.matchers.shouldBe
import io.github.opensudokuce.game.Cell
import io.github.opensudokuce.game.SudokuBoard
import io.github.opensudokuce.game.SudokuGame
import io.github.opensudokuce.gui.settings.InputMethodMode
import io.github.opensudokuce.ui.dialog.SudokuPopupDial
import io.github.opensudokuce.ui.game.OpenSudokuPlayScreen
import io.github.opensudokuce.ui.game.SudokuGameState
import io.github.opensudokuce.ui.theme.LightSudokuColors
import io.github.opensudokuce.ui.theme.OpenSudokuTheme
import kotlin.test.Test

@OptIn(ExperimentalTestApi::class)
class PencilMarksAreaTest {
    private val primary = LightSudokuColors.selectedKey
    private val secondary = LightSudokuColors.secondaryMarksFrame

    /** Left edges of the vertical lines of the given color that are longer than two buttons, which only the frame of the area has. */
    private fun ImageBitmap.frameLines(color: Color): List<Int> {
        val pixels = toPixelMap()
        val columns = (0 until width).filter { x ->
            var run = 0
            var longest = 0
            for (y in 0 until height) {
                run = if (pixels[x, y] == color) run + 1 else 0
                longest = maxOf(longest, run)
            }
            longest > MIN_LINE_LENGTH
        }
        return columns.filter { it - 1 !in columns }
    }

    private fun checkFrame(image: ImageBitmap, mode: SudokuEditMode) {
        // The frame of secondary marks also has an outline in the primary color, too thin to always give a whole pixel.
        if (mode != SudokuEditMode.CENTER_NOTE) {
            image.frameLines(primary).size shouldBe if (mode == SudokuEditMode.CORNER_NOTE) 2 else 0
        }
        image.frameLines(secondary).size shouldBe if (mode == SudokuEditMode.CENTER_NOTE) 2 else 0
    }

    private fun checkKeypad(mode: SudokuEditMode, isNarrow: Boolean = false) = runComposeUiTest {
        setContent {
            OpenSudokuTheme(darkTheme = false) {
                SudokuKeypad(editMode = mode, isNarrow = isNarrow, modifier = Modifier.width(if (isNarrow) 200.dp else 330.dp).testTag("keypad"))
            }
        }
        checkFrame(onNodeWithTag("keypad").captureToImage(), mode)
    }

    @Test
    fun `the keypad frames the digits only in the pencil marks modes`() = SudokuEditMode.entries.forEach { checkKeypad(it) }

    @Test
    fun `the narrow keypad frames the digits only in the pencil marks modes`() =
        SudokuEditMode.entries.forEach { checkKeypad(it, isNarrow = true) }

    @Test
    fun `the frame follows the digits to the right in a right to left language`() = runComposeUiTest {
        setContent {
            OpenSudokuTheme(darkTheme = false) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    SudokuKeypad(editMode = SudokuEditMode.CORNER_NOTE, modifier = Modifier.width(330.dp).testTag("keypad"))
                }
            }
        }
        val image = onNodeWithTag("keypad").captureToImage()
        val (left, right) = image.frameLines(primary)
        (left > image.width / 3) shouldBe true
        (right > image.width * 9 / 10) shouldBe true
    }

    @Test
    fun `the dial frames the digits only in the pencil marks modes`() = SudokuEditMode.entries.forEach { mode ->
        runComposeUiTest {
            setContent {
                OpenSudokuTheme(darkTheme = false) {
                    SudokuPopupDial(Cell(), mode, onDismiss = {}, onDigitSelected = {}, onEditModeChanged = {}, onEraseClicked = {})
                }
            }
            checkFrame(onNode(isDialog()).captureToImage(), mode)
        }
    }

    private fun ComposeUiTest.showPlayScreen(method: InputMethodMode) {
        val gameState = SudokuGameState(
            SudokuGame(SudokuBoard.fromString("530070000600195000098000060800060003400803001700020006060000280000419005000080079", false))
        ).apply {
            inputMethod = method
            editMode = SudokuEditMode.CORNER_NOTE
        }
        setContent {
            OpenSudokuTheme(darkTheme = false) {
                OpenSudokuPlayScreen(gameState = gameState, isTutorialStepSeen = { true })
            }
        }
        waitForIdle()
    }

    @Test
    fun `the play screen frames the digits when a pencil marks mode is on`() = runComposeUiTest {
        showPlayScreen(InputMethodMode.INSERT_ON_TAP)
        onRoot().captureToImage().frameLines(primary).size shouldBe 2
        onNodeWithContentDescription("Primary Pencil Marks").assertIsSelected()
        onNodeWithContentDescription("Value Mode").assertIsNotSelected()
    }

    @Test
    fun `the bottom keypad in pop-up mode has no frame`() = runComposeUiTest {
        showPlayScreen(InputMethodMode.POPUP_DIAL)
        onRoot().captureToImage().frameLines(primary).size shouldBe 0
    }

    private companion object {
        const val MIN_LINE_LENGTH = 100
    }
}
