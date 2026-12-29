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

package io.github.opensudokuce.ui.folder

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.test.runSkikoComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.height
import io.kotest.assertions.withClue
import io.kotest.matchers.shouldBe
import io.github.opensudokuce.game.FolderInfo
import io.github.opensudokuce.game.VirtualFolder
import io.github.opensudokuce.gui.settings.FolderSortOption
import io.github.opensudokuce.ui.theme.OpenSudokuTheme
import kotlin.test.Test

@OptIn(ExperimentalTestApi::class)
class FolderListScreenTest {
    private val folders = listOf(FolderInfo(1L, "Easy", 0L), FolderInfo(2L, "Hard", 0L))

    @Test
    fun `a folder cannot be renamed to a name another folder has`() = runComposeUiTest {
        var renamed: Pair<Long, String>? = null
        setContent {
            OpenSudokuTheme(darkTheme = false) {
                FolderListScreen(
                    folders = folders,
                    initialSortOption = FolderSortOption.ID_ASC,
                    onFolderClicked = { _, _ -> },
                    onRenameFolder = { id, name -> renamed = id to name },
                    onNavigateBack = {},
                    onSettingsClicked = {}
                )
            }
        }
        // The menu of the first folder: the top bar, which has its own menu, comes after the list.
        onAllNodesWithContentDescription("More options")[0].performClick()
        onAllNodesWithText("Rename", substring = true).onFirst().performClick()
        waitForIdle()
        val confirm = onNode(hasText("Rename Folder", ignoreCase = true) and hasClickAction())

        onNode(hasSetTextAction()).performTextReplacement(" hard ")
        onNodeWithText("already exists", substring = true).assertExists()
        confirm.assertIsNotEnabled()

        onNode(hasSetTextAction()).performTextReplacement("easy")
        onNodeWithText("already exists", substring = true).assertDoesNotExist()
        confirm.assertIsEnabled().performClick()
        renamed shouldBe (1L to "easy")
    }

    @Test
    fun `the menu opens the settings`() = runComposeUiTest {
        var opened = 0
        setContent {
            OpenSudokuTheme(darkTheme = false) {
                FolderListScreen(
                    folders = folders,
                    initialSortOption = FolderSortOption.ID_ASC,
                    onFolderClicked = { _, _ -> },
                    onNavigateBack = {},
                    onSettingsClicked = { opened++ }
                )
            }
        }
        onAllNodesWithContentDescription("More options").onLast().performClick()
        onNodeWithText("Settings").performClick()
        waitForIdle()
        opened shouldBe 1
    }

    @Test
    fun `the favorites come first and can only be opened and exported`() = runComposeUiTest {
        val opened = mutableListOf<Long>()
        val exported = mutableListOf<Long>()
        setContent {
            OpenSudokuTheme(darkTheme = false) {
                FolderListScreen(
                    folders = folders,
                    virtualFolders = listOf(FolderInfo(VirtualFolder.FAVORITES.id, "", 0L).apply { puzzleCount = 1 }),
                    initialSortOption = FolderSortOption.NAME_ASC,
                    onFolderClicked = { id, _ -> opened += id },
                    onExportFolder = { id, _ -> exported += id },
                    onNavigateBack = {},
                    onSettingsClicked = {}
                )
            }
        }
        val top = onNodeWithText("Favorites").getUnclippedBoundsInRoot().top
        (top < onNodeWithText("Easy").getUnclippedBoundsInRoot().top) shouldBe true
        onNodeWithText("Favorites").performClick()

        onAllNodesWithContentDescription("More options")[0].performClick()
        for (text in listOf("Rename", "Import", "Reset", "Delete")) onAllNodesWithText(text, substring = true).assertCountEquals(0)
        onNodeWithText("Export", substring = true).performClick()
        opened shouldBe listOf(VirtualFolder.FAVORITES.id)
        exported shouldBe listOf(VirtualFolder.FAVORITES.id)
    }

    @Test
    fun `the puzzles in progress are counted without a share of solved ones`() = runComposeUiTest {
        setContent {
            OpenSudokuTheme(darkTheme = false) {
                FolderListScreen(
                    folders = folders,
                    virtualFolders = listOf(FolderInfo(VirtualFolder.IN_PROGRESS.id, "", 0L).apply { puzzleCount = 3; playingCount = 3 }),
                    onFolderClicked = { _, _ -> },
                    onNavigateBack = {},
                    onSettingsClicked = {}
                )
            }
        }
        onNodeWithText("In Progress").assertExists()
        onNodeWithText("3 in progress", substring = true).assertExists()
        onAllNodesWithText("%", substring = true).assertCountEquals(folders.size)
    }

    @Test
    fun `the counts of a folder share a line only when both fit`() {
        for (fontScale in listOf(1f, 1.3f, 2f)) withClue("font scale $fontScale") {
            runSkikoComposeUiTest(size = Size(360f, 740f)) {
                setContent {
                    CompositionLocalProvider(LocalDensity provides Density(1f, fontScale)) {
                        OpenSudokuTheme(darkTheme = false) {
                            FolderListScreen(
                                folders = listOf(FolderInfo(1L, "Easy", 0L).apply { puzzleCount = 30; solvedCount = 13; playingCount = 4 }),
                                initialSortOption = FolderSortOption.ID_ASC,
                                onFolderClicked = { _, _ -> },
                                onNavigateBack = {},
                                onSettingsClicked = {}
                            )
                        }
                    }
                }
                // The card is one button, so its texts are found only in the unmerged tree.
                val solved = onNodeWithText("13", substring = true, useUnmergedTree = true).getUnclippedBoundsInRoot()
                val playing = onNodeWithText("in progress", substring = true, useUnmergedTree = true).getUnclippedBoundsInRoot()
                val isBelow = playing.top > solved.top + solved.height / 2
                if (fontScale == 1f) isBelow shouldBe false
                if (fontScale == 2f) isBelow shouldBe true
                // A text broken into several lines would be higher than the other one.
                (playing.height < solved.height * 1.5f) shouldBe true
            }
        }
    }
}
