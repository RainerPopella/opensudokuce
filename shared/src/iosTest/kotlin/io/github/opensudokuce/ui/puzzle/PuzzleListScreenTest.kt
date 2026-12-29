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

import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performTextReplacement
import io.github.opensudokuce.game.io.SudokuImportExport
import io.github.opensudokuce.gui.settings.PuzzleStatusFilter
import io.github.opensudokuce.game.FolderInfo
import io.github.opensudokuce.game.FolderRatingDetails
import io.github.opensudokuce.game.nextstep.StrategyIds
import io.github.opensudokuce.game.nextstep.StrategyLevelIds
import io.github.opensudokuce.ui.dialog.FolderRatingProgress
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
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.dp
import io.kotest.matchers.shouldBe
import io.github.opensudokuce.game.SudokuBoard
import io.github.opensudokuce.game.SudokuGame
import io.github.opensudokuce.game.VirtualFolder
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
    fun `a restart from the list offers to keep the time`() = runComposeUiTest {
        val restarts = mutableListOf<Pair<Long, Boolean>>()
        setContent {
            OpenSudokuTheme(darkTheme = false) {
                PuzzleListScreen(
                    folderName = "Folder",
                    puzzles = listOf(listedGame()),
                    onResetPuzzle = { id, isTimeKept -> restarts += id to isTimeKept },
                    onPuzzleClicked = {},
                    onNavigateBack = {},
                    onSettingsClicked = {}
                )
            }
        }
        for (button in listOf("Cancel", "Restart and Keep Time", "Restart and Clear Time")) {
            onAllNodesWithContentDescription("More options")[0].performClick()
            onNode(hasText("Restart Puzzle", substring = true)).performClick()
            onNodeWithText(button).performClick()
            waitForIdle()
        }
        restarts shouldBe listOf(7L to true, 7L to false)
    }

    @Test
    fun `rows not loaded yet are asked for and then shown`() = runComposeUiTest {
        var puzzles by mutableStateOf<List<SudokuGame?>>(listOf(listedGame(), null))
        val needed = mutableListOf<IntRange>()
        setContent {
            OpenSudokuTheme(darkTheme = false) {
                PuzzleListScreen(
                    folderName = "Folder",
                    puzzles = puzzles,
                    onRowsNeeded = { needed += it },
                    onPuzzleClicked = {},
                    onNavigateBack = {},
                    onSettingsClicked = {}
                )
            }
        }
        waitForIdle()
        (1 in needed.last()) shouldBe true
        onNodeWithText("Second", substring = true).assertDoesNotExist()

        puzzles = listOf(listedGame(), listedGame().apply { id = 8; title = "Second" })
        waitForIdle()
        onNodeWithText("Second", substring = true).assertExists()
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

    @Test
    fun `the crosses clear the title and the author`() = runComposeUiTest {
        var title = "Hard"
        var author = "Ann"
        setContent {
            OpenSudokuTheme(darkTheme = false) {
                PuzzleListScreen(
                    folderName = "Folder",
                    puzzles = listOf(listedGame()),
                    initialTitleQuery = title,
                    initialAuthorFilter = author,
                    onTitleQueryChanged = { title = it },
                    onAuthorFilterChanged = { author = it },
                    onPuzzleClicked = {},
                    onNavigateBack = {},
                    onSettingsClicked = {}
                )
            }
        }
        onAllNodesWithContentDescription("Clear").assertCountEquals(2)[0].performClick()
        waitForIdle()
        (title to author) shouldBe ("" to "Ann")
        onNodeWithContentDescription("Clear").performClick()
        waitForIdle()
        (title to author) shouldBe ("" to "")
        onNodeWithContentDescription("Clear").assertDoesNotExist()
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

    @Test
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
        onNodeWithContentDescription("More options").performClick()
        onNode(hasText("Customize List", substring = true)).performClick()
        onNodeWithText("Board Thumbnail").performClick()
        waitForIdle()
        changes shouldBe listOf(PuzzleListItem.THUMBNAIL to true)
    }

    @Test
    fun `a title replaces the number and can be changed in the details`() = runComposeUiTest {
        var games by mutableStateOf(listOf(listedGame().apply { title = "Thermo test" }))
        val titles = mutableListOf<String?>()
        setContent {
            OpenSudokuTheme(darkTheme = false) {
                PuzzleListScreen(
                    folderName = "Folder",
                    puzzles = games,
                    visibleItems = emptySet(),
                    onUpdateTitle = { _, title ->
                        titles += title
                        // The app reads the list again after a change.
                        games = listOf(listedGame().apply { this.title = title })
                    },
                    onPuzzleClicked = {},
                    onNavigateBack = {},
                    onSettingsClicked = {}
                )
            }
        }
        onNodeWithText("Thermo test").assertExists()
        onNodeWithText("Puzzle #7").assertExists()

        onAllNodesWithContentDescription("More options")[0].performClick()
        onNode(hasText("Puzzle Details", substring = true)).performClick()
        onNodeWithContentDescription("Edit Title").performClick()
        onNodeWithText("Cancel").performClick()
        // Each edit returns to the details, which show the new title like the row behind them.
        for ((newTitle, shownTitle) in listOf("  New name " to "New name", " " to "Puzzle #7")) {
            onNodeWithContentDescription("Edit Title").performClick()
            onNode(hasSetTextAction()).performTextReplacement(newTitle)
            onNodeWithText("Save").performClick()
            waitForIdle()
            onAllNodesWithText(shownTitle).fetchSemanticsNodes().size shouldBe 2
        }
        titles shouldBe listOf("New name", null)

        onNode(hasText("Edit", substring = true) and hasClickAction()).performClick()
        onNode(hasSetTextAction()).performTextReplacement("new note")
        onNodeWithText("Save").performClick()
        waitForIdle()
        onNodeWithText("new note").assertExists()

        // The creation date and the rating.
        onAllNodesWithText("N/A").fetchSemanticsNodes().size shouldBe 2
        onNodeWithText("Assess and show Difficulty Rating").performScrollTo().performClick()
        waitUntil(timeoutMillis = 20_000) { onAllNodesWithText("OK").fetchSemanticsNodes().isNotEmpty() }
        onNodeWithText("OK").performClick()
        waitForIdle()
        onNodeWithContentDescription("Edit Title").assertExists()
        onAllNodesWithText("N/A").fetchSemanticsNodes().size shouldBe 1
    }

    @Test
    fun `a puzzle that cannot be played is listed with all details`() = runComposeUiTest {
        val json = """{"format":"opensudoku-puzzle","version":1,"title":"Small","size":[6,4],"digits":"012345","givens":["1.....","..0...",".3....","...4.."],"antiking":true}"""
        val puzzle = SudokuImportExport.parse(json).single()
        fun variant(puzzleId: Long, data: ByteArray?) = SudokuGame(puzzle.originalValues).apply {
            id = puzzleId
            title = puzzle.title + puzzleId
            definitionData = data
            definitionHash = puzzle.definitionHash
        }
        setContent {
            OpenSudokuTheme(darkTheme = false) {
                PuzzleListScreen(
                    folderName = "Folder",
                    puzzles = listOf(variant(8, puzzle.definition), variant(9, byteArrayOf(1))),
                    visibleItems = PuzzleListItem.entries.toSet(),
                    onPuzzleClicked = {},
                    onNavigateBack = {},
                    onSettingsClicked = {}
                )
            }
        }
        waitForIdle()
        onNodeWithText("Small8").assertExists()
        onNodeWithText("Small9").assertExists()
        onNode(hasText("SUID", substring = true)).assertDoesNotExist()

        onAllNodesWithContentDescription("More options")[0].performClick()
        onNode(hasText("Difficulty Rating", substring = true)).assertDoesNotExist()
        onNode(hasText("Puzzle Details", substring = true)).performClick()
        waitForIdle()
        onNodeWithText("4").assertExists()
    }

    @Test
    fun `the favorites show the folder of each puzzle and offer no commands for a folder`() = runComposeUiTest {
        val changes = mutableListOf<Pair<Long, Boolean>>()
        setContent {
            OpenSudokuTheme(darkTheme = false) {
                PuzzleListScreen(
                    folderName = "Favorites",
                    puzzles = listOf(listedGame().apply { folderId = 3L; isFavorite = true }),
                    virtualFolder = VirtualFolder.FAVORITES,
                    folderNames = mapOf(3L to "Hard ones"),
                    onScanPuzzle = {},
                    onFavoriteChanged = { id, isFavorite -> changes += id to isFavorite },
                    onPuzzleClicked = {},
                    onNavigateBack = {},
                    onSettingsClicked = {}
                )
            }
        }
        onNodeWithText("Hard ones").assertExists()
        onNodeWithContentDescription("Favorites").assertExists()

        onAllNodesWithContentDescription("More options").onLast().performClick()
        for (text in listOf("Paste", "Scan", "Import", "Reset All")) onAllNodesWithText(text, substring = true).assertCountEquals(0)
        onNodeWithText("Export", substring = true).assertExists()
        onNodeWithText("Customize List", substring = true).performClick()
        onNodeWithText("OK").performClick()

        onAllNodesWithContentDescription("More options")[0].performClick()
        onNodeWithText("Delete", substring = true).performScrollTo().performClick()
        onNodeWithText("\"Hard ones\"", substring = true).assertExists()
        onNodeWithText("Cancel").performClick()

        onAllNodesWithContentDescription("More options")[0].performClick()
        onNodeWithText("Remove from Favorites").performClick()
        changes shouldBe listOf(7L to false)
        onNodeWithText("Removed from Favorites", substring = true).assertExists()
    }

    @Test
    fun `the puzzles in progress offer no choice of the status`() = runComposeUiTest {
        setContent {
            OpenSudokuTheme(darkTheme = false) {
                PuzzleListScreen(
                    folderName = "In Progress",
                    puzzles = listOf(listedGame().apply { folderId = 3L }),
                    virtualFolder = VirtualFolder.IN_PROGRESS,
                    folderNames = mapOf(3L to "Hard ones"),
                    onPuzzleClicked = {},
                    onNavigateBack = {},
                    onSettingsClicked = {}
                )
            }
        }
        onNodeWithText("Hard ones").assertExists()
        for (text in listOf("All (", "Not Started (", "Playing (", "Solved (")) onAllNodesWithText(text, substring = true).assertCountEquals(0)
        onNodeWithText("With Mistakes", substring = true, ignoreCase = true).assertExists()
    }

    @Test
    fun `a puzzle of an ordinary folder is added to the favorites`() = runComposeUiTest {
        val changes = mutableListOf<Pair<Long, Boolean>>()
        setContent {
            OpenSudokuTheme(darkTheme = false) {
                PuzzleListScreen(
                    folderName = "Folder",
                    puzzles = listOf(listedGame()),
                    onFavoriteChanged = { id, isFavorite -> changes += id to isFavorite },
                    onPuzzleClicked = {},
                    onNavigateBack = {},
                    onSettingsClicked = {}
                )
            }
        }
        onNodeWithContentDescription("Favorites").assertDoesNotExist()
        onAllNodesWithContentDescription("More options")[0].performClick()
        onNodeWithText("Add to Favorites").performClick()
        changes shouldBe listOf(7L to true)
    }

    @Test
    fun `strategy filter is chosen by level and cleared`() = runComposeUiTest {
        var strategy by mutableStateOf<StrategyIds?>(null)
        setContent {
            OpenSudokuTheme(darkTheme = false) {
                PuzzleListScreen(
                    folderName = "Folder",
                    puzzles = listOf(listedGame()),
                    folderInfo = FolderInfo(1L, "Folder", 0L).apply { puzzleCount = 1 },
                    strategyFilter = strategy,
                    onStrategyFilterChanged = { strategy = it },
                    onGetFolderRatingDetails = { FolderRatingDetails(9, 4, 5, 20, 10, mapOf(StrategyIds.XY_WING to 3)) },
                    onPuzzleClicked = {},
                    onNavigateBack = {},
                    onSettingsClicked = {}
                )
            }
        }
        onNodeWithText("Filter by Strategy").performScrollTo().performClick()
        onNodeWithText("Only rated puzzles can be found. Rated: 4 / 9").assertExists()
        for (level in listOf("Basic", "Intermediate", "Advanced", "Master")) onAllNodesWithText(level).assertCountEquals(1)
        onNode(hasSetTextAction()).performTextReplacement("x-wing")
        onNodeWithText("Swordfish", substring = true).assertDoesNotExist()
        onNode(hasText("X-Wing", substring = true) and hasClickAction() and !hasSetTextAction()).performClick()
        waitForIdle()
        strategy shouldBe StrategyIds.BASIC_FISH_2N_X_WING
        onNodeWithContentDescription("Clear").assertIsDisplayed().performClick()
        waitForIdle()
        strategy shouldBe null
    }

    @Test
    fun `level filter is chosen with the numbers of puzzles and cleared`() = runComposeUiTest {
        var level by mutableStateOf<StrategyLevelIds?>(null)
        setContent {
            OpenSudokuTheme(darkTheme = false) {
                PuzzleListScreen(
                    folderName = "All Puzzles",
                    puzzles = listOf(listedGame()),
                    virtualFolder = VirtualFolder.ALL_PUZZLES,
                    folderInfo = FolderInfo(VirtualFolder.ALL_PUZZLES.id, "", 0L).apply { puzzleCount = 1 },
                    levelFilter = level,
                    onLevelFilterChanged = { level = it },
                    onGetFolderRatingDetails = { FolderRatingDetails(98, 57, 41, 20, 10, emptyMap(), mapOf(StrategyLevelIds.ADVANCED to 57)) },
                    onPuzzleClicked = {},
                    onNavigateBack = {},
                    onSettingsClicked = {}
                )
            }
        }
        onNodeWithText("Filter by Difficulty").performScrollTo().performClick()
        onNodeWithText("Only rated puzzles can be found. Rated: 57 / 98").assertExists()
        onNode(hasText("All Levels") and hasText("98")).assertExists()
        for (name in listOf("Basic", "Intermediate", "Master")) onNode(hasText(name) and hasText("0")).assertExists()
        onNode(hasText("Advanced") and hasText("57")).performClick()
        waitForIdle()
        level shouldBe StrategyLevelIds.ADVANCED
        onNodeWithText("Difficulty: Advanced").assertIsDisplayed()
        onNodeWithContentDescription("Clear").assertIsDisplayed().performClick()
        waitForIdle()
        level shouldBe null
    }

    @Test
    fun `folder ratings are shown again after rating the puzzles`() = runComposeUiTest {
        var details = FolderRatingDetails(2, 0, 2, 0, 0, emptyMap())
        var progress by mutableStateOf<FolderRatingProgress?>(null)
        var strategy: StrategyIds? = null
        var isCancelled = false
        setContent {
            OpenSudokuTheme(darkTheme = false) {
                PuzzleListScreen(
                    folderName = "Folder",
                    puzzles = emptyList(),
                    onStrategyFilterChanged = { strategy = it },
                    onGetFolderRatingDetails = { details },
                    folderRatingProgress = progress,
                    onRateFolder = { count -> progress = FolderRatingProgress(1, count) },
                    onCancelRating = { isCancelled = true },
                    onPuzzleClicked = {},
                    onNavigateBack = {},
                    onSettingsClicked = {}
                )
            }
        }
        onNodeWithContentDescription("More options").performClick()
        onNode(hasText("Difficulty Ratings", substring = true)).performClick()
        onNodeWithText("No rated puzzles in this folder yet").assertExists()
        onNodeWithText("Rate 2 Puzzles").performClick()
        onNodeWithText("Rating puzzles: 1 / 2 (50%)").assertExists()
        onNodeWithText("Cancel").performClick()
        isCancelled shouldBe true

        details = FolderRatingDetails(2, 2, 0, 30, 20, mapOf(StrategyIds.XY_WING to 1))
        progress = null
        waitForIdle()
        onNodeWithText("Rated Puzzles: 2 / 2").assertExists()
        onNodeWithText("1 (50%)", substring = true).performClick()
        waitForIdle()
        strategy shouldBe StrategyIds.XY_WING
        onNodeWithText("Rated Puzzles: 2 / 2").assertDoesNotExist()
    }
}
