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
import androidx.compose.foundation.layout.width
import androidx.compose.material3.LocalTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.opensudokuce.ui.game.hintButtonHeight
import io.github.opensudokuce.ui.game.keypadWidth
import io.github.opensudokuce.ui.game.narrowKeypadWidth
import io.github.opensudokuce.ui.theme.OpenSudokuTheme
import io.kotest.assertions.withClue
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.floats.shouldBeLessThanOrEqual
import io.kotest.matchers.ints.shouldBeGreaterThan
import io.kotest.matchers.shouldBe
import opensudoku.shared.generated.resources.Res
import opensudoku.shared.generated.resources.hint
import org.jetbrains.compose.resources.stringResource
import platform.Foundation.NSArgumentDomain
import platform.Foundation.NSUserDefaults
import kotlin.test.Test

@OptIn(ExperimentalTestApi::class)
class HintButtonTest {
    private val languages = listOf(
        "en", "ar", "ca", "cs", "de", "el", "es", "eu", "fi", "fr", "gl", "hu", "id", "it", "he", "nl", "pl", "pt-BR", "pt-PT", "ro", "ru",
        "sv", "ta", "tr", "uk", "zh-Hans-CN", "zh-Hant-TW"
    )

    private val fontScales = listOf(1f, 1.3f, 2f, 3.1f)

    /** Small phone, 360.dp and 411.dp wide phones, and the largest iPad. */
    private val tallButtonWidths = listOf(36.dp, 44.5.dp, 51.2.dp, 59.7.dp, 90.dp)

    private class Case(val name: String, val fontScale: Float, val width: Dp, val height: Dp, val ordinaryFontSize: Float, val button: @Composable () -> Unit)

    private val tallButtons = fontScales.flatMap { fontScale ->
        tallButtonWidths.map { width ->
            Case("tall $width", fontScale, width, width * 3 + 10.dp, if (width < 50.dp) 12f else 14f * keypadContentScale(width)) {
                SudokuVerticalHintButton(width, width * 3 + 10.dp)
            }
        }
    }

    /** Above the narrow keypad of a square screen and above the ordinary one. */
    private val wideButtons = fontScales.flatMap { fontScale ->
        listOf(narrowKeypadWidth(36.dp) to 36.dp, keypadWidth(36.dp) to 36.dp, keypadWidth(60.dp) to 60.dp).map { (width, keypadButton) ->
            val height = hintButtonHeight(keypadButton)
            Case("wide $width", fontScale, width - 12.dp, height, if (height >= 42.dp) 15f else 13f) {
                Box(Modifier.width(width)) { SudokuControls(buttonHeight = height) }
            }
        }
    }

    /** [width] and [height] are what the text needs, in dp. [shrink] compares its size with the ordinary one. */
    private class Shown(val text: String, val width: Float, val height: Float, val shrink: Float)

    /** The icon and the label of each button, as they are shown in [language]. */
    private fun textsIn(language: String, cases: List<Case>): List<List<Shown>> {
        val shown = mutableListOf<List<Shown>>()
        val defaults = NSUserDefaults.standardUserDefaults
        val arguments = defaults.volatileDomainForName(NSArgumentDomain)
        // Set only in the memory of this process: a stored language may stay on the simulator and break the next test run.
        defaults.setVolatileDomain(arguments + ("AppleLanguages" to listOf(language)), NSArgumentDomain)
        try {
            runComposeUiTest {
                var density = 1f
                var label = ""
                lateinit var measurer: TextMeasurer
                lateinit var textStyle: TextStyle
                setContent {
                    OpenSudokuTheme {
                        density = LocalDensity.current.density
                        label = stringResource(Res.string.hint)
                        measurer = rememberTextMeasurer()
                        textStyle = LocalTextStyle.current.copy(fontWeight = FontWeight.SemiBold)
                        Box {
                            for (case in cases) {
                                CompositionLocalProvider(LocalDensity provides Density(density, case.fontScale)) { case.button() }
                            }
                        }
                    }
                }
                waitForIdle()
                val icons = onAllNodesWithTag(HINT_ICON_TAG, useUnmergedTree = true).fetchSemanticsNodes().map { node ->
                    node.size.width shouldBeGreaterThan 0
                    Shown("icon", node.size.width / density, node.size.height / density, 1f)
                }
                val nodes = onAllNodesWithText(label, useUnmergedTree = true)
                val labels = cases.mapIndexed { index, case ->
                    val layouts = mutableListOf<TextLayoutResult>()
                    nodes[index].performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }
                    val layout = layouts.single()
                    val width = layout.multiParagraph.intrinsics.maxIntrinsicWidth
                    val ordinary = measurer.measure(
                        label, textStyle.copy(fontSize = case.ordinaryFontSize.sp), softWrap = false, density = Density(density, case.fontScale)
                    )
                    layout.lineCount shouldBe 1
                    Shown(label, width / density, layout.multiParagraph.height / density, width / ordinary.multiParagraph.intrinsics.maxIntrinsicWidth)
                }
                icons.size shouldBe cases.size
                withClue("$language is loaded") { (label == "Hint") shouldBe (language in listOf("en", "nl")) }
                shown += icons.zip(labels) { icon, text -> listOf(icon, text) }
            }
        } finally {
            defaults.setVolatileDomain(arguments, NSArgumentDomain)
        }
        return shown
    }

    @Test
    fun `the label fits in the tall button in every language`() {
        for (language in languages) {
            textsIn(language, tallButtons).zip(tallButtons).forEach { (texts, case) ->
                withClue("$language ${texts.last().text}, ${case.name}, font scale ${case.fontScale}") {
                    texts.maxOf { it.width } shouldBeLessThanOrEqual case.width.value
                    texts.map { it.height }.sum() + 4f shouldBeLessThanOrEqual case.height.value
                }
            }
        }
    }

    @Test
    fun `the label fits in the wide button in every language`() {
        for (language in languages) {
            textsIn(language, wideButtons).zip(wideButtons).forEach { (texts, case) ->
                withClue("$language ${texts.last().text}, ${case.name}, font scale ${case.fontScale}") {
                    texts.map { it.width }.sum() + 6f shouldBeLessThanOrEqual case.width.value
                    texts.maxOf { it.height } shouldBeLessThanOrEqual case.height.value + 0.5f
                }
            }
        }
    }

    @Test
    fun `a label that fits keeps its ordinary size`() {
        val cases = (tallButtons.filter { it.width > 40.dp } + wideButtons).filter { it.fontScale == 1f }
        for (language in listOf("en", "es", "fi", "zh-Hans-CN")) {
            textsIn(language, cases).zip(cases).forEach { (texts, case) ->
                withClue("$language ${texts.last().text}, ${case.name}") { texts.last().shrink shouldBe (1f plusOrMinus 0.001f) }
            }
        }
    }
}
