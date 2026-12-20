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

package io.github.opensudokuce.ui.puzzle

import io.github.opensudokuce.gui.settings.PuzzleStatusFilter
import io.github.opensudokuce.game.FolderInfo
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.dp
import io.kotest.matchers.shouldBe
import io.github.opensudokuce.game.SudokuBoard
import io.github.opensudokuce.game.SudokuGame
import io.github.opensudokuce.game.suid.SuidGenerator3F
import io.github.opensudokuce.gui.settings.PuzzleListItem
import io.github.opensudokuce.ui.theme.OpenSudokuTheme
import kotlin.test.Test

@OptIn(ExperimentalTestApi::class)
class PuzzleListScreenTest {
    private val clues = "530070000600195000098000060800060003400803001700020006060000280000419005000080079"

    private val progress = SudokuGame(SudokuBoard.fromString(clues, false)).apply { setCellValue(board.getCell(0, 2), 4, true) }.savedProgress

    private fun listedGame() = SudokuGame(clues, progress).apply {
        id = 7
        state = SudokuGame.GAME_STATE_PLAYING
        lastPlayed = 1_700_000_000_000L
        playingDuration = 65_000L
        userNote = "tricky"
    }

    @Test
    fun `row shows only the chosen details`() = runComposeUiTest {
        var visibleItems by mutableStateOf(emptySet<PuzzleListItem>())
        var storedSuid = ""
        val game = listedGame()
        setContent {
            OpenSudokuTheme(darkTheme = false) {
                PuzzleListScreen(
                    folderName = "Folder",
                    puzzles = listOf(game),
                    visibleItems = visibleItems,
                    onItemVisibilityChanged = { item, isVisible ->
                        visibleItems = if (isVisible) visibleItems + item else visibleItems - item
                    },
                    onUpdatePuzzleSuid = { _, suid -> storedSuid = suid },
                    onPuzzleClicked = {},
                    onNavigateBack = {},
                    onSettingsClicked = {}
                )
            }
        }
        onNode(hasText("7", substring = true)).assertExists()
        for (text in listOf("Last played", "01:05", "tricky", "SUID")) {
            onNode(hasText(text, substring = true)).assertDoesNotExist()
        }

        visibleItems = PuzzleListItem.entries.toSet()
        waitUntil(timeoutMillis = 10_000) { storedSuid.isNotEmpty() }
        waitForIdle()
        storedSuid shouldBe SuidGenerator3F().encode(SudokuBoard.fromString(clues, false))
        for (text in listOf("Last played", "01:05", "tricky", "SUID: $storedSuid")) {
            onNode(hasText(text, substring = true)).assertExists()
        }
        // The list must not create the game's board: the stored data is passed on as it is only without one.
        (game.savedProgress.boardState === progress.boardState) shouldBe true
    }

    @Test
    fun `filters keep their scroll position while the list reloads`() = runComposeUiTest {
        var isLoading by mutableStateOf(false)
        setContent {
            OpenSudokuTheme(darkTheme = false) {
                Box(Modifier.width(250.dp)) {
                    PuzzleListScreen(
                        folderName = "Folder",
                        puzzles = emptyList(),
                        isLoading = isLoading,
                        onFilterWithHintsChanged = { isLoading = true },
                        onPuzzleClicked = {},
                        onNavigateBack = {},
                        onSettingsClicked = {}
                    )
                }
            }
        }
        onNodeWithText("With Hints").performScrollTo().performClick()
        waitForIdle()
        isLoading shouldBe true
        isLoading = false
        waitForIdle()
        onNodeWithText("With Hints").assertIsDisplayed()
    }

    private fun ComposeUiTest.openNarrowFolder(status: PuzzleStatusFilter, withMistakes: Boolean = false, withHints: Boolean = false, folderInfo: () -> FolderInfo?) = setContent {
        OpenSudokuTheme(darkTheme = false) {
            Box(Modifier.width(250.dp)) {
                PuzzleListScreen(
                    folderName = "Folder",
                    puzzles = listOf(listedGame()),
                    folderInfo = folderInfo(),
                    initialStatusFilter = status,
                    initialFilterWithMistakes = withMistakes,
                    initialFilterWithHints = withHints,
                    onPuzzleClicked = {},
                    onNavigateBack = {},
                    onSettingsClicked = {}
                )
            }
        }
    }

    private fun ComposeUiTest.isWhollyVisible(label: String): Boolean {
        val bounds = onNode(hasText(label, substring = true) and hasClickAction()).getUnclippedBoundsInRoot()
        return bounds.left >= 0.dp && bounds.right <= 250.dp
    }

    private val countedFolder = FolderInfo(1L, "Folder", 0L).apply { puzzleCount = 123_456; solvedCount = 23_456; playingCount = 3_456 }

    @Test
    fun `an opened folder shows its active filter`() = runComposeUiTest {
        var folderInfo by mutableStateOf<FolderInfo?>(null)
        openNarrowFolder(PuzzleStatusFilter.SOLVED) { folderInfo }
        waitForIdle()
        folderInfo = countedFolder
        waitForIdle()
        isWhollyVisible("Solved (23456)") shouldBe true
    }

    @Test
    fun `an opened folder shows the ticked With Hints before any other filter`() = runComposeUiTest {
        openNarrowFolder(PuzzleStatusFilter.SOLVED, withMistakes = true, withHints = true) { countedFolder }
        waitForIdle()
        isWhollyVisible("With Hints") shouldBe true
    }

    @Test
    fun `an opened folder shows the ticked With Mistakes before the status`() = runComposeUiTest {
        openNarrowFolder(PuzzleStatusFilter.PLAYING, withMistakes = true) { countedFolder }
        waitForIdle()
        isWhollyVisible("With Mistakes") shouldBe true
    }


    fun `not started puzzles cannot be filtered by mistakes or hints`() = runComposeUiTest {
        openNarrowFolder(PuzzleStatusFilter.NOT_STARTED, withMistakes = true, withHints = true) { countedFolder }
        waitForIdle()
        onNode(hasText("With Mistakes") and hasClickAction()).assertIsNotEnabled()
        onNode(hasText("With Hints") and hasClickAction()).assertIsNotEnabled()
        isWhollyVisible("Not Started (") shouldBe true
    }

    @Test
    fun `an opened folder without filters starts at the first one`() = runComposeUiTest {
        openNarrowFolder(PuzzleStatusFilter.ALL) { countedFolder }
        waitForIdle()
        isWhollyVisible("All (123456)") shouldBe true
        isWhollyVisible("With Hints") shouldBe false
    }

    @Test
    fun `menu entry lets the user turn a detail on`() = runComposeUiTest {
        val changes = mutableListOf<Pair<PuzzleListItem, Boolean>>()
        setContent {
            OpenSudokuTheme(darkTheme = false) {
                PuzzleListScreen(
                    folderName = "Folder",
                    puzzles = emptyList(),
                    visibleItems = emptySet(),
                    onItemVisibilityChanged = { item, isVisible -> changes += item to isVisible },
                    onPuzzleClicked = {},
                    onNavigateBack = {},
                    onSettingsClicked = {}
                )
            }
        }
        onNodeWithText("⋮").performClick()
        onNode(hasText("Customize List", substring = true)).performClick()
        onNodeWithText("Board Thumbnail").performClick()
        waitForIdle()
        changes shouldBe listOf(PuzzleListItem.THUMBNAIL to true)
    }
}
