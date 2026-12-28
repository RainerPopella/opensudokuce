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


package io.github.opensudokuce.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.sp
import io.github.opensudokuce.ui.control.SudokuIcons
import io.github.opensudokuce.ui.theme.OpenSudokuTheme
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.ints.shouldBeGreaterThan
import io.kotest.matchers.shouldBe
import kotlin.test.Test

@OptIn(ExperimentalTestApi::class)
class EmojiSizedIconTest {
    private fun ComposeUiTest.sizeOf(tag: String): IntSize = onNodeWithTag(tag).fetchSemanticsNode().size

    private fun iconSizeWithFontScale(fontScale: Float): IntSize {
        var size = IntSize.Zero
        runComposeUiTest {
            setContent {
                OpenSudokuTheme {
                    CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fontScale)) {
                        Column {
                            Box(Modifier.testTag("emoji")) { Text("💡", fontSize = 18.sp) }
                            Box(Modifier.testTag("icon")) { EmojiSizedIcon(SudokuIcons.Settings, "Settings", Color.Black, 18.sp) }
                        }
                    }
                }
            }
            size = sizeOf("icon")
            val emoji = sizeOf("emoji")
            size.width.toFloat() shouldBe (emoji.width.toFloat() plusOrMinus 1f)
            size.height.toFloat() shouldBe (emoji.height.toFloat() plusOrMinus 1f)
        }
        return size
    }

    @Test
    fun iconTakesAsMuchSpaceAsAnEmojiAndGrowsWithTheFont() {
        val normal = iconSizeWithFontScale(1f)
        iconSizeWithFontScale(1.5f).width shouldBeGreaterThan normal.width * 4 / 3
    }

    @Test
    fun narrowIconTakesLessWidthThanTheOthers() = runComposeUiTest {
        setContent {
            OpenSudokuTheme {
                Column {
                    Box(Modifier.testTag("settings")) { EmojiSizedIcon(SudokuIcons.Settings, null, Color.Black, 18.sp) }
                    Box(Modifier.testTag("more")) { EmojiSizedIcon(SudokuIcons.More, null, Color.Black, 18.sp) }
                }
            }
        }
        sizeOf("settings").width shouldBeGreaterThan sizeOf("more").width * 2
        sizeOf("more").height shouldBe sizeOf("settings").height
    }

    @Test
    fun menuTextStartsWhereItDoesAfterAnEmoji() = runComposeUiTest {
        var emojiItem: TextLayoutResult? = null
        setContent {
            OpenSudokuTheme {
                Column {
                    Text("💡  About", Modifier.testTag("emoji"), onTextLayout = { emojiItem = it })
                    Box(Modifier.testTag("icon")) { MenuItemLabel(SudokuIcons.Settings, "Settings") }
                }
            }
        }
        val textStart = onNodeWithText("Settings").fetchSemanticsNode().positionInRoot.x
        textStart shouldBe (emojiItem!!.getHorizontalPosition("💡  ".length, true) plusOrMinus 1f)
        sizeOf("icon").height.toFloat() shouldBe (sizeOf("emoji").height.toFloat() plusOrMinus 1f)
    }

    /** Where the upper half of the link arrow, which holds its head, has most of its dark pixels. */
    private fun isLinkArrowHeadOnTheRight(direction: LayoutDirection): Boolean {
        var left = 0
        var right = 0
        runComposeUiTest {
            setContent {
                OpenSudokuTheme {
                    CompositionLocalProvider(LocalLayoutDirection provides direction) {
                        Box(Modifier.testTag("link").background(Color.White)) { EmojiSizedIcon(SudokuIcons.OpenLink, null, Color.Black, 48.sp) }
                    }
                }
            }
            val pixels = onNodeWithTag("link").captureToImage().toPixelMap()
            for (y in 0 until pixels.height / 2) {
                for (x in 0 until pixels.width) {
                    if (pixels[x, y].red < 0.5f) {
                        if (x < pixels.width / 2) left++ else right++
                    }
                }
            }
        }
        (left + right) shouldBeGreaterThan 0
        return right > left
    }

    @Test
    fun linkArrowPointsToTheEndOfTheLine() {
        isLinkArrowHeadOnTheRight(LayoutDirection.Ltr) shouldBe true
        isLinkArrowHeadOnTheRight(LayoutDirection.Rtl) shouldBe false
    }
}
