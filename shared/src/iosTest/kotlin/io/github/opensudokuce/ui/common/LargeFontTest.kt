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

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.runSkikoComposeUiTest
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import io.github.opensudokuce.ui.game.TutorialSpotlight
import io.github.opensudokuce.ui.theme.OpenSudokuTheme
import io.kotest.assertions.withClue
import io.kotest.matchers.floats.shouldBeGreaterThan
import io.kotest.matchers.floats.shouldBeGreaterThanOrEqual
import io.kotest.matchers.floats.shouldBeLessThanOrEqual
import io.kotest.matchers.shouldBe
import kotlin.test.Test

/** Layouts that have to change with a large system font, on a phone 360 dp wide. The density is 1, so pixels are dp. */
@OptIn(ExperimentalTestApi::class)
class LargeFontTest {
    private fun runWithFont(
        fontScale: Float,
        direction: LayoutDirection = LayoutDirection.Ltr,
        content: @Composable () -> Unit,
        block: ComposeUiTest.() -> Unit
    ) = runSkikoComposeUiTest(size = Size(360f, 740f)) {
        setContent {
            OpenSudokuTheme {
                CompositionLocalProvider(LocalDensity provides Density(1f, fontScale), LocalLayoutDirection provides direction, content = content)
            }
        }
        waitForIdle()
        block()
    }

    private fun ComposeUiTest.boundsOf(text: String): Rect = onNodeWithText(text, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot

    private fun ComposeUiTest.layoutOf(text: String): TextLayoutResult {
        val results = mutableListOf<TextLayoutResult>()
        onNodeWithText(text, useUnmergedTree = true).fetchSemanticsNode().config[SemanticsActions.GetTextLayoutResult].action!!(results)
        return results.single()
    }

    /** The lines of a text as they are shown. */
    private fun ComposeUiTest.linesOf(text: String): List<String> =
        layoutOf(text).run { (0 until lineCount).map { text.substring(getLineStart(it), getLineEnd(it, visibleEnd = true)).trim() } }

    private fun runWithTopBar(title: String, icons: Int, fontScale: Float, direction: LayoutDirection = LayoutDirection.Ltr, block: ComposeUiTest.() -> Unit) =
        runWithFont(
            fontScale, direction,
            content = {
                OpenSudokuTopBar(title = title, onNavigateBack = {}) {
                    // As wide as the icons of the screens, which grow with the font.
                    Row(Modifier.testTag("actions")) { repeat(icons) { Box(Modifier.size((20 + 18 * fontScale).dp, 40.dp)) } }
                }
            },
            block = block
        )

    @Test
    fun `the title stays beside the buttons with the ordinary font`() {
        for (title in listOf("Browse Puzzles", "A very long name of a folder that cannot fit there in two lines")) {
            runWithTopBar(title, icons = 4, fontScale = 1f) {
                val text = boundsOf(title)
                val back = onNodeWithContentDescription("Back").fetchSemanticsNode().boundsInRoot
                text.left shouldBeGreaterThanOrEqual back.right
                text.right shouldBeLessThanOrEqual onNodeWithTag("actions").fetchSemanticsNode().boundsInRoot.left
                layoutOf(title).layoutInput.style.fontSize.value shouldBe 20f
            }
        }
    }

    @Test
    fun `no word of the title is broken or cut off with a large font`() {
        for (direction in LayoutDirection.entries) {
            for (fontScale in listOf(1.3f, 1.5f, 2f)) {
                for ((title, icons) in listOf("Browse Puzzles" to 4, "Rätsel durchsuchen" to 4, "OpenSudokuCE" to 2, "Einstellungen" to 0, "Difícil" to 4)) {
                    runWithTopBar(title, icons, fontScale, direction) {
                        withClue("$title, $fontScale, $direction") {
                            linesOf(title).flatMap { it.split(' ') } shouldBe title.split(' ')
                            val text = boundsOf(title)
                            text.left shouldBeGreaterThanOrEqual 0f
                            text.right shouldBeLessThanOrEqual 360f
                            if (icons > 0) {
                                val actions = onNodeWithTag("actions").fetchSemanticsNode().boundsInRoot
                                actions.width shouldBe icons * (20 + 18 * fontScale).toInt().toFloat()
                                text.overlaps(actions) shouldBe false
                            }
                            text.overlaps(onNodeWithContentDescription("Back").fetchSemanticsNode().boundsInRoot) shouldBe false
                        }
                    }
                }
            }
        }
    }

    @Test
    fun `menu items of several lines have a space between them`() {
        fun heights(text: String, fontScale: Float): Pair<Float, Float> {
            var heights = 0f to 0f
            runWithFont(
                fontScale,
                content = { DropdownMenuItem(text = { Text(text) }, onClick = {}, modifier = Modifier.width(200.dp).testTag("item")) }
            ) {
                heights = onNodeWithTag("item").fetchSemanticsNode().size.height.toFloat() to boundsOf(text).height
            }
            return heights
        }
        heights("Restart", 1f).first shouldBe 48f
        val (item, text) = heights("Assess and show Difficulty Rating", 2f)
        text shouldBeGreaterThan 48f
        item shouldBeGreaterThanOrEqual text + 16f
    }

    @Test
    fun `the label of a tutorial card is never squeezed`() {
        for (fontScale in listOf(1f, 1.3f, 2f)) {
            for (title in listOf("Long-press a digit", "Long-press a digit on the keypad of the game")) {
                runWithFont(
                    fontScale,
                    content = { TutorialSpotlight(spotlight = null, title = title, paragraphs = emptyList(), onDismiss = {}, showNewBadge = true) }
                ) {
                    withClue("$title, $fontScale") {
                        linesOf("NEW") shouldBe listOf("NEW")
                        val (label, titleBounds) = boundsOf("NEW") to boundsOf(title)
                        label.overlaps(titleBounds) shouldBe false
                        if (fontScale == 1f && title.length < 20) label.left shouldBeGreaterThan titleBounds.right
                    }
                }
            }
        }
    }
}
