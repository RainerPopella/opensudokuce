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

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onParent
import androidx.compose.ui.test.runSkikoComposeUiTest
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import io.github.opensudokuce.ui.theme.OpenSudokuTheme
import io.kotest.assertions.assertSoftly
import io.kotest.assertions.withClue
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.floats.shouldBeGreaterThanOrEqual
import io.kotest.matchers.floats.shouldBeLessThanOrEqual
import io.kotest.matchers.ints.shouldBeGreaterThanOrEqual
import io.kotest.matchers.ints.shouldBeLessThanOrEqual
import io.kotest.matchers.shouldBe
import opensudoku.shared.generated.resources.Res
import opensudoku.shared.generated.resources.hints_counter
import opensudoku.shared.generated.resources.mistakes_counter
import opensudoku.shared.generated.resources.solver_used
import org.jetbrains.compose.resources.stringResource
import platform.Foundation.NSArgumentDomain
import platform.Foundation.NSUserDefaults
import kotlin.math.abs
import kotlin.test.Test

/** The density of the tests is 1, so pixels are dp. */
@OptIn(ExperimentalTestApi::class)
class SudokuHeaderTest {
    private val languages = listOf(
        "en", "ar", "ca", "cs", "de", "el", "es", "eu", "fi", "fr", "gl", "hu", "id", "it", "he", "nl", "pl", "pt-BR", "pt-PT", "ro", "ru",
        "sv", "ta", "tr", "uk", "zh-Hans-CN", "zh-Hant-TW"
    )

    private class Case(val fontScale: Float, val isSolverUsed: Boolean)

    private val cases = listOf(1f, 1.15f, 1.3f, 1.5f, 2f).flatMap { listOf(Case(it, false), Case(it, true)) }

    /** The header of a 360 dp wide phone: the play screen has a margin of 8 dp on each side. */
    private val headerWidth = 344f

    private fun inLanguage(language: String, block: () -> Unit) {
        val defaults = NSUserDefaults.standardUserDefaults
        val arguments = defaults.volatileDomainForName(NSArgumentDomain)
        // Set only in the memory of this process: a stored language may stay on the simulator and break the next test run.
        defaults.setVolatileDomain(arguments + ("AppleLanguages" to listOf(language)), NSArgumentDomain)
        try {
            block()
        } finally {
            defaults.setVolatileDomain(arguments, NSArgumentDomain)
        }
    }

    private fun ComposeUiTest.nodesWithText(text: String): List<SemanticsNode> =
        onAllNodes(hasText(text) or hasText("$text  •"), useUnmergedTree = true).fetchSemanticsNodes()

    /** Not cut to the bounds of the parents, unlike `boundsInRoot`. */
    private val SemanticsNode.bounds: Rect
        get() = Rect(positionInRoot, Size(size.width.toFloat(), size.height.toFloat()))

    private fun SemanticsNode.shouldShowItsWholeText() {
        val layouts = mutableListOf<TextLayoutResult>()
        config[SemanticsActions.GetTextLayoutResult].action?.invoke(layouts)
        val layout = layouts.single()
        layout.lineCount shouldBe 1
        layout.multiParagraph.intrinsics.maxIntrinsicWidth shouldBeLessThanOrEqual size.width + 1f
        bounds.left shouldBeGreaterThanOrEqual 0f
        bounds.right shouldBeLessThanOrEqual headerWidth
        boundsInRoot shouldBe bounds
    }

    @Test
    fun `both counters and the title are whole on a narrow phone in every language`() = checkInEveryLanguage(Dp.Infinity)

    @Test
    fun `without space above the board the counters are whole on a narrow phone in every language`() = checkInEveryLanguage(0.dp)

    /** With no limit of the height the title must be there too, with the limit 0 it must not. */
    private fun checkInEveryLanguage(heightForFullBoard: Dp) = assertSoftly {
        for (language in languages) inLanguage(language) {
            runSkikoComposeUiTest(size = Size(headerWidth, 2000f)) {
                var mistakes = ""
                var hints = ""
                var solver = ""
                setContent {
                    OpenSudokuTheme {
                        mistakes = stringResource(Res.string.mistakes_counter, 12)
                        hints = stringResource(Res.string.hints_counter, 34)
                        solver = stringResource(Res.string.solver_used)
                        Column {
                            for (case in cases) {
                                CompositionLocalProvider(LocalDensity provides Density(1f, case.fontScale)) {
                                    SudokuHeader(
                                        title = "Puzzle #62", elapsedSeconds = 4225, mistakesCount = 12, hintsCount = 34,
                                        isSolverUsed = case.isSolverUsed, heightForFullBoard = heightForFullBoard, onUndoClicked = {}, onRedoClicked = {}, onNavigateBack = {},
                                        actions = { Box(Modifier.size(it).testTag("menu")) }, modifier = Modifier.requiredWidth(headerWidth.dp)
                                    )
                                }
                            }
                        }
                    }
                }
                waitForIdle()
                val mistakesNodes = nodesWithText(mistakes).also { it shouldHaveSize cases.size }
                val hintsNodes = nodesWithText(hints).also { it shouldHaveSize cases.size }
                val titles = nodesWithText("Puzzle #62").also { it shouldHaveSize if (heightForFullBoard == 0.dp) 0 else cases.size }
                val timers = nodesWithText("1:10:25")
                val solvers = nodesWithText(solver)
                val menus = onAllNodesWithTag("menu").fetchSemanticsNodes()
                cases.forEachIndexed { index, case ->
                    withClue("$language, font scale ${case.fontScale}, solver used: ${case.isSolverUsed}") {
                        val pillText = (if (case.isSolverUsed) solvers else timers)[index / 2].bounds
                        // The icon is before the text.
                        val pill = pillText.copy(left = pillText.left - 20f * case.fontScale)
                        for ((name, node) in listOf(mistakes to mistakesNodes[index], hints to hintsNodes[index])) {
                            withClue(name) {
                                node.shouldShowItsWholeText()
                                node.bounds.overlaps(pill) shouldBe false
                            }
                        }
                        if (titles.isNotEmpty()) withClue("title") {
                            titles[index].shouldShowItsWholeText()
                            titles[index].bounds.overlaps(pill) shouldBe false
                            titles[index].bounds.overlaps(mistakesNodes[index].bounds) shouldBe false
                            titles[index].bounds.overlaps(hintsNodes[index].bounds) shouldBe false
                        }
                        menus[index].size.width shouldBeGreaterThanOrEqual 34
                        menus[index].size.height shouldBeGreaterThanOrEqual 34
                        menus[index].bounds.right shouldBeLessThanOrEqual headerWidth
                        mistakesNodes[index].bounds.overlaps(hintsNodes[index].bounds) shouldBe false
                    }
                }
            }
        }
    }

    @Test
    fun `counters that fit beside the controls stay in one line under the title`() = runSkikoComposeUiTest(size = Size(500f, 200f)) {
        setContent {
            OpenSudokuTheme {
                SudokuHeader(
                    title = "Puzzle #62", elapsedSeconds = 57, mistakesCount = 3, hintsCount = 0,
                    onUndoClicked = {}, onRedoClicked = {}, onNavigateBack = {}, modifier = Modifier.testTag("header")
                )
            }
        }
        waitForIdle()
        val title = nodesWithText("Puzzle #62").single().bounds
        val mistakes = nodesWithText("Mistakes: 3").single().bounds
        val hints = nodesWithText("Hints: 0").single().bounds
        mistakes.left shouldBe title.left
        mistakes.top shouldBe title.bottom
        hints.top shouldBe mistakes.top
        hints.left shouldBeGreaterThanOrEqual mistakes.right
        withClue("as high as the buttons, with 2 dp above and below") { onNodeWithTag("header").fetchSemanticsNode().size.height shouldBe 48 + 4 }
    }

    @Test
    fun `the dot between the counters is shown only when they are in one line`() {
        // The counters do not fit into one line of the narrow header.
        for (width in listOf(100f, 500f)) runSkikoComposeUiTest(size = Size(width, 400f)) {
            showHeader(1f, Dp.Infinity, width.dp)
            waitForIdle()
            val mistakes = nodesWithText("Mistakes: 3").single()
            val hints = nodesWithText("Hints: 0").single()
            val isInOneLine = mistakes.bounds.top == hints.bounds.top
            withClue("width $width") {
                isInOneLine shouldBe (width == 500f)
                mistakes.config[SemanticsProperties.Text].single().text shouldBe if (isInOneLine) "Mistakes: 3  •" else "Mistakes: 3"
                hints.config[SemanticsProperties.Text].single().text shouldBe "Hints: 0"
            }
        }
    }

    private fun ComposeUiTest.showHeader(fontScale: Float, heightForFullBoard: Dp, width: Dp) = setContent {
        OpenSudokuTheme {
            CompositionLocalProvider(LocalDensity provides Density(1f, fontScale)) {
                SudokuHeader(
                    title = "Puzzle #62", elapsedSeconds = 57, mistakesCount = 3, hintsCount = 0, heightForFullBoard = heightForFullBoard,
                    onUndoClicked = {}, onRedoClicked = {}, onNavigateBack = {}, modifier = Modifier.requiredWidth(width).testTag("header")
                )
            }
        }
    }

    private fun counterHeight(fontScale: Float, heightForFullBoard: Dp): Int {
        var height = 0
        runSkikoComposeUiTest(size = Size(headerWidth, 400f)) {
            showHeader(fontScale, heightForFullBoard, headerWidth.dp)
            waitForIdle()
            height = nodesWithText("Hints: 0").single().size.height
        }
        return height
    }

    @Test
    fun `the counters shrink to their ordinary size only when the height is short`() {
        val ordinary = counterHeight(1f, 0.dp)
        // Rounding can make one pixel of difference.
        (abs(counterHeight(2f, 0.dp) - ordinary) <= 1) shouldBe true
        (counterHeight(2f, 300.dp) > ordinary) shouldBe true
    }

    @Test
    fun `a wide header without height for two lines shows the title and the counters in one`() = runSkikoComposeUiTest(size = Size(700f, 200f)) {
        showHeader(1f, 0.dp, 700.dp)
        waitForIdle()
        val title = nodesWithText("Puzzle #62").single().bounds
        val mistakes = nodesWithText("Mistakes: 3").single().bounds
        mistakes.left shouldBeGreaterThanOrEqual title.right
        mistakes.top shouldBeGreaterThanOrEqual title.top
        mistakes.bottom shouldBeLessThanOrEqual title.bottom
    }

    private fun ComposeUiTest.buttonSizes(): List<IntSize> = listOf("Back", "Undo", "Redo").map {
        onNodeWithContentDescription(it, useUnmergedTree = true).onParent().fetchSemanticsNode().size
    }

    private fun checkButtonSize(width: Float, heightForFullBoard: Dp, expected: IntSize) =
        runSkikoComposeUiTest(size = Size(width, 300f)) {
            showHeader(1f, heightForFullBoard, width.dp)
            waitForIdle()
            buttonSizes() shouldBe List(3) { expected }
            val timer = onNodeWithText("00:57").fetchSemanticsNode()
            withClue("the time is as high as the buttons") { timer.size.height shouldBe expected.height }
        }

    @Test
    fun `the buttons have the recommended touch size on a narrow phone`() = checkButtonSize(headerWidth, 82.dp, IntSize(48, 48))

    @Test
    fun `without height for bigger buttons they are only wider`() = checkButtonSize(700f, 0.dp, IntSize(48, 34))

    @Test
    fun `the buttons are not higher than the space above a full board`() {
        for (height in listOf(38, 44, 50, 60, 76)) runSkikoComposeUiTest(size = Size(headerWidth, 300f)) {
            showHeader(1f, height.dp, headerWidth.dp)
            waitForIdle()
            withClue(height) { onNodeWithTag("header").fetchSemanticsNode().size.height shouldBeLessThanOrEqual maxOf(height, 53) }
        }
    }
}
