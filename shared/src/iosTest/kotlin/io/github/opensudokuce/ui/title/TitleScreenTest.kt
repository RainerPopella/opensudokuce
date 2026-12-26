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

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.runSkikoComposeUiTest
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import io.github.opensudokuce.BuildKind
import io.github.opensudokuce.ui.dialog.CellBackgroundColorsDialog
import io.github.opensudokuce.ui.theme.OpenSudokuTheme
import io.kotest.assertions.withClue
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.floats.shouldBeGreaterThan
import io.kotest.matchers.floats.shouldBeLessThan
import io.kotest.matchers.shouldBe
import platform.Foundation.NSArgumentDomain
import platform.Foundation.NSUserDefaults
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

    private class ShownText(val lines: List<String>, val fontSize: Float)

    /** All texts below the top bar on a phone [width] dp wide. */
    private fun textsIn(language: String, width: Float, fontScale: Float): List<ShownText> {
        var texts = emptyList<ShownText>()
        val defaults = NSUserDefaults.standardUserDefaults
        val arguments = defaults.volatileDomainForName(NSArgumentDomain)
        defaults.setVolatileDomain(arguments + ("AppleLanguages" to listOf(language)), NSArgumentDomain)
        try {
            runSkikoComposeUiTest(size = Size(width, 667f)) {
                setContent {
                    OpenSudokuTheme {
                        CompositionLocalProvider(LocalDensity provides Density(1f, fontScale)) {
                            TitleScreen(
                                onContinueClicked = {},
                                onRandomClicked = {},
                                onRandomFilterClicked = {},
                                onFoldersClicked = {},
                                onSettingsClicked = {},
                                onAboutClicked = {},
                                onChallengeClicked = {},
                                hasResumePuzzle = true
                            )
                        }
                    }
                }
                waitForIdle()
                texts = onAllNodes(hasClickAction() and hasAnyDescendant(hasTextLayout), useUnmergedTree = true).fetchSemanticsNodes()
                    .flatMap { button -> button.textLayouts() }
                    .map { layout ->
                        val text = layout.layoutInput.text.text
                        ShownText(
                            lines = (0 until layout.lineCount).map { text.substring(layout.getLineStart(it), layout.getLineEnd(it)) },
                            fontSize = layout.layoutInput.style.fontSize.value
                        )
                    }
            }
        } finally {
            defaults.setVolatileDomain(arguments, NSArgumentDomain)
        }
        // Four large buttons, three of them with a second text, and two small ones.
        withClue(language) { texts.size shouldBe 9 }
        return texts
    }

    private val hasTextLayout = SemanticsMatcher.keyIsDefined(SemanticsActions.GetTextLayoutResult)

    private fun SemanticsNode.textLayouts(): List<TextLayoutResult> {
        val results = mutableListOf<TextLayoutResult>()
        config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action?.invoke(results)
        return results + children.flatMap { it.textLayouts() }
    }

    /** Chinese is left out, because its words have no spaces and may continue in the next line. */
    private val languages = listOf(
        "en", "ar", "ca", "cs", "de", "el", "es", "eu", "fi", "fr", "gl", "hu", "id", "it", "he", "nl", "pl", "pt-BR", "pt-PT", "ro", "ru",
        "sv", "ta", "tr", "uk"
    )

    @Test
    fun `no word of a button is broken with a large font`() {
        val broken = mutableListOf<String>()
        for (language in languages) {
            for ((width, fontScale) in listOf(360f to 1f, 360f to 1.3f, 360f to 2f, 375f to 2f)) {
                textsIn(language, width, fontScale).filter { text -> text.lines.dropLast(1).any { it.last().isLetterOrDigit() } }
                    .mapTo(broken) { "$language $width $fontScale: ${it.lines}" }
            }
        }
        withClue(broken.joinToString("\n")) { broken.shouldBeEmpty() }
    }

    @Test
    fun `buttons whose words fit keep the size of their texts`() {
        val shrunk = mutableListOf<String>()
        for (language in languages + listOf("zh-CN", "zh-TW")) {
            textsIn(language, 360f, 1f).filter { it.fontSize !in listOf(17f, 12f, 13f) }.mapTo(shrunk) { "$language: ${it.lines.joinToString("")}" }
        }
        shrunk shouldBe listOf("de: Weihnachtsherausforderung")
        // The buttons are compact with a large font.
        textsIn("en", 375f, 2f).map { it.fontSize }.toSet() shouldBe setOf(15f, 11f, 12f)
    }
}
