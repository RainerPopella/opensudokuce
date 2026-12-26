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

import androidx.compose.runtime.Composable
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runComposeUiTest
import io.github.opensudokuce.platform.PlatformShareService
import io.github.opensudokuce.platform.rememberShareService
import io.github.opensudokuce.ui.theme.OpenSudokuTheme
import io.kotest.matchers.shouldBe
import kotlin.test.Test

@OptIn(ExperimentalTestApi::class)
class ExportDialogsTest {
    private fun ComposeUiTest.show(content: @Composable () -> Unit) = setContent { OpenSudokuTheme(content = content) }

    @Test
    fun `an exported text file can be saved or shared or copied`() = runComposeUiTest {
        lateinit var service: PlatformShareService
        show { service = rememberShareService() }
        runOnIdle { service.shareFile("50% off.json", "content") }
        waitUntil(timeoutMillis = 5_000) { onAllNodesWithTextCount("Export: 50% off.json") == 1 }

        for (option in listOf("Save to Files...", "Share with Apps", "Copy to Clipboard", "Cancel")) {
            onNodeWithText(option).assertIsDisplayed()
        }
        onNodeWithText("Cancel").performClick()
        waitForIdle()
        onNodeWithText("Export: 50% off.json").assertDoesNotExist()
    }

    @Test
    fun `copying the content is not reported as a finished export`() = runComposeUiTest {
        lateinit var service: PlatformShareService
        show { service = rememberShareService() }
        runOnIdle { service.shareFile("a.json", "content") }
        waitUntil(timeoutMillis = 5_000) { onAllNodesWithTextCount("Copy to Clipboard") == 1 }
        onNodeWithText("Copy to Clipboard").performClick()
        waitUntil(timeoutMillis = 5_000) { onAllNodesWithTextCount("✓ Copied to clipboard") == 1 }
        onNodeWithText("Export Complete").assertDoesNotExist()
    }

    private fun ComposeUiTest.onAllNodesWithTextCount(text: String) =
        onAllNodes(hasText(text)).fetchSemanticsNodes().size

    @Test
    fun `each button of the question about an existing file has its own action`() = runComposeUiTest {
        val actions = mutableListOf<String>()
        show {
            FileExistsDialog(
                message = "A file named \"a.json\" already exists.",
                onAddSuffix = { actions += "suffix" },
                onOverwrite = { actions += "overwrite" },
                onCancel = { actions += "cancel" }
            )
        }
        onNodeWithText("File already exists").assertIsDisplayed()
        for (button in listOf("Add Suffix", "Overwrite", "Cancel")) onNodeWithText(button).performClick()
        actions shouldBe listOf("suffix", "overwrite", "cancel")
    }
}
