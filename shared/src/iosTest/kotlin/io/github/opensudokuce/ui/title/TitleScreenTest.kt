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

package io.github.opensudokuce.ui.title

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.runSkikoComposeUiTest
import io.github.opensudokuce.BuildKind
import io.github.opensudokuce.ui.dialog.CellBackgroundColorsDialog
import io.github.opensudokuce.ui.theme.OpenSudokuTheme
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.floats.shouldBeGreaterThan
import io.kotest.matchers.floats.shouldBeLessThan
import io.kotest.matchers.shouldBe
import kotlin.test.Test

/** The density of the tests is 1, so pixels are dp. */
@OptIn(ExperimentalTestApi::class)
class TitleScreenTest {
    private val clicked = mutableListOf<String>()

    private fun runOnTitleScreen(
        width: Float,
        height: Float,
        hasChallenge: Boolean = false,
        hasResumePuzzle: Boolean = true,
        buildKind: BuildKind = BuildKind.PUBLIC,
        block: ComposeUiTest.() -> Unit
    ) =
        runSkikoComposeUiTest(size = Size(width, height)) {
            setContent {
                OpenSudokuTheme {
                    TitleScreen(
                        onContinueClicked = {},
                        onRandomClicked = { clicked += "random" },
                        onRandomFilterClicked = { clicked += "filters" },
                        onFoldersClicked = {},
                        onSettingsClicked = { clicked += "settings" },
                        onAboutClicked = {},
                        onChallengeClicked = if (hasChallenge) ({}) else null,
                        hasResumePuzzle = hasResumePuzzle,
                        resumePuzzleTitle = "Puzzle #61",
                        buildKind = buildKind
                    )
                }
            }
            waitForIdle()
            block()
        }

    private fun ComposeUiTest.logoHeight(): Float = onNodeWithTag(TITLE_LOGO_TAG).fetchSemanticsNode().size.height.toFloat()

    private fun ComposeUiTest.buttonHeight(text: String): Float =
        onNodeWithText(text, substring = true).fetchSemanticsNode().size.height.toFloat()

    /** Whether the middle of the button is drawn on: the gear has a hole there, the sliders have a line. */
    private fun ComposeUiTest.isMiddleDrawn(description: String): Boolean {
        val pixels = onNodeWithContentDescription(description).captureToImage().toPixelMap()
        return pixels[pixels.width / 2, pixels.height / 2] != pixels[pixels.width / 2, 2]
    }

    @Test
    fun settingsAndFiltersHaveTheirOwnButtons() = runOnTitleScreen(360f, 800f) {
        onNodeWithContentDescription("Settings").performClick()
        clicked shouldBe listOf("settings")
        onNodeWithContentDescription("Change Filters").performClick()
        clicked shouldBe listOf("settings", "filters")
    }

    @Test
    fun settingsAndFiltersHaveDifferentIcons() {
        for (hasResumePuzzle in listOf(true, false)) {
            runOnTitleScreen(360f, 800f, hasResumePuzzle = hasResumePuzzle) {
                isMiddleDrawn("Settings") shouldBe false
                isMiddleDrawn("Change Filters") shouldBe true
            }
        }
    }

    @Test
    fun logoHasItsFullSizeOnTallScreen() = runOnTitleScreen(360f, 800f) {
        logoHeight() shouldBe (165f plusOrMinus 1f)
        onNodeWithText("About").assertIsDisplayed()
    }

    @Test
    fun logoShrinksOnlyAsMuchAsNeeded() = runOnTitleScreen(360f, 680f, hasChallenge = true) {
        logoHeight() shouldBeLessThan 164f
        logoHeight() shouldBeGreaterThan 116f
        onNodeWithText("About").assertIsDisplayed()
    }

    /** A window of 360x640 dp without the system bars. */
    @Test
    fun allButtonsFitOnSmallPhone() = runOnTitleScreen(360f, 585f, hasChallenge = true) {
        logoHeight() shouldBe (115f plusOrMinus 1f)
        val about = onNodeWithText("About").fetchSemanticsNode()
        about.positionInRoot.y + about.size.height shouldBeLessThan 585f
        onNodeWithText("About").assertIsDisplayed()
    }

    @Test
    fun spaceLeftMakesTheButtonsHigher() {
        var lowerHeight = 0f
        runOnTitleScreen(360f, 480f, hasChallenge = true) { lowerHeight = buttonHeight("Browse Puzzles") }
        runOnTitleScreen(360f, 585f, hasChallenge = true) { buttonHeight("Browse Puzzles") shouldBeGreaterThan lowerHeight + 4f }
    }

    @Test
    fun logoShowsTheKindOfBuildInBothOrientations() {
        val colors = mapOf(BuildKind.PUBLIC to Color.White, BuildKind.BETA to Color(0xFFFFD600), BuildKind.DEBUG to Color(0xFFE52828))
        for ((width, height) in listOf(360f to 800f, 800f to 360f)) {
            for ((buildKind, color) in colors) {
                runOnTitleScreen(width, height, buildKind = buildKind) {
                    val pixels = onNodeWithTag(TITLE_LOGO_TAG).captureToImage().toPixelMap()
                    // This place is inside the left edge of "9", "B" and "D".
                    val pixel = pixels[(pixels.width * 0.445f).toInt(), (pixels.height * 0.44f).toInt()]
                    pixel.red shouldBe (color.red plusOrMinus 0.1f)
                    pixel.green shouldBe (color.green plusOrMinus 0.1f)
                    pixel.blue shouldBe (color.blue plusOrMinus 0.1f)
                }
            }
        }
    }

    @Test
    fun logoStaysReadableWhenTheScreenHasToBeScrolled() = runOnTitleScreen(360f, 480f, hasChallenge = true) {
        logoHeight() shouldBe (115f plusOrMinus 1f)
        onNodeWithText("About").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun buttonsOfCellColorsDialogCanBeReachedInLandscape() = runSkikoComposeUiTest(size = Size(640f, 360f)) {
        setContent {
            OpenSudokuTheme {
                CellBackgroundColorsDialog(isDark = false, settingsRepository = null, onColorsChanged = {}, onDismiss = {})
            }
        }
        waitForIdle()
        onNodeWithText("Close").performScrollTo().assertIsDisplayed()
    }
}
