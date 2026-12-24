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
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.runSkikoComposeUiTest
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import io.github.opensudokuce.ui.theme.OpenSudokuTheme
import io.kotest.assertions.assertSoftly
import io.kotest.assertions.withClue
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.floats.shouldBeGreaterThanOrEqual
import io.kotest.matchers.floats.shouldBeLessThanOrEqual
import io.kotest.matchers.shouldBe
import opensudoku.shared.generated.resources.Res
import opensudoku.shared.generated.resources.hints_counter
import opensudoku.shared.generated.resources.mistakes_counter
import opensudoku.shared.generated.resources.solver_used
import org.jetbrains.compose.resources.stringResource
import platform.Foundation.NSArgumentDomain
import platform.Foundation.NSUserDefaults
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

    private fun ComposeUiTest.nodesWithText(text: String): List<SemanticsNode> = onAllNodesWithText(text, useUnmergedTree = true).fetchSemanticsNodes()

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
    fun `both counters are whole on a narrow phone in every language`() = assertSoftly {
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
                                        isSolverUsed = case.isSolverUsed, onUndoClicked = {}, onRedoClicked = {}, onNavigateBack = {},
                                        actions = { Box(Modifier.size(24.dp).testTag("menu")) }, modifier = Modifier.requiredWidth(headerWidth.dp)
                                    )
                                }
                            }
                        }
                    }
                }
                waitForIdle()
                val mistakesNodes = nodesWithText(mistakes).also { it shouldHaveSize cases.size }
                val hintsNodes = nodesWithText(hints).also { it shouldHaveSize cases.size }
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
                        menus[index].size.width shouldBe 24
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
        onNodeWithTag("header").fetchSemanticsNode().size.height.toFloat() shouldBeLessThanOrEqual title.height + mistakes.height + 5f
    }
}
