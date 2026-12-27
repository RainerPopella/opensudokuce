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

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.runComposeUiTest
import io.github.opensudokuce.game.FolderInfo
import io.github.opensudokuce.game.io.ImportFile
import io.github.opensudokuce.game.io.ListPuzzleImportSource
import io.github.opensudokuce.game.io.ParsedPuzzle
import io.github.opensudokuce.platform.PlatformDocumentPicker
import io.github.opensudokuce.ui.theme.OpenSudokuTheme
import io.kotest.matchers.shouldBe
import kotlin.test.Test

@OptIn(ExperimentalTestApi::class)
class ImportPuzzlesDialogTest {
    /** Picks the files of [names] one after another. */
    private class FakePicker(vararg names: String) : PlatformDocumentPicker {
        private val files = names.map { ImportFile(path = it, fileName = it, sizeBytes = 1L) }.iterator()
        override fun pickDocument(onCopying: () -> Unit, onFilePicked: (ImportFile?) -> Unit) = onFilePicked(files.next())
    }

    /** The number of puzzles in a file is the length of its name; files with "plain" in their names define no folders. */
    private fun open(file: ImportFile): ListPuzzleImportSource {
        val name = file.fileName!!
        val folder = "In file".takeUnless { "plain" in name }
        return ListPuzzleImportSource(name.map { ParsedPuzzle(originalValues = "0".repeat(81), folderName = folder) })
    }

    private fun runInDialog(vararg files: String, block: ComposeUiTest.(target: () -> Pair<Long?, String?>?) -> Unit) = runComposeUiTest {
        var target: Pair<Long?, String?>? = null
        val picker = FakePicker(*files)
        setContent {
            OpenSudokuTheme {
                ImportPuzzlesDialog(
                    folders = listOf(FolderInfo(1L, "Easy", 1L), FolderInfo(2L, "Medium", 1L)),
                    onDismiss = {},
                    documentPicker = picker,
                    openFile = ::open,
                    onImport = { folderId, newName, _, _, _ -> target = folderId to newName }
                )
            }
        }
        onNodeWithText("From File").performClick()
        waitForFile(files.first())
        block { target }
    }

    private fun ComposeUiTest.waitForFile(name: String) {
        waitUntil(timeoutMillis = 10_000L) { onAllNodesWithText("Import (${name.length})").fetchSemanticsNodes().isNotEmpty() }
        waitForIdle()
    }

    private fun ComposeUiTest.pickNext(name: String) {
        onNodeWithText("Change File").performClick()
        waitForFile(name)
    }

    private fun ComposeUiTest.chooseMedium() {
        onNode(hasText("<Folder defined in file>") and hasClickAction()).performClick()
        onNodeWithText("Medium").performClick()
        waitForIdle()
    }

    private fun ComposeUiTest.import(name: String) = onNodeWithText("Import (${name.length})").performClick()

    @Test
    fun `every picked file with folders starts with its own folders`() = runInDialog("a.xml", "second.xml") { target ->
        pickNext("second.xml")
        import("second.xml")
        target() shouldBe (null to null)
    }

    @Test
    fun `a folder chosen before another file is picked does not stay`() = runInDialog("a.xml", "second.xml") { target ->
        chooseMedium()
        pickNext("second.xml")
        import("second.xml")
        target() shouldBe (null to null)
    }

    @Test
    fun `a folder chosen for the second file is used`() = runInDialog("a.xml", "second.xml") { target ->
        pickNext("second.xml")
        chooseMedium()
        import("second.xml")
        target() shouldBe (2L to null)
    }

    @Test
    fun `a file without folders after one with folders suggests a new folder`() = runInDialog("a.xml", "plain.txt") { target ->
        pickNext("plain.txt")
        import("plain.txt")
        target() shouldBe (null to "Plain")
    }

    private fun runWithPaste(initialFolderId: Long? = 1L, block: ComposeUiTest.(target: () -> Pair<Long?, String?>?) -> Unit) = runComposeUiTest {
        var target: Pair<Long?, String?>? = null
        setContent {
            OpenSudokuTheme {
                ImportPuzzlesDialog(
                    folders = listOf(FolderInfo(1L, "Easy", 1L), FolderInfo(2L, "Medium", 1L)),
                    initialFolderId = initialFolderId,
                    onDismiss = {},
                    documentPicker = FakePicker("a.xml"),
                    openFile = ::open,
                    onImport = { folderId, newName, _, _, _ -> target = folderId to newName }
                )
            }
        }
        block { target }
    }

    /** XML with one puzzle in each of [folders]. */
    private fun xml(vararg folders: String) = folders.joinToString("", "<opensudoku version=\"3\">", "</opensudoku>") {
        "<folder name=\"$it\"><game data=\"$CLUES\" /></folder>"
    }

    private fun ComposeUiTest.paste(text: String, count: Int) {
        onNode(hasSetTextAction()).performTextReplacement(text)
        waitUntil(timeoutMillis = 10_000L) { onAllNodesWithText("Import ($count)").fetchSemanticsNodes().isNotEmpty() }
        waitForIdle()
    }

    private fun ComposeUiTest.openFolders(shown: String) = onNode(hasText(shown) and hasClickAction()).performClick()

    @Test
    fun `pasted text with folders goes to its own folders also when a folder is open`() = runWithPaste(initialFolderId = 2L) { target ->
        paste(xml("A"), 1)
        onNodeWithText("<Folder defined in text>").assertExists()
        onNodeWithText("Import (1)").performClick()
        target() shouldBe (null to null)
    }

    @Test
    fun `pasted puzzles that cannot be read are explained`() = runWithPaste { _ ->
        val field = onNode(hasSetTextAction())
        field.performTextReplacement("""{"format":"opensudoku","version":5}""")
        waitUntil(timeoutMillis = 10_000L) {
            onAllNodesWithText("newer format", substring = true).fetchSemanticsNodes().isNotEmpty()
        }
        field.performTextReplacement("""{"format":"opensudoku","version":4,"folders":[""")
        waitUntil(timeoutMillis = 10_000L) {
            onAllNodesWithText("damaged or incomplete", substring = true).fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun `a folder chosen for pasted text stays when the text changes`() = runWithPaste { target ->
        paste(xml("A"), 1)
        openFolders("<Folder defined in text>")
        onNodeWithText("Medium").performClick()
        paste(xml("A", "B"), 2)
        onNodeWithText("Import (2)").performClick()
        target() shouldBe (2L to null)
    }

    @Test
    fun `pasted text without folders goes to the open folder`() = runWithPaste(initialFolderId = 2L) { target ->
        paste(xml("A"), 1)
        paste("$CLUES\n${CLUES.reversed()}", 2)
        openFolders("Medium")
        onNodeWithText("<Folder defined in text>").assertDoesNotExist()
        onNodeWithText("Easy").performClick()
        onNodeWithText("Import (2)").performClick()
        target() shouldBe (1L to null)
    }

    @Test
    fun `a file picked after a folder was chosen for pasted text starts with its own folders`() = runWithPaste { target ->
        paste(xml("A"), 1)
        openFolders("<Folder defined in text>")
        onNodeWithText("Medium").performClick()
        onNodeWithText("From File").performClick()
        waitForFile("a.xml")
        onNodeWithText("<Folder defined in file>").assertExists()
        import("a.xml")
        target() shouldBe (null to null)
    }

    private companion object {
        const val CLUES = "530070000600195000098000060800060003400803001700020006060000280000419005000080079"
    }
}
