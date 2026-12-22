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

package io.github.opensudokuce.ui.dialog

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.runSkikoComposeUiTest
import androidx.compose.ui.unit.LayoutDirection
import io.github.opensudokuce.ui.theme.OpenSudokuTheme
import io.github.opensudokuce.ui.tv.LocalIsTv
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.floats.shouldBeGreaterThan
import io.kotest.matchers.floats.shouldBeLessThan
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import kotlin.test.Test

/** The density of the tests is 1, so pixels are dp. */
@OptIn(ExperimentalTestApi::class)
class ColorPickerDialogTest {
    private val sliders = SemanticsMatcher.keyIsDefined(SemanticsProperties.ProgressBarRangeInfo)

    private fun runInDialog(
        width: Float,
        height: Float,
        isTv: Boolean = false,
        direction: LayoutDirection = LayoutDirection.Ltr,
        block: ComposeUiTest.() -> Unit
    ) = runSkikoComposeUiTest(size = Size(width, height)) {
        setContent {
            CompositionLocalProvider(LocalIsTv provides isTv, LocalLayoutDirection provides direction) {
                OpenSudokuTheme {
                    ColorPickerDialog(initialColor = Color(0x80336699), onColorSelected = {}, onDismiss = {})
                }
            }
        }
        waitForIdle()
        block()
    }

    private fun ComposeUiTest.values(): List<ProgressBarRangeInfo> =
        onAllNodes(sliders).fetchSemanticsNodes().map { it.config[SemanticsProperties.ProgressBarRangeInfo] }

    private fun ComposeUiTest.checkLayout(scale: Float = 1f) {
        for (tag in listOf(ORIGINAL_COLOR_TAG, NEW_COLOR_TAG)) {
            onNodeWithTag(tag, useUnmergedTree = true).fetchSemanticsNode().size.height.toFloat() shouldBe (48f * scale plusOrMinus 1f)
        }
        val bars = onAllNodesWithTag(SLIDER_BAR_TAG, useUnmergedTree = true)
        val handles = onAllNodesWithTag(SLIDER_HANDLE_TAG, useUnmergedTree = true)
        bars.fetchSemanticsNodes().size shouldBe 4
        repeat(4) { index ->
            onAllNodes(sliders)[index].performScrollTo()
            val bar = bars[index].fetchSemanticsNode()
            val handle = handles[index].fetchSemanticsNode()
            bar.size.height.toFloat() shouldBe (18f * scale plusOrMinus 1f)
            handle.size.height.toFloat() shouldBe (28f * scale plusOrMinus 1f)
            val barCenter = bar.positionInRoot.y + bar.size.height / 2f
            handle.positionInRoot.y + handle.size.height / 2f shouldBe (barCenter plusOrMinus 1f)
        }
    }

    @Test
    fun layoutInPortrait() = runInDialog(360f, 740f) { checkLayout() }

    @Test
    fun layoutInLandscape() = runInDialog(740f, 360f) { checkLayout() }

    @Test
    fun layoutInLargeWindow() = runInDialog(1032f, 1376f) { checkLayout(scale = 1.25f) }

    @Test
    fun layoutOnTv() = runInDialog(960f, 540f, isTv = true) { checkLayout() }

    @Test
    fun touchingTheBarMovesTheHandleThere() = runInDialog(360f, 740f) {
        repeat(4) { index ->
            onAllNodes(sliders)[index].performScrollTo().performTouchInput { click(percentOffset(0.75f, 0.5f)) }
            waitForIdle()
            val info = values()[index]
            info.current / info.range.endInclusive shouldBe (0.75f plusOrMinus 0.02f)
        }
    }

    @Test
    fun resetRestoresTheOriginalColor() = runInDialog(360f, 740f) {
        val original = values().map { it.current }
        repeat(4) { index ->
            onAllNodes(sliders)[index].performScrollTo().performTouchInput { click(percentOffset(0.9f, 0.5f)) }
        }
        waitForIdle()
        values().map { it.current } shouldNotBe original

        val reset = onNodeWithText("Reset").performScrollTo()
        val ok = onNodeWithText("OK").fetchSemanticsNode()
        reset.fetchSemanticsNode().positionInRoot.y shouldBe ok.positionInRoot.y
        reset.fetchSemanticsNode().positionInRoot.x shouldBeLessThan ok.positionInRoot.x
        reset.performClick()
        waitForIdle()
        values().map { it.current } shouldBe original
        onNodeWithText("#80336699").assertExists()

        onNode(hasSetTextAction()).performTextReplacement("wrong")
        reset.performClick()
        waitForIdle()
        onNodeWithText("#80336699").assertExists()
    }

    @Test
    fun barIsMirroredInRightToLeftLanguages() = runInDialog(360f, 740f, direction = LayoutDirection.Rtl) {
        onAllNodes(sliders)[2].performScrollTo().performTouchInput { click(percentOffset(0.9f, 0.5f)) }
        waitForIdle()
        values()[2].current shouldBeLessThan 0.15f
    }

    @Test
    fun remoteChangesASliderAndMovesBetweenThem() = runInDialog(960f, 540f, isTv = true) {
        fun press(key: Key) {
            onAllNodes(isRoot()).onLast().performKeyInput { pressKey(key) }
            waitForIdle()
        }

        fun focusedSlider() = onAllNodes(sliders).fetchSemanticsNodes().indexOfFirst { it.config.getOrElse(SemanticsProperties.Focused) { false } }

        repeat(4) { index ->
            focusedSlider() shouldBe index
            val before = values()[index].current
            press(Key.DirectionRight)
            values()[index].current shouldBeGreaterThan before
            if (index < 3) press(Key.DirectionDown)
        }
        for (index in 2 downTo 0) {
            press(Key.DirectionUp)
            focusedSlider() shouldBe index
        }
    }
}
