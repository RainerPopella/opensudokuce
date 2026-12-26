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

package io.github.opensudokuce.ui.settings

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.runSkikoComposeUiTest
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import com.russhwolf.settings.MapSettings
import io.github.opensudokuce.gui.settings.SameValueHighlightMode
import io.github.opensudokuce.gui.settings.TapSafetyZone
import io.github.opensudokuce.gui.settings.WrongValueHighlightMode
import io.github.opensudokuce.settings.GameSettingsRepository
import io.github.opensudokuce.ui.theme.OpenSudokuTheme
import io.kotest.assertions.withClue
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.ints.shouldBeGreaterThan
import io.kotest.matchers.shouldBe
import platform.Foundation.NSArgumentDomain
import platform.Foundation.NSUserDefaults
import kotlin.test.Test

/** The buttons of the settings on a phone 360 dp wide. The density is 1, so pixels are dp. */
@OptIn(ExperimentalTestApi::class)
class OptionButtonsTest {
    /** Chinese is left out, because its words have no spaces and may continue in the next line. */
    private val languages = listOf(
        "en", "ar", "ca", "cs", "de", "el", "es", "eu", "fi", "fr", "gl", "hu", "id", "it", "he", "nl", "pl", "pt-BR", "pt-PT", "ro", "ru",
        "sv", "ta", "tr", "uk"
    )

    /** How many buttons are one below another with the ordinary font, because smaller labels are not enough for their words. */
    private val buttonsBelowAnother = mapOf(
        "de" to 7, "el" to 16, "es" to 4, "eu" to 4, "fr" to 4, "gl" to 4, "nl" to 3, "pl" to 4, "pt-BR" to 4, "pt-PT" to 4, "ru" to 7, "tr" to 4
    )

    private class Label(val lines: List<String>, val fontSize: Float, val width: Int) {
        val text get() = lines.joinToString("")

        /** Such a button is as wide as the card. */
        val isBelowAnother get() = width > 200
    }

    /** Settings with which every row of buttons is shown. */
    private fun settingsWithAllRows() = GameSettingsRepository(MapSettings()).apply {
        highlightWrongValues = WrongValueHighlightMode.DIRECT
        sameValueHighlightStyle = SameValueHighlightMode.NUMBERS_AND_MARK_VALUES
        tapSafetyZone = TapSafetyZone.SMALL
        isShowHints = true
    }

    /** The labels of all buttons of the settings screen in [language]. */
    private fun labelsIn(language: String, fontScale: Float): List<Label> {
        var labels = emptyList<Label>()
        val defaults = NSUserDefaults.standardUserDefaults
        val arguments = defaults.volatileDomainForName(NSArgumentDomain)
        defaults.setVolatileDomain(arguments + ("AppleLanguages" to listOf(language)), NSArgumentDomain)
        try {
            // High enough to show the whole list at once.
            runSkikoComposeUiTest(size = Size(360f, 12_000f)) {
                setContent {
                    OpenSudokuTheme {
                        CompositionLocalProvider(LocalDensity provides Density(1f, fontScale)) {
                            SettingsScreen(settingsRepository = settingsWithAllRows(), onNavigateBack = {})
                        }
                    }
                }
                waitForIdle()
                labels = onAllNodesWithTag(OPTION_LABEL_TAG, useUnmergedTree = true).fetchSemanticsNodes().map { node ->
                    val results = mutableListOf<TextLayoutResult>()
                    node.config[SemanticsActions.GetTextLayoutResult].action!!(results)
                    val layout = results.single()
                    val text = layout.layoutInput.text.text
                    Label(
                        lines = (0 until layout.lineCount).map { text.substring(layout.getLineStart(it), layout.getLineEnd(it)) },
                        fontSize = layout.layoutInput.style.fontSize.value,
                        width = node.size.width
                    )
                }
            }
        } finally {
            defaults.setVolatileDomain(arguments, NSArgumentDomain)
        }
        labels.size shouldBeGreaterThan 20
        return labels
    }

    @Test
    fun `no word of a button is broken with a large font`() {
        for (language in languages) {
            for (fontScale in listOf(1.3f, 2f)) {
                val labels = labelsIn(language, fontScale)
                withClue("$language, $fontScale") {
                    labels.map { it.lines }.filter { lines -> lines.dropLast(1).any { it.last().isLetterOrDigit() } }.shouldBeEmpty()
                    // Not smaller than with the ordinary font.
                    labels.filter { it.fontSize * fontScale < 11.99f }.map { it.lines }.shouldBeEmpty()
                }
            }
        }
    }

    @Test
    fun `no word of a button is broken with the ordinary font`() {
        for (language in languages) {
            val labels = labelsIn(language, 1f)
            withClue(language) {
                labels.map { it.lines }.filter { lines -> lines.dropLast(1).any { it.last().isLetterOrDigit() } }.shouldBeEmpty()
                // 85% of the ordinary 12 sp.
                labels.filter { it.fontSize < 10.19f }.map { it.lines }.shouldBeEmpty()
                labels.count { it.isBelowAnother } shouldBe (buttonsBelowAnother[language] ?: 0)
            }
        }
    }

    @Test
    fun `buttons whose words fit look the same as without shrinking`() {
        for (language in listOf("en", "ar", "fi", "id", "he", "sv", "zh-CN", "zh-TW")) {
            val labels = labelsIn(language, 1f)
            withClue(language) {
                labels.map { it.fontSize }.toSet() shouldBe setOf(12f)
                labels.filter { it.isBelowAnother }.map { it.text }.shouldBeEmpty()
            }
        }
    }
}
